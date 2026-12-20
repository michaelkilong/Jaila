package com.eimemes.jaila.audio

import java.util.stream.IntStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max

/**
 * STFT / iSTFT matching torch.stft(center=True, reflect pad, periodic Hann) which is what
 * MDX-Net models (UVR) are trained against. Spectrogram layout in the model tensor:
 * index = plane * dimF * dimT + f * dimT + t   (planes: L re, L im, R re, R im)
 */
class Stft(private val nFft: Int, private val hop: Int) {
    private val fft = Fft(nFft)
    private val half = nFft / 2
    private val window = FloatArray(nFft) { (0.5 - 0.5 * cos(2.0 * PI * it / nFft)).toFloat() }

    /** x.size must equal hop * (dimT - 1). Writes dimF bins x dimT frames into dst. */
    fun forward(x: FloatArray, dimF: Int, dimT: Int, dst: FloatArray, reBase: Int, imBase: Int) {
        val len = x.size
        IntStream.range(0, dimT).parallel().forEach { t ->
            val re = FloatArray(nFft)
            val im = FloatArray(nFft)
            for (j in 0 until nFft) {
                var p = t * hop + j - half
                if (p < 0) p = -p
                if (p >= len) p = 2 * (len - 1) - p
                re[j] = x[p] * window[j]
            }
            fft.transform(re, im, false)
            for (f in 0 until dimF) {
                dst[reBase + f * dimT + t] = re[f]
                dst[imBase + f * dimT + t] = im[f]
            }
        }
    }

    /** Inverse of [forward]; bins >= dimF are treated as zero. out.size >= outLen. */
    fun inverse(
        src: FloatArray, reBase: Int, imBase: Int,
        dimF: Int, dimT: Int, outLen: Int, out: FloatArray,
    ) {
        val frames = arrayOfNulls<FloatArray>(dimT)
        val scale = 1f / nFft
        IntStream.range(0, dimT).parallel().forEach { t ->
            val re = FloatArray(nFft)
            val im = FloatArray(nFft)
            for (f in 0 until dimF) {
                re[f] = src[reBase + f * dimT + t]
                im[f] = src[imBase + f * dimT + t]
            }
            for (f in 1 until half) {
                if (f < dimF) {
                    re[nFft - f] = re[f]
                    im[nFft - f] = -im[f]
                }
            }
            fft.transform(re, im, true)
            for (j in 0 until nFft) re[j] = re[j] * scale * window[j]
            frames[t] = re
        }
        val total = (dimT - 1) * hop + nFft
        val acc = FloatArray(total)
        val env = FloatArray(total)
        for (t in 0 until dimT) {
            val fr = frames[t]!!
            val o = t * hop
            for (j in 0 until nFft) {
                acc[o + j] += fr[j]
                env[o + j] += window[j] * window[j]
            }
        }
        for (i in 0 until outLen) {
            out[i] = acc[i + half] / max(env[i + half], 1e-8f)
        }
    }
}
