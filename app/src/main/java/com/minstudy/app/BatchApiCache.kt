package com.minstudy.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Environment
import org.json.JSONObject
import java.io.File

/**
 * One SQLite cache database per batch.
 *
 * Layout:
 * Mine Study/Cache/<batch name>/cache.db
 *
 * Downloaded videos and documents are stored elsewhere and are never touched here.
 * Each API response is keyed by its complete request path (including query parameters),
 * so lecture/notes/DPP/DPP-video collections and detail responses cannot overwrite
 * one another.
 */
internal class BatchApiCache(private val context: Context) {
    private val root = File(Environment.getExternalStorageDirectory(), "Mine Study/Cache")

    private fun safe(value: String): String =
        value.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(100)
            .ifBlank { "Unknown" }

    private fun batchName(batchId: String): String {
        val raw = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
            .getStringSet("saved_batch_info", emptySet())
            ?.firstNotNullOfOrNull { item ->
                runCatching {
                    JSONObject(item)
                        .takeIf { it.optString("id") == batchId }
                        ?.optString("name")
                }.getOrNull()
            }
        return safe(raw?.takeIf { it.isNotBlank() } ?: batchId)
    }

    private fun databaseFile(batchId: String): File {
        require(batchId.matches(Regex("[A-Za-z0-9_-]{4,100}"))) { "Invalid batch ID" }
        return File(File(root, batchName(batchId)), "cache.db").apply {
            parentFile?.mkdirs()
        }
    }

    private fun openDatabase(batchId: String): SQLiteDatabase {
        val db = SQLiteDatabase.openOrCreateDatabase(databaseFile(batchId), null)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS api_responses (
                request_path TEXT PRIMARY KEY NOT NULL,
                response_json TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cache_metadata (
                metadata_key TEXT PRIMARY KEY NOT NULL,
                metadata_value TEXT NOT NULL
            )
            """.trimIndent()
        )
        return db
    }

    fun read(batchId: String, path: String): String? {
        return runCatching {
            openDatabase(batchId).use { db ->
                db.rawQuery(
                    "SELECT response_json FROM api_responses WHERE request_path = ? LIMIT 1",
                    arrayOf(path)
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }
        }.getOrNull()
    }

    fun write(batchId: String, path: String, responseJson: String) {
        runCatching {
            openDatabase(batchId).use { db ->
                val values = ContentValues().apply {
                    put("request_path", path)
                    put("response_json", responseJson)
                    put("updated_at", System.currentTimeMillis())
                }
                db.insertWithOnConflict(
                    "api_responses",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                val metadata = ContentValues().apply {
                    put("metadata_key", "last_response_saved_at")
                    put("metadata_value", System.currentTimeMillis().toString())
                }
                db.insertWithOnConflict(
                    "cache_metadata",
                    null,
                    metadata,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
    }

    fun responseCount(batchId: String): Int {
        return runCatching {
            openDatabase(batchId).use { db ->
                db.rawQuery("SELECT COUNT(*) FROM api_responses", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }
            }
        }.getOrDefault(0)
    }
}
