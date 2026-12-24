package com.eimemes.jaila.export

import android.provider.DocumentsContract
import android.net.Uri
import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import android.util.Log
import com.eimemes.jaila.data.OutputFormat
import java.io.File

/** Saves a stem into Music/Jaila via MediaStore (no storage permission needed on Android 10+). */
object StemExporter {
    private const val TAG = "StemExporter"

    /** [wav] is the internal 16-bit stereo WAV stem. It is converted to [format] when needed. */
    fun export(ctx: Context, wav: File, displayBase: String, format: OutputFormat, mp3Kbps: Int, folder: Uri?): Boolean {
        val safe = displayBase.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val tmpBase = File(ctx.cacheDir, "export_${System.nanoTime()}")
        var converted: File? = null
        return try {
            val src: File = when (format) {
                OutputFormat.WAV -> wav
                OutputFormat.M4A -> File(tmpBase.path + ".m4a").also {
                    converted = it
                    AacEncoder.encode(wav, it)
                }
                OutputFormat.MP3 -> File(tmpBase.path + ".mp3").also {
                    converted = it
                    Mp3Encoder.encode(wav, it, mp3Kbps)
                }
            }
            val name = "$safe.${format.ext}"
            if (folder == null) insert(ctx, src, name, format.mime) else insertInto(ctx, folder, src, name)
        } catch (t: Throwable) {
            Log.e(TAG, "Export failed", t)
            false
        } finally {
            converted?.delete()
        }
    }

    private fun insertInto(ctx: Context, tree: Uri, src: File, name: String): Boolean {
        val resolver = ctx.contentResolver
        val dir = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        // octet-stream keeps our file name exactly (no second extension added)
        val uri = DocumentsContract.createDocument(resolver, dir, "application/octet-stream", name) ?: return false
        return try {
            resolver.openOutputStream(uri)!!.use { out -> src.inputStream().use { it.copyTo(out) } }
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Folder write failed", t)
            runCatching { DocumentsContract.deleteDocument(resolver, uri) }
            false
        }
    }

    private fun insert(ctx: Context, src: File, name: String, mime: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.MIME_TYPE, mime)
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Jaila")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)!!.use { out -> src.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "MediaStore write failed", t)
            resolver.delete(uri, null, null)
            false
        }
    }
}
