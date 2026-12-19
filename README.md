# Mine Study Android

A native Android study app built with Kotlin, Jetpack Compose and ExoPlayer.

## Included foundation
- Batch, subject, chapter and lecture navigation from the reviewed backup app.
- API-key settings and 24-hour local key expiry.
- One SQLite database per batch at `Mine Study/Cache/<batch name>/cache.db` (API responses are indexed by full request path; downloads remain separate).
- Cache-first loading when the key is missing or expired; failed refreshes do not overwrite saved responses.
- Startup refresh of saved batches when a key is available, with a per-batch last-updated timestamp.
- ExoPlayer streaming adapter for the CDN's `?s=start&e=end` range protocol.
- Foreground download service, resumable parallel CDN downloader, and local downloads.

## Build
Open the repository in Android Studio with JDK 17 and let Gradle sync. GitHub Actions builds a debug APK and uploads it as the `mine-study-debug-apk` artifact.

## API
Base URL: `https://v1.sgmvv1.xyz/api/v1`  
API key header: `x-api-key`  
Keys are stored locally and treated as valid for 24 hours. No key is hard-coded in the repository.

## Cache behaviour
The cache is isolated by batch. Original JSON responses are stored as rows in that batch's `cache.db`, indexed by the full request path (including query parameters), including lecture-detail responses when first requested. If a cached response is unavailable, the app uses the API and requires a valid key. Stream URLs are reused through the cached lecture-detail response and refreshed when a request fails and a valid key is available.

The backup repository is not modified. This repository does not include the backup's debug keystore or Firebase configuration.

## Testing status
CI compilation and physical-device verification are still required before treating this build as release-ready. Live API sync, expired-key behaviour, playback and downloads must be tested on an Android device with a real key.
