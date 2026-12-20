package com.eimemes.jaila.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Random-access reader over a raw 16-bit little-endian interleaved stereo PCM file. */
class PcmFile(file: File) : AutoCloseable {
    private val raf = RandomAccessFile(file, "r")
    val frames: Long = file.length() / 4

    /** Reads [count] frames starting at [start] (may be negative / past the end: zero padded). */
    fun read(start: Long, count: Int, l: FloatArray, r: FloatArray) {
        java.util.Arrays.fill(l, 0, count, 0f)
        java.util.Arrays.fill(r, 0, count, 0f)
        val s = maxOf(start, 0L)
        val e = minOf(start + count, frames)
        if (e <= s) return
        val n = (e - s).toInt()
        val bytes = ByteArray(n * 4)
        raf.seek(s * 4)
        raf.readFully(bytes)
        val sb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val off = (s - start).toInt()
        for (i in 0 until n) {
            l[off + i] = sb.get(i * 2) / 32768f
            r[off + i] = sb.get(i * 2 + 1) / 32768f
        }
    }

    override fun close() = raf.close()
}
