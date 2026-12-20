package com.eimemes.jaila.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

class Settings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("jaila", Context.MODE_PRIVATE)

    val haptics = MutableStateFlow(sp.getBoolean("haptics", true))
    val neuralEngine = MutableStateFlow(sp.getBoolean("neural", true))

    fun setHaptics(v: Boolean) {
        sp.edit().putBoolean("haptics", v).apply()
        haptics.value = v
    }

    fun setNeuralEngine(v: Boolean) {
        sp.edit().putBoolean("neural", v).apply()
        neuralEngine.value = v
    }
}
