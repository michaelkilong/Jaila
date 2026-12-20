package com.eimemes.jaila.export

import com.github.axet.lame.Lame
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * MP3 encoder using the LAME library com.github.axet:lame:1.0.9 (LGPL-3.0). Compiled only with -Pmp3=true.
 *
 * NOTE: written from the library's published description, not compiled against it yet. If the first
 * build with ENABLE_MP3=true fails here, the compiler error lists the real Lame method signatures;
 * only the three Lame.* calls below need adjusting.
 */
object Mp3Encoder {
    private const val CHUNK_FRAMES = 8192

    fun encode(wav: File, out: File, bitrateKbps: Int) {
        RandomAccessFile(wav, "r").use { raf ->
            val hdr = ByteArray(44)
            raf.readFully(hdr)
            val hb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
            val rate = hb.getInt(24)
            val dataLen = hb.getInt(40).toLong() and 0xFFFFFFFFL

            Lame.open(2, rate, bitrateKbps, 5)
            FileOutputStream(out).use { os ->
                val pcmBytes = ByteArray(CHUNK_FRAMES * 4)
                val shorts = ShortArray(CHUNK_FRAMES * 2)
                val mp3 = ByteArray((CHUNK_FRAMES * 2 * 5) / 4 + 7200)
                var remaining = dataLen
                while (remaining > 0) {
                    val n = minOf(pcmBytes.size.toLong(), remaining).toInt() / 4 * 4
                    if (n <= 0) break
                    raf.readFully(pcmBytes, 0, n)
                    ByteBuffer.wrap(pcmBytes, 0, n).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts, 0, n / 2)
                    val written = Lame.encode(shorts, 0, n / 2, mp3)
                    if (written > 0) os.write(mp3, 0, written)
                    remaining -= n
                }
                val tail = Lame.close(mp3)
                if (tail > 0) os.write(mp3, 0, tail)
            }
        }
    }
}
