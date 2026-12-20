package com.eimemes.jaila.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class Stem { Vocals, Instrumental }

data class LibraryEntry(
    val id: String,
    val title: String,
    val createdAt: Long,
    val durationSec: Float,
    val vocalPeaks: List<Float>,
    val instPeaks: List<Float>,
)

/** Tiny JSON-file library (no Room/KSP, keeps CI simple). Stems live in filesDir/stems/<id>/. */
class LibraryStore(private val ctx: Context) {
    private val file = File(ctx.filesDir, "library.json")
    private val _entries = MutableStateFlow(load())
    val entries: StateFlow<List<LibraryEntry>> = _entries.asStateFlow()

    fun dir(id: String) = File(ctx.filesDir, "stems/$id")

    fun stemFile(id: String, stem: Stem) =
        File(dir(id), if (stem == Stem.Vocals) "vocals.wav" else "instrumental.wav")

    @Synchronized
    fun add(e: LibraryEntry) {
        _entries.value = listOf(e) + _entries.value
        save()
    }

    @Synchronized
    fun remove(id: String) {
        dir(id).deleteRecursively()
        _entries.value = _entries.value.filterNot { it.id == id }
        save()
    }

    private fun save() {
        val arr = JSONArray()
        _entries.value.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("title", e.title); put("createdAt", e.createdAt)
                put("durationSec", e.durationSec.toDouble())
                put("vocalPeaks", JSONArray(e.vocalPeaks.map { it.toDouble() }))
                put("instPeaks", JSONArray(e.instPeaks.map { it.toDouble() }))
            })
        }
        file.writeText(arr.toString())
    }

    private fun load(): List<LibraryEntry> = try {
        val arr = JSONArray(file.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            LibraryEntry(
                id = o.getString("id"),
                title = o.getString("title"),
                createdAt = o.getLong("createdAt"),
                durationSec = o.getDouble("durationSec").toFloat(),
                vocalPeaks = floats(o.getJSONArray("vocalPeaks")),
                instPeaks = floats(o.getJSONArray("instPeaks")),
            )
        }.filter { dir(it.id).exists() }
    } catch (_: Exception) {
        emptyList()
    }

    private fun floats(a: JSONArray) = (0 until a.length()).map { a.getDouble(it).toFloat() }
}
