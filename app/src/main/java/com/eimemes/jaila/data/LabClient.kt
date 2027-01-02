package com.eimemes.jaila.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Prototype: talks to the private Jaila Lab Space. Only the words typed on the Create screen are sent. */
class LabClient(private val token: String) {
    @Volatile private var open: HttpURLConnection? = null

    data class Request(
        val vocals: Boolean, val text: String, val moods: List<String>,
        val style: String?, val lyrics: String, val seconds: Int,
    )

    /** Blocks until the track is made and saved to [out]. Call off the main thread. */
    fun create(r: Request, out: File) {
        val body = JSONObject().put(
            "data",
            JSONArray()
                .put(if (r.vocals) "With vocals" else "Backing track")
                .put(r.text)
                .put(JSONArray(r.moods))
                .put(r.style ?: JSONObject.NULL)
                .put(r.lyrics)
                .put("${r.seconds} sec"),
        )
        val start = connect("$BASE/gradio_api/call/generate")
        start.requestMethod = "POST"
        start.doOutput = true
        start.setRequestProperty("Content-Type", "application/json")
        start.outputStream.use { it.write(body.toString().toByteArray()) }
        check(start)
        val id = JSONObject(start.inputStream.bufferedReader().use { it.readText() }).getString("event_id")

        // The Space answers with a stream of events and ends with "complete" or "error".
        val wait = connect("$BASE/gradio_api/call/generate/$id")
        check(wait)
        var event = ""
        var path: String? = null
        wait.inputStream.bufferedReader().use { reader ->
            while (path == null) {
                val line = reader.readLine() ?: break
                if (line.startsWith("event:")) event = line.substringAfter(':').trim()
                if (!line.startsWith("data:")) continue
                val data = line.substringAfter(':').trim()
                if (event == "error") {
                    val why = runCatching { JSONObject(data).getString("error") }.getOrNull()
                    throw IOException(why ?: "The Space could not make the track. Check its logs.")
                }
                if (event == "complete") path = JSONArray(data).getJSONObject(0).getString("path")
            }
        }
        val file = path ?: throw IOException("The connection closed before the track was ready.")

        // Built from our own address, so the token is never sent anywhere else.
        val get = connect("$BASE/gradio_api/file=$file")
        check(get)
        val part = File(out.path + ".part")
        get.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
        if (!part.renameTo(out)) throw IOException("Couldn't keep the track on this device.")
    }

    fun cancel() { open?.disconnect() }

    private fun connect(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 30_000
        readTimeout = 300_000
        instanceFollowRedirects = false
        setRequestProperty("Authorization", "Bearer $token")
        open = this
    }

    private fun check(c: HttpURLConnection) {
        val code = c.responseCode
        if (code in 200..299) return
        throw IOException(
            when (code) {
                401, 403, 404 -> "The Space refused the token. Check it and try again."
                503 -> "The Space is starting up. Try again in a few minutes."
                else -> "The Space answered with error $code."
            },
        )
    }

    private companion object {
        const val BASE = "https://michaelkilong007-jaila-lab.hf.space"
    }
}
