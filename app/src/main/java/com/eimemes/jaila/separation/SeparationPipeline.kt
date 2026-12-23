package com.eimemes.jaila.separation

import com.eimemes.jaila.audio.PcmFile
import com.eimemes.jaila.audio.Stft
import com.eimemes.jaila.audio.WavWriter
import java.io.File
import java.util.concurrent.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Chunked MDX-Net style separation (same scheme as UVR): each window of chunkSize samples is
 * run through STFT -> model -> iSTFT, then trimmed by n_fft/2 on both sides so chunk edges
 * never reach the output. Memory stays flat: results stream straight into two WAV files.
 */
class SeparationPipeline(
    private val cfg: ModelConfig,
    private val sep: OnnxSeparator,
    private val blend: Boolean = false, // 50% overlapping windows, crossfaded: fewer seams, about 2x slower
) {

    class Output(val durationSec: Float, val vocalPeaks: List<Float>, val instPeaks: List<Float>)

    fun run(
        pcm: PcmFile, vocalsOut: File, instOut: File,
        onProgress: (Float) -> Unit, cancelled: () -> Boolean,
    ): Output {
        val total = pcm.frames
        require(total > 0) { "Empty audio" }
        val gen = cfg.genSize
        val chunk = cfg.chunkSize
        val trim = cfg.trim
        val dimF = cfg.dimF
        val dimT = cfg.dimT
        val plane = dimF * dimT
        val step = if (blend) gen / 2 else gen
        val nChunks = max(1, ((total + step - 1) / step).toInt())
        // sin^2 weights at 50% overlap always add up to 1
        val weight = FloatArray(gen) { j ->
            if (blend) sin(PI * (j + 0.5) / gen).pow(2).toFloat() else 1f
        }
        val accL = FloatArray(gen); val accR = FloatArray(gen); val accW = FloatArray(gen)
        val stft = Stft(cfg.nFft, cfg.hop)
        val targetIsVocals = cfg.target == "vocals"

        val input = FloatArray(4 * plane)
        val l = FloatArray(chunk)
        val r = FloatArray(chunk)
        val ol = FloatArray(chunk)
        val or = FloatArray(chunk)
        val vocL = FloatArray(gen); val vocR = FloatArray(gen)
        val insL = FloatArray(gen); val insR = FloatArray(gen)

        val buckets = 64
        val vp = FloatArray(buckets)
        val ip = FloatArray(buckets)

        WavWriter(vocalsOut, cfg.sampleRate).use { vw ->
            WavWriter(instOut, cfg.sampleRate).use { iw ->
                for (i in 0 until nChunks) {
                    if (cancelled()) throw CancellationException("cancelled")
                    val start = i.toLong() * step
                    pcm.read(start - trim, chunk, l, r)

                    stft.forward(l, dimF, dimT, input, 0, plane)
                    stft.forward(r, dimF, dimT, input, 2 * plane, 3 * plane)

                    val out = sep.run(input)
                    if (cfg.compensate != 1f) for (k in out.indices) out[k] *= cfg.compensate

                    stft.inverse(out, 0, plane, dimF, dimT, chunk, ol)
                    stft.inverse(out, 2 * plane, 3 * plane, dimF, dimT, chunk, or)

                    for (j in 0 until gen) {
                        accL[j] += ol[trim + j] * weight[j]
                        accR[j] += or[trim + j] * weight[j]
                        accW[j] += weight[j]
                    }

                    // the first `step` samples have now received every window that covers them
                    val n = min(step.toLong(), total - start).toInt()
                    for (j in 0 until n) {
                        val m0 = l[trim + j]; val m1 = r[trim + j]
                        val o0 = accL[j] / accW[j]; val o1 = accR[j] / accW[j]
                        if (targetIsVocals) {
                            vocL[j] = o0; vocR[j] = o1; insL[j] = m0 - o0; insR[j] = m1 - o1
                        } else {
                            insL[j] = o0; insR[j] = o1; vocL[j] = m0 - o0; vocR[j] = m1 - o1
                        }
                        val b = (((start + j) * buckets) / total).toInt().coerceIn(0, buckets - 1)
                        vp[b] = max(vp[b], max(abs(vocL[j]), abs(vocR[j])))
                        ip[b] = max(ip[b], max(abs(insL[j]), abs(insR[j])))
                    }
                    vw.write(vocL, vocR, n)
                    iw.write(insL, insR, n)
                    for (acc in arrayOf(accL, accR, accW)) {
                        acc.copyInto(acc, 0, step, gen)
                        acc.fill(0f, gen - step, gen)
                    }
                    onProgress((i + 1f) / nChunks)
                }
            }
        }
        return Output(total.toFloat() / cfg.sampleRate, normalise(vp), normalise(ip))
    }

    private fun normalise(p: FloatArray): List<Float> {
        val mx = max(p.maxOrNull() ?: 0f, 1e-6f)
        return p.map { (it / mx).pow(0.6f).coerceIn(0.08f, 1f) }
    }
}
