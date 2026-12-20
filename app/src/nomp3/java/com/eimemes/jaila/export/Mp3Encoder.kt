package com.eimemes.jaila.export

import java.io.File

/** Stub used when the app is built WITHOUT -Pmp3=true. The UI never offers MP3 in that case. */
object Mp3Encoder {
    @Suppress("UNUSED_PARAMETER")
    fun encode(wav: File, out: File, bitrateKbps: Int) {
        throw UnsupportedOperationException("MP3 export is not enabled in this build")
    }
}
