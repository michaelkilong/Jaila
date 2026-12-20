package com.eimemes.jaila.export

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Encodes one of our 16-bit stereo PCM WAV stems to AAC-LC in an .m4a (MP4) file, using the phone's built-in codec. */
object AacEncoder {

    fun encode(wav: File, out: File, bitrate: Int = 192_000) {
        RandomAccessFile(wav, "r").use { raf ->
            val hdr = ByteArray(44)
            raf.readFully(hdr)
            val bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
            val rate = bb.getInt(24)
            val dataLen = bb.getInt(40).toLong() and 0xFFFFFFFFL

            val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            var muxer: MediaMuxer? = null
            var muxStarted = false
            try {
                codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                codec.start()
                val m = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxer = m
                var track = -1
                var readBytes = 0L
                var inputDone = false
                var outputDone = false
                val info = MediaCodec.BufferInfo()

                while (!outputDone) {
                    if (!inputDone) {
                        val ii = codec.dequeueInputBuffer(10_000)
                        if (ii >= 0) {
                            val buf = codec.getInputBuffer(ii)!!
                            buf.clear()
                            val want = (minOf(buf.capacity().toLong(), dataLen - readBytes).toInt() / 4) * 4
                            val pts = readBytes / 4 * 1_000_000L / rate
                            if (want <= 0) {
                                codec.queueInputBuffer(ii, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val tmp = ByteArray(want)
                                raf.readFully(tmp)
                                buf.put(tmp)
                                codec.queueInputBuffer(ii, 0, want, pts, 0)
                                readBytes += want
                            }
                        }
                    }
                    val oi = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            track = m.addTrack(codec.outputFormat)
                            m.start()
                            muxStarted = true
                        }
                        oi >= 0 -> {
                            val ob = codec.getOutputBuffer(oi)!!
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                            if (info.size > 0 && muxStarted) {
                                ob.position(info.offset)
                                ob.limit(info.offset + info.size)
                                m.writeSampleData(track, ob, info)
                            }
                            codec.releaseOutputBuffer(oi, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        }
                    }
                }
            } finally {
                try { codec.stop() } catch (_: Throwable) {}
                codec.release()
                if (muxStarted) try { muxer?.stop() } catch (_: Throwable) {}
                muxer?.release()
            }
        }
    }
}
