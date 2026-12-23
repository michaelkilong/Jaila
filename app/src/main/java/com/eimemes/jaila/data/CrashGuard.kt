package com.eimemes.jaila.data

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File

/**
 * Finds out WHY a separation run died. A native crash or an out-of-memory kill cannot be caught in Kotlin,
 * so we leave a "running" marker before a job and remove it after. If the marker is still there on next
 * launch, the previous run was killed: we collect the Android exit reason and turn the Neural Engine off.
 */
object CrashGuard {
    private const val PREFS = "jaila_guard"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun installJavaHandler(ctx: Context) {
        val app = ctx.applicationContext
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { File(app.filesDir, "last_crash.txt").writeText(e.stackTraceToString().take(4000)) }
            old?.uncaughtException(t, e)
        }
    }

    fun begin(ctx: Context) { sp(ctx).edit().putBoolean("running", true).putString("stage", "Starting").commit() }
    fun stage(ctx: Context, s: String) { sp(ctx).edit().putString("stage", s).commit() }
    fun end(ctx: Context) { sp(ctx).edit().putBoolean("running", false).commit() }

    /** Returns a report if the last run died unexpectedly (and disables Neural Engine), else null. */
    fun consume(ctx: Context, settings: Settings): String? {
        val p = sp(ctx)
        val javaCrash = File(ctx.filesDir, "last_crash.txt")
        val died = p.getBoolean("running", false)
        if (!died && !javaCrash.exists()) return null
        val sb = StringBuilder()
        sb.append("Jaila ").append(runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull()).append('\n')
        sb.append("Stage when it stopped: ").append(p.getString("stage", "unknown")).append('\n')
        sb.append("Neural Engine was: ").append(if (settings.neuralEngine.value) "on" else "off").append('\n')
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
            .append(", Android ").append(Build.VERSION.RELEASE).append('\n')
        sb.append("RAM: ").append(mi.totalMem / 1048576).append(" MB total, low-RAM device: ").append(am.isLowRamDevice).append('\n')
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching {
                am.getHistoricalProcessExitReasons(ctx.packageName, 0, 3).firstOrNull()?.let {
                    sb.append("Android says: ").append(reasonName(it.reason))
                    if (!it.description.isNullOrBlank()) sb.append(" (").append(it.description).append(')')
                    sb.append(", memory in use ").append(it.rss / 1024).append(" MB\n")
                }
            }
        }
        if (javaCrash.exists()) {
            sb.append("\nJava error:\n").append(runCatching { javaCrash.readText() }.getOrDefault(""))
            javaCrash.delete()
        }
        p.edit().putBoolean("running", false).commit()
        if (died) {
            settings.setNeuralEngine(false)
            settings.setLargeModel(false)
        }
        return sb.toString().trim()
    }

    private fun reasonName(r: Int) = when (r) {
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY (killed for RAM)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE_CRASH"
        ApplicationExitInfo.REASON_CRASH -> "JAVA_CRASH"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED (killed by system)"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        else -> "reason code $r"
    }
}
