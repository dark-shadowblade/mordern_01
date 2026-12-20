package com.minstudy.app

import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.app.Activity
import android.media.AudioManager
import android.content.pm.ActivityInfo
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import androidx.lifecycle.lifecycleScope
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.ui.PlayerView
import com.google.android.exoplayer2.upstream.DataSpec
import com.google.android.exoplayer2.upstream.DefaultDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val API = "https://v1.sgmvv1.xyz/api/v1"
private const val BATCH_ONE = "6a0eb0a7f33c042849418636"

data class StudyItem(val id: String, val title: String, val subtitle: String = "", val raw: JSONObject = JSONObject())
data class LectureResource(val item: StudyItem, val isDpp: Boolean)
data class BatchInfo(val id: String, val name: String, val language: String = "", val className: String = "", val thumbnail: String = "")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var latestUpdateVersion by remember { mutableLongStateOf(0L) }
            MineStudyApp(latestUpdateVersion = latestUpdateVersion)
            AutoUpdateChecker(onUpdateAvailable = { latestUpdateVersion = it })
        }
        requestStartupPermissions()
    }

    private var notificationPermissionRequested = false

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= 33 && !notificationPermissionRequested &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequested = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7103)
        }
    }

    private fun requestStartupPermissions() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            runCatching {
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
            }.onFailure {
                runCatching { startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            }
        } else if (Build.VERSION.SDK_INT < 30 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 7102)
        }
    }
}

@Composable
private fun BatchThumbnail(url: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF202638)), contentAlignment = Alignment.Center) {
        if (url.isNotBlank()) {
            AsyncImage(model = url, contentDescription = "Batch thumbnail", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF9B8CFF), modifier = Modifier.size(28.dp))
        }
    }
}

private fun hasValidatedInternet(context: Context): Boolean {
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        ?: return false
    val network = connectivity.activeNetwork ?: return false
    val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private class StudyApi(private val context: Context) {
    private val prefs = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
    var apiKey: String
        get() {
            // Keep the last supplied key even after its estimated 24-hour window.
            // The server is authoritative about expiry; a 401 triggers reactivation
            // and the user must not lose the key merely because the local clock elapsed.
            return prefs.getString("api_key", "") ?: ""
        }
        set(value) {
            val clean = value.trim()
            prefs.edit().putString("api_key", clean)
                .putLong("api_key_expiry", if (clean.isBlank()) 0L else System.currentTimeMillis() + 24L * 60L * 60L * 1000L)
                .apply()
        }

    var batchId: String
        get() = prefs.getString("batch_id", "") ?: ""
        set(value) { prefs.edit().putString("batch_id", value).apply() }

    // Mirrors Mine-Study/index.html request(): validate the envelope, then
    // return json.data ?? json so callers receive the actual API payload.
    suspend fun get(path: String, keyOverride: String? = null, unwrapData: Boolean = true, cacheResponse: Boolean = true, preferCache: Boolean = false, forceNetwork: Boolean = false): Any? = withContext(Dispatchers.IO) {
        // Search and key-validation requests are transient, never batch cache data.
        val cacheBatchId = if (cacheResponse && !path.startsWith("/batch/search", ignoreCase = true)) {
            Regex("/batch/([^/?]+)").find(path)?.groupValues?.getOrNull(1)
                ?.takeUnless { it.equals("search", ignoreCase = true) }
        } else null
        val requestKey = keyOverride ?: apiKey
        val cache = cacheBatchId?.let { BatchApiCache(context) }
        fun decodeCached(cached: String): Any? {
            val payload = JSONTokener(cached).nextValue()
            return if (payload is JSONObject && unwrapData) {
                payload.opt("data")?.takeUnless { it == JSONObject.NULL } ?: payload
            } else payload
        }
        fun readCached(): Any? = if (cacheBatchId == null || cache == null) null
            else cache.read(cacheBatchId, path)?.let(::decodeCached)

        // Detail responses are immutable for an existing lecture/resource ID.
        // Reuse them during incremental sync; list endpoints are still refreshed
        // to discover newly added chapters, lectures, notes and DPPs.
        if (preferCache || !forceNetwork) readCached()?.let { return@withContext it }

        // Offline: never wait through network timeouts. Use this batch's cache
        // immediately; if it has no matching response, report offline (not bad key).
        if (!hasValidatedInternet(context)) {
            readCached()?.let { return@withContext it }
            throw IllegalStateException("You're offline and this item is not cached yet. Connect to the internet to load it.")
        }

        // Online but without a currently valid key: cached content remains usable.
        // A key is only needed when the requested response is not already cached.
        if (requestKey.isBlank() && !path.startsWith("/auth/generate") && !path.startsWith("/auth/activate")) {
            readCached()?.let { return@withContext it }
            throw IllegalStateException("API key required to load uncached content. Add or renew your key in Settings.")
        }
        var lastError: Exception? = null
        repeat(3) { attempt ->
            var connection: HttpURLConnection? = null
            try {
                connection = URL(API + path).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 25000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Content-Type", "application/json")
                if (requestKey.isNotBlank()) connection.setRequestProperty("x-api-key", requestKey)
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val retryAfter = connection.getHeaderField("Retry-After")?.trim().orEmpty()
                    val message = "HTTP $code: $body" +
                        (if (retryAfter.isNotBlank()) " [Retry-After: $retryAfter]" else "")
                    // Do not hammer the API after a rate-limit response. Surface
                    // the server's retry guidance immediately instead.
                    if (code == 429) throw IllegalStateException(message)
                    if (code in 500..599 && attempt < 2) {
                        lastError = java.io.IOException(message)
                        delay(800L * (attempt + 1))
                        return@repeat
                    }
                    throw IllegalStateException(message)
                }
                // Match browser response.json(): the API may return an object or array.
                val payload = JSONTokener(body).nextValue()
                if (payload is JSONObject && payload.has("success") && !payload.optBoolean("success", true)) {
                    throw IllegalStateException(payload.optString("message", "API returned an error"))
                }
                // Only persist a successfully parsed, successful API response;
                // malformed/error envelopes must never replace a good cache entry.
                if (cacheBatchId != null) cache?.write(cacheBatchId, path, body)
                if (payload is JSONObject) {
                    return@withContext if (unwrapData) payload.opt("data")?.takeUnless { it == JSONObject.NULL } ?: payload else payload
                }
                return@withContext payload
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                readCached()?.let { return@withContext it }
                // Authentication failures with no cached response are surfaced
                // unchanged so the UI can request a replacement key.
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2) delay(400L * (attempt + 1))
            } finally {
                connection?.disconnect()
            }
        }
        // A cached response remains usable during outages even when a key is present.
        readCached()?.let { return@withContext it }
        throw IllegalStateException("Network request failed after 3 attempts: ${lastError?.message ?: "unknown network error"}", lastError)
    }

    suspend fun searchBatches(page: Int, keyword: String): Pair<List<BatchInfo>, Int> {
        val query = buildString {
            append("/batch/search/v2?cohortId=635b83410a47c70011ca5ffb&exam=UPSC&page=$page")
            if (keyword.isNotBlank()) append("&keyword=${enc(keyword)}")
        }
        val response = get(query, unwrapData = false, cacheResponse = false)
        val batchIdKeys = setOf("_id", "id", "batchId", "batch_id", "batchID", "batch_id")
        var emptyBatchArray: JSONArray? = null
        fun hasBatchIdentity(item: JSONObject): Boolean {
            val keys = item.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (batchIdKeys.any { it.equals(key, ignoreCase = true) } &&
                    item.optString(key).isNotBlank() && item.optString(key) != "null") return true
            }
            return false
        }
        fun findBatchArray(value: Any?, depth: Int = 0): JSONArray? {
            if (depth > 8) return null
            if (value is JSONObject) {
                val preferred = listOf("batches", "batchList", "batch_list", "results", "items", "docs")
                for (key in preferred) {
                    val nested = value.opt(key)
                    if (nested is JSONArray && (0 until nested.length()).any { nested.optJSONObject(it)?.let(::hasBatchIdentity) == true }) return nested
                    findBatchArray(nested, depth + 1)?.let { return it }
                }
                val keys = value.keys()
                while (keys.hasNext()) {
                    val nested = value.opt(keys.next())
                    findBatchArray(nested, depth + 1)?.let { return it }
                }
            } else if (value is JSONArray) {
                if (value.length() == 0) {
                    if (emptyBatchArray == null) emptyBatchArray = value
                } else if ((0 until value.length()).any { value.optJSONObject(it)?.let(::hasBatchIdentity) == true }) {
                    return value
                } else {
                    for (index in 0 until value.length()) findBatchArray(value.opt(index), depth + 1)?.let { return it }
                }
            }
            return null
        }
        fun findTotalPages(value: Any?, depth: Int = 0): Int? {
            if (depth > 8 || value !is JSONObject) return null
            val pageKeys = setOf("totalPages", "total_pages", "totalPage", "total_page", "pages")
            val keys = value.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val nested = value.opt(key)
                if (pageKeys.any { it.equals(key, ignoreCase = true) }) {
                    val total = when (nested) {
                        is Number -> nested.toInt()
                        is String -> nested.toIntOrNull() ?: 0
                        else -> 0
                    }
                    if (total > 0) return total
                }
                findTotalPages(nested, depth + 1)?.let { return it }
            }
            return null
        }
        val array = findBatchArray(response) ?: emptyBatchArray
            ?: throw IllegalStateException("Batch server returned an unrecognized response")
        val batches = (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = listOf("_id", "id", "batchId", "batch_id").firstNotNullOfOrNull { key ->
                item.optString(key).takeIf { it.isNotBlank() && it != "null" }
            } ?: return@mapNotNull null
            // Batch search v2 exposes the official card artwork as previewImage.
            val previewImage = item.optString("previewImage").trim()
                .takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
            val thumbnailKeys = listOf(
                "previewImage", "thumbnail", "thumbnailurl", "thumbnail_url", "thumb", "thumburl", "thumb_url",
                "image", "imageurl", "image_url", "coverimage", "cover_image", "cover", "banner",
                "bannerimage", "banner_image", "batchimage", "batch_image", "logo", "photo",
                "photourl", "photo_url", "poster", "avatar", "picture"
            )
            fun findImage(value: Any?, depth: Int = 0): String? {
                if (depth > 5 || value == null || value == JSONObject.NULL) return null
                if (value is String) {
                    val candidate = value.trim()
                    return candidate.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
                }
                if (value is JSONObject) {
                    for (key in thumbnailKeys) {
                        val keys = value.keys()
                        while (keys.hasNext()) {
                            val actual = keys.next()
                            if (actual.equals(key, true)) {
                                findImage(value.opt(actual), depth + 1)?.let { return it }
                            }
                        }
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) findImage(value.opt(keys.next()), depth + 1)?.let { return it }
                }
                if (value is JSONArray) {
                    for (index in 0 until value.length()) findImage(value.opt(index), depth + 1)?.let { return it }
                }
                return null
            }
            val thumbnail = previewImage ?: findImage(item).orEmpty()
            BatchInfo(id, item.optString("name", "Unnamed batch"), item.optString("lang", ""), item.optString("class", ""), thumbnail)
        }
        // If the server omits pagination metadata, allow callers to scan pages until an empty page.
        return batches to (findTotalPages(response)?.coerceAtLeast(1) ?: 50)
    }

    suspend fun generateKeyLink(): String {
        val result = get("/auth/generate?server=1", "")
        val link = findString(result, setOf("keyUrl", "key_url"))
            ?: throw IllegalStateException("The server did not return data.keyUrl")
        if (!link.startsWith("https://", ignoreCase = true)) throw IllegalStateException("The server returned an invalid key link")
        return link
    }

    suspend fun activateKey(candidate: String, force: Boolean = false) {
        if (candidate.isBlank()) throw IllegalStateException("Enter an API key first")
        // A previously saved key may now be expired/revoked. Verification can
        // force activation after the server explicitly rejects that same key.
        if (!force && candidate.trim() == apiKey) return
        // Activation is a first-party server operation. Do not send an existing
        // x-api-key header; the candidate is supplied only as the encoded query parameter.
        val response = get("/auth/activate?key=${enc(candidate)}", "", unwrapData = false, cacheResponse = false) as? JSONObject
            ?: throw IllegalStateException("The activation server returned an invalid response")
        if (!response.optBoolean("success", false)) {
            throw IllegalStateException(response.optString("message", "Failed to activate API key"))
        }
    }

    private fun explainKeyFailure(error: Throwable, afterActivation: Boolean = false): String {
        val raw = error.message?.takeIf { it.isNotBlank() } ?: "No additional error details were returned."
        val match = Regex("""HTTP\s+(\d{3})""").find(raw)
        val status = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        val body = if (match != null) raw.substring(match.range.last + 1).trim().removePrefix(":").trim().substringBefore(" [Retry-After:").trim() else raw
        val serverMessage = runCatching {
            val json = JSONObject(body)
            listOf("message", "error", "detail", "description", "reason")
                .firstNotNullOfOrNull { key -> json.optString(key).takeIf { it.isNotBlank() && it != "null" } }
        }.getOrNull()
        val detail = serverMessage ?: body.takeIf { it.isNotBlank() }?.take(500)
        val prefix = if (afterActivation) "Key activation completed, but " else ""
        return when (status) {
            400 -> prefix + "the server rejected the request (HTTP 400)." + (detail?.let { " Server: $it" } ?: "")
            401 -> prefix + "the server did not authenticate this key (HTTP 401). It may be invalid, expired, or not activated." + (detail?.let { " Server: $it" } ?: "")
            403 -> prefix + "the server denied access (HTTP 403). The key may lack permission for this API." + (detail?.let { " Server: $it" } ?: "")
            404 -> "The key check endpoint or requested resource was not found (HTTP 404). This does not by itself mean the key is invalid." + (detail?.let { " Server: $it" } ?: "")
            408 -> "The server timed out while checking the key (HTTP 408). Try again later." + (detail?.let { " Server: $it" } ?: "")
            429 -> {
                val retry = Regex("""(?i)Retry-After:\s*([^]}]+)""").find(raw)?.groupValues?.getOrNull(1)?.trim()
                "The API rate limit has been reached (HTTP 429)." +
                    (retry?.let { " The server says to retry after: $it." } ?: " Wait before trying again.") +
                    (detail?.let { " Server: $it" } ?: "")
            }
            else -> when {
                status != null && status in 500..599 ->
                    "The API server is temporarily failing (HTTP $status). This is not proof that your key is invalid; try again later." + (detail?.let { " Server: $it" } ?: "")
                status == null && raw.contains("timeout", true) ->
                    "The key check timed out. Check your connection and try again. Details: $raw"
                status == null && (raw.contains("UnknownHost", true) || raw.contains("Unable to resolve host", true)) ->
                    "Could not reach the API server. Check your internet connection. Details: $raw"
                status == null ->
                    "Could not verify the API key because of a network or response error. Details: $raw"
                else ->
                    "The API returned HTTP $status while checking the key." + (detail?.let { " Server: $it" } ?: "")
            }
        }
    }

    suspend fun verifyKey(candidate: String, onStatus: (String) -> Unit = {}): Int {
        if (candidate.isBlank()) throw IllegalStateException("Enter an API key first")

        // Validate against the same batch-search endpoint used by the app's
        // All Batches screen. A selected/legacy batch may be deleted or
        // inaccessible and must not cause a valid API key to appear invalid.
        val validationPath = "/batch/search/v2?cohortId=635b83410a47c70011ca5ffb&exam=UPSC&page=1"

        onStatus("Checking API key access...")
        try {
            get(validationPath, candidate, unwrapData = false, cacheResponse = false)
            return 0
        } catch (e: Exception) {
            // Only an explicit authentication rejection means activation is needed.
            val status = Regex("""HTTP\s+(\d{3})""").find(e.message.orEmpty())
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (status != 401 && status != 403) {
                throw IllegalStateException(explainKeyFailure(e), e)
            }
        }

        onStatus("API requires activation. Activating key...")
        try {
            activateKey(candidate, force = true)
        } catch (e: Exception) {
            throw IllegalStateException("Key activation failed: " + explainKeyFailure(e), e)
        }

        onStatus("Checking API access after activation...")
        return try {
            get(validationPath, candidate, unwrapData = false, cacheResponse = false)
            0
        } catch (e: Exception) {
            throw IllegalStateException(explainKeyFailure(e, afterActivation = true), e)
        }
    }

    fun findString(value: Any?, names: Set<String>): String? {
        when (value) {
            is JSONObject -> {
                for (name in names) value.optString(name).takeIf { it.isNotBlank() && it != "null" }?.let { return it }
                val keys = value.keys()
                while (keys.hasNext()) findString(value.opt(keys.next()), names)?.let { return it }
            }
            is JSONArray -> for (i in 0 until value.length()) findString(value.opt(i), names)?.let { return it }
        }
        return null
    }

    fun list(value: Any?, kind: String): List<StudyItem> {
        // Mine-Study request() returns json.data ?? json; each caller expects
        // that exact payload to be an array.
        val array = value as? JSONArray
            ?: throw IllegalStateException("Unexpected API response: expected an array for $kind")

        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val id = when (kind) {
                "subjects" -> first(obj, "_id")
                "chapters" -> first(obj, "chapter_id")
                "contents" -> first(obj, "_id", "videoId", "id")
                else -> null
            } ?: return@mapNotNull null

            val title = when (kind) {
                "subjects" -> first(obj, "subject")
                "chapters" -> first(obj, "name")
                "contents" -> first(obj, "name", "topic")
                else -> null
            } ?: "Untitled"
            val subtitle = if (kind == "contents") {
                first(obj, "duration", "date", "topic") ?: ""
            } else ""
            StudyItem(id, title, subtitle, obj)
        }
    }

    private fun findArray(value: Any?): JSONArray? {
        if (value is JSONArray) return value
        if (value is JSONObject) {
            for (key in listOf("data", "subjects", "chapters", "contents", "videos", "result", "items")) {
                val v = value.opt(key)
                if (v is JSONArray) return v
                if (v is JSONObject) findArray(v)?.let { return it }
            }
            val keys = value.keys()
            while (keys.hasNext()) findArray(value.opt(keys.next()))?.let { return it }
        }
        return null
    }

    suspend fun syncBatchData(
        id: String,
        knownSubjects: List<StudyItem>? = null,
        subjectSyncId: String? = null,
        onProgress: (String, Int, Int) -> Unit = { _, _, _ -> }
    ) {
        val completed = AtomicInteger(0)
        val total = AtomicInteger(1)
        val failed = AtomicInteger(0)
        val fetchedVideoUrls = AtomicInteger(0)
        // Keep API sync deliberately gentle to reduce rate-limit and key-failure risk.
        val networkSlots = Semaphore(2)

        suspend fun fetch(path: String, label: String, required: Boolean = false, preferCache: Boolean = false, countFailure: Boolean = true): Any? =
            networkSlots.withPermit {
                val expected = total.incrementAndGet()
                onProgress(label, completed.get(), expected)
                try {
                    val result = get(path, preferCache = preferCache, forceNetwork = !preferCache)
                    val done = completed.incrementAndGet()
                    onProgress(label, done, total.get())
                    result
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (countFailure) failed.incrementAndGet()
                    val done = completed.incrementAndGet()
                    onProgress("$label (unavailable)", done, total.get())
                    if (required) throw e
                    null
                }
            }

        val subjects = knownSubjects ?: list(fetch("/batch/$id/subject", "Loading subjects", true), "subjects")
        val subjectChapters = coroutineScope {
            subjects.map { subject ->
                async {
                    val path = "/batch/$id/subject/" + enc(subject.id) + "/chapter"
                    val payload = fetch(path, "Loading ${subject.title} chapters")
                    subject to runCatching { list(payload, "chapters") }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }

        data class ChapterWork(val subject: StudyItem, val chapter: StudyItem, val basePath: String)
        val chapterWork = subjectChapters.flatMap { (subject, chapterList) ->
            chapterList.map { chapter ->
                val subjectPath = "/batch/$id/subject/" + enc(subject.id)
                ChapterWork(subject, chapter, subjectPath + "/chapter/" + enc(chapter.id))
            }
        }

        val detailPaths = coroutineScope {
            chapterWork.map { work ->
                async {
                    val contentTypes = listOf("videos", "notes", "DppNotes", "DppVideos")
                    val responses = coroutineScope {
                        contentTypes.map { contentType ->
                            async {
                                val label = "Caching ${work.subject.title} • ${work.chapter.title} • $contentType"
                                val payload = fetch(work.basePath + "/content?type=" + enc(contentType), label)
                                contentType to runCatching { list(payload, "contents") }.getOrDefault(emptyList())
                            }
                        }.awaitAll()
                    }
                    responses.filter { it.first == "videos" || it.first == "DppVideos" }
                        .flatMap { (_, items) -> items.map { item ->
                            Triple(work, item, work.basePath + "/content/" + enc(item.id))
                        } }
                }
            }.awaitAll().flatten()
        }

        // Fetch the detail endpoint for EVERY discovered lecture and DPP video.
        // The list endpoint only contains metadata; the playable URL is returned by
        // /content/{id}. Keep existing detail responses immutable and fetch only
        // missing ones, then verify that the response actually contains a URL.
        coroutineScope {
            detailPaths.map { (_, item, path) ->
                async {
                    var detail: Any? = null
                    var streamUrl: String? = null
                    // Retry an unavailable/malformed lecture detail a few times with
                    // increasing pauses. First use cache; subsequent attempts refresh
                    // from the server so a bad cached detail cannot block recovery.
                    val retryDelaysMs = listOf(2_000L, 5_000L, 10_000L, 20_000L)
                    for (attempt in 0..retryDelaysMs.size) {
                        detail = fetch(
                            path,
                            "Opening ${item.title} • saving lecture URL" +
                                if (attempt == 0) "" else " • retry ${attempt}/${retryDelaysMs.size}",
                            preferCache = attempt == 0,
                            countFailure = false
                        )
                        streamUrl = detail?.let(::findStreamUrl)?.takeIf { it.isNotBlank() }
                        if (streamUrl != null) {
                            fetchedVideoUrls.incrementAndGet()
                            onProgress("Lecture URL saved: ${item.title} (${fetchedVideoUrls.get()}/${detailPaths.size})", completed.get(), total.get())
                            break
                        }
                        if (attempt < retryDelaysMs.size) {
                            onProgress(
                                "Retrying lecture URL: ${item.title} (${attempt + 1}/${retryDelaysMs.size})",
                                completed.get(),
                                total.get()
                            )
                            delay(retryDelaysMs[attempt])
                        }
                    }
                    if (streamUrl.isNullOrBlank()) {
                        failed.incrementAndGet()
                        onProgress("Lecture URL still unavailable: ${item.title}", completed.get(), total.get())
                    }
                }
            }.awaitAll()
        }

        val expectedVideoUrls = detailPaths.size
        val savedVideoUrls = fetchedVideoUrls.get()
        val missingVideoUrls = (expectedVideoUrls - savedVideoUrls).coerceAtLeast(0)
        onProgress(
            if (failed.get() == 0 && missingVideoUrls == 0) "Cache complete • lecture URLs $savedVideoUrls/$expectedVideoUrls"
            else "Cache incomplete • lecture URLs $savedVideoUrls/$expectedVideoUrls • $missingVideoUrls missing • ${failed.get()} requests or URLs unavailable",
            completed.get(),
            total.get().coerceAtLeast(completed.get())
        )
        if (failed.get() == 0 && missingVideoUrls == 0) {
            val now = System.currentTimeMillis()
            context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).edit().apply {
                if (subjectSyncId.isNullOrBlank()) putLong("batch_last_updated_" + id, now)
                else putLong("subject_last_updated_" + id + "_" + subjectSyncId, now)
            }.apply()
        }
    }
    private fun first(obj: JSONObject, vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> obj.optString(key).takeIf { it.isNotBlank() && it != "null" } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MineStudyApp(latestUpdateVersion: Long) {
    val context = LocalContext.current
    val api = remember { StudyApi(context) }
    val scope = rememberCoroutineScope()
    val progressPrefs = remember { context.getSharedPreferences("mine_study_progress", Context.MODE_PRIVATE) }
    var lastSubjectId by remember { mutableStateOf(progressPrefs.getString("subject_id", "").orEmpty()) }
    var lastSubjectTitle by remember { mutableStateOf(progressPrefs.getString("subject_title", "").orEmpty()) }
    var lastChapterId by remember { mutableStateOf(progressPrefs.getString("chapter_id", "").orEmpty()) }
    var lastChapterTitle by remember { mutableStateOf(progressPrefs.getString("chapter_title", "").orEmpty()) }
    var lastProgressBatch by remember { mutableStateOf(progressPrefs.getString("batch_id", "").orEmpty()) }
    var apiKey by remember { mutableStateOf(api.apiKey) }
    var batch by remember {
        mutableStateOf(api.batchId.ifBlank {
            context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                .getStringSet("saved_batch_ids", emptySet())?.sorted()?.firstOrNull().orEmpty()
        })
    }
    var savedBatchIds by remember {
        mutableStateOf(context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
            .getStringSet("saved_batch_ids", emptySet())?.toSet() ?: emptySet())
    }
    var batchSearchText by remember { mutableStateOf("") }
    var manualBatchId by remember { mutableStateOf("") }
    var showHomeBatchMenu by remember { mutableStateOf(false) }
    var batchPendingRemoval by remember { mutableStateOf<String?>(null) }
    var batchSearchResults by remember { mutableStateOf(emptyList<BatchInfo>()) }
    var batchSearchLoading by remember { mutableStateOf(false) }
    var batchSearchError by remember { mutableStateOf("") }
    var batchSearchPage by remember { mutableIntStateOf(1) }
    var batchSearchTotalPages by remember { mutableIntStateOf(1) }
    var batchSearchExecuted by remember { mutableStateOf(false) }
    var batchSearchGeneration by remember { mutableIntStateOf(0) }
    var batchSearchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val batchListState = rememberLazyListState()
    var savedBatchInfo by remember {
        mutableStateOf<Map<String, BatchInfo>>(context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
            .getStringSet("saved_batch_info", emptySet<String>())?.mapNotNull { raw ->
                val parts = raw.split("::", limit = 4)
                if (raw.startsWith("{")) {
                    runCatching {
                        val json = JSONObject(raw)
                        BatchInfo(json.optString("id"), json.optString("name"), json.optString("language"), json.optString("className"), json.optString("thumbnail"))
                    }.getOrNull()
                } else if (parts.size >= 2) BatchInfo(parts[0], parts[1], parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty()) else null
            }?.associateBy { it.id } ?: emptyMap())
    }
    var screen by remember { mutableStateOf("home") }
    var type by remember { mutableStateOf("videos") }
    var subjects by remember { mutableStateOf(emptyList<StudyItem>()) }
    var starredSubjectIds by remember(batch) {        mutableStateOf(progressPrefs.getStringSet("starred_subjects_$batch", emptySet())?.toSet() ?: emptySet())
    }
    fun toggleSubjectStar(subject: StudyItem) {
        val updated = if (subject.id in starredSubjectIds) starredSubjectIds - subject.id else starredSubjectIds + subject.id
        starredSubjectIds = updated
        progressPrefs.edit().putStringSet("starred_subjects_$batch", updated.toSet()).apply()
    }
    var chapters by remember { mutableStateOf(emptyList<StudyItem>()) }
    var loadedChaptersBatch by remember { mutableStateOf("") }
    var loadedChaptersSubjectId by remember { mutableStateOf("") }
    var contents by remember { mutableStateOf(emptyList<StudyItem>()) }
    var loadedContentsBatch by remember { mutableStateOf("") }
    var loadedContentsSubjectId by remember { mutableStateOf("") }
    var loadedContentsChapterId by remember { mutableStateOf("") }
    var loadedContentsType by remember { mutableStateOf("") }
    var contentRequestToken by remember { mutableIntStateOf(0) }
    var lectureResources by remember { mutableStateOf(emptyList<LectureResource>()) }
    var resourcesLoading by remember { mutableStateOf(false) }
    var resourceRequestToken by remember { mutableIntStateOf(0) }
    var selectedSubject by remember { mutableStateOf<StudyItem?>(null) }
    var selectedChapter by remember { mutableStateOf<StudyItem?>(null) }
    var currentVideo by remember { mutableStateOf("") }
    var currentTitle by remember { mutableStateOf("") }
    var currentItemIndex by remember { mutableIntStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var keyLink by remember { mutableStateOf("") }
    var keyStatus by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var downloadRecords by remember { mutableStateOf(DownloadRepository.list(context)) }
    var cacheSyncActive by remember { mutableStateOf(false) }
    var cacheSyncBatchId by remember { mutableStateOf("") }
    var cacheSyncMessage by remember { mutableStateOf("Preparing cache") }
    var cacheSyncCompleted by remember { mutableIntStateOf(0) }
    var cacheSyncTotal by remember { mutableIntStateOf(0) }
    var subjectSyncActive by remember { mutableStateOf(false) }
    var subjectSyncBatchId by remember { mutableStateOf("") }
    var subjectSyncId by remember { mutableStateOf("") }
    var subjectSyncMessage by remember { mutableStateOf("") }
    var subjectSyncCompleted by remember { mutableIntStateOf(0) }
    var subjectSyncTotal by remember { mutableIntStateOf(0) }

    fun promptForFreshKeyIfMissing() {
        if (api.apiKey.isBlank() && hasValidatedInternet(context)) {
            apiKey = ""
            keyStatus = "A fresh API key is required to load data that is not in this batch's cache."
            showSettings = true
        }
    }
    var openedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var openedPdfTitle by remember { mutableStateOf("") }
    var pendingDownloadTitle by remember { mutableStateOf("") }
    var pendingDownloadCategory by remember { mutableStateOf("") }
    var pendingDownloadKey by remember { mutableStateOf("") }
    var pendingDownloadKeys by remember { mutableStateOf(setOf<String>()) }
    val downloadState by DownloadService.state.collectAsState()
    LaunchedEffect(downloadState.queueItems) {
        // A task disappears from the queue only after its MediaStore entry and
        // download record have been finalized. Refresh icons without a manual reload.
        downloadRecords = DownloadRepository.list(context)
    }
    LaunchedEffect(downloadState.queueItems, downloadState.status) {
        val queueKeys = downloadState.queueItems.map { it.itemKey }.filter { it.isNotBlank() }.toSet()
        if (queueKeys.isNotEmpty()) pendingDownloadKeys = pendingDownloadKeys - queueKeys
        if (downloadState.status.startsWith("Failed") || downloadState.status.startsWith("Cancelled")) pendingDownloadKeys = emptySet()
    }
    LaunchedEffect(downloadState.active, downloadState.status) {
        if (downloadState.active || downloadState.status.startsWith("Download complete") ||
            downloadState.status.startsWith("Download failed") || downloadState.status.startsWith("Download cancelled")) {
            pendingDownloadTitle = ""
            pendingDownloadCategory = ""
            pendingDownloadKey = ""
        }
        if (downloadState.status.startsWith("Download complete") || downloadState.status.startsWith("Completed")) {
            downloadRecords = DownloadRepository.list(context)
        }
    }

    fun loadSubjects() {
        busy = true; error = ""
        scope.launch {
            try {
                subjects = api.list(api.get("/batch/${api.batchId}/subject"), "subjects")
                screen = "home"
            } catch (e: Exception) {
                error = e.message ?: "Could not load batches"
                promptForFreshKeyIfMissing()
            }
            finally { busy = false }
        }
    }
    // If connectivity returns after an offline session, refresh every saved
    // batch automatically. Cached screens remain available while this runs.
    var networkWasValidated by remember { mutableStateOf(hasValidatedInternet(context)) }
    DisposableEffect(context, batch, savedBatchIds, api.apiKey) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onLost(network: android.net.Network) {
                networkWasValidated = false
            }
            override fun onCapabilitiesChanged(network: android.net.Network, capabilities: android.net.NetworkCapabilities) {
                val validated = capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (validated && !networkWasValidated) {
                    networkWasValidated = true
                    if (api.apiKey.isNotBlank()) {
                        scope.launch {
                            val ids = (savedBatchIds + batch).filter { it.isNotBlank() }.distinct()
                            ids.forEach { id ->
                                runCatching {
                                    api.syncBatchData(id) { message, done, total ->
                                        if (id == batch) {
                                            cacheSyncBatchId = id
                                            cacheSyncActive = true
                                            cacheSyncMessage = message
                                            cacheSyncCompleted = done
                                            cacheSyncTotal = total
                                        }
                                    }
                                }
                            }
                            cacheSyncActive = false
                        }
                    }
                } else if (!validated) {
                    networkWasValidated = false
                }
            }
        }
        runCatching { connectivity?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { connectivity?.unregisterNetworkCallback(callback) } }
    }

    LaunchedEffect(Unit) {
        screen = "home"
        // Discover real batch databases first. A cache file is itself enough to
        // restore its batch to My Batches; search/auth databases are ignored.
        val discovered = BatchApiCache(context).discoverCachedBatches()
        if (discovered.isNotEmpty()) {
            val merged = savedBatchInfo + discovered.associateBy { it.id }
            savedBatchInfo = merged
            savedBatchIds = savedBatchIds + discovered.map { it.id }
            context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).edit()
                .putStringSet("saved_batch_ids", savedBatchIds)
                .putStringSet("saved_batch_info", merged.values.map { info ->
                    JSONObject().put("id", info.id).put("name", info.name).put("language", info.language)
                        .put("className", info.className).put("thumbnail", info.thumbnail).toString()
                }.toSet()).apply()
            if (batch.isBlank() || batch !in merged) batch = discovered.first().id
        }
        if (batch.isNotBlank()) {
            api.batchId = batch
            busy = true
            try {
                // Load the selected batch from cache immediately, even with an
                // expired key. Refresh in background only when a valid key exists.
                subjects = api.list(api.get("/batch/$batch/subject"), "subjects")
                error = ""
            } catch (e: Exception) {
                if (api.apiKey.isNotBlank()) error = e.message.orEmpty()
                else if (batch.isNotBlank()) promptForFreshKeyIfMissing()
            } finally { busy = false }
            if (api.apiKey.isNotBlank()) {
                val ids = (savedBatchIds + batch).filter { it.isNotBlank() }.distinct()
                for (id in ids) runCatching { api.syncBatchData(id, knownSubjects = if (id == batch) subjects else null) }
                // Keep the first cache-backed Home render; sync has already refreshed
                // the database and the next navigation reads the updated response.
            }
        }
    }

    // A newly pasted key is checked automatically. Existing saved keys do not
    // close Settings just because the user opened the dialog.
    LaunchedEffect(apiKey, batch, showSettings, screen) {
        val settingsPage = screen == "settings"
        if ((showSettings || settingsPage) && apiKey.isNotBlank() && apiKey.trim() != api.apiKey.trim()) {
            keyStatus = "Verifying..."
            delay(500)
            api.batchId = batch
            try {
                api.verifyKey(apiKey) { status -> keyStatus = status }
                api.apiKey = apiKey.trim()
                keyStatus = "Verified"
                error = ""
                if (!settingsPage) {
                    showSettings = false
                    if (batch.isNotBlank()) {
                        loadSubjects()
                    } else {
                        // Fresh installs start with no selected batch.
                        screen = "home"
                        error = ""
                    }
                }
            } catch (e: Exception) {
                // Show the real server/network response instead of asking users
                // to generate another key for every kind of failure.
                keyStatus = e.message?.takeIf { it.isNotBlank() }
                    ?: "Key verification failed for an unknown reason."
            }
        }
    }
    fun loadChapters(subject: StudyItem) {
        val requestedBatch = api.batchId
        if (selectedSubject?.id == subject.id && loadedChaptersSubjectId == subject.id &&
            loadedChaptersBatch == requestedBatch && chapters.isNotEmpty()) {
            screen = "chapters"
            return
        }
        contentRequestToken++
        resourceRequestToken++
        selectedSubject = subject
        selectedChapter = null
        chapters = emptyList()
        loadedChaptersBatch = ""
        loadedChaptersSubjectId = ""
        contents = emptyList()
        loadedContentsBatch = ""
        loadedContentsSubjectId = ""
        loadedContentsChapterId = ""
        loadedContentsType = ""
        lectureResources = emptyList()
        type = "videos"
        busy = true
        error = ""
        scope.launch {
            try {
                val result = api.list(api.get("/batch/${requestedBatch}/subject/${enc(subject.id)}/chapter"), "chapters")
                if (selectedSubject?.id == subject.id && api.batchId == requestedBatch) {
                    chapters = result
                    loadedChaptersBatch = requestedBatch
                    loadedChaptersSubjectId = subject.id
                    screen = "chapters"
                }
            } catch (e: Exception) {
                if (selectedSubject?.id == subject.id && api.batchId == requestedBatch) {
                    error = e.message ?: "Could not load chapters"
                    promptForFreshKeyIfMissing()
                }
            } finally {
                if (selectedSubject?.id == subject.id && api.batchId == requestedBatch) busy = false
            }
        }
    }
    fun loadContents(chapter: StudyItem, contentType: String = type) {
        val subject = selectedSubject ?: return
        val requestedBatch = api.batchId
        lastChapterId = chapter.id
        lastChapterTitle = chapter.title
        lastSubjectId = subject.id
        lastSubjectTitle = subject.title
        lastProgressBatch = requestedBatch
        progressPrefs.edit()
            .putString("subject_id", lastSubjectId)
            .putString("subject_title", lastSubjectTitle)
            .putString("chapter_id", lastChapterId)
            .putString("chapter_title", lastChapterTitle)
            .putString("batch_id", lastProgressBatch)
            .apply()

        val cacheMatches = loadedContentsBatch == requestedBatch &&
            loadedContentsSubjectId == subject.id &&
            loadedContentsChapterId == chapter.id &&
            loadedContentsType == contentType &&
            contents.isNotEmpty()
        selectedChapter = chapter
        type = contentType
        if (cacheMatches) {
            screen = "contents"
            error = ""
            return
        }

        contentRequestToken++
        val requestToken = contentRequestToken
        contents = emptyList()
        loadedContentsBatch = ""
        loadedContentsSubjectId = ""
        loadedContentsChapterId = ""
        loadedContentsType = ""
        lectureResources = emptyList()
        busy = true
        error = ""
        screen = "contents"
        scope.launch {
            try {
                val path = "/batch/${requestedBatch}/subject/${enc(subject.id)}/chapter/${enc(chapter.id)}/content?type=${enc(contentType)}"
                val result = api.list(api.get(path), "contents")
                if (requestToken == contentRequestToken &&
                    selectedSubject?.id == subject.id &&
                    selectedChapter?.id == chapter.id &&
                    api.batchId == requestedBatch &&
                    type == contentType
                ) {
                    contents = result
                    loadedContentsBatch = requestedBatch
                    loadedContentsSubjectId = subject.id
                    loadedContentsChapterId = chapter.id
                    loadedContentsType = contentType
                }
            } catch (e: Exception) {
                if (requestToken == contentRequestToken) {
                    error = e.message ?: "Could not load lessons"
                    promptForFreshKeyIfMissing()
                }
            } finally {
                if (requestToken == contentRequestToken) busy = false
            }
        }
    }

    fun startDownload(
        title: String,
        category: String,
        isVideo: Boolean,
        itemKey: String,
        resolveUrl: suspend () -> String?
    ) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            (context as? Activity)?.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7103)
            Toast.makeText(context, "Allow notifications, then tap Download again.", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            val settingsIntent = Intent(
                android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            try {
                context.startActivity(settingsIntent)
            } catch (_: Exception) {
                context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            Toast.makeText(context, "Allow access to manage all files, then tap Download again.", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT < 30 &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            (context as? Activity)?.requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 7102)
            Toast.makeText(context, "Allow storage permission, then tap Download again.", Toast.LENGTH_LONG).show()
            return
        }
        val existing = DownloadRepository.list(context).any { record ->
            record.category == category && (record.itemKey == itemKey ||
                (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(title.replace(Regex("[\\\\/:*?\\\"<>|]"), "_").trim(), true)))
        }
        if (existing) {
            Toast.makeText(context, "Already downloaded", Toast.LENGTH_SHORT).show()
            downloadRecords = DownloadRepository.list(context)
            return
        }
        pendingDownloadTitle = title
        pendingDownloadCategory = category
        pendingDownloadKey = itemKey
        pendingDownloadKeys = pendingDownloadKeys + itemKey
        val safeFolder: (String) -> String = { value ->
            value.replace("/", "_").replace("\\", "_").replace(":", "_").trim().ifBlank { "Unknown" }
        }
        val folderPath = listOf(
            "Mine Study",
            safeFolder(savedBatchInfo[batch]?.name ?: batch),
            safeFolder(selectedSubject?.title ?: "Subject"),
            safeFolder(selectedChapter?.title ?: "Chapter"),
            safeFolder(category)
        ).joinToString("/")
        scope.launch {
            try {
                val sourceUrl = resolveUrl()
                if (sourceUrl.isNullOrBlank()) throw IllegalStateException("Download URL is missing")
                DownloadService.start(context, sourceUrl, title, category, isVideo, itemKey, folderPath)
            } catch (e: Exception) {
                pendingDownloadTitle = ""
                pendingDownloadCategory = ""
                pendingDownloadKey = ""
                pendingDownloadKeys = pendingDownloadKeys - itemKey
                error = "Could not start download: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun loadLectureResources(lecture: StudyItem) {
        val chapter = selectedChapter ?: return
        val subject = selectedSubject ?: return
        val requestedBatch = api.batchId
        val requestToken = ++resourceRequestToken
        lectureResources = emptyList()
        resourcesLoading = true
        scope.launch {
            try {
                // Notes and DPP are independent endpoints; fetch them together
                // so opening a lecture waits for one network round-trip, not two.
                val (noteItems, dppItems) = coroutineScope {
                    val notes = async {
                        api.list(api.get("/batch/${requestedBatch}/subject/${enc(subject.id)}/chapter/${enc(chapter.id)}/content?type=notes"), "contents")
                    }
                    val dpp = async {
                        api.list(api.get("/batch/${requestedBatch}/subject/${enc(subject.id)}/chapter/${enc(chapter.id)}/content?type=DppNotes"), "contents")
                    }
                    notes.await() to dpp.await()
                }
                if (requestToken == resourceRequestToken && selectedSubject?.id == subject.id &&
                    selectedChapter?.id == chapter.id && api.batchId == requestedBatch) {
                    val lectureNo = lectureNumber(lecture.title)
                    lectureResources = if (lectureNo == null) emptyList() else {
                        noteItems.filter { resourceMatchesLecture(it.title, lectureNo) }
                            .map { LectureResource(it, false) } +
                        dppItems.filter { resourceMatchesLecture(it.title, lectureNo) }
                            .map { LectureResource(it, true) }
                    }
                }
            } catch (_: Exception) {
                if (requestToken == resourceRequestToken) {
                    lectureResources = emptyList()
                    promptForFreshKeyIfMissing()
                }
            } finally {
                if (requestToken == resourceRequestToken) resourcesLoading = false
            }
        }
    }

    fun openLectureResource(resource: LectureResource) {
        val category = if (resource.isDpp) "DPP" else "Notes"
        val item = resource.item
        val cleanTitle = item.title.replace(Regex("[\\\\/:*?\\\"<>|]"), "_").trim()
        val itemKey = "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${item.id}"
        val localCopy = downloadRecords.firstOrNull { record ->
            record.category == category && (record.itemKey == itemKey ||
                (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(cleanTitle, ignoreCase = true))) &&
                record.mime == "application/pdf"
        }
        if (localCopy != null) openLocalDocument(context, Uri.parse(localCopy.uri))
        else {
            val url = item.raw.optString("baseUrl").takeIf { it.startsWith("http", true) }
            if (url != null) openExternal(context, url)
            else Toast.makeText(context, "No document link found for this resource", Toast.LENGTH_SHORT).show()
        }
    }

    fun playLecture(index: Int) {
        val item = contents.getOrNull(index) ?: return
        val category = if (type == "DppVideos") "DPP Videos" else "Lectures"
        val cleanTitle = item.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        val itemKey = "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${item.id}"
        val localCopy = DownloadRepository.list(context).firstOrNull { record ->
            record.category == category && (record.itemKey == itemKey ||
                (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(cleanTitle, ignoreCase = true)))
                && record.mime.startsWith("video/")
        }
        // Prefer the completed local file. Only resolve the online stream when no
        // valid downloaded copy exists, so playback continues without internet.
        if (localCopy != null) {
            currentVideo = localCopy.uri
            currentTitle = item.title
            currentItemIndex = index
            downloadRecords = DownloadRepository.list(context)
            loadLectureResources(item)
            screen = "player"
            return
        }
        busy = true
        error = ""
        scope.launch {
            try {
                val detailPath = "/batch/" + api.batchId + "/subject/" + enc(selectedSubject!!.id) +
                    "/chapter/" + enc(selectedChapter!!.id) + "/content/" + enc(item.id)

                // The saved lecture-list response is itself a valid cache source.
                // Some API versions include a playable URL/baseUrl in each item;
                // use it before requesting a separate detail endpoint.
                val listStream = findStreamUrl(item.raw)
                val stream = listStream ?: run {
                    val detail = api.get(detailPath)
                    findStreamUrl(detail)
                }
                if (stream.isNullOrBlank()) {
                    throw IllegalStateException(
                        if (api.apiKey.isBlank()) "This lecture's cached list has no playable URL and its detail response is not cached. Connect to the internet and add a fresh key once to cache this lecture."
                        else "No playable video URL was found in the lecture or detail response."
                    )
                }
                currentVideo = stream
                currentTitle = item.title
                currentItemIndex = index
                loadLectureResources(item)
                screen = "player"
            } catch (e: Exception) {
                // Hybrid playback: a missing detail response is fetched by StudyApi.get()
                // using the saved key and cached automatically. Only request a new key
                // when online access is available but the key is missing/expired/invalid.
                val online = hasValidatedInternet(context)
                val message = e.message.orEmpty()
                error = when {
                    !online -> "This lecture is not in the offline cache. Connect to the internet, then try again."
                    api.apiKey.isBlank() -> "This lecture is missing from the cache. Generate a fresh API key in Settings, then try again."
                    message.contains("401") || message.contains("unauthorized", ignoreCase = true) ->
                        "Your API key was rejected. Generate a new API key in Settings, then try again."
                    else -> message.ifBlank { "Unable to open lesson" }
                }
                if (online && api.apiKey.isBlank()) promptForFreshKeyIfMissing()
            } finally {
                busy = false
            }
        }
    }

    fun resumeLastChapter() {
        if (lastSubjectId.isBlank() || lastChapterId.isBlank() || lastProgressBatch != api.batchId) return
        busy = true
        error = ""
        scope.launch {
            try {
                val subject = subjects.firstOrNull { it.id == lastSubjectId }
                    ?: StudyItem(lastSubjectId, lastSubjectTitle.ifBlank { "Last subject" }, "", JSONObject())
                selectedSubject = subject
                val chapterPayload = api.get("/batch/${api.batchId}/subject/${enc(subject.id)}/chapter")
                chapters = api.list(chapterPayload, "chapters")
                val chapter = chapters.firstOrNull { it.id == lastChapterId }
                    ?: StudyItem(lastChapterId, lastChapterTitle.ifBlank { "Last chapter" }, "", JSONObject())
                selectedChapter = chapter
                val contentPath = "/batch/${api.batchId}/subject/${enc(subject.id)}/chapter/${enc(chapter.id)}/content?type=${enc(type)}"
                contents = api.list(api.get(contentPath), "contents")
                screen = "contents"
            } catch (e: Exception) {
                error = e.message ?: "Could not resume your last chapter"
            } finally {
                busy = false
            }
        }
    }

    fun saveBatchInfo(info: BatchInfo) {
        // The first batch added becomes the default batch automatically.
        if (batch.isBlank()) {
            batch = info.id
            api.batchId = info.id
        }
        val updated = savedBatchIds + info.id
        savedBatchIds = updated
        val updatedInfo = savedBatchInfo + (info.id to info)
        savedBatchInfo = updatedInfo
        context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).edit()
            .putStringSet("saved_batch_ids", updated.toSet())
            .putStringSet("saved_batch_info", updatedInfo.values.map { info ->
                JSONObject().put("id", info.id).put("name", info.name).put("language", info.language)
                    .put("className", info.className).put("thumbnail", info.thumbnail).toString()
            }.toSet())
            .apply()
    }

    fun resyncSubject(batchId: String, subject: StudyItem) {
        if (api.apiKey.isBlank()) {
            keyStatus = "Generate a new API key, then paste it here to resync this subject."
            showSettings = true
            return
        }
        if (!hasValidatedInternet(context)) {
            Toast.makeText(context, "Check your internet connection, then try resyncing again.", Toast.LENGTH_LONG).show()
            return
        }
        if (cacheSyncActive || subjectSyncActive) return
        scope.launch {
            subjectSyncActive = true
            subjectSyncBatchId = batchId
            subjectSyncId = subject.id
            subjectSyncMessage = "Starting " + subject.title + " resync..."
            subjectSyncCompleted = 0
            subjectSyncTotal = 0
            try {
                api.batchId = batchId
                api.syncBatchData(batchId, knownSubjects = listOf(subject), subjectSyncId = subject.id) { message, completed, total ->
                    subjectSyncMessage = message
                    subjectSyncCompleted = completed
                    subjectSyncTotal = total
                }
                val syncedAt = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                    .getLong("subject_last_updated_" + batchId + "_" + subject.id, 0L)
                Toast.makeText(context, if (syncedAt > 0L) subject.title + " resync completed." else subject.title + " cache is incomplete. Check Cache Manager.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                subjectSyncMessage = "Resync incomplete: " + (e.message ?: "Some requests failed")
                Toast.makeText(context, subjectSyncMessage, Toast.LENGTH_LONG).show()
            } finally {
                subjectSyncActive = false
            }
        }
    }

    fun resyncBatch(id: String) {
        if (api.apiKey.isBlank()) {
            apiKey = ""
            keyStatus = "Generate a new API key, then paste it here to resync this batch."
            showSettings = true
            return
        }
        if (!hasValidatedInternet(context)) {
            Toast.makeText(context, "Check your internet connection, then try resyncing again.", Toast.LENGTH_LONG).show()
            return
        }
        if (cacheSyncActive) return
        scope.launch {
            cacheSyncActive = true
            cacheSyncBatchId = id
            cacheSyncMessage = "Starting resync..."
            cacheSyncCompleted = 0
            cacheSyncTotal = 0
            try {
                // Refresh only this batch's lists. Existing immutable detail responses
                // are reused; newly discovered lectures/resources get their own detail fetch.
                api.syncBatchData(id) { message, completed, total ->
                    cacheSyncMessage = message
                    cacheSyncCompleted = completed
                    cacheSyncTotal = total
                }
                Toast.makeText(context, "Resync finished for " + (savedBatchInfo[id]?.name ?: "batch"), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                cacheSyncMessage = "Resync incomplete: " + (e.message ?: "Some requests failed")
                Toast.makeText(context, cacheSyncMessage, Toast.LENGTH_LONG).show()
            } finally {
                cacheSyncActive = false
            }
        }
    }

    fun removeSavedBatch(id: String) {
        val updatedIds = savedBatchIds - id
        val updatedInfo = savedBatchInfo - id
        savedBatchIds = updatedIds
        savedBatchInfo = updatedInfo
        context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).edit()
            .putStringSet("saved_batch_ids", updatedIds)
            .putStringSet("saved_batch_info", updatedInfo.values.map { info ->
                JSONObject().put("id", info.id).put("name", info.name).put("language", info.language)
                    .put("className", info.className).put("thumbnail", info.thumbnail).toString()
            }.toSet())
            .apply()
        batchPendingRemoval = null
        Toast.makeText(context, if (batch == id) "Removed from My batches. It remains your active batch." else "Batch removed from My batches", Toast.LENGTH_SHORT).show()
    }

    fun openBatch(info: BatchInfo) {
        scope.launch {
            busy = true
            error = ""
            val previousBatchId = api.batchId
            try {
                // Register the actual batch name before the first response is cached.
                saveBatchInfo(info)
                api.batchId = info.id
                BatchApiCache(context).ensureBatchCache(info.id)
                val foundSubjects = api.list(api.get("/batch/${info.id}/subject"), "subjects")

                // Populate the per-batch database and expose live progress in Cache Manager.
                cacheSyncActive = true
                cacheSyncBatchId = info.id
                cacheSyncMessage = "Preparing " + info.name + " cache"
                cacheSyncCompleted = 0
                cacheSyncTotal = 0
                try {
                    if (api.apiKey.isNotBlank()) {
                        api.syncBatchData(info.id, knownSubjects = foundSubjects) { message, completed, total ->
                            cacheSyncMessage = message
                            cacheSyncCompleted = completed
                            cacheSyncTotal = total
                        }
                    } else {
                        cacheSyncMessage = "Using saved cache; a key is only needed for missing responses."
                    }
                } catch (syncError: Exception) {
                    cacheSyncMessage = "Cache partially populated: " + (syncError.message ?: "some requests failed")
                } finally {
                    cacheSyncActive = false
                }

                batch = info.id
                api.batchId = info.id
                saveBatchInfo(info)
                subjects = foundSubjects
                selectedSubject = null
                selectedChapter = null
                chapters = emptyList()
                contents = emptyList()
                lectureResources = emptyList()
                loadedChaptersBatch = ""
                loadedContentsBatch = ""
                screen = "home"
            } catch (e: Exception) {
                api.batchId = previousBatchId
                error = if (api.apiKey.isBlank()) "Your API key has expired or is missing. Generate a new key in Settings to add this batch." else (e.message ?: "Could not open this batch")
                promptForFreshKeyIfMissing()
            } finally {
                cacheSyncActive = false
                busy = false
            }
        }
    }

    fun addManualBatch() {
        val id = manualBatchId.trim()
        if (id.isBlank()) return
        if (!id.matches(Regex("[A-Za-z0-9_-]{8,64}"))) {
            batchSearchError = "Enter a valid batch ID (8–64 letters or numbers)."
            return
        }
        val existing = savedBatchInfo[id] ?: BatchInfo(id, "Manual batch")
        // Every added batch is opened once so its cache is created automatically.
        openBatch(existing)
        manualBatchId = ""
        batchSearchError = ""
        Toast.makeText(context, "Batch added to My batches", Toast.LENGTH_SHORT).show()
    }

    fun batchEditDistance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + cost)
            }
            previous = current
        }
        return previous[b.length]
    }

    fun batchMatches(info: BatchInfo, query: String): Boolean {
        if (query.isBlank()) return true
        // Keep Unicode letters so Hindi batch names can be searched too.
        val searchable = "${info.name} ${info.language} ${info.className} ${info.id}"
            .lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val normalizedQuery = query.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        if (searchable.contains(normalizedQuery)) return true
        val queryTokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        val nameTokens = searchable.split(Regex("\\s+")).filter { it.isNotBlank() }
        return queryTokens.all { token ->
            nameTokens.any { candidate ->
                candidate == token || candidate.startsWith(token) || token.startsWith(candidate) ||
                    (token.length >= 5 && candidate.length >= 5 &&
                        batchEditDistance(token, candidate) <= if (token.length >= 8) 2 else 1) ||
                    (token.length >= 7 && candidate.length >= 7 &&
                        batchEditDistance(token, candidate) <= 2)
            }
        }
    }

    fun cancelBatchSearch() {
        batchSearchJob?.cancel()
        batchSearchGeneration++
        batchSearchLoading = false
        batchSearchError = ""
        batchSearchText = ""
        batchSearchResults = emptyList()
        batchSearchPage = 1
        batchSearchTotalPages = 1
        batchSearchExecuted = false
        scope.launch { batchListState.scrollToItem(0) }
    }

    fun searchBatches(page: Int = 1) {
        if (api.apiKey.isBlank()) {
            batchSearchError = "Add and verify your API key in Settings first."
            promptForFreshKeyIfMissing()
            return
        }

        // Page one always starts a fresh search; invalidate old responses.
        if (page == 1) {
            batchSearchJob?.cancel()
            batchSearchGeneration++
            batchSearchResults = emptyList()
            batchSearchPage = 1
            batchSearchExecuted = false
            batchSearchError = ""
        } else if (batchSearchLoading) {
            return
        }

        val generation = batchSearchGeneration
        batchSearchJob = scope.launch {
            batchSearchLoading = true
            batchSearchError = ""
            try {
                val query = batchSearchText.trim()
                var accumulated = if (page == 1) emptyList() else batchSearchResults
                var nextPage = page.coerceAtLeast(1)
                var lastScannedPage = page - 1
                var totalPages = batchSearchTotalPages.coerceAtLeast(1)
                var scanned = 0
                var newMatches = 0

                if (page == 1) {
                    val (firstPage, reportedPages) = api.searchBatches(1, "")
                    if (generation != batchSearchGeneration) throw CancellationException()
                    totalPages = reportedPages.coerceAtLeast(1)
                    accumulated = if (query.isBlank()) firstPage else firstPage.filter { batchMatches(it, query) }
                    newMatches = accumulated.size
                    lastScannedPage = 1
                    scanned = 1
                    nextPage = 2
                    batchSearchResults = accumulated
                    batchSearchPage = 1
                    batchSearchTotalPages = totalPages
                    batchSearchExecuted = true
                }

                // The API ignores keyword, so match locally. Two requests at
                // a time reduce rate limiting; each load remains bounded.
                // Search every available page: common terms can match many
                // early batches, so stopping after 20 matches hides later results.
                val pageBudget = if (query.isBlank()) 8 else totalPages
                while (nextPage <= totalPages && scanned < pageBudget) {
                    val groupEnd = minOf(nextPage + 1, totalPages, page + pageBudget - 1)
                    val pages = coroutineScope {
                        (nextPage..groupEnd).map { requestedPage ->
                            async { requestedPage to api.searchBatches(requestedPage, "") }
                        }.map { it.await() }.sortedBy { it.first }
                    }
                    if (generation != batchSearchGeneration) throw CancellationException()
                    var stopPaging = false
                    for ((requestedPage, response) in pages) {
                        val (pageResults, reportedPages) = response
                        totalPages = reportedPages.coerceAtLeast(1)
                        if (pageResults.isEmpty()) {
                            stopPaging = true
                            lastScannedPage = requestedPage
                            scanned++
                            break
                        }
                        val knownIds = accumulated.mapTo(HashSet()) { it.id }
                        if (pageResults.all { it.id in knownIds }) {
                            stopPaging = true
                            lastScannedPage = requestedPage
                            scanned++
                            break
                        }
                        val matches = if (query.isBlank()) pageResults else pageResults.filter { batchMatches(it, query) }
                        val previousSize = accumulated.size
                        accumulated = (accumulated + matches).distinctBy { it.id }
                        newMatches += accumulated.size - previousSize
                        lastScannedPage = requestedPage
                        scanned++
                    }
                    if (generation != batchSearchGeneration) throw CancellationException()
                    batchSearchResults = accumulated
                    batchSearchPage = lastScannedPage.coerceAtLeast(page)
                    batchSearchTotalPages = totalPages
                    batchSearchExecuted = true
                    if (stopPaging) break
                    nextPage = groupEnd + 1
                }

                if (generation == batchSearchGeneration) {
                    batchSearchPage = lastScannedPage.coerceAtLeast(page)
                    batchSearchTotalPages = totalPages
                    batchSearchExecuted = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == batchSearchGeneration) {
                    batchSearchError = if (api.apiKey.isBlank()) "Your API key has expired or is missing. Generate a new key in Settings to search batches." else (e.message ?: "Batch search failed")
                    promptForFreshKeyIfMissing()
                }
            } finally {
                if (generation == batchSearchGeneration) batchSearchLoading = false
            }
        }
    }
    LaunchedEffect(screen, batchSearchExecuted, batchSearchPage, batchSearchTotalPages, batchSearchLoading) {
        if (screen == "all_batches") {
            snapshotFlow {
                val layout = batchListState.layoutInfo
                Triple(layout.visibleItemsInfo.lastOrNull()?.index ?: -1, layout.totalItemsCount, batchListState.canScrollBackward)
            }.distinctUntilChanged().collect { (lastVisible, totalItems, userHasScrolled) ->
                // Prevent auto-draining all API pages when there are few/no matches.
                if (batchSearchExecuted && !batchSearchLoading &&
                    batchSearchPage < batchSearchTotalPages && userHasScrolled &&
                    totalItems > 0 && lastVisible >= totalItems - 3) {
                    searchBatches(batchSearchPage + 1)
                }
            }
        }
    }
    fun goBack() {
        screen = when (screen) {
            "player" -> "contents"
            "pdf" -> "downloads"
            "download_center" -> "home"
            "notifications" -> "home"
            "contents" -> "chapters"
            "chapters" -> "home"
            else -> "home"
        }
    }
    BackHandler(enabled = screen != "home") { goBack() }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9B8CFF), secondary = Color(0xFF71D6C5),
        background = Color(0xFF0B0D14), surface = Color(0xFF151925),
        surfaceVariant = Color(0xFF202638)
    )) {
        if (batchPendingRemoval != null) {
            val removingId = batchPendingRemoval!!
            val removingInfo = savedBatchInfo[removingId]
            AlertDialog(
                onDismissRequest = { batchPendingRemoval = null },
                title = { Text("Remove saved batch?") },
                text = { Text("${removingInfo?.name ?: "Saved batch"} will be removed from My batches and the home batch list. ${if (batch == removingId) "It is currently active, so it will remain open until you switch batches." else "You can add it again later."}") },
                confirmButton = { TextButton(onClick = { removeSavedBatch(removingId) }, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF8A8A))) { Text("Remove") } },
                dismissButton = { TextButton(onClick = { batchPendingRemoval = null }) { Text("Keep batch") } },
                containerColor = Color(0xFF171D2A),
                titleContentColor = Color.White,
                textContentColor = Color(0xFFB8C1D1)
            )
        }
        Scaffold(
            topBar = {
                if (screen != "player") {
                    TopAppBar(
                        title = { Column {
                            Text("Abhi's PW", fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                        } },
                        navigationIcon = {
                            if (screen != "home") IconButton(onClick = { goBack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(onClick = { screen = "settings" }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                            IconButton(onClick = { screen = "notifications" }) {
                                Box {
                                    Icon(Icons.Default.Notifications, contentDescription = "Updates")
                                    if (latestUpdateVersion > 0L) {
                                        Box(
                                            Modifier.align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .background(Color(0xFFE53935), RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }
                            val downloadingNow = downloadState.queueItems.any { it.active && !it.paused }
                            val downloadIconTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "downloader-icon")
                            val downloadIconScale by downloadIconTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.18f,
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = tween(650),
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                                ),
                                label = "downloader-pulse"
                            )
                            IconButton(onClick = { screen = "download_center" }) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = "Downloader",
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = if (downloadingNow) downloadIconScale else 1f
                                        scaleY = if (downloadingNow) downloadIconScale else 1f
                                    },
                                    tint = if (downloadingNow) Color(0xFFB5A9FF) else LocalContentColor.current
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0B0D14))
                    )
                }
            },
            bottomBar = {
                if (screen in setOf("home", "all_batches", "my_batches", "downloads", "cache_manager")) {
                    NavigationBar(
                        containerColor = Color(0xFF111622),
                        tonalElevation = 0.dp,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        NavigationBarItem(
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFFD8D0FF),
                                selectedTextColor = Color(0xFFE8E5F2),
                                indicatorColor = Color(0xFF302B46),
                                unselectedIconColor = Color(0xFF858DA0),
                                unselectedTextColor = Color(0xFF9AA5BA)
                            ),
                            selected = screen == "home",
                            onClick = { screen = "home"; if (subjects.isEmpty() && apiKey.isNotBlank()) loadSubjects() },
                            icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                            label = { Text("Study", maxLines = 1, fontSize = 10.sp) }
                        )
                        NavigationBarItem(
                            selected = screen == "all_batches",
                            onClick = { screen = "all_batches" },
                            icon = { Icon(Icons.Default.Search, contentDescription = null) },
                            label = { Text("All batches", maxLines = 1, fontSize = 10.sp) }
                        )
                        NavigationBarItem(
                            selected = screen == "my_batches",
                            onClick = { screen = "my_batches" },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            label = { Text("My batches", maxLines = 1, fontSize = 10.sp) }
                        )
                        NavigationBarItem(
                            selected = screen == "downloads",
                            onClick = { downloadRecords = DownloadRepository.list(context); screen = "downloads" },
                            icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                            label = { Text("Downloads", maxLines = 1, fontSize = 10.sp) }
                        )
                        NavigationBarItem(
                            selected = screen == "cache_manager",
                            onClick = { screen = "cache_manager" },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            label = { Text("Cache", maxLines = 1, fontSize = 10.sp) }
                        )
                    }
                }
            },
            containerColor = Color(0xFF0B0D14)
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = if (screen == "player") 0.dp else 16.dp)) {
                if (cacheSyncActive && screen != "player") {
                    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Caching " + (savedBatchInfo[cacheSyncBatchId]?.name ?: "batch") + ": " + cacheSyncMessage, color = Color(0xFFB9C7DF), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFF9B8CFF))
                        Text(cacheSyncCompleted.toString() + " responses processed", color = Color(0xFF8290A8), style = MaterialTheme.typography.labelSmall)
                    }
                }
                AnimatedContent(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    targetState = screen,
                    transitionSpec = {
                        (fadeIn(tween(170)) + slideInHorizontally(tween(170)) { it / 24 }) togetherWith
                            (fadeOut(tween(100)) + slideOutHorizontally(tween(100)) { -it / 32 })
                    },
                    label = "screen-transition"
                ) { activeScreen ->
                    Column(Modifier.fillMaxSize()) {
                    when (activeScreen) {
                    "home" -> {
                        if (batch.isBlank() && apiKey.isBlank()) {
                            Card(
                                Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().clickable { showSettings = true }.padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Key, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(22.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Connect API key", fontWeight = FontWeight.SemiBold)
                                        Text("Set up access to your batches and lectures", color = Color(0xFF9AA5BA), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Default.ArrowForward, null, tint = Color(0xFF9AA5BA))
                                }
                            }
                        } else if (batch.isBlank()) {
                            Card(
                                Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color(0xFF30394B))
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.MenuBook, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(42.dp))
                                    Text("No batch added yet", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Add a batch to see your subjects, lectures and study material here.",
                                        color = Color(0xFF9AA5BA),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Open All batches to find and add a batch.",
                                        color = Color(0xFF9AA5BA),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        } else {
                            val currentBatchInfo = savedBatchInfo[batch] ?: BatchInfo(batch, "Selected batch")
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.fillMaxWidth()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) { showHomeBatchMenu = true },
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color(0xFF30394B))
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(11.dp),
                                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (currentBatchInfo.thumbnail.isNotBlank()) {
                                                AsyncImage(
                                                    model = currentBatchInfo.thumbnail,
                                                    contentDescription = currentBatchInfo.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.width(88.dp).aspectRatio(1.7f).clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Box(
                                                    Modifier.size(width = 88.dp, height = 49.dp).background(Color(0xFF292641), RoundedCornerShape(10.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.MenuBook, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(23.dp))
                                                }
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(currentBatchInfo.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                val batchDetails = listOf(currentBatchInfo.language, currentBatchInfo.className.takeIf { it.isNotBlank() }?.let { "Class $it" }).filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
                                                if (batchDetails.isNotBlank()) Text(batchDetails, color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text("⌄", color = Color(0xFFB5A9FF), style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showHomeBatchMenu,
                                        onDismissRequest = { showHomeBatchMenu = false },
                                        modifier = Modifier.widthIn(min = 220.dp, max = 300.dp).heightIn(max = 360.dp).background(Color(0xFF171D2A))
                                    ) {
                                        savedBatchIds.sortedBy { savedBatchInfo[it]?.name ?: it }.forEach { id ->
                                            val info = savedBatchInfo[id] ?: BatchInfo(id, "Saved batch")
                                            DropdownMenuItem(
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                text = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                        Text(info.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = if (id == batch) FontWeight.SemiBold else FontWeight.Normal)
                                                        val updatedAt = context.getSharedPreferences("mine_study", Context.MODE_PRIVATE).getLong("batch_last_updated_" + id, 0L)
                                                        Text(if (updatedAt > 0L) "Last updated: " + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(updatedAt)) else "Not synced yet", style = MaterialTheme.typography.labelSmall, color = Color.Gray, maxLines = 1)
                                                        if (info.language.isNotBlank()) Text(info.language, style = MaterialTheme.typography.labelSmall, color = Color.Gray, maxLines = 1)
                                                    }
                                                },
                                                trailingIcon = { if (id == batch) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF71D6C5)) },
                                                onClick = {
                                                    showHomeBatchMenu = false
                                                    if (id != batch) openBatch(info)
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = Color(0xFF30394B))
                                        DropdownMenuItem(
                                            text = { Text("Manage batches") },
                                            onClick = { showHomeBatchMenu = false; screen = "my_batches" }
                                        )
                                    }
                                }

                                if (lastSubjectId.isNotBlank() && lastChapterId.isNotBlank() && lastProgressBatch == api.batchId) {
                                    Card(
                                        Modifier.fillMaxWidth().clickable { resumeLastChapter() },
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF20243A)),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(25.dp))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Continue learning", color = Color(0xFFB5A9FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                                Text(lastChapterTitle, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(lastSubjectTitle, color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(Icons.Default.ArrowForward, null, tint = Color(0xFF9AA5BA), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                Row(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Subjects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(
                                        if (busy) "Loading…" else if (subjects.isEmpty()) "" else subjects.size.toString(),
                                        color = Color(0xFF9AA5BA),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (busy) {
                                        Spacer(Modifier.width(9.dp))
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFFB5A9FF))
                                    }
                                }
                            }
                            ItemList(
                                " ", subjects, busy, error,
                                actionLabel = "Open",
                                showSubjectStars = true,
                                starredSubjectIds = starredSubjectIds,
                                onToggleStar = ::toggleSubjectStar,
                                currentBatchId = batch,
                                subjectSyncActive = subjectSyncActive,
                                subjectSyncId = subjectSyncId,
                                subjectSyncCompleted = subjectSyncCompleted,
                                subjectSyncTotal = subjectSyncTotal,
                                onSubjectResync = { subject -> resyncSubject(batch, subject) },
                                onSelect = { loadChapters(it) },
                                onRetry = { loadSubjects() }
                            )
                        }
                    }
                    "all_batches" -> {
                        Text("All batches", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Find a batch and tap Add batch to save it to My batches.",
                            color = Color(0xFF9AA5BA),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = batchSearchText,
                            onValueChange = { batchSearchText = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                scope.launch { batchListState.scrollToItem(0) }
                                searchBatches(1)
                            }),
                            label = { Text("Search UPSC batches") },
                            placeholder = { Text("e.g. Prarambh 2027") },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (batchSearchText.isNotBlank() || batchSearchLoading) {
                                        IconButton(onClick = { cancelBatchSearch() }) {
                                            Icon(Icons.Default.Close, contentDescription = "Cancel search and clear")
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch { batchListState.scrollToItem(0) }
                                            searchBatches(1)
                                        },
                                        enabled = !batchSearchLoading
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Search batches")
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (batchSearchLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        LazyColumn(state = batchListState, verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                            items(batchSearchResults, key = { it.id }) { info ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            BatchThumbnail(info.thumbnail, Modifier.width(112.dp).aspectRatio(1.7f))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(info.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                val details = listOf(info.language, info.className.takeIf { it.isNotBlank() }?.let { "Class $it" }).filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
                                                if (details.isNotBlank()) Text(details, color = Color.Gray, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("ID: ${info.id}", color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedButton(
                                                onClick = { openBatch(info) },
                                                enabled = info.id !in savedBatchIds,
                                                modifier = Modifier.weight(1f).height(46.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp)
                                            ) {
                                                Text(if (info.id in savedBatchIds) "Saved" else "Add batch", maxLines = 1)
                                            }
                                            Button(
                                                onClick = { openBatch(info) },
                                                enabled = !busy,
                                                modifier = Modifier.weight(1f).height(46.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp)
                                            ) {
                                                Text(if (batch == info.id) "Open batch" else "Check batch", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            if (batchSearchLoading) item {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Loading more batches…", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (batchSearchExecuted && batchSearchResults.isEmpty() && !batchSearchLoading) {
                                item { Text(if (batchSearchPage < batchSearchTotalPages) "No matches in pages 1–$batchSearchPage. Search the next pages." else "No matching batches found.", color = Color.Gray) }
                            }
                        }
                    }
                    "my_batches" -> {                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("My batches", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("${savedBatchIds.size} saved ${if (savedBatchIds.size == 1) "batch" else "batches"}", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { screen = "all_batches" }) { Text("Find batches") }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = manualBatchId,
                            onValueChange = { manualBatchId = it; batchSearchError = "" },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            label = { Text("Add batch by ID") },
                            placeholder = { Text("Paste batch ID") },
                            trailingIcon = {
                                IconButton(onClick = { addManualBatch() }, enabled = manualBatchId.isNotBlank()) {
                                    Icon(Icons.Default.Add, contentDescription = "Add batch ID")
                                }
                            }
                        )
                        Text("Use this if a batch isn't listed in All batches.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(savedBatchIds.sortedWith(compareByDescending<String> { it == batch }.thenBy { savedBatchInfo[it]?.name?.lowercase() ?: it }), key = { it }) { id ->
                                val info = savedBatchInfo[id] ?: BatchInfo(id, "Saved batch")
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)), shape = RoundedCornerShape(18.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            BatchThumbnail(info.thumbnail, Modifier.width(112.dp).aspectRatio(1.7f))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text(info.name, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                if (info.language.isNotBlank() || info.className.isNotBlank()) {
                                                    Text(listOf(info.language, info.className.takeIf { it.isNotBlank() }?.let { "Class $it" }).filterNotNull().filter { it.isNotBlank() }.joinToString(" · "), color = Color.Gray, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text(id, color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (batch == id) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF71D6C5), modifier = Modifier.size(14.dp))
                                                    Text("Currently selected", color = Color(0xFF71D6C5), style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                        if (cacheSyncActive && cacheSyncBatchId == id) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(cacheSyncMessage, color = Color(0xFFB9C7DF), style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                LinearProgressIndicator(
                                                    progress = { if (cacheSyncTotal > 0) (cacheSyncCompleted.toFloat() / cacheSyncTotal).coerceIn(0f, 1f) else 0f },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    color = Color(0xFF9B8CFF)
                                                )
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (batch == id) {
                                                FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Selected", maxLines = 1)
                                                }
                                            } else {
                                                OutlinedButton(onClick = { openBatch(info) }, enabled = !busy && !cacheSyncActive, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                                    Text("Select", maxLines = 1)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { resyncBatch(id) },
                                                enabled = !cacheSyncActive,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 6.dp)
                                            ) {
                                                if (cacheSyncActive && cacheSyncBatchId == id) {
                                                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                Text("Resync", maxLines = 1)
                                            }
                                            OutlinedButton(onClick = { batchPendingRemoval = id }, enabled = !cacheSyncActive, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A8A))) {
                                                Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Remove", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            if (savedBatchIds.isEmpty()) item {
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A)), shape = RoundedCornerShape(16.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.FolderOpen, null, tint = Color(0xFF9B8CFF), modifier = Modifier.size(32.dp))
                                        Text("No saved batches yet", fontWeight = FontWeight.SemiBold)
                                        Text("Search All batches or add a batch ID above.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    "subjects" -> ItemList("Subjects", subjects, busy, error, showSubjectStars = true, starredSubjectIds = starredSubjectIds, onToggleStar = ::toggleSubjectStar, currentBatchId = batch, subjectSyncActive = subjectSyncActive, subjectSyncId = subjectSyncId, subjectSyncBatchId = subjectSyncBatchId, subjectSyncMessage = subjectSyncMessage, subjectSyncCompleted = subjectSyncCompleted, subjectSyncTotal = subjectSyncTotal, onSubjectResync = { subject -> resyncSubject(batch, subject) }, onSelect = { loadChapters(it) }, onRetry = { loadSubjects() })
                    "chapters" -> {
                        Text(selectedSubject?.title ?: "Chapters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        ItemList("Chapters", chapters, busy, error, onSelect = { loadContents(it) }, onRetry = { selectedSubject?.let { s -> loadChapters(s) } })
                    }
                    "contents" -> {
                        Text(selectedChapter?.title ?: "Lessons", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("videos" to "Lectures", "notes" to "Notes", "DppNotes" to "DPP", "DppVideos" to "DPP videos").forEach { (key, label) ->
                                FilterChip(selected = type == key, onClick = { selectedChapter?.let { loadContents(it, key) } }, label = { Text(label, fontSize = 11.sp) })
                            }
                        }
                        ItemList(
                            "Learning material", contents, busy, error,
                            showThumbnails = true,
                            actionLabel = if (type == "videos" || type == "DppVideos") "Play" else "Open PDF",
                            downloadCategory = when (type) {
                                "videos" -> "Lectures"
                                "notes" -> "Notes"
                                "DppNotes" -> "DPP"
                                "DppVideos" -> "DPP Videos"
                                else -> type
                            },
                            downloadRecords = downloadRecords,
                            activeDownloadTitle = if (downloadState.active) downloadState.title else pendingDownloadTitle,
                            activeDownloadCategory = if (downloadState.active) downloadState.category else pendingDownloadCategory,
                            activeDownloadKey = if (downloadState.active) downloadState.itemKey else pendingDownloadKey,
                            downloadItemKey = { item: StudyItem -> "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${item.id}" },
                            activeDownloadPercent = if (downloadState.active && downloadState.total > 0L) ((downloadState.bytes * 100L) / downloadState.total).toInt().coerceIn(0, 100) else 0,
                            downloadingKeys = pendingDownloadKeys + downloadState.queueItems.map { it.itemKey }.filter { it.isNotBlank() }.toSet(),
                            downloadQueueItems = downloadState.queueItems,
                            onDownload = { item: StudyItem ->
                                // Freeze the selected lesson identity before asynchronous URL lookup.
                                val requestedBatch = api.batchId
                                val requestedSubject = selectedSubject?.id.orEmpty()
                                val requestedChapter = selectedChapter?.id.orEmpty()
                                val video = type == "videos" || type == "DppVideos"
                                val category = when (type) {
                                    "videos" -> "Lectures"
                                    "notes" -> "Notes"
                                    "DppNotes" -> "DPP"
                                    "DppVideos" -> "DPP Videos"
                                    else -> type
                                }
                                val itemKey = "$requestedBatch:$requestedSubject:$requestedChapter:${item.id}"
                                val sourceItem = item
                                startDownload(item.title, category, video, itemKey) {
                                    if (video) {
                                        if (requestedSubject.isBlank() || requestedChapter.isBlank()) {
                                            throw IllegalStateException("Lesson selection changed before download started")
                                        }
                                        val detailPath = "/batch/" + requestedBatch + "/subject/" + enc(requestedSubject) +
                                            "/chapter/" + enc(requestedChapter) + "/content/" + enc(sourceItem.id)
                                        findStreamUrl(api.get(detailPath))
                                    } else sourceItem.raw.optString("baseUrl").takeIf { it.startsWith("http", true) }
                                }
                            },
                            onSelect = { item: StudyItem ->
                                if (type == "videos" || type == "DppVideos") {
                                    playLecture(contents.indexOfFirst { it.id == item.id })
                                } else {
                                    val category = when (type) {
                                        "notes" -> "Notes"
                                        "DppNotes" -> "DPP"
                                        else -> type
                                    }
                                    val cleanTitle = item.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
                                    val itemKey = "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${item.id}"
                                    val localCopy = downloadRecords.firstOrNull { record ->
                                        record.category == category && (record.itemKey == itemKey ||
                                            (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(cleanTitle, ignoreCase = true))) && record.mime == "application/pdf"
                                    }
                                    if (localCopy != null) {
                                        // Open the saved PDF URI; no API/CDN request is made.
                                        openLocalDocument(context, Uri.parse(localCopy.uri))
                                    } else {
                                        val url = item.raw.optString("baseUrl").takeIf { it.startsWith("http", true) }
                                        if (url != null) openExternal(context, url) else error = "No document link found for this item."
                                    }
                                }
                            },
                            onRetry = { selectedChapter?.let { chapter -> loadContents(chapter) } }
                        )
                    }
                    "player" -> VideoScreen(
                        currentTitle,
                        currentVideo,
                        playbackKey = contents.getOrNull(currentItemIndex)?.id ?: currentVideo,
                        hasPrevious = currentItemIndex >= 0 && currentItemIndex < contents.lastIndex,
                        hasNext = currentItemIndex > 0,
                        onPrevious = { playLecture(currentItemIndex + 1) },
                        onNext = { playLecture(currentItemIndex - 1) },
                        onBack = { screen = "contents" },
                        onRefreshStream = {
                            val item = contents.getOrNull(currentItemIndex)
                            val subject = selectedSubject
                            val chapter = selectedChapter
                            if (item != null && subject != null && chapter != null) {
                                scope.launch {
                                    try {
                                        val detailPath = "/batch/" + api.batchId + "/subject/" + enc(subject.id) +
                                            "/chapter/" + enc(chapter.id) + "/content/" + enc(item.id)
                                        val refreshed = api.get(detailPath, forceNetwork = true)
                                        val freshUrl = findStreamUrl(refreshed)
                                        if (!freshUrl.isNullOrBlank() && freshUrl != currentVideo) {
                                            currentVideo = freshUrl
                                        } else if (!freshUrl.isNullOrBlank()) {
                                            error = "The API returned the same video URL. It may be unavailable at the source."
                                        } else {
                                            error = "Could not refresh this lecture's video URL."
                                        }
                                    } catch (e: Exception) {
                                        error = e.message ?: "Could not refresh the video URL. Check your internet and API key."
                                        promptForFreshKeyIfMissing()
                                    }
                                }
                            }
                        },
                        resources = lectureResources,
                        resourcesLoading = resourcesLoading,
                        onOpenResource = { resource -> openLectureResource(resource) },
                        downloadRecords = downloadRecords,
                        resourceItemKey = { resource -> "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${resource.item.id}" },
                        activeResourceDownloadKey = if (downloadState.active) downloadState.itemKey else pendingDownloadKey,
                        activeResourceDownloadCategory = if (downloadState.active) downloadState.category else pendingDownloadCategory,
                        resourceDownloadPercent = if (downloadState.active && downloadState.total > 0L) ((downloadState.bytes * 100L) / downloadState.total).toInt().coerceIn(0, 100) else 0,
                        downloadQueueItems = downloadState.queueItems,
                        downloadingResourceKeys = pendingDownloadKeys + downloadState.queueItems.map { it.itemKey }.filter { it.isNotBlank() }.toSet(),
                        onDownloadResource = { resource ->
                            val category = if (resource.isDpp) "DPP" else "Notes"
                            val itemKey = "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${resource.item.id}"
                            startDownload(resource.item.title, category, false, itemKey) {
                                resource.item.raw.optString("baseUrl").takeIf { it.startsWith("http", true) }
                            }
                        },
                        isDownloaded = downloadRecords.any { record ->
                            record.category == (if (type == "DppVideos") "DPP Videos" else "Lectures") &&
                                (record.uri == currentVideo ||
                                    (currentItemIndex >= 0 && record.itemKey == "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${contents.getOrNull(currentItemIndex)?.id}") ||
                                    (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(currentTitle.replace(Regex("[\\\\/:*?\\\"<>|]"), "_").trim(), true)))
                        },
                        downloadPercent = downloadState.queueItems.firstOrNull {
                            it.itemKey == "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${contents.getOrNull(currentItemIndex)?.id}" &&
                                it.category == (if (type == "DppVideos") "DPP Videos" else "Lectures") &&
                                it.active && it.total > 0L
                        }?.let { ((it.bytes * 100L) / it.total).toInt().coerceIn(0, 99) } ?: 0,
                        isDownloading = downloadState.queueItems.any {
                            it.itemKey == "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${contents.getOrNull(currentItemIndex)?.id}" &&
                                it.category == (if (type == "DppVideos") "DPP Videos" else "Lectures")
                        } || (pendingDownloadKey == "${api.batchId}:${selectedSubject?.id}:${selectedChapter?.id}:${contents.getOrNull(currentItemIndex)?.id}"),
                        onDownload = {
                            // Keep the source fixed even if navigation changes the selected video.
                            val sourceUrl = currentVideo
                            val title = currentTitle
                            val requestedBatch = api.batchId
                            val requestedSubject = selectedSubject?.id.orEmpty()
                            val requestedChapter = selectedChapter?.id.orEmpty()
                            val requestedItem = contents.getOrNull(currentItemIndex)?.id.orEmpty()
                            val category = if (type == "DppVideos") "DPP Videos" else "Lectures"
                            val itemKey = "$requestedBatch:$requestedSubject:$requestedChapter:$requestedItem"
                            startDownload(title, category, true, itemKey) { sourceUrl }
                        }
                    )
                    "download_center" -> DownloadCenterScreen(
                        queueItems = downloadState.queueItems,
                        runningCount = downloadState.runningCount,
                        queuedCount = downloadState.queuedCount,
                        maxParallel = downloadState.maxParallel,
                        onSetMaxParallel = { DownloadService.setParallelLimit(context, it) },
                        onPause = { DownloadService.pauseItem(context, it) },
                        onResume = { DownloadService.resumeItem(context, it) },
                        onCancelItem = { DownloadService.cancelItem(context, it) },
                        onCancelItems = { ids -> ids.forEach { DownloadService.cancelItem(context, it) } },
                        onMove = { id, direction -> DownloadService.moveQueued(context, id, direction) },
                        onRemove = { DownloadService.removeQueued(context, it) },
                        onCancelAll = { DownloadService.cancel(context) },
                        onClearQueue = { DownloadService.clearQueue(context) }
                    )
                    "downloads" -> DownloadGallery(
                        records = downloadRecords,
                        status = if (downloadState.active) "${downloadState.status} · ${downloadState.runningCount} active · ${downloadState.queuedCount} queued" else downloadState.status,
                        active = downloadState.active,
                        paused = downloadState.paused,
                        bytes = downloadState.bytes,
                        total = downloadState.total,
                        speed = downloadState.speed,
                        queueItems = downloadState.queueItems,
                        onPauseItem = { DownloadService.pauseItem(context, it) },
                        onResumeItem = { DownloadService.resumeItem(context, it) },
                        onTogglePause = { },
                        onCancel = { DownloadService.cancel(context) },
                        onOpen = { record ->
                            if (record.mime.startsWith("video")) {
                                currentVideo = record.uri
                                currentTitle = record.name.substringBeforeLast('.')
                                currentItemIndex = -1
                                screen = "player"
                            } else {
                                openLocalDocument(context, Uri.parse(record.uri))
                            }
                        },
                        onDelete = { selectedRecords ->
                            selectedRecords.forEach { DownloadRepository.delete(context, it) }
                            downloadRecords = DownloadRepository.list(context)
                            Toast.makeText(context, "\${selectedRecords.size} download(s) deleted", Toast.LENGTH_SHORT).show()
                        },
                        onRefresh = { downloadRecords = DownloadRepository.list(context) }
                    )
                    "pdf" -> openedPdfUri?.let { uri ->
                        PdfViewerScreen(uri, openedPdfTitle) {
                            screen = "downloads"
                            downloadRecords = DownloadRepository.list(context)
                        }
                    }
                    "notifications" -> Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("App update", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (latestUpdateVersion > 0L) "Please update Mine Study to the latest version."
                            else "You're using the latest version.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (latestUpdateVersion > 0L) {
                            Button(onClick = { screen = "settings" }, modifier = Modifier.fillMaxWidth()) {
                                Text("Update now")
                            }
                        }
                    }
                    "cache_manager" -> CacheManagerScreen(
                        batches = savedBatchInfo.values.toList(),
                        onBack = { screen = "home" },
                        onImportedBatch = { imported ->
                            saveBatchInfo(imported)
                            Toast.makeText(context, imported.name + " added to My batches", Toast.LENGTH_SHORT).show()
                        },
                        syncActive = cacheSyncActive,
                        syncBatchId = cacheSyncBatchId,
                        syncMessage = cacheSyncMessage,
                        syncCompleted = cacheSyncCompleted,
                        syncTotal = cacheSyncTotal
                    )
                    "settings" -> UpdateSettingsScreen(
                        apiKey = apiKey,
                        keyStatus = keyStatus,
                        hasApiKey = api.apiKey.isNotBlank(),
                        onApiKeyChange = { value ->
                            apiKey = value
                            keyStatus = ""
                            api.batchId = batch
                        },
                        onGenerateApiKey = {
                            scope.launch {
                                keyStatus = "Generating key link..."
                                try {
                                    keyLink = api.generateKeyLink()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Mine Study key link", keyLink))
                                    keyStatus = "Link copied. Get your key and paste it above."
                                    openExternal(context, keyLink)
                                } catch (e: Exception) {
                                    keyStatus = "Could not generate key. Check your connection."
                                }
                            }
                        }
                    )
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { if (api.apiKey.isNotBlank()) showSettings = false },
            modifier = Modifier.padding(horizontal = 8.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFF141A26),
            tonalElevation = 0.dp,
            title = {
                Text("Connect API", fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { value ->
                            apiKey = value
                            keyStatus = ""
                            api.batchId = batch
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFB5A9FF),
                            focusedBorderColor = Color(0xFF9B8CFF),
                            unfocusedBorderColor = Color(0xFF343D50),
                            focusedContainerColor = Color(0xFF101521),
                            unfocusedContainerColor = Color(0xFF101521)
                        ),
                        placeholder = { Text("Paste API key", style = MaterialTheme.typography.labelSmall) }
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                keyStatus = "Generating key link..."
                                try {
                                    keyLink = api.generateKeyLink()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Mine Study key link", keyLink))
                                    keyStatus = "Link copied. Get your key and paste it above."
                                    openExternal(context, keyLink)
                                } catch (e: Exception) {
                                    keyStatus = "Could not generate key. Check your connection."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(38.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Key, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Generate", style = MaterialTheme.typography.labelMedium)
                    }
                    if (keyStatus.isNotBlank()) {
                        Text(
                            keyStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (keyStatus == "Verified") Color(0xFF71D6C5) else Color(0xFF9AA5BA)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        downloadRecords = DownloadRepository.list(context)
                        showSettings = false
                        screen = "downloads"
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Offline? Open Downloads", style = MaterialTheme.typography.labelMedium)
                }
            }
        )
    }
}

@Composable
private fun StudyItemSkeleton(showThumbnail: Boolean) {
    val shimmer = Color(0xFF293246)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            if (showThumbnail) {
                Box(Modifier.width(112.dp).aspectRatio(1.7f).clip(RoundedCornerShape(10.dp)).background(shimmer))
            } else {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(shimmer))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth(0.88f).height(13.dp).clip(RoundedCornerShape(8.dp)).background(shimmer))
                Box(Modifier.fillMaxWidth(0.58f).height(10.dp).clip(RoundedCornerShape(8.dp)).background(shimmer.copy(alpha = 0.72f)))
                if (showThumbnail) Box(Modifier.fillMaxWidth(0.34f).height(9.dp).clip(RoundedCornerShape(8.dp)).background(shimmer.copy(alpha = 0.55f)))
            }
            if (showThumbnail) Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(shimmer.copy(alpha = 0.7f)))
        }
    }
}

@Composable
private fun ItemList(
    heading: String, items: List<StudyItem>, busy: Boolean, error: String,
    actionLabel: String = "Open",
    showThumbnails: Boolean = false,
    downloadCategory: String = "",
    downloadRecords: List<DownloadRecord> = emptyList(),
    activeDownloadTitle: String = "",
    activeDownloadCategory: String = "",
    activeDownloadKey: String = "",
    downloadItemKey: (StudyItem) -> String = { it.id },
    activeDownloadPercent: Int = 0,
    downloadingKeys: Set<String> = emptySet(),
    downloadQueueItems: List<DownloadQueueEntry> = emptyList(),
    onDownload: ((StudyItem) -> Unit)? = null,
    showSubjectStars: Boolean = false,
    starredSubjectIds: Set<String> = emptySet(),
    onToggleStar: (StudyItem) -> Unit = {},
    currentBatchId: String = "",
    subjectSyncActive: Boolean = false,
    subjectSyncId: String = "",
    subjectSyncBatchId: String = "",
    subjectSyncMessage: String = "",
    subjectSyncCompleted: Int = 0,
    subjectSyncTotal: Int = 0,
    onSubjectResync: ((StudyItem) -> Unit)? = null,
    onSelect: (StudyItem) -> Unit, onRetry: () -> Unit
) {
    var searchQuery by remember(heading) { mutableStateOf("") }
    val itemContext = LocalContext.current
    val searchable = heading == "Chapters" || showThumbnails
    val visibleItems = remember(items, searchQuery, starredSubjectIds, showSubjectStars) {
        val filtered = if (searchQuery.isBlank()) items else items.filter {
            it.title.contains(searchQuery.trim(), ignoreCase = true)
        }
        if (showSubjectStars) filtered.sortedByDescending { it.id in starredSubjectIds } else filtered
    }
    // Index download state once per update instead of scanning the full list per row.
    val downloadedKeys = remember(downloadRecords, downloadCategory) {
        downloadRecords.asSequence().filter { it.category == downloadCategory && it.itemKey.isNotBlank() }
            .map { it.itemKey }.toSet()
    }
    val downloadedNames = remember(downloadRecords, downloadCategory) {
        downloadRecords.asSequence().filter { it.category == downloadCategory && it.itemKey.isBlank() }
            .map { it.name.substringBeforeLast('.').lowercase() }.toSet()
    }
    val queueByKey = remember(downloadQueueItems, downloadCategory) {
        downloadQueueItems.asSequence().filter { it.category == downloadCategory && it.itemKey.isNotBlank() }
            .associateBy { it.itemKey }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(heading, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (searchable) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                placeholder = { Text(if (showThumbnails) "Search lectures…" else "Search chapters…") },
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF101521), unfocusedContainerColor = Color(0xFF101521),
                    focusedBorderColor = Color(0xFF9B8CFF), unfocusedBorderColor = Color(0xFF343D50)
                )
            )
        }
        if (busy && visibleItems.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(4) { StudyItemSkeleton(showThumbnails) }
            }
        } else if (!busy && visibleItems.isEmpty() && error.isBlank()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Default.MenuBook, null, tint = Color(0xFF858B98), modifier = Modifier.size(27.dp))
                Text(
                    if (searchQuery.isNotBlank()) "No matches for “$searchQuery”" else "Nothing here yet",
                    color = Color(0xFFB8C1D1),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    if (searchQuery.isNotBlank()) "Try another search." else "Check your connection and try again.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = { if (searchQuery.isNotBlank()) searchQuery = "" else onRetry() }) {
                    Text(if (searchQuery.isNotBlank()) "Clear search" else "Retry")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(visibleItems, key = { it.id }, contentType = { if (showThumbnails) "lecture-row" else "study-row" }) { item ->
                    val thumbnail = item.raw.optString("image").takeIf { showThumbnails && it.startsWith("http", true) }
                    val cleanTitle = item.title.replace(Regex("[\\\\/:*?\\\"<>|]"), "_").trim()
                    val itemKey = downloadItemKey(item)
                    val downloaded = itemKey in downloadedKeys || cleanTitle.lowercase() in downloadedNames
                    val queueEntry = queueByKey[itemKey]
                    val downloading = itemKey in downloadingKeys || (activeDownloadKey == itemKey && activeDownloadCategory == downloadCategory)
                    val itemPercent = queueEntry?.takeIf { it.total > 0L }?.let {
                        ((it.bytes * 100L) / it.total).toInt().coerceIn(0, 99)
                    } ?: if (activeDownloadKey == itemKey && activeDownloadCategory == downloadCategory) activeDownloadPercent else 0
                    val pulseTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "download-pulse")
                    val downloadPulse by pulseTransition.animateFloat(
                        initialValue = 0.88f,
                        targetValue = 1.12f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(650),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ),
                        label = "download-pulse"
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth().animateContentSize().clickable { onSelect(item) },
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF171D2A))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (showThumbnails) {
                                Box(
                                    Modifier.width(112.dp).aspectRatio(1.7f).clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF292641)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumbnail != null) {
                                        AsyncImage(
                                            model = thumbnail,
                                            contentDescription = item.title,                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(if (actionLabel == "Open PDF") Icons.Default.MenuBook else Icons.Default.PlayArrow, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(27.dp))
                                    }
                                }
                            } else {
                                Box(
                                    Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF292641)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (showSubjectStars) Icons.Default.MenuBook else Icons.Default.ArrowForward,
                                        null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    item.title,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = if (showThumbnails) 2 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.subtitle.isNotBlank()) {
                                    Text(item.subtitle, color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (showThumbnails) {
                                    Text(
                                        if (downloaded) "Downloaded" else if (downloading) {
                                            if (queueEntry?.active == false) "In queue" else "Downloading · $itemPercent%"
                                        } else actionLabel,
                                        color = when {
                                            downloaded -> Color(0xFF71D6C5)
                                            downloading -> Color(0xFFB5A9FF)
                                            else -> Color(0xFF9AA5BA)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (showSubjectStars) {
                                val isStarred = item.id in starredSubjectIds
                                IconButton(onClick = { onToggleStar(item) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = if (isStarred) "Remove from important subjects" else "Mark subject important",
                                        tint = if (isStarred) Color(0xFFFFC857) else Color(0xFF858B98),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else if (onDownload != null) {
                                IconButton(
                                    onClick = { if (!downloaded && !downloading) onDownload(item) },
                                    enabled = !downloaded && !downloading,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    when {
                                        downloading -> Box(contentAlignment = Alignment.Center, modifier = Modifier.size(29.dp)) {
                                            CircularProgressIndicator(Modifier.size(25.dp).graphicsLayer { scaleX = if (downloading) downloadPulse else 1f; scaleY = if (downloading) downloadPulse else 1f }, strokeWidth = 2.dp, color = Color(0xFFB5A9FF))
                                            Text(if (queueEntry?.active == false) "Q" else "$itemPercent%", fontSize = 7.sp, color = Color.White)
                                        }
                                        downloaded -> Icon(Icons.Default.CheckCircle, "Downloaded", tint = Color(0xFF38C879), modifier = Modifier.size(22.dp))
                                        else -> Icon(Icons.Default.Download, "Download", tint = Color(0xFF858B98), modifier = Modifier.size(22.dp))
                                    }
                                }
                            } else {
                                Icon(Icons.Default.ArrowForward, null, tint = Color(0xFF69758A), modifier = Modifier.size(17.dp))
                            }
                        }
                        if (showSubjectStars && onSubjectResync != null) {
                            val lastSync = itemContext.getSharedPreferences("mine_study", Context.MODE_PRIVATE)
                                .getLong("subject_last_updated_" + currentBatchId + "_" + item.id, 0L)
                            val isSyncingThis = subjectSyncActive && subjectSyncId == item.id && subjectSyncBatchId == currentBatchId
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        if (lastSync > 0L) "Last sync: " + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastSync)) else "Last sync: Never",
                                        color = Color(0xFF9AA5BA), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSyncingThis) {
                                        val percent = if (subjectSyncTotal > 0) (subjectSyncCompleted * 100 / subjectSyncTotal).coerceIn(0, 100) else 0
                                        LinearProgressIndicator(
                                            progress = { if (subjectSyncTotal > 0) (subjectSyncCompleted.toFloat() / subjectSyncTotal).coerceIn(0f, 1f) else 0f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("$percent% • " + subjectSyncMessage, color = Color(0xFFB5A9FF), style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onSubjectResync(item) },
                                    enabled = !subjectSyncActive,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    if (isSyncingThis) {
                                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(5.dp))
                                        Text(if (subjectSyncTotal > 0) ((subjectSyncCompleted * 100 / subjectSyncTotal).coerceIn(0, 100)).toString() + "%" else "…", style = MaterialTheme.typography.labelSmall)
                                    } else {
                                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resync", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        }
                    }
                }
                if (busy) item { StudyItemSkeleton(showThumbnails) }
            }
        }
    }
}

@Composable
private fun DownloadStatusPanel(
    status: String,
    active: Boolean,
    paused: Boolean,
    bytes: Long,
    total: Long,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth()
            .background(Color(0xDD151925), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(status, modifier = Modifier.weight(1f), color = if (status.startsWith("Download failed")) Color(0xFFFF8A8A) else Color(0xFF71D6C5), style = MaterialTheme.typography.bodySmall, maxLines = 2)
            if (active) {
                TextButton(onClick = onTogglePause) { Text(if (paused) "Resume" else "Pause") }
                TextButton(onClick = onCancel) { Text("Cancel", color = Color(0xFFFF8A8A)) }
            }
        }
        if (active) {
            if (total > 0L) {
                val fraction = (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = fraction, modifier = Modifier.fillMaxWidth())
                Text("${formatBytes(bytes)} / ${formatBytes(total)}  •  ${(fraction * 100).toInt()}%", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(formatBytes(bytes) + " downloaded", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoScreen(
    title: String,
    url: String,
    playbackKey: String,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onRefreshStream: () -> Unit = {},
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    downloadPercent: Int = 0,
    onDownload: () -> Unit,
    resources: List<LectureResource> = emptyList(),
    resourcesLoading: Boolean = false,
    onOpenResource: (LectureResource) -> Unit = {},
    onDownloadResource: (LectureResource) -> Unit = {},
    downloadRecords: List<DownloadRecord> = emptyList(),
    resourceItemKey: (LectureResource) -> String = { it.item.id },
    activeResourceDownloadKey: String = "",
    activeResourceDownloadCategory: String = "",
    resourceDownloadPercent: Int = 0,
    downloadQueueItems: List<DownloadQueueEntry> = emptyList(),
    downloadingResourceKeys: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val playbackPrefs = remember { context.getSharedPreferences("mine_study_playback", Context.MODE_PRIVATE) }
    val savedPositionKey = remember(playbackKey) { "position_$playbackKey" }
    var fullScreen by remember { mutableStateOf(false) }
    var showResources by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var showUnlockButton by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var speedDialog by remember { mutableStateOf(false) }
    var speedText by remember { mutableStateOf("1.25") }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isPlaying by remember { mutableStateOf(true) }
    var streamRefreshAttempted by remember(url, playbackKey) { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var bufferingVisible by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf("") }
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var volumePanel by remember { mutableStateOf(false) }
    var previousVolume by remember { mutableIntStateOf(volume.coerceAtLeast(1)) }
    var gestureActive by remember { mutableStateOf(false) }
    var gestureLabel by remember { mutableStateOf("") }
    var gestureValue by remember { mutableStateOf("") }

    val originalWindowBrightness = remember { activity?.window?.attributes?.screenBrightness ?: -1f }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                val params = window.attributes
                params.screenBrightness = originalWindowBrightness
                window.attributes = params
            }
        }
    }

    val player = remember(url, playbackKey) {
        val mediaUri = Uri.parse(url)
        val sourceFactory = if (mediaUri.scheme == "content" || mediaUri.scheme == "file") {
            DefaultDataSource.Factory(context)
        } else {
            ChunkQueryDataSourceFactory()
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(12_000, 50_000, 1_000, 2_500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(sourceFactory))
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build().apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(player) {
        val listener = object : com.google.android.exoplayer2.Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == com.google.android.exoplayer2.Player.STATE_BUFFERING
                if (buffering) showControls = true
                if (state == com.google.android.exoplayer2.Player.STATE_ENDED && hasNext) onNext()
            }
            override fun onPlayerError(error: com.google.android.exoplayer2.PlaybackException) {
                playerError = "Video source failed. Trying to refresh the lecture link…"
                showControls = true
                if (!streamRefreshAttempted) {
                    streamRefreshAttempted = true
                    onRefreshStream()
                } else {
                    playerError = error.message ?: "Playback failed"
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            if (player.playbackState == com.google.android.exoplayer2.Player.STATE_ENDED) playbackPrefs.edit().remove(savedPositionKey).apply()
            else if (player.currentPosition > 0L) playbackPrefs.edit().putLong(savedPositionKey, player.currentPosition).apply()
            player.release()
        }
    }

    LaunchedEffect(player, savedPositionKey) {
        while (player.playbackState == com.google.android.exoplayer2.Player.STATE_IDLE || player.playbackState == com.google.android.exoplayer2.Player.STATE_BUFFERING) delay(150)
        if (player.playbackState == com.google.android.exoplayer2.Player.STATE_READY) {
            val saved = playbackPrefs.getLong(savedPositionKey, 0L)
            val duration = player.duration
            if (saved > 5_000L && (duration <= 0L || duration == com.google.android.exoplayer2.C.TIME_UNSET || saved < duration - 5_000L)) player.seekTo(saved)
        }
        while (true) {
            delay(1_000)
            if (player.playbackState == com.google.android.exoplayer2.Player.STATE_ENDED) playbackPrefs.edit().remove(savedPositionKey).apply()
            else if (!isScrubbing && player.playbackState == com.google.android.exoplayer2.Player.STATE_READY && player.currentPosition > 0L) playbackPrefs.edit().putLong(savedPositionKey, player.currentPosition).apply()
            if (!isScrubbing) positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.takeIf { it > 0L && it != com.google.android.exoplayer2.C.TIME_UNSET } ?: 0L
            isPlaying = player.isPlaying
            buffering = player.playbackState == com.google.android.exoplayer2.Player.STATE_BUFFERING
        }
    }

    LaunchedEffect(buffering) {
        bufferingVisible = buffering
    }

    LaunchedEffect(gestureActive, gestureLabel, gestureValue) {
        if (gestureActive && gestureLabel == "Speed") {
            delay(900)
            gestureActive = false
        }
    }

    DisposableEffect(fullScreen) {
        val window = activity?.window
        if (fullScreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            if (window != null) WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            if (window != null) WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(controlsLocked, showUnlockButton) {
        if (controlsLocked && showUnlockButton) {
            delay(2500)
            showUnlockButton = false
        }
    }

    LaunchedEffect(showControls, speedMenu, speedDialog, isScrubbing, fullScreen, buffering) {
        if (showControls && !buffering && !speedMenu && !speedDialog && !isScrubbing && !controlsLocked) {
            delay(4500)
            showControls = false
        }
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.25f, 4f)
        player.setPlaybackSpeed(playbackSpeed)
        speedMenu = false
    }

    @Composable
    fun SpeedPicker() {
        Box {
            TextButton(onClick = { speedMenu = true }, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp), modifier = Modifier.height(34.dp)) {
                Text("${playbackSpeed}×", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }, modifier = Modifier.background(Color(0xFF171C28))) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f, 3.5f, 4f).forEach { speed ->
                    DropdownMenuItem(
                        text = {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${speed}×", color = Color.White)
                                if (speed == playbackSpeed) Text("✓", color = Color(0xFF9B8CFF))
                            }
                        },
                        onClick = { setSpeed(speed) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
                HorizontalDivider(color = Color(0xFF303747))
                DropdownMenuItem(
                    text = { Text("Custom speed…", color = Color(0xFFC5B9FF)) },
                    onClick = {
                        speedText = playbackSpeed.toString()
                        speedMenu = false
                        speedDialog = true
                    }
                )
            }
        }
    }

    @Composable
    fun SeekBar(compact: Boolean = false) {
        Canvas(
            Modifier.fillMaxWidth().height(if (compact) 22.dp else 26.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { point ->
                        if (durationMs > 0L) {
                            positionMs = ((point.x / size.width).coerceIn(0f, 1f) * durationMs).toLong()
                            player.seekTo(positionMs)
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragStart = { isScrubbing = true },
                        onDragEnd = { player.seekTo(positionMs); isScrubbing = false },
                        onDragCancel = { isScrubbing = false },
                        onDrag = { change, _ ->
                            if (durationMs > 0L) {
                                positionMs = ((change.position.x / size.width).coerceIn(0f, 1f) * durationMs).toLong()
                                change.consume()
                            }
                        }
                    )
                }
        ) {
            val centerY = size.height / 2f
            val fraction = if (durationMs > 0L) positionMs.coerceIn(0L, durationMs).toFloat() / durationMs else 0f
            val endX = size.width * fraction
            drawLine(Color.White.copy(alpha = 0.42f), Offset(0f, centerY), Offset(size.width, centerY), 3.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color(0xFFFF0033), Offset(0f, centerY), Offset(endX, centerY), 3.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color(0xFFFF0033), 5.dp.toPx(), Offset(endX.coerceIn(5.dp.toPx(), (size.width - 5.dp.toPx()).coerceAtLeast(5.dp.toPx())), centerY))
        }
    }

    @Composable
    fun PlayerOverlay(landscape: Boolean, fullScreenMode: Boolean = landscape) {
        val iconSize = if (landscape) 28.dp else 23.dp
        Column(
            Modifier.fillMaxSize()
                .background(Color(0x66000000))
                .padding(horizontal = if (landscape) 24.dp else 10.dp, vertical = if (landscape) 14.dp else 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (fullScreenMode) fullScreen = false else onBack() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
                }
                Text(title, color = Color.White, maxLines = 1, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (fullScreenMode) {
                    TextButton(onClick = { showResources = true }, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("Resources", color = Color.White, fontSize = 12.sp)
                    }
                    IconButton(onClick = onDownload, enabled = !isDownloaded && !isDownloading, modifier = Modifier.size(38.dp)) {
                        when {
                            isDownloading -> Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White)
                                Text("$downloadPercent%", color = Color.White, fontSize = 9.sp)
                            }
                            isDownloaded -> Icon(Icons.Default.CheckCircle, "Downloaded", tint = Color(0xFF38C879))
                            else -> Icon(Icons.Default.Download, "Download", tint = Color(0xFFB8BEC9))
                        }
                    }
                }
                SpeedPicker()
                IconButton(onClick = {
                    controlsLocked = true
                    showUnlockButton = false
                    showControls = false
                }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Lock, "Lock controls", tint = Color.White)
                }
                if (landscape) {
                    IconButton(onClick = { fullScreen = false }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.FullscreenExit, "Exit fullscreen", tint = Color.White)
                    }
                }
            }

            if (landscape) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Default.Replay10, "Back 10 seconds", tint = Color.White, modifier = Modifier.size(iconSize))
                    }
                    Spacer(Modifier.width(22.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (buffering && playerError.isBlank()) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp, color = Color.White)
                        } else FilledIconButton(
                            onClick = {
                                if (player.isPlaying) player.pause()
                                else if (player.playbackState == com.google.android.exoplayer2.Player.STATE_ENDED) { player.seekTo(0L); player.play() }
                                else player.play()
                            },
                            modifier = Modifier.size(50.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(Modifier.width(22.dp))
                    IconButton(onClick = { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE)) }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.Forward10, "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(iconSize))
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Replay10, "Back 10 seconds", tint = Color.White, modifier = Modifier.size(iconSize))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (buffering && playerError.isBlank()) {
                            CircularProgressIndicator(Modifier.size(25.dp), strokeWidth = 2.5.dp, color = Color.White)
                        } else FilledIconButton(
                            onClick = {
                                if (player.isPlaying) player.pause()
                                else if (player.playbackState == com.google.android.exoplayer2.Player.STATE_ENDED) { player.seekTo(0L); player.play() }
                                else player.play()
                            },
                            modifier = Modifier.size(42.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    IconButton(onClick = { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE)) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Forward10, "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(iconSize))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SeekBar(compact = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(formatTime(positionMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Text("/", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (showRemainingTime) "-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}" else formatTime(durationMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { showRemainingTime = !showRemainingTime }.padding(horizontal = 3.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            if (volume > 0) {
                                previousVolume = volume
                                volume = 0
                            } else {
                                volume = previousVolume.coerceIn(1, maxVolume)
                            }
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                            volumePanel = true
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(Modifier.size(19.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                when { volume == 0 -> Icons.Default.VolumeMute; volume < maxVolume / 2 -> Icons.Default.VolumeDown; else -> Icons.Default.VolumeUp },
                                if (volume == 0) "Unmute" else "Mute", tint = Color.White, modifier = Modifier.fillMaxSize()
                            )
                            if (volume == 0) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawLine(Color.White, Offset(size.width * 0.12f, size.height * 0.12f), Offset(size.width * 0.88f, size.height * 0.88f), 2.2.dp.toPx(), cap = StrokeCap.Round)
                                }
                            }
                        }
                    }
                    if (volumePanel) {
                        Canvas(
                            Modifier.width(92.dp).height(20.dp)
                                .pointerInput(maxVolume) {
                                    detectTapGestures { point ->
                                        volume = ((point.x / size.width).coerceIn(0f, 1f) * maxVolume).toInt()
                                        if (volume > 0) previousVolume = volume
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                                    }
                                }
                                .pointerInput(maxVolume) {
                                    detectDragGestures(
                                        onDragStart = { point ->
                                            volume = ((point.x / size.width).coerceIn(0f, 1f) * maxVolume).toInt()
                                            if (volume > 0) previousVolume = volume
                                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                                        },
                                        onDrag = { change, _ ->
                                            volume = ((change.position.x / size.width).coerceIn(0f, 1f) * maxVolume).toInt()
                                            if (volume > 0) previousVolume = volume
                                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                                            change.consume()
                                        }
                                    )
                                }
                        ) {
                            val centerY = size.height / 2f
                            val fraction = volume.toFloat() / maxVolume.toFloat()
                            val endX = size.width * fraction
                            drawLine(Color.White.copy(alpha = 0.32f), Offset(0f, centerY), Offset(size.width, centerY), 2.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(Color.White, Offset(0f, centerY), Offset(endX, centerY), 2.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(Color.White, 4.dp.toPx(), Offset(endX.coerceIn(4.dp.toPx(), size.width - 4.dp.toPx()), centerY))
                        }
                    }
                }
            }
        }
    }

    if (speedDialog) {
        AlertDialog(
            onDismissRequest = { speedDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color(0xFF171C28),
            title = { Text("Playback speed", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Fine-tune from 0.25× to 4×", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val value = speedText.toFloatOrNull() ?: playbackSpeed
                                speedText = "%.2f".format(java.util.Locale.US, (value - 0.05f).coerceAtLeast(0.25f)).trimEnd('0').trimEnd('.')
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.sizeIn(minWidth = 44.dp)
                        ) { Text("−", fontSize = 20.sp) }
                        OutlinedTextField(
                            value = speedText,
                            onValueChange = { speedText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.titleMedium,
                            label = { Text("Speed ×") }
                        )
                        OutlinedButton(
                            onClick = {
                                val value = speedText.toFloatOrNull() ?: playbackSpeed
                                speedText = "%.2f".format(java.util.Locale.US, (value + 0.05f).coerceAtMost(4f)).trimEnd('0').trimEnd('.')
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.sizeIn(minWidth = 44.dp)
                        ) { Text("+", fontSize = 20.sp) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    speedText.toFloatOrNull()?.takeIf { it in 0.25f..4f }?.let { setSpeed(it); speedDialog = false }
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { speedDialog = false }) { Text("Cancel") } }
        )
    }

    if (fullScreen) {
        Box(Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(player, controlsLocked, maxVolume) {
                        var activeSide = ""
                        var volumeLevel = 0f
                        var brightnessLevel = 0f
                        detectVerticalDragGestures(
                            onDragStart = { point ->
                                if (!controlsLocked) {
                                    activeSide = if (point.x < size.width / 2f) "volume" else "brightness"
                                    volumeLevel = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                                    val current = activity?.window?.attributes?.screenBrightness ?: -1f
                                    brightnessLevel = if (current >= 0f) current else
                                        android.provider.Settings.System.getInt(context.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
                                    gestureLabel = if (activeSide == "brightness") "Brightness" else "Volume"
                                    gestureValue = if (activeSide == "brightness") "${(brightnessLevel * 100).toInt()}%" else "${(volumeLevel / maxVolume * 100).toInt()}%"
                                    gestureActive = true
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (!controlsLocked && activeSide.isNotEmpty()) {
                                    change.consume()
                                    if (activeSide == "brightness") {
                                        brightnessLevel = (brightnessLevel - dragAmount / size.height).coerceIn(0.02f, 1f)
                                        activity?.window?.let { window ->
                                            val params = window.attributes
                                            params.screenBrightness = brightnessLevel
                                            window.attributes = params
                                        }
                                        gestureValue = "${(brightnessLevel * 100).toInt()}%"
                                    } else {
                                        volumeLevel = (volumeLevel - dragAmount / size.height * maxVolume * 2f).coerceIn(0f, maxVolume.toFloat())
                                        val newVolume = volumeLevel.toInt().coerceIn(0, maxVolume)
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
                                        volume = newVolume
                                        if (newVolume > 0) previousVolume = newVolume
                                        gestureValue = "${(newVolume.toFloat() / maxVolume * 100).toInt()}%"
                                    }
                                    gestureActive = true
                                }
                            },
                            onDragEnd = { activeSide = ""; gestureActive = false },
                            onDragCancel = { activeSide = ""; gestureActive = false }
                        )
                    }
            .pointerInput(player, controlsLocked) {
                            var swipeSpeed = playbackSpeed
                            detectHorizontalDragGestures(
                                onDragStart = { swipeSpeed = playbackSpeed },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (!controlsLocked) {
                                        change.consume()
                                        // A 50 px horizontal movement changes speed by about 0.10x.
                                        swipeSpeed = (swipeSpeed + dragAmount * 0.002f).coerceIn(0.25f, 4f)
                                        setSpeed(swipeSpeed)
                                        gestureLabel = "Speed"
                                        gestureValue = String.format(java.util.Locale.US, "%.2f×", swipeSpeed)
                                        gestureActive = true
                                    }
                                }
                            )
                        }.pointerInput(player, controlsLocked) {
            detectTapGestures(
                onTap = {
                    if (controlsLocked) showUnlockButton = true
                    else showControls = !showControls
                },
                onDoubleTap = { offset ->
                    if (!controlsLocked) {
                        val delta = if (offset.x < size.width / 2f) -10_000L else 10_000L
                        val end = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                        player.seekTo((player.currentPosition + delta).coerceIn(0L, end))
                        showControls = true
                    }
                }
            )
        }) {
            AndroidView(
                factory = { PlayerView(it).apply { this.player = player; useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER); keepScreenOn = true } },
                update = { it.player = player },
                modifier = Modifier.fillMaxSize()
            )
            if (gestureActive && !controlsLocked) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color(0xCC10131B), RoundedCornerShape(14.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        when (gestureLabel) {
                            "Brightness" -> Icons.Default.Brightness6
                            "Speed" -> Icons.Default.Settings
                            else -> if (volume == 0) Icons.Default.VolumeMute else Icons.Default.VolumeUp
                        },
                        contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp)
                    )
                    Text(gestureLabel, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Text(gestureValue, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            if (controlsLocked && showUnlockButton) {
                IconButton(onClick = { controlsLocked = false; showUnlockButton = false; showControls = true }, modifier = Modifier.align(Alignment.Center).size(52.dp).background(Color(0xAA000000), RoundedCornerShape(50))) {
                    Icon(Icons.Default.LockOpen, contentDescription = "Unlock controls", tint = Color.White)
                }
            } else if (!controlsLocked && showControls) PlayerOverlay(landscape = true, fullScreenMode = true)
            if (showResources) {
                Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { showResources = false }) {
                    Card(
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight().widthIn(min = 270.dp, max = 390.dp)
                            .fillMaxWidth(0.42f).clickable { },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111722)),
                        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Resources", modifier = Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { showResources = false }) { Icon(Icons.Default.ArrowBack, "Close resources", tint = Color.White) }
                            }
                            ResourceSection(resources, resourcesLoading, onOpenResource, Modifier.weight(1f), onDownloadResource, downloadRecords, resourceItemKey, activeResourceDownloadKey, activeResourceDownloadCategory, resourceDownloadPercent, downloadQueueItems, downloadingResourceKeys)
                        }
                    }
                }
            }
            if (playerError.isNotBlank()) {
                TextButton(onClick = { playerError = ""; player.prepare(); player.play() }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Text("Retry", color = Color.White)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) { Icon(Icons.Default.ArrowBack, "Back to lessons") }
                Text("NOW PLAYING", color = Color(0xFF9B8CFF), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = { fullScreen = true }, modifier = Modifier.size(40.dp)) { Icon(Icons.Default.Fullscreen, "Fullscreen") }
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                    .pointerInput(player, controlsLocked, maxVolume) {
                        var activeSide = ""
                        var volumeLevel = 0f
                        var brightnessLevel = 0f
                        detectVerticalDragGestures(
                            onDragStart = { point ->
                                if (!controlsLocked) {
                                    activeSide = if (point.x < size.width / 2f) "brightness" else "volume"
                                    volumeLevel = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                                    val current = activity?.window?.attributes?.screenBrightness ?: -1f
                                    brightnessLevel = if (current >= 0f) current else
                                        android.provider.Settings.System.getInt(context.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
                                    gestureLabel = if (activeSide == "brightness") "Brightness" else "Volume"
                                    gestureValue = if (activeSide == "brightness") "${(brightnessLevel * 100).toInt()}%" else "${(volumeLevel / maxVolume * 100).toInt()}%"
                                    gestureActive = true
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (!controlsLocked && activeSide.isNotEmpty()) {
                                    change.consume()
                                    if (activeSide == "brightness") {
                                        brightnessLevel = (brightnessLevel - dragAmount / size.height).coerceIn(0.02f, 1f)
                                        activity?.window?.let { window ->
                                            val params = window.attributes
                                            params.screenBrightness = brightnessLevel
                                            window.attributes = params
                                        }
                                        gestureValue = "${(brightnessLevel * 100).toInt()}%"
                                    } else {
                                        volumeLevel = (volumeLevel - dragAmount / size.height * maxVolume * 2f).coerceIn(0f, maxVolume.toFloat())
                                        val newVolume = volumeLevel.toInt().coerceIn(0, maxVolume)
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
                                        volume = newVolume
                                        if (newVolume > 0) previousVolume = newVolume
                                        gestureValue = "${(newVolume.toFloat() / maxVolume * 100).toInt()}%"
                                    }
                                    gestureActive = true
                                }
                            },
                            onDragEnd = { activeSide = ""; gestureActive = false },
                            onDragCancel = { activeSide = ""; gestureActive = false }
                        )
                    }
                    .pointerInput(player, controlsLocked) {
                                    var swipeSpeed = playbackSpeed
                                    detectHorizontalDragGestures(
                                        onDragStart = { swipeSpeed = playbackSpeed },
                                        onHorizontalDrag = { change, dragAmount ->
                                            if (!controlsLocked) {
                                                change.consume()
                                                // A 50 px horizontal movement changes speed by about 0.10x.
                                                swipeSpeed = (swipeSpeed + dragAmount * 0.002f).coerceIn(0.25f, 4f)
                                                setSpeed(swipeSpeed)
                                                gestureLabel = "Speed"
                                                gestureValue = String.format(java.util.Locale.US, "%.2f×", swipeSpeed)
                                                gestureActive = true
                                            }
                                        }
                                    )
                                }.pointerInput(player, controlsLocked) {
                        detectTapGestures(
                            onTap = {
                    if (controlsLocked) showUnlockButton = true
                    else showControls = !showControls
                },
                            onDoubleTap = { offset ->
                                if (!controlsLocked) {
                                    val delta = if (offset.x < size.width / 2f) -10_000L else 10_000L
                                    val end = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                    player.seekTo((player.currentPosition + delta).coerceIn(0L, end))
                                    showControls = true
                                }
                            }
                        )
                    }
            ) {
                AndroidView(
                    factory = { PlayerView(it).apply { this.player = player; useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER); keepScreenOn = true } },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
                )
                if (gestureActive && !controlsLocked) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color(0xCC10131B), RoundedCornerShape(14.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        when (gestureLabel) {
                            "Brightness" -> Icons.Default.Brightness6
                            "Speed" -> Icons.Default.Settings
                            else -> if (volume == 0) Icons.Default.VolumeMute else Icons.Default.VolumeUp
                        },
                        contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp)
                    )
                    Text(gestureLabel, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Text(gestureValue, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            if (controlsLocked && showUnlockButton) {
                IconButton(onClick = { controlsLocked = false; showUnlockButton = false; showControls = true }, modifier = Modifier.align(Alignment.Center).size(48.dp).background(Color(0xAA000000), RoundedCornerShape(50))) {
                    Icon(Icons.Default.LockOpen, contentDescription = "Unlock controls", tint = Color.White)
                }
            } else if (!controlsLocked && showControls) PlayerOverlay(landscape = false)
                if (playerError.isNotBlank()) {
                    TextButton(onClick = { playerError = ""; player.prepare(); player.play() }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), maxLines = 2, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDownload, enabled = !isDownloaded && !isDownloading, modifier = Modifier.size(36.dp)) {
                    when {
                        isDownloading -> Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(23.dp), strokeWidth = 2.dp, color = Color(0xFFB5A9FF))
                            Text("$downloadPercent%", fontSize = 9.sp, color = Color.White)
                        }
                        isDownloaded -> Icon(Icons.Default.CheckCircle, "Downloaded", tint = Color(0xFF38C879), modifier = Modifier.size(23.dp))
                        else -> Icon(Icons.Default.Download, "Download", tint = Color(0xFF858B98), modifier = Modifier.size(23.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onPrevious, enabled = hasPrevious) { Icon(Icons.Default.SkipPrevious, null); Text("Previous") }
                TextButton(onClick = onNext, enabled = hasNext) { Text("Next"); Icon(Icons.Default.SkipNext, null) }
            }
            if (playerError.isNotBlank()) Text(playerError, color = Color(0xFFFF8A8A), style = MaterialTheme.typography.bodySmall)
            ResourceSection(resources, resourcesLoading, onOpenResource, modifier = Modifier.weight(1f), onDownload = onDownloadResource, downloadRecords = downloadRecords, itemKey = resourceItemKey, activeDownloadKey = activeResourceDownloadKey, activeDownloadCategory = activeResourceDownloadCategory, downloadPercent = resourceDownloadPercent, queueItems = downloadQueueItems, downloadingKeys = downloadingResourceKeys)
        }
    }
}

@Composable
private fun ResourceSection(
    resources: List<LectureResource>,
    loading: Boolean,
    onOpen: (LectureResource) -> Unit,
    modifier: Modifier = Modifier,
    onDownload: (LectureResource) -> Unit = {},
    downloadRecords: List<DownloadRecord> = emptyList(),
    itemKey: (LectureResource) -> String = { it.item.id },
    activeDownloadKey: String = "",
    activeDownloadCategory: String = "",
    downloadPercent: Int = 0,
    queueItems: List<DownloadQueueEntry> = emptyList(),
    downloadingKeys: Set<String> = emptySet()
) {
    Column(
        modifier.fillMaxWidth()
            .background(Color(0xFF141A26), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.MenuBook, null, tint = Color(0xFFB5A9FF), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text("Resources", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        }
        if (!loading && resources.isEmpty()) {
            Text("No resources available for this lecture.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } else if (resources.isNotEmpty()) {
            val notes = resources.filterNot { it.isDpp }
            val dpp = resources.filter { it.isDpp }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (notes.isNotEmpty()) {
                    item { Text("NOTES", color = Color(0xFF9B8CFF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    items(notes, key = { "note_${it.item.id}" }) { resource ->
                        ResourceRow(resource, onOpen, onDownload, downloadRecords, itemKey(resource), activeDownloadKey, activeDownloadCategory, downloadPercent, queueItems, downloadingKeys)
                    }
                }
                if (dpp.isNotEmpty()) {
                    item { Text("DPP", color = Color(0xFF71D6C5), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    items(dpp, key = { "dpp_${it.item.id}" }) { resource ->
                        ResourceRow(resource, onOpen, onDownload, downloadRecords, itemKey(resource), activeDownloadKey, activeDownloadCategory, downloadPercent, queueItems, downloadingKeys)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceRow(
    resource: LectureResource,
    onOpen: (LectureResource) -> Unit,
    onDownload: (LectureResource) -> Unit,
    downloadRecords: List<DownloadRecord>,
    itemKey: String,
    activeDownloadKey: String,
    activeDownloadCategory: String,
    downloadPercent: Int,
    queueItems: List<DownloadQueueEntry>,
    downloadingKeys: Set<String>
) {
    val category = if (resource.isDpp) "DPP" else "Notes"
    val cleanTitle = resource.item.title.replace(Regex("[\\\\/:*?\\\"<>|]"), "_").trim()
    val downloaded = downloadRecords.any { record ->
        record.category == category && (record.itemKey == itemKey ||
            (record.itemKey.isBlank() && record.name.substringBeforeLast('.').equals(cleanTitle, ignoreCase = true)))
    }
    val queueEntry = queueItems.firstOrNull { it.itemKey == itemKey && it.category == category }
    val downloading = itemKey in downloadingKeys || (activeDownloadKey == itemKey && activeDownloadCategory == category)
    val itemPercent = queueEntry?.takeIf { it.total > 0L }?.let {
        ((it.bytes * 100L) / it.total).toInt().coerceIn(0, 99)
    } ?: if (activeDownloadKey == itemKey && activeDownloadCategory == category) downloadPercent else 0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF202838)).clickable { onOpen(resource) }
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.FolderOpen, null, tint = if (resource.isDpp) Color(0xFF71D6C5) else Color(0xFFB5A9FF), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text(resource.item.title, modifier = Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.bodySmall, maxLines = 2)
        IconButton(
            onClick = { if (!downloaded && !downloading) onDownload(resource) },
            enabled = !downloaded && !downloading,
            modifier = Modifier.size(34.dp)
        ) {
            when {
                downloading -> Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(21.dp), strokeWidth = 2.dp, color = Color(0xFFB5A9FF))
                    Text("${if (queueEntry?.active == false) "Q" else "$itemPercent%"}", fontSize = 7.sp, color = Color.White)
                }
                downloaded -> Icon(Icons.Default.CheckCircle, "Downloaded", tint = Color(0xFF38C879), modifier = Modifier.size(19.dp))
                else -> Icon(Icons.Default.Download, "Download resource", tint = Color(0xFF858B98), modifier = Modifier.size(19.dp))
            }
        }
    }
}

private fun lectureNumber(title: String): Int? {
    val explicit = Regex("(?i)\\b(?:lecture|lec)\\s*0*(\\d+)").find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (explicit != null) return explicit
    return Regex("(?<!\\d)0*(\\d+)\\s*:").find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
}

private fun resourceMatchesLecture(title: String, lectureNo: Int): Boolean {
    val patterns = listOf(
        Regex("(?i)\\bof\\s+(?:lecture|lec)\\s*0*(\\d+)"),
        Regex("(?i)\\b(?:lecture|lec)\\s*0*(\\d+)"),
        Regex("(?i)\\b0*(\\d+)\\s*:\\s*(?:daily\\s+class\\s+notes|class\\s+notes)\\b"),
        Regex("(?i)\\bMains\\s+Questions?\\s*0*(\\d+)"),
        Regex("(?i)\\bDPP\\s+of\\s+Lec\\s*0*(\\d+)")
    )
    val number = patterns.firstNotNullOfOrNull { pattern ->
        pattern.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
    return number == lectureNo
}

private fun formatTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0L) / 1000L
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    val remainder = seconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, remainder)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, remainder)
    }
}

private fun formatBytes(value: Long): String {
    if (value < 1024L) return "$value B"
    val kb = value / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
    return String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
}

private fun findStreamUrl(value: Any?): String? {
    when (value) {
        is JSONObject -> {
            for (key in listOf("streamUrl", "stream_url", "videoUrl", "video_url", "baseUrl", "base_url", "url")) {
                val candidate = value.optString(key)
                if (candidate.startsWith("https://") || candidate.startsWith("http://")) return candidate
            }
            val keys = value.keys()
            while (keys.hasNext()) findStreamUrl(value.opt(keys.next()))?.let { return it }
        }
        is JSONArray -> for (i in 0 until value.length()) findStreamUrl(value.opt(i))?.let { return it }
        is String -> if (value.startsWith("https://") || value.startsWith("http://")) return value
    }
    return null
}

private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
private fun openLocalDocument(context: Context, uri: Uri) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        Toast.makeText(context, "No PDF viewer is installed", Toast.LENGTH_SHORT).show()
    }
}

private fun openExternal(context: Context, value: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
}
private fun downloadVideo(context: Context, url: String, key: String, title: String) {    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
        var mediaUri: Uri? = null
        try {
            val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "MineStudy_Lecture" } + ".mp4"
            val resolver = context.contentResolver
            val output = if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Mine Study")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                mediaUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create the download file")
                resolver.openOutputStream(mediaUri!!, "w")
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: throw IllegalStateException("Downloads folder unavailable")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, safeName)
                mediaUri = Uri.fromFile(file)
                FileOutputStream(file)
            } ?: throw IllegalStateException("Could not open the download file")
            output.use { out ->
                val source = ChunkQueryDataSource()
                try {
                    source.open(DataSpec(Uri.parse(url)))
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = source.read(buffer, 0, buffer.size)
                        if (count == com.google.android.exoplayer2.C.RESULT_END_OF_INPUT) break
                        out.write(buffer, 0, count)
                    }
                } finally { source.close() }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(mediaUri!!, values, null, null)
            }
            android.os.Handler(context.mainLooper).post {
                Toast.makeText(context, "Download saved in Downloads/Mine Study", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            mediaUri?.let { context.contentResolver.delete(it, null, null) }
            android.os.Handler(context.mainLooper).post {
                Toast.makeText(context, "Download failed: " + (e.message ?: "Unknown error"), Toast.LENGTH_LONG).show()
            }
        }
    }
}