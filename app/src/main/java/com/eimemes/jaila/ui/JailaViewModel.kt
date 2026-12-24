package com.eimemes.jaila.ui

import com.eimemes.jaila.data.Quality
import android.provider.DocumentsContract
import android.app.Application
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eimemes.jaila.data.LargeModel
import com.eimemes.jaila.data.LibraryEntry
import com.eimemes.jaila.data.OutputFormat
import com.eimemes.jaila.data.Reporter
import com.eimemes.jaila.data.Stem
import com.eimemes.jaila.export.StemExporter
import com.eimemes.jaila.jaila
import com.eimemes.jaila.service.JobRepository
import com.eimemes.jaila.service.JobState
import com.eimemes.jaila.service.SeparationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

data class Playing(val key: String, val progress: Float, val isPlaying: Boolean)

class JailaViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val settings = ctx.jaila.settings
    private val store = ctx.jaila.library

    val library = store.entries
    val job = JobRepository.state
    val neuralEngine = settings.neuralEngine
    val format = settings.format
    val mp3Kbps = settings.mp3Kbps
    val crashReport = MutableStateFlow(ctx.jaila.crashReport)
    fun dismissCrash() { ctx.jaila.crashReport = null; crashReport.value = null }
    val blending = settings.blending
    val largeModel = settings.largeModel

    /** null = not downloading, else percent. */
    val download = MutableStateFlow<Int?>(null)

    private var wantAdvanced = false

    fun advancedReady() = LargeModel.isReady(ctx)

    fun setQuality(q: Quality) {
        wantAdvanced = q == Quality.Advanced
        if (q != Quality.Advanced) {
            settings.setLargeModel(false)
            settings.setBlending(q == Quality.Good)
            return
        }
        if (advancedReady()) { useAdvanced(); return }
        if (download.value != null) return
        download.value = 0
        viewModelScope.launch {
            runCatching { LargeModel.download(ctx) { download.value = it } }
                .onSuccess { if (wantAdvanced) useAdvanced(); messages.tryEmit("Advanced downloaded") }
                .onFailure {
                    messages.tryEmit(
                        if (it is java.net.UnknownHostException) "No internet connection. Connect and try again."
                        else "Download failed: ${it.message}"
                    )
                }
            download.value = null
        }
    }

    private fun useAdvanced() {
        settings.setLargeModel(true)
        settings.setBlending(true)
    }

    fun sendReport(kind: String, message: String, crash: String) {
        val info = Reporter.deviceInfo(ctx, settings)
        viewModelScope.launch {
            if (Reporter.send(kind, message, info, crash)) {
                messages.tryEmit("Sent. Thank you!")
            } else {
                runCatching { ctx.startActivity(Reporter.emailIntent(kind, message, info, crash)) }
                    .onFailure { messages.tryEmit("Could not send. No email app found.") }
            }
        }
    }

    val messages = MutableSharedFlow<String>(extraBufferCapacity = 4)

    private val _open = MutableStateFlow<LibraryEntry?>(null)
    val openEntry = _open.asStateFlow()

    private val _playing = MutableStateFlow<Playing?>(null)
    val playing = _playing.asStateFlow()
    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    // ---- job control -------------------------------------------------------
    fun startJob(uri: Uri) {
        if (JobRepository.state.value is JobState.Running) return
        releasePlayer()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val title = displayName(uri)
        JobRepository.state.value = JobState.Running(title, "Starting", 0f, null)
        val i = Intent(ctx, SeparationService::class.java)
            .setAction(SeparationService.ACTION_START)
            .setData(uri)
            .putExtra(SeparationService.EXTRA_TITLE, title)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ContextCompat.startForegroundService(ctx, i)
    }

    fun cancel() { JobRepository.cancelRequested = true }
    fun consumeJob() { JobRepository.state.value = JobState.Idle }

    private fun displayName(uri: Uri): String {
        var name: String? = null
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0)
        }
        return (name ?: "Song").substringBeforeLast('.')
    }

    // ---- navigation --------------------------------------------------------
    fun open(e: LibraryEntry) { _open.value = e }
    fun close() { _open.value = null }

    fun delete(e: LibraryEntry) {
        if (_playing.value?.key?.startsWith(e.id) == true) releasePlayer()
        if (_open.value?.id == e.id) _open.value = null
        store.remove(e.id)
    }

    // ---- playback ----------------------------------------------------------
    fun toggle(e: LibraryEntry, stem: Stem) {
        val key = "${e.id}:${stem.name}"
        val cur = _playing.value
        val p = player
        if (cur != null && cur.key == key && p != null) {
            if (p.isPlaying) { p.pause(); _playing.value = cur.copy(isPlaying = false) }
            else { p.start(); _playing.value = cur.copy(isPlaying = true) }
            return
        }
        releasePlayer()
        val f = store.stemFile(e.id, stem)
        try {
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            mp.setOnCompletionListener { releasePlayer() }
            mp.prepare()
            mp.start()
            player = mp
            _playing.value = Playing(key, 0f, true)
            ticker = viewModelScope.launch {
                while (isActive) {
                    val pl = player ?: break
                    _playing.value = Playing(key, pl.currentPosition.toFloat() / max(1, pl.duration), pl.isPlaying)
                    delay(100)
                }
            }
        } catch (t: Throwable) {
            releasePlayer()
            messages.tryEmit("Can't play this file")
        }
    }

    /** Jump to a point (0..1). Starts that stem if it is not the one loaded. */
    fun seek(e: LibraryEntry, stem: Stem, fraction: Float) {
        val key = "${e.id}:${stem.name}"
        if (_playing.value?.key != key) toggle(e, stem)
        val mp = player ?: return
        val f = fraction.coerceIn(0f, 1f)
        mp.seekTo((f * mp.duration).toLong(), MediaPlayer.SEEK_CLOSEST)
        _playing.value = _playing.value?.copy(progress = f)
    }

    fun skip(e: LibraryEntry, stem: Stem, seconds: Int) {
        val from = _playing.value?.takeIf { it.key == "${e.id}:${stem.name}" }?.progress ?: 0f
        seek(e, stem, from + seconds / max(1f, e.durationSec))
    }

    private fun releasePlayer() {
        ticker?.cancel(); ticker = null
        runCatching { player?.release() }
        player = null
        _playing.value = null
    }

    override fun onCleared() { releasePlayer() }

    // ---- save folder -----------------------------------------------------
    val saveFolder = settings.saveFolder

    fun folderName(): String {
        val tree = settings.saveFolder.value ?: return "Music/Jaila"
        return runCatching {
            DocumentsContract.getTreeDocumentId(Uri.parse(tree)).substringAfter(':').ifEmpty { "Storage" }
        }.getOrDefault("Chosen folder")
    }

    fun chooseFolder(tree: Uri) {
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.onSuccess { settings.setSaveFolder(tree.toString()) }
            .onFailure { messages.tryEmit("Can't use that folder") }
    }

    fun useDefaultFolder() = settings.setSaveFolder(null)

    private fun saveError() =
        if (settings.saveFolder.value == null) "Save failed" else "Couldn't save there. Choose the folder again in Settings."

    // ---- export ------------------------------------------------------------
    private fun label(stem: Stem) = if (stem == Stem.Vocals) "Vocals" else "Instrumental"

    private fun exportOne(e: LibraryEntry, stem: Stem): Boolean =
        StemExporter.export(ctx, store.stemFile(e.id, stem), "${e.title} (${label(stem)})", format.value, mp3Kbps.value, settings.saveFolder.value?.let(Uri::parse))

    fun save(e: LibraryEntry, stem: Stem) = viewModelScope.launch {
        messages.tryEmit("Saving ${label(stem)}…")
        val ok = withContext(Dispatchers.IO) { exportOne(e, stem) }
        messages.tryEmit(if (ok) "${label(stem)} saved in ${folderName()}" else saveError())
    }

    fun saveBoth(e: LibraryEntry) = viewModelScope.launch {
        messages.tryEmit("Saving both stems…")
        val ok = withContext(Dispatchers.IO) { exportOne(e, Stem.Vocals) && exportOne(e, Stem.Instrumental) }
        messages.tryEmit(if (ok) "Both saved in ${folderName()}" else saveError())
    }

    // ---- settings / storage ------------------------------------------------
    fun setNeuralEngine(v: Boolean) = settings.setNeuralEngine(v)
    fun setMp3Kbps(v: Int) = settings.setMp3Kbps(v)
    fun setFormat(v: OutputFormat) = settings.setFormat(v)

    fun cacheBytes(): Long = ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clearCache() {
        ctx.cacheDir.listFiles()?.forEach { f: File -> f.deleteRecursively() }
    }
}
