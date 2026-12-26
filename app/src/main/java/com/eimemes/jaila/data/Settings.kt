package com.eimemes.jaila.data

import android.app.ActivityManager
import android.content.Context
import com.eimemes.jaila.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow

enum class OutputFormat(val label: String, val ext: String, val mime: String) {
    WAV("WAV", "wav", "audio/wav"),
    M4A("M4A", "m4a", "audio/mp4"),
    MP3("MP3", "mp3", "audio/mpeg");

    companion object {
        /** MP3 only appears when the build was made with the LAME library (-Pmp3=true). */
        fun available(): List<OutputFormat> = entries.filter { it != MP3 || BuildConfig.MP3_ENABLED }
    }
}

enum class Quality(val label: String) { Standard("Standard"), Good("Good"), Advanced("Advanced") }

/** Raise this by one when the Terms or Privacy Policy change, so people are asked to agree again. */
const val TERMS_VERSION = 1

class Settings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("jaila", Context.MODE_PRIVATE)

    private val lowRam = (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).let { am ->
        am.isLowRamDevice || ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem < 3_500_000_000L
    }

    /** Off by default on low-memory devices; also switched off after a crash. */
    val neuralEngine = MutableStateFlow(sp.getBoolean("neural", !lowRam))
    fun setNeuralEngine(v: Boolean) { sp.edit().putBoolean("neural", v).apply(); neuralEngine.value = v }

    val format = MutableStateFlow(
        runCatching { OutputFormat.valueOf(sp.getString("format", null) ?: "WAV") }
            .getOrDefault(OutputFormat.WAV)
            .let { if (it in OutputFormat.available()) it else OutputFormat.WAV },
    )
    val mp3Kbps = MutableStateFlow(sp.getInt("mp3_kbps", 192))
    fun setFormat(v: OutputFormat) { sp.edit().putString("format", v.name).apply(); format.value = v }
    fun setMp3Kbps(v: Int) { sp.edit().putInt("mp3_kbps", v).apply(); mp3Kbps.value = v }

    /** Folder picked by the user (tree URI), or null for the default Music/Jaila. */
    val saveFolder = MutableStateFlow(sp.getString("save_folder", null))
    fun setSaveFolder(v: String?) { sp.edit().putString("save_folder", v).apply(); saveFolder.value = v }

    val termsAccepted = MutableStateFlow(sp.getInt("terms_version", 0) >= TERMS_VERSION)
    fun acceptTerms() { sp.edit().putInt("terms_version", TERMS_VERSION).apply(); termsAccepted.value = true }

    val largeModel = MutableStateFlow(sp.getBoolean("large_model", false))
    val blending = MutableStateFlow(sp.getBoolean("blending", false) || largeModel.value)
    fun setBlending(v: Boolean) { sp.edit().putBoolean("blending", v).apply(); blending.value = v }
    fun setLargeModel(v: Boolean) { sp.edit().putBoolean("large_model", v).apply(); largeModel.value = v }
}
