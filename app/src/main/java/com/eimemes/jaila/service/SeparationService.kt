package com.eimemes.jaila.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.eimemes.jaila.MainActivity
import com.eimemes.jaila.R
import com.eimemes.jaila.audio.AudioDecoder
import com.eimemes.jaila.audio.PcmFile
import com.eimemes.jaila.data.LibraryEntry
import com.eimemes.jaila.data.Stem
import com.eimemes.jaila.data.CrashGuard
import com.eimemes.jaila.data.LargeModel
import com.eimemes.jaila.jaila
import com.eimemes.jaila.separation.ModelStore
import com.eimemes.jaila.separation.OnnxSeparator
import com.eimemes.jaila.separation.SeparationPipeline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.CancellationException

class SeparationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var lastPct = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> JobRepository.cancelRequested = true
            ACTION_START -> {
                val uri = intent.data
                if (uri == null || job?.isActive == true) {
                    if (job?.isActive != true) stopSelf()
                    return START_NOT_STICKY
                }
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Song"
                createChannel()
                ServiceCompat.startForeground(
                    this, NOTIF_ID, notification(title, "Starting", 0),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
                job = scope.launch { runJob(uri, title) }
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun runJob(uri: Uri, title: String) {
        val app = jaila
        val id = System.currentTimeMillis().toString(36)
        val outDir = app.library.dir(id).also { it.mkdirs() }
        val tmp = File(cacheDir, "dec_$id.pcm")
        val wl = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "jaila:job")
        try {
            wl.acquire(60 * 60 * 1000L)
            CrashGuard.begin(this)
            JobRepository.cancelRequested = false
            val cfg = if (app.settings.largeModel.value && LargeModel.isReady(this)) LargeModel.config
                else ModelStore.loadConfig(this)

            CrashGuard.stage(this, "Decoding audio")
            update(title, "Decoding audio", 0f, null)
            AudioDecoder.decodeToPcm(
                this, uri, tmp, cfg.sampleRate,
                { update(title, "Decoding audio", it * 0.08f, null) },
                { JobRepository.cancelRequested },
            )

            CrashGuard.stage(this, "Loading model (${if (app.settings.neuralEngine.value) "Neural Engine" else "CPU"})")
            update(title, "Loading model", 0.08f, null)
            val entry = OnnxSeparator(this, cfg, app.settings.neuralEngine.value).use { sep ->
                CrashGuard.stage(this, "Separating (${sep.accelerator})")
                update(title, "Separating", 0.1f, sep.accelerator)
                PcmFile(tmp).use { pcm ->
                    val out = SeparationPipeline(cfg, sep, app.settings.blending.value).run(
                        pcm,
                        app.library.stemFile(id, Stem.Vocals),
                        app.library.stemFile(id, Stem.Instrumental),
                        { update(title, "Separating · ${sep.accelerator}", 0.1f + it * 0.9f, sep.accelerator) },
                        { JobRepository.cancelRequested },
                    )
                    LibraryEntry(id, title, System.currentTimeMillis(), out.durationSec, out.vocalPeaks, out.instPeaks)
                }
            }
            app.library.add(entry)
            JobRepository.state.value = JobState.Done(entry)
        } catch (e: CancellationException) {
            outDir.deleteRecursively()
            JobRepository.state.value = JobState.Idle
        } catch (t: Throwable) {
            Log.e(TAG, "Separation failed", t)
            outDir.deleteRecursively()
            JobRepository.state.value = JobState.Failed(t.message ?: t.javaClass.simpleName)
        } finally {
            CrashGuard.end(this)
            tmp.delete()
            if (wl.isHeld) wl.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun update(title: String, stage: String, p: Float, acc: String?) {
        JobRepository.state.value = JobState.Running(title, stage, p, acc)
        val pct = (p * 100).toInt()
        if (pct != lastPct) {
            lastPct = pct
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(title, stage, pct))
        }
    }

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL, "Separation", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun notification(title: String, text: String, pct: Int): Notification {
        val cancel = PendingIntent.getService(
            this, 1, Intent(this, SeparationService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, false)
            .addAction(0, "Cancel", cancel)
            .build()
    }

    companion object {
        const val ACTION_START = "com.eimemes.jaila.START"
        const val ACTION_CANCEL = "com.eimemes.jaila.CANCEL"
        const val EXTRA_TITLE = "title"
        private const val CHANNEL = "jaila_jobs"
        private const val NOTIF_ID = 42
        private const val TAG = "SeparationService"
    }
}
