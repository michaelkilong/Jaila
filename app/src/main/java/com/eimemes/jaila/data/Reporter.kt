package com.eimemes.jaila.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.eimemes.jaila.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Sends a bug report or feedback only when the user taps Send. No tracking, never any audio or file names. */
object Reporter {
    private const val EMAIL = "michaelkilongz@gmail.com"

    fun deviceInfo(ctx: Context, s: Settings): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val version = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull()
        return "Jaila $version\n${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\n" +
            "RAM ${mi.totalMem / 1048576} MB\n" +
            "Neural Engine ${s.neuralEngine.value}, blending ${s.blending.value}, advanced model ${s.largeModel.value}"
    }

    /** True when the server accepted it. False if no server is set up or it could not be reached. */
    suspend fun send(kind: String, message: String, info: String, crash: String): Boolean = withContext(Dispatchers.IO) {
        if (BuildConfig.REPORT_URL.isBlank()) return@withContext false
        runCatching {
            val c = URL(BuildConfig.REPORT_URL).openConnection() as HttpURLConnection
            try {
                c.requestMethod = "POST"
                c.connectTimeout = 15_000
                c.readTimeout = 15_000
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                val json = JSONObject().put("kind", kind).put("message", message).put("info", info).put("crash", crash)
                c.outputStream.use { it.write(json.toString().toByteArray()) }
                c.responseCode in 200..299
            } finally {
                c.disconnect()
            }
        }.getOrDefault(false)
    }

    /** Fallback: the user's own email app, prefilled. */
    fun emailIntent(kind: String, message: String, info: String, crash: String): Intent {
        val body = "$message\n\n$info\n\n${crash.take(3000)}".trim()
        val uri = "mailto:$EMAIL?subject=${Uri.encode("Jaila $kind")}&body=${Uri.encode(body)}"
        return Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
