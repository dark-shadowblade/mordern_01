package com.minstudy.app

import android.os.Environment
import java.io.File
import java.security.MessageDigest

/** Per-batch store for original API JSON responses, next to downloaded content. */
internal class BatchApiCache {
    private val root = File(Environment.getExternalStorageDirectory(), "Mine Study")
    private fun directory(batchId: String): File {
        require(batchId.matches(Regex("[A-Za-z0-9_-]{4,100}"))) { "Invalid batch ID" }
        return File(File(root, batchId), ".mine-study-cache")
    }
    private fun fileName(path: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(path.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) } + ".json"
    }
    fun read(batchId: String, path: String): String? {
        val file = File(directory(batchId), fileName(path))
        return runCatching { if (file.isFile && file.length() > 1) file.readText(Charsets.UTF_8) else null }.getOrNull()
    }
    fun write(batchId: String, path: String, responseJson: String) {
        val dir = directory(batchId)
        if (!dir.exists() && !dir.mkdirs()) return
        val target = File(dir, fileName(path))
        val temp = File(dir, target.name + ".tmp")
        runCatching { temp.writeText(responseJson, Charsets.UTF_8); if (!temp.renameTo(target)) { target.writeText(responseJson, Charsets.UTF_8); temp.delete() } }
    }
}