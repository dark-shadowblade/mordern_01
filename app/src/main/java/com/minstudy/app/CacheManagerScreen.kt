package com.minstudy.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private data class CacheEntry(
    val folder: String,
    val file: File,
    val responses: Int,
    val size: Long,
    val batchId: String,
    val updatedAt: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CacheManagerScreen(
    batches: List<BatchInfo>,
    onBack: () -> Unit,
    onImportedBatch: (BatchInfo) -> Unit,
    syncActive: Boolean,
    syncBatchId: String,
    syncMessage: String,
    syncCompleted: Int,
    syncTotal: Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { File(Environment.getExternalStorageDirectory(), "Mine Study/Cache") }
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()?.id.orEmpty()) }
    var entries by remember { mutableStateOf(emptyList<CacheEntry>()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            busy = true
            entries = withContext(Dispatchers.IO) { scanCacheEntries(root) }
            busy = false
        }
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fallbackBatch = batches.firstOrNull { it.id == selectedBatch }
            scope.launch {
                busy = true
                val result = withContext(Dispatchers.IO) { importBatchCache(context, uri, root, fallbackBatch) }
                message = result.first
                result.second?.let(onImportedBatch)
                entries = withContext(Dispatchers.IO) { scanCacheEntries(root) }
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(syncActive, syncCompleted) {
        if (!syncActive && syncCompleted > 0) refresh()
    }

    Column(
        Modifier.fillMaxSize().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Cache Manager", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { refresh() }, enabled = !busy) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh cache list")
            }
        }
        Text(
            "Cache is separate from downloaded lectures and notes. Each batch has one cache.db file.",
            color = Color(0xFF9AA5BA),
            style = MaterialTheme.typography.bodySmall
        )
        if (batches.isEmpty()) {
            Text("Import a cache.db file to add its batch to My Batches automatically.", color = Color(0xFFFFC27A))
        } else {
            Text("Fallback batch for older cache files without batch identity", style = MaterialTheme.typography.labelMedium)
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = batches.firstOrNull { it.id == selectedBatch }?.name ?: "Select fallback batch",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    batches.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            onClick = { selectedBatch = item.id; expanded = false }
                        )
                    }
                }
            }
        }
        Button(
            onClick = { importPicker.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "*/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.FolderOpen, null)
            Spacer(Modifier.width(8.dp))
            Text("Import cache.db")
        }
        if (message.isNotBlank()) Text(message, color = Color(0xFFB9C7DF), style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Detected cache files", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${entries.size} found", color = Color(0xFF9AA5BA), fontSize = 12.sp)
        }
        if (syncActive) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202638)), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Populating " + (batches.firstOrNull { it.id == syncBatchId }?.name ?: "batch") + " cache", style = MaterialTheme.typography.titleSmall)
                    Text(syncMessage, color = Color(0xFFB9C7DF), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("$syncCompleted API requests processed", color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!busy && entries.isEmpty()) {
            Text("No cache files detected yet. Import a cache.db file or open a batch online to create one.", color = Color(0xFF9AA5BA))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.file.absolutePath }) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF171F2D)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(entry.folder, style = MaterialTheme.typography.titleSmall)
                            Text("${entry.responses} saved responses • ${formatCacheSize(entry.size)}", color = Color(0xFF9AA5BA), style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (entry.updatedAt > 0L) "Updated ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entry.updatedAt))}" else "Imported cache",
                                color = Color(0xFF8290A8),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { entry.file.delete() }
                                refresh()
                            }
                        }) {
                            Icon(Icons.Default.DeleteOutline, "Delete cache", tint = Color(0xFFFF8A8A))
                        }
                    }
                }
            }
        }
        Text("Location: Mine Study/Cache/<Batch Name>/cache.db", color = Color(0xFF718099), style = MaterialTheme.typography.labelSmall)
    }
}

private fun scanCacheEntries(root: File): List<CacheEntry> {
    if (!root.isDirectory) return emptyList()
    val scanned = root.listFiles()?.filter { it.isDirectory }?.mapNotNull { folder ->
        val dbFile = File(folder, "cache.db")
        if (!dbFile.isFile) return@mapNotNull null
        runCatching {
            SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val count = db.rawQuery("SELECT COUNT(*) FROM api_responses", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                var id = ""
                var updated = dbFile.lastModified()
                val hasMeta = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='cache_metadata'", null).use { it.moveToFirst() }
                if (hasMeta) {
                    db.rawQuery("SELECT metadata_key, metadata_value FROM cache_metadata", null).use { c ->
                        while (c.moveToNext()) {
                            when (c.getString(0)) {
                                "batch_id" -> id = c.getString(1)
                                "last_response_saved_at" -> updated = c.getString(1).toLongOrNull() ?: updated
                            }
                        }
                    }
                }
                if (id.length !in 8..64 || !id.matches(Regex("[A-Za-z0-9_-]+")) || id.equals("search", true)) return@use null
                CacheEntry(folder.name, dbFile, count, dbFile.length(), id, updated)
            }
        }.getOrNull()
    } ?: emptyList()
    // One logical batch must appear once even if an older folder-name cache was
    // left behind after a rename or an interrupted import.
    return scanned.filter { it.batchId.isNotBlank() }
        .groupBy { it.batchId }
        .values.map { copies -> copies.maxByOrNull { it.updatedAt }!! }
        .sortedBy { it.folder.lowercase() }
}

private fun importBatchCache(context: Context, uri: Uri, root: File, fallbackBatch: BatchInfo?): Pair<String, BatchInfo?> {
    if (!root.exists() && !root.mkdirs()) return "Could not create the cache folder." to null
    val temp = File(root, "cache-import-${System.currentTimeMillis()}.db")
    var importedBatch: BatchInfo? = null
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        } ?: return "Could not read the selected file." to null
        SQLiteDatabase.openDatabase(temp.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            val tableExists = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='api_responses'", null).use { it.moveToFirst() }
            if (!tableExists) throw IllegalArgumentException("This is not a Mine Study cache database (api_responses table missing).")
            db.execSQL("CREATE TABLE IF NOT EXISTS cache_metadata (metadata_key TEXT PRIMARY KEY NOT NULL, metadata_value TEXT NOT NULL)")
            val metadata = mutableMapOf<String, String>()
            db.rawQuery("SELECT metadata_key, metadata_value FROM cache_metadata", null).use { cursor ->
                while (cursor.moveToNext()) metadata[cursor.getString(0)] = cursor.getString(1)
            }
            val storedId = metadata["batch_id"]?.takeIf { it.isNotBlank() }
            if (storedId != null && (storedId.length !in 8..64 || !storedId.matches(Regex("[A-Za-z0-9_-]+")) || storedId.equals("search", true))) {
                throw IllegalArgumentException("This file is not a batch cache. Search and temporary caches cannot be imported as batches.")
            }
            val id = storedId ?: fallbackBatch?.id
                ?: throw IllegalArgumentException("This cache has no batch ID. Choose an existing batch first, then import again.")
            val name = metadata["batch_name"]?.takeIf { it.isNotBlank() } ?: fallbackBatch?.name ?: id
            importedBatch = BatchInfo(id, name)
            db.execSQL("INSERT OR REPLACE INTO cache_metadata(metadata_key, metadata_value) VALUES('batch_id', ?)", arrayOf(id))
            db.execSQL("INSERT OR REPLACE INTO cache_metadata(metadata_key, metadata_value) VALUES('batch_name', ?)", arrayOf(name))
        }
        val batch = importedBatch!!
        val safeName = batch.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(100).ifBlank { batch.id }
        val targetDir = File(root, safeName)
        if (!targetDir.exists() && !targetDir.mkdirs()) throw IllegalStateException("Could not create the batch cache folder.")
        val target = File(targetDir, "cache.db")
        val backup = File(targetDir, "cache.db.previous")
        if (target.exists() && !target.renameTo(backup)) throw IllegalStateException("Could not safely preserve the existing cache.")
        if (!temp.renameTo(target)) {
            if (backup.exists()) backup.renameTo(target)
            throw IllegalStateException("Could not install the imported cache file.")
        }
        backup.delete()
        "Imported cache for ${batch.name}. ${scanCacheEntries(root).firstOrNull { it.file == target }?.responses ?: 0} responses detected." to batch
    } catch (e: Exception) {
        temp.delete()
        "Import failed: ${e.message ?: "Invalid cache file"}" to null
    }
}

private fun formatCacheSize(bytes: Long): String {
    if (bytes < 1024L) return "${bytes} B"
    if (bytes < 1024L * 1024L) return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
    return String.format(java.util.Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
}
