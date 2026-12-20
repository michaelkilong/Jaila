package com.eimemes.jaila.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteOrder
import java.nio.ShortBuffer
import java.util.concurrent.CancellationException
import kotlin.math.floor

/** Decodes any Android-supported audio file to raw 16-bit stereo PCM at [targetRate], streaming to disk. */
object AudioDecoder {

    fun decodeToPcm(
        ctx: Context, uri: Uri, out: File, targetRate: Int,
        onProgress: (Float) -> Unit, cancelled: () -> Boolean,
    ): Long {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(ctx, uri, null)
            var track = -1
            var fmt: MediaFormat? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    track = i; fmt = f; break
                }
            }
            if (track < 0 || fmt == null) throw IllegalStateException("No audio track found in this file")
            ex.selectTrack(track)
            val durationUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L
            val c = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec = c
            c.configure(fmt, null, null, 0)
            c.start()

            var srcRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val info = MediaCodec.BufferInfo()
            val rs = Resampler(targetRate)
            var inputDone = false
            var outputDone = false
            var frames = 0L

            BufferedOutputStream(FileOutputStream(out), 1 shl 16).use { os ->
                while (!outputDone) {
                    if (cancelled()) throw CancellationException("cancelled")
                    if (!inputDone) {
                        val ii = c.dequeueInputBuffer(10_000)
                        if (ii >= 0) {
                            val b = c.getInputBuffer(ii)!!
                            val n = ex.readSampleData(b, 0)
                            if (n < 0) {
                                c.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                c.queueInputBuffer(ii, 0, n, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }
                    val oi = c.dequeueOutputBuffer(info, 10_000)
                    when {
                        oi >= 0 -> {
                            val ob = c.getOutputBuffer(oi)!!
                            if (info.size > 0) {
                                ob.position(info.offset)
                                ob.limit(info.offset + info.size)
                                frames += rs.process(ob.order(ByteOrder.nativeOrder()).asShortBuffer(), srcRate, channels, os)
                                if (durationUs > 0) onProgress((info.presentationTimeUs.toFloat() / durationUs).coerceIn(0f, 1f))
                            }
                            c.releaseOutputBuffer(oi, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        }
                        oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val nf = c.outputFormat
                            srcRate = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            channels = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }
            if (frames <= 0) throw IllegalStateException("Could not decode any audio from this file")
            return frames
        } finally {
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            ex.release()
        }
    }

    /** Streaming linear resampler: any channel count -> stereo int16 LE at dstRate. */
    private class Resampler(private val dstRate: Int) {
        private var pos = 0.0
        private var prevL = 0f
        private var prevR = 0f
        private var tmp = ByteArray(0)

        fun process(sb: ShortBuffer, srcRate: Int, ch: Int, os: OutputStream): Long {
            val nIn = sb.remaining() / ch
            if (nIn <= 0) return 0
            val l = FloatArray(nIn)
            val r = FloatArray(nIn)
            for (i in 0 until nIn) {
                l[i] = sb.get(i * ch) / 32768f
                r[i] = if (ch > 1) sb.get(i * ch + 1) / 32768f else l[i]
            }
            val step = srcRate.toDouble() / dstRate
            val maxOut = ((nIn + 1) / step).toInt() + 3
            if (tmp.size < maxOut * 4) tmp = ByteArray(maxOut * 4)
            var p = pos
            var n = 0
            while (p < nIn - 1) {
                val i = floor(p).toInt()
                val fr = (p - i).toFloat()
                val a0 = if (i < 0) prevL else l[i]
                val a1 = l[i + 1]
                val b0 = if (i < 0) prevR else r[i]
                val b1 = r[i + 1]
                put(n * 4, a0 + (a1 - a0) * fr)
                put(n * 4 + 2, b0 + (b1 - b0) * fr)
                n++
                p += step
            }
            pos = p - nIn
            prevL = l[nIn - 1]
            prevR = r[nIn - 1]
            os.write(tmp, 0, n * 4)
            return n.toLong()
        }

        private fun put(o: Int, v: Float) {
            val s = (v.coerceIn(-1f, 1f) * 32767f).toInt()
            tmp[o] = s.toByte()
            tmp[o + 1] = (s shr 8).toByte()
        }
    }
}
