package com.eimemes.jaila.separation

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Mirrors assets/models/model.json. dim_t is the real frame count (UVR stores it as a power of two). */
data class ModelConfig(
    val modelFile: String,
    val target: String,       // "vocals" or "instrumental": what the model outputs
    val nFft: Int,
    val hop: Int,
    val dimF: Int,
    val dimT: Int,
    val compensate: Float,
    val sampleRate: Int,
) {
    val chunkSize get() = hop * (dimT - 1)
    val trim get() = nFft / 2
    val genSize get() = chunkSize - 2 * trim

    init {
        require(genSize > 0) { "Invalid model config: n_fft too large for dim_t * hop" }
        require(dimF <= nFft / 2 + 1) { "Invalid model config: dim_f > n_fft/2+1" }
    }

    companion object {
        fun fromJson(s: String): ModelConfig {
            val o = JSONObject(s)
            return ModelConfig(
                modelFile = o.optString("model", "vocals.onnx"),
                target = o.optString("target", "vocals"),
                nFft = o.getInt("n_fft"),
                hop = o.getInt("hop"),
                dimF = o.getInt("dim_f"),
                dimT = o.getInt("dim_t"),
                compensate = o.optDouble("compensate", 1.0).toFloat(),
                sampleRate = o.optInt("sample_rate", 44100),
            )
        }
    }
}

class ModelMissingException(file: String) :
    Exception("Model file '$file' is not inside this build. See README: set the MODEL_URL or MODEL_RELEASE_TAG variable and rebuild.")

object ModelStore {
    fun loadConfig(ctx: Context): ModelConfig {
        val json = ctx.assets.open("models/model.json").bufferedReader().use { it.readText() }
        return ModelConfig.fromJson(json)
    }

    /** Copies the model out of the APK once (ONNX Runtime wants a real file path). */
    fun ensureModel(ctx: Context, cfg: ModelConfig): File {
        val path = "models/${cfg.modelFile}"
        val dst = File(ctx.filesDir, path)
        val len = try {
            ctx.assets.openFd(path).use { it.length }
        } catch (_: IOException) {
            -1L
        }
        if (dst.exists() && len > 0 && dst.length() == len) return dst
        try {
            dst.parentFile?.mkdirs()
            ctx.assets.open(path).use { input -> dst.outputStream().use { input.copyTo(it) } }
        } catch (_: FileNotFoundException) {
            if (dst.exists()) return dst
            throw ModelMissingException(cfg.modelFile)
        }
        return dst
    }
}
