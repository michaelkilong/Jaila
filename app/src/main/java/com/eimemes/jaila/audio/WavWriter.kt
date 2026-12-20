package com.eimemes.jaila.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Streaming 16-bit stereo PCM WAV writer. Header is patched on close(). */
class WavWriter(file: File, private val sampleRate: Int) : AutoCloseable {
    private val raf = RandomAccessFile(file, "rw")
    private var dataBytes = 0L
    private var buf = ByteArray(0)

    init {
        raf.setLength(0)
        raf.write(ByteArray(44))
    }

    fun write(l: FloatArray, r: FloatArray, n: Int) {
        if (buf.size < n * 4) buf = ByteArray(n * 4)
        for (i in 0 until n) {
            put(i * 4, l[i])
            put(i * 4 + 2, r[i])
        }
        raf.write(buf, 0, n * 4)
        dataBytes += n * 4L
    }

    private fun put(o: Int, v: Float) {
        val s = (v.coerceIn(-1f, 1f) * 32767f).toInt()
        buf[o] = s.toByte()
        buf[o + 1] = (s shr 8).toByte()
    }

    override fun close() {
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()); h.putInt((36 + dataBytes).toInt())
        h.put("WAVE".toByteArray()); h.put("fmt ".toByteArray())
        h.putInt(16); h.putShort(1); h.putShort(2)
        h.putInt(sampleRate); h.putInt(sampleRate * 4)
        h.putShort(4); h.putShort(16)
        h.put("data".toByteArray()); h.putInt(dataBytes.toInt())
        raf.seek(0)
        raf.write(h.array())
        raf.close()
    }
}
