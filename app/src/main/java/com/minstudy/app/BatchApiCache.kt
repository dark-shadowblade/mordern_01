package com.minstudy.app

import android.content.Context
import android.os.Environment
import org.json.JSONObject
import java.io.File

/** API-only cache. Deliberately separate from the user's downloaded study files. */
internal class BatchApiCache(private val context: Context) {
    private val root = File(Environment.getExternalStorageDirectory(), "Mine Study/Cache")

    private fun safe(value: String): String = value.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(100).ifBlank { "Unknown" }

    private fun batchName(batchId: String): String {
        val raw = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
            .getStringSet("saved_batch_info", emptySet())?.firstNotNullOfOrNull { item ->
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
        val type = Regex("(?:^|[?&])type=([^&]+)").find(path)?.groupValues?.getOrNull(1)?.let {
            runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it)
        }
        val file = when {
            subjectIndex < 0 && parts.size == 1 -> File(base, "batch.json")
            subjectIndex >= 0 && chapterIndex < 0 -> File(base, "chapters.json").takeIf { false } ?: File(base, "subject.json")
            chapterIndex >= 0 && contentIndex < 0 -> File(base, "chapter.json")
            chapterIndex >= 0 -> File(File(base, safe(type ?: "Lectures")), "index.json")
            else -> File(base, "response.json")
        }
        return file
    }

    fun read(batchId: String, path: String): String? {
        val file = responseFile(batchId, path)
        return runCatching { if (file.isFile && file.length() > 1) file.readText(Charsets.UTF_8) else null }.getOrNull()
    }

    fun write(batchId: String, path: String, responseJson: String) {
        val target = responseFile(batchId, path)
        runCatching {
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, target.name + ".tmp")
            temp.writeText(responseJson, Charsets.UTF_8)
            if (!temp.renameTo(target)) { target.writeText(responseJson, Charsets.UTF_8); temp.delete() }
        }
    }
}