package com.eimemes.jaila.data

import android.content.Context
import com.eimemes.jaila.separation.ModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Optional UVR-MDX-NET Voc_FT model: cleaner vocals, downloaded once when the user asks for it. */
object LargeModel {
    const val SIZE_MB = 67
    private const val SIZE_BYTES = 66_762_490L
    private const val FILE = "voc_ft.onnx"
    private const val URL_STRING =
        "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Voc_FT.onnx"

    val config = ModelConfig(FILE, "vocals", 6144, 1024, 3072, 256, 1.0f, 44100)

    private fun file(ctx: Context) = File(ctx.filesDir, "models/$FILE")

    fun isReady(ctx: Context) = file(ctx).length() == SIZE_BYTES

    suspend fun download(ctx: Context, onProgress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        val dst = file(ctx).also { it.parentFile?.mkdirs() }
        val part = File(dst.path + ".part")
        val c = URL(URL_STRING).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20_000
            c.readTimeout = 30_000
            check(c.responseCode == 200) { "Server answered ${c.responseCode}" }
            c.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        onProgress((done * 100 / SIZE_BYTES).toInt().coerceAtMost(100))
                    }
                }
            }
            check(part.length() == SIZE_BYTES) { "Download incomplete" }
            check(part.renameTo(dst)) { "Could not save the model" }
        } finally {
            part.delete()
            c.disconnect()
        }
    }
}
