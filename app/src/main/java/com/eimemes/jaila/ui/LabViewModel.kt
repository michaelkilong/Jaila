package com.eimemes.jaila.ui

import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eimemes.jaila.data.LabClient
import com.eimemes.jaila.export.StemExporter
import com.eimemes.jaila.jaila
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

data class LabTrack(val title: String, val peaks: List<Float>, val seconds: Float)

class LabViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val settings = ctx.jaila.settings
    private val prefs = ctx.getSharedPreferences("jaila_lab", Context.MODE_PRIVATE)
    private val file = File(ctx.filesDir, "lab.wav")

    val token = MutableStateFlow(prefs.getString("token", "") ?: "")
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val track = MutableStateFlow<LabTrack?>(null)
    val playing = MutableStateFlow(false)
    val progress = MutableStateFlow(0f)
    val note = MutableStateFlow<String?>(null)

    private var client: LabClient? = null
    private var work: Job? = null
    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    fun setToken(v: String) {
        prefs.edit().putString("token", v.trim()).apply()
        token.value = v.trim()
        error.value = null
    }

    fun create(r: LabClient.Request) {
        if (busy.value) return
        release()
        busy.value = true
        error.value = null
        note.value = null
        track.value = null
        val c = LabClient(token.value)
        client = c
        work = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    c.create(r, file)
                    val (peaks, seconds) = read(file)
                    val title = r.text.ifBlank { listOfNotNull(r.style, r.moods.firstOrNull()).joinToString(" ") }
                    LabTrack(title.take(40).ifBlank { "Jaila Lab" }, peaks, seconds)
                }
            }
            if (!isActive) return@launch
            result.onSuccess { track.value = it }
                .onFailure {
                    error.value = if (it is java.net.UnknownHostException) "No internet connection." else it.message
                }
            busy.value = false
        }
    }

    fun cancel() {
        work?.cancel()
        val c = client
        viewModelScope.launch(Dispatchers.IO) { c?.cancel() }
        busy.value = false
    }

    fun toggle() {
        val p = player
        if (p != null) {
            if (p.isPlaying) p.pause() else p.start()
            playing.value = p.isPlaying
            return
        }
        runCatching {
            val mp = MediaPlayer()
            player = mp
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener { release() }
            mp.prepare()
            mp.start()
            playing.value = true
            ticker = viewModelScope.launch {
                while (isActive) {
                    val now = player ?: break
                    progress.value = now.currentPosition.toFloat() / max(1, now.duration)
                    delay(100)
                }
            }
        }.onFailure { release(); note.value = "Can't play this file" }
    }

    fun seek(fraction: Float) {
        if (player == null) toggle()
        val p = player ?: return
        p.seekTo((fraction.coerceIn(0f, 1f) * p.duration).toLong(), MediaPlayer.SEEK_CLOSEST)
        progress.value = fraction
    }

    fun save() {
        val t = track.value ?: return
        note.value = "Saving…"
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                StemExporter.export(
                    ctx, file, "${t.title} (Lab)", settings.format.value, settings.mp3Kbps.value,
                    settings.saveFolder.value?.let(Uri::parse),
                )
            }
            note.value = if (ok) "Saved" else "Save failed"
        }
    }

    fun release() {
        ticker?.cancel(); ticker = null
        runCatching { player?.release() }
        player = null
        playing.value = false
        progress.value = 0f
    }

    override fun onCleared() { client?.cancel(); release() }

    /** Waveform heights and length of a 16-bit WAV. */
    private fun read(wav: File): Pair<List<Float>, Float> = RandomAccessFile(wav, "r").use { f ->
        val header = ByteArray(44)
        f.readFully(header)
        val bytesPerSecond = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt(28)
        val length = f.length() - 44
        val bars = 60
        val chunk = ByteArray(max(2, (length / bars).toInt() and 1.inv()))
        val peaks = (0 until bars).map { i ->
            f.seek(44 + i * (length / bars and 1L.inv()))
            val n = f.read(chunk).coerceAtLeast(0)
            val s = ByteBuffer.wrap(chunk, 0, n).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            var peak = 0
            while (s.hasRemaining()) peak = max(peak, abs(s.get().toInt()))
            peak / 32768f
        }
        val top = max(0.01f, peaks.max())
        peaks.map { it / top } to length.toFloat() / max(1, bytesPerSecond)
    }
}
