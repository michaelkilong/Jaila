package com.eimemes.jaila.separation

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.util.Log
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.max

/** Wraps an ONNX Runtime session. Tries NNAPI first (the "Neural Engine" toggle), falls back to CPU. */
class OnnxSeparator(private val ctx: Context, private val cfg: ModelConfig, useNnapi: Boolean) : AutoCloseable {
    private val isLowRam: Boolean = (ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).let { am ->
        am.isLowRamDevice || android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem < 3_500_000_000L
    }
    private val env = OrtEnvironment.getEnvironment()
    private val modelFile: File = ModelStore.ensureModel(ctx, cfg)
    private var session: OrtSession
    var accelerator: String = "CPU"
        private set

    init {
        session = if (useNnapi) {
            try {
                build(true).also { accelerator = "NNAPI" }
            } catch (t: Throwable) {
                Log.w(TAG, "NNAPI unavailable, using CPU", t)
                build(false)
            }
        } else build(false)
    }

    private fun build(nnapi: Boolean): OrtSession {
        val o = OrtSession.SessionOptions()
        val lowRam = isLowRam
        o.setIntraOpNumThreads(if (lowRam) 2 else max(2, Runtime.getRuntime().availableProcessors() - 1))
        // Full graph optimisation makes a second copy of the model in RAM; skip it on small devices.
        o.setOptimizationLevel(if (lowRam) OrtSession.SessionOptions.OptLevel.NO_OPT else OrtSession.SessionOptions.OptLevel.ALL_OPT)
        if (lowRam) {
            o.setMemoryPatternOptimization(false)
            o.setCPUArenaAllocator(false)
        }
        if (nnapi) o.addNnapi()
        return env.createSession(modelFile.absolutePath, o)
    }

    /** input/output layout: [1, 4, dimF, dimT] flattened. */
    fun run(input: FloatArray): FloatArray {
        return try {
            runOnce(input)
        } catch (t: Throwable) {
            if (accelerator != "NNAPI") throw t
            Log.w(TAG, "NNAPI run failed, rebuilding session on CPU", t)
            runCatching { session.close() }
            session = build(false)
            accelerator = "CPU"
            runOnce(input)
        }
    }

    private fun runOnce(input: FloatArray): FloatArray {
        val shape = longArrayOf(1, 4, cfg.dimF.toLong(), cfg.dimT.toLong())
        val name = session.inputNames.first()
        OnnxTensor.createTensor(env, FloatBuffer.wrap(input), shape).use { t ->
            session.run(mapOf(name to t)).use { res ->
                val out = res[0] as OnnxTensor
                val fb = out.floatBuffer
                val arr = FloatArray(fb.remaining())
                fb.get(arr)
                return arr
            }
        }
    }

    override fun close() {
        runCatching { session.close() }
    }

    private companion object { const val TAG = "OnnxSeparator" }
}
