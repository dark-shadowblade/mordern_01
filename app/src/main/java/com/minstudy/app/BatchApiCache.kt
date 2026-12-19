package com.minstudy.app

import android.content.Context
import android.os.Environment
import org.json.JSONObject
import java.io.File

/** API-only cache, separate from downloaded study files. */
internal class BatchApiCache(private val context: Context) {
    private val root = File(Environment.getExternalStorageDirectory(), "Mine Study/Cache")
    private fun safe(value: String): String = value.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(100).ifBlank { "Unknown" }
    private fun batchName(batchId: String): String {
        val raw = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).getStringSet("saved_batch_info", emptySet())?.firstNotNullOfOrNull { item ->
            runCatching { JSONObject(item).takeIf { it.optString("id") == batchId }?.optString("name") }.getOrNull()
        }
        return safe(raw?.takeIf { it.isNotBlank() } ?: batchId)
    }
    private fun responseFile(batchId: String, path: String): File {
        require(batchId.matches(Regex("[A-Za-z0-9_-]{4,100}"))) { "Invalid batch ID" }
        val parts = path.substringBefore('?').trim('/').split('/').filter { it.isNotBlank() }
        val batchRoot = File(root, batchName(batchId))
        val subjectIndex = parts.indexOf("subject")
        val chapterIndex = parts.indexOf("chapter")
        val contentIndex = parts.indexOf("content")
        val subjectId = parts.getOrNull(subjectIndex + 1)
        val chapterId = parts.getOrNull(chapterIndex + 1)
        val base = when {
            subjectIndex < 0 -> batchRoot
            chapterIndex < 0 -> File(batchRoot, "Subjects/${safe(subjectId ?: "Unknown")}")
            else -> File(batchRoot, "Subjects/${safe(subjectId ?: "Unknown")}/Chapters/${safe(chapterId ?: "Unknown")}")
        }
        val type = Regex("(?:^|[?&])type=([^&]+)").find(path)?.groupValues?.getOrNull(1)?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
        val folder = when (type) { "videos" -> "Lectures"; "notes" -> "Notes"; "DppNotes" -> "DPP"; "DppVideos" -> "DPP Videos"; else -> safe(type ?: "Lectures") }
        val contentId = parts.getOrNull(contentIndex + 1)
        val file = when {
            subjectIndex < 0 -> File(base, "batch.json")
            subjectId == null -> File(batchRoot, "subjects.json")
            chapterIndex < 0 -> File(base, "chapters.json")
            chapterId == null -> File(File(batchRoot, "Subjects/${safe(subjectId)}"), "chapters.json")
            contentIndex < 0 -> File(base, "chapter.json")
            contentId != null -> File(File(base, folder), safe(contentId) + ".json")
            else -> File(File(base, folder), "index.json")
        }
        return file
    }
    fun read(batchId: String, path: String): String? {
        val file = responseFile(batchId, path)
        return runCatching { if (file.isFile && file.length() > 1) file.readText(Charsets.UTF_8) else null }.getOrNull()
    }
    fun write(batchId: String, path: String, responseJson: String) {
        val target = responseFile(batchId, path)
        runCatching { target.parentFile?.mkdirs(); val temp = File(target.parentFile, target.name + ".tmp"); temp.writeText(responseJson, Charsets.UTF_8); if (!temp.renameTo(target)) { target.writeText(responseJson, Charsets.UTF_8); temp.delete() } }
    }
}