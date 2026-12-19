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
    companion object { private val writeLock = Any() }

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

    private fun expectedDatabaseFile(batchId: String): File =
        File(File(root, batchName(batchId)), "cache.db")

    /**
     * Locate a cache manually copied into Mine Study/Cache.
     * Preferred path is the documented Batch Name/cache.db layout. If a user
     * renamed that folder, a database written by this app can still be matched
     * through its embedded batch_id metadata.
     */
    private fun databaseFile(batchId: String, create: Boolean): File? {
        require(batchId.matches(Regex("[A-Za-z0-9_-]{4,100}"))) { "Invalid batch ID" }
        val expected = expectedDatabaseFile(batchId)
        if (expected.isFile) return expected
        if (root.isDirectory) {
            root.listFiles()?.filter { it.isDirectory }?.forEach { folder ->
                val candidate = File(folder, "cache.db")
                if (!candidate.isFile) return@forEach
                val matchesId = runCatching {
                    SQLiteDatabase.openDatabase(candidate.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                        val hasMetadata = db.rawQuery(
                            "SELECT name FROM sqlite_master WHERE type='table' AND name='cache_metadata'",
                            null
                        ).use { it.moveToFirst() }
                        if (!hasMetadata) false else db.rawQuery(
                            "SELECT metadata_value FROM cache_metadata WHERE metadata_key='batch_id' LIMIT 1",
                            null
                        ).use { cursor -> cursor.moveToFirst() && cursor.getString(0) == batchId }
                    }
                }.getOrDefault(false)
                if (matchesId) return candidate
            }
        }
        if (!create) return null
        return expected.apply { parentFile?.mkdirs() }
    }

    private fun openDatabase(batchId: String, create: Boolean = true): SQLiteDatabase? {
        val file = databaseFile(batchId, create) ?: return null
        val db = if (file.exists()) {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        } else {
            SQLiteDatabase.openOrCreateDatabase(file, null)
        }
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

    /** Create the per-batch SQLite file as soon as the batch is added. */
    fun ensureBatchCache(batchId: String) {
        openDatabase(batchId, create = true)?.use { db ->
            val identity = ContentValues().apply {
                put("metadata_key", "batch_id")
                put("metadata_value", batchId)
            }
            db.insertWithOnConflict("cache_metadata", null, identity, SQLiteDatabase.CONFLICT_REPLACE)
            val batchName = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                .getStringSet("saved_batch_info", emptySet())
                ?.firstNotNullOfOrNull { raw ->
                    runCatching {
                        JSONObject(raw).takeIf { it.optString("id") == batchId }?.optString("name")
                    }.getOrNull()
                }?.takeIf { it.isNotBlank() } ?: batchId
            val nameValues = ContentValues().apply {
                put("metadata_key", "batch_name")
                put("metadata_value", batchName)
            }
            db.insertWithOnConflict("cache_metadata", null, nameValues, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun read(batchId: String, path: String): String? {
        return runCatching {
            openDatabase(batchId, create = false)?.use { db ->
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
            synchronized(writeLock) {
                openDatabase(batchId)?.use { db ->
                    val batchName = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                        .getStringSet("saved_batch_info", emptySet())
                        ?.firstNotNullOfOrNull { raw ->
                            runCatching { JSONObject(raw).takeIf { it.optString("id") == batchId }?.optString("name") }.getOrNull()
                        }?.takeIf { it.isNotBlank() } ?: batchId
                    db.beginTransaction()
                    try {
                        fun putMetadata(key: String, value: String) {
                            val values = ContentValues().apply {
                                put("metadata_key", key)
                                put("metadata_value", value)
                            }
                            db.insertWithOnConflict("cache_metadata", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                        }
                        putMetadata("batch_id", batchId)
                        putMetadata("batch_name", batchName)
                        val values = ContentValues().apply {
                            put("request_path", path)
                            put("response_json", responseJson)
                            put("updated_at", System.currentTimeMillis())
                        }
                        db.insertWithOnConflict("api_responses", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                        putMetadata("last_response_saved_at", System.currentTimeMillis().toString())
                        db.setTransactionSuccessful()
                    } finally {
                        db.endTransaction()
                    }
                }
            }
        }
    }

    fun responseCount(batchId: String): Int {
        return runCatching {
            openDatabase(batchId, create = false)?.use { db ->
                db.rawQuery("SELECT COUNT(*) FROM api_responses", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    /** Discover valid batch identities embedded in cache files; ignore search caches. */
    fun discoverCachedBatches(): List<BatchInfo> {
        if (!root.isDirectory) return emptyList()
        return root.listFiles()?.filter { it.isDirectory }?.mapNotNull { folder ->
            val file = File(folder, "cache.db")
            if (!file.isFile) return@mapNotNull null
            runCatching {
                SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    val hasMeta = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='cache_metadata'", null).use { it.moveToFirst() }
                    if (!hasMeta) return@use null
                    var id = ""
                    var name = ""
                    db.rawQuery("SELECT metadata_key, metadata_value FROM cache_metadata WHERE metadata_key IN ('batch_id','batch_name')", null).use { c ->
                        while (c.moveToNext()) {
                            if (c.getString(0) == "batch_id") id = c.getString(1)
                            if (c.getString(0) == "batch_name") name = c.getString(1)
                        }
                    }
                    val savedIds = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                        .getStringSet("saved_batch_ids", emptySet()) ?: emptySet()
                    val onlyVerificationProbe = id == "6a0eb0a7f33c042849418636" && id !in savedIds &&
                        db.rawQuery("SELECT request_path FROM api_responses", null).use { cursor ->
                            cursor.moveToFirst() && cursor.getString(0) == "/batch/6a0eb0a7f33c042849418636/subject" && !cursor.moveToNext()
                        }
                    if (onlyVerificationProbe) {
                        file.delete()
                        null
                    } else if (id.length !in 8..64 || !id.matches(Regex("[A-Za-z0-9_-]+")) || id.equals("search", true)) null
                    else BatchInfo(id, name.takeIf { it.isNotBlank() } ?: folder.name)
                }
            }.getOrNull()
        }?.distinctBy { it.id } ?: emptyList()
    }

    /** True when a compatible cache.db has been manually copied for this batch. */
    fun hasCache(batchId: String): Boolean =
        runCatching { databaseFile(batchId, create = false)?.isFile == true && responseCount(batchId) > 0 }
            .getOrDefault(false)

}
