package com.eimemes.jaila.data

import android.content.Context
import com.eimemes.jaila.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow

enum class ThemeMode(val label: String) {
    System("System"), Dark("Dark"), Light("Light"),
}

enum class OutputFormat(val label: String, val ext: String, val mime: String) {
    WAV("WAV", "wav", "audio/wav"),
    M4A("M4A (AAC)", "m4a", "audio/mp4"),
    MP3("MP3", "mp3", "audio/mpeg");

    companion object {
        /** MP3 only appears when the build was made with the LAME library (-Pmp3=true). */
        fun available(): List<OutputFormat> = entries.filter { it != MP3 || BuildConfig.MP3_ENABLED }
    }
}

class Settings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("jaila", Context.MODE_PRIVATE)

    val haptics = MutableStateFlow(sp.getBoolean("haptics", true))
    val neuralEngine = MutableStateFlow(sp.getBoolean("neural", true))
    val theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(sp.getString("theme", null) ?: "System") }.getOrDefault(ThemeMode.System),
    )
    val format = MutableStateFlow(
        runCatching { OutputFormat.valueOf(sp.getString("format", null) ?: "WAV") }
            .getOrDefault(OutputFormat.WAV)
            .let { if (it in OutputFormat.available()) it else OutputFormat.WAV },
    )
    val mp3Kbps = MutableStateFlow(sp.getInt("mp3_kbps", 192))

    val blending = MutableStateFlow(sp.getBoolean("blending", false))
    val largeModel = MutableStateFlow(sp.getBoolean("large_model", false))
    fun setBlending(v: Boolean) { sp.edit().putBoolean("blending", v).apply(); blending.value = v }
    fun setLargeModel(v: Boolean) { sp.edit().putBoolean("large_model", v).apply(); largeModel.value = v }

    fun setHaptics(v: Boolean) { sp.edit().putBoolean("haptics", v).apply(); haptics.value = v }
    fun setNeuralEngine(v: Boolean) { sp.edit().putBoolean("neural", v).apply(); neuralEngine.value = v }
    fun setTheme(v: ThemeMode) { sp.edit().putString("theme", v.name).apply(); theme.value = v }
    fun setFormat(v: OutputFormat) { sp.edit().putString("format", v.name).apply(); format.value = v }
    fun setMp3Kbps(v: Int) { sp.edit().putInt("mp3_kbps", v).apply(); mp3Kbps.value = v }
}
