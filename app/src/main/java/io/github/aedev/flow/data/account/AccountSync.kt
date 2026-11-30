package io.github.aedev.flow.data.account

import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.data.profile.ProfileFiles
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.local.ViewHistory
import android.content.Context
import android.util.Log
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.LikedVideoInfo
import io.github.aedev.flow.data.local.LikedVideosRepository
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.innertube.YouTubeAccountApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Keeps the signed-in YouTube account in step with Flow. Changes made in Flow go up through [push]
 * from the repositories that make them, so every screen is covered; [importAll] brings the account's
 * subscriptions, likes, Watch later and playlists down once, when the viewer asks for it.
 */
object AccountSync {
    private const val TAG = "AccountSync"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Mirrors one local change to the account; signed out, it does nothing. The local change stands either way. */
    fun push(
        what: String,
        call: suspend () -> Result<*>,
    ) {
        if (!YouTubeAccount.signedIn.value) return
        scope.launch { call().onFailure { Log.w(TAG, "$what was not synced: ${it.message}") } }
    }

    private const val AUTO_SYNC_EVERY_MS = 6 * 60 * 60 * 1000L
    private const val FULL_HISTORY_PAGES = 8

    /** The newest pages only: what was watched since last time, on this phone or any other. */
    const val RECENT_HISTORY_PAGES = 2

    /**
     * Brings in what the account watched lately, from any device, every time the app starts (and on
     * History's own request); the full library sync above stays on its slower schedule.
     */
    fun refreshRecentHistory(context: Context) {
        if (!YouTubeAccount.signedIn.value) return
        val app = context.applicationContext
        scope.launch { importWatchHistory(app, RECENT_HISTORY_PAGES).onFailure { Log.w(TAG, "Recent history: ${it.message}") } }
    }
    private const val KEY_LAST_SYNC = "last_account_sync"

    /**
     * Brings the account's library into MyTube without being asked: right after sign-in ([force]) and
     * on app start at most every [AUTO_SYNC_EVERY_MS]. Runs in the background; failures are logged.
     */
    /** Fetches the account's name, email and avatar for the dock, the You page and Settings. */
    fun refreshInfo() {
        if (!YouTubeAccount.signedIn.value) return
        scope.launch {
            YouTube.accountInfo().onSuccess { YouTubeAccount.info.value = it }.onFailure { Log.w(TAG, "Account info: ${it.message}") }
        }
    }

    fun autoSync(
        context: Context,
        force: Boolean = false,
    ) {
        refreshInfo()
        if (!YouTubeAccount.signedIn.value) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(ProfileFiles.sharedPreferencesName(app, "youtube_account_sync"), Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_SYNC, 0L) < AUTO_SYNC_EVERY_MS) return
        prefs.edit().putLong(KEY_LAST_SYNC, now).apply()
        scope.launch {
            val result = importAll(app, PlaylistRepository(app))
            Log.i(TAG, "Account sync: ${result.history} watched, ${result.channels} channels, ${result.likes} new likes, ${result.watchLater} Watch later, ${result.playlists} playlists, ${result.failures.size} failures")
            result.failures.forEach { Log.w(TAG, "Account sync: $it") }
        }
    }

    private val recordedWatches = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /**
     * Adds a video the viewer opened to the account's YouTube history, at most once per video in
     * [WATCH_REPEAT_MS], so the reopenings a single viewing makes count once.
     */
    fun recordWatch(videoId: String) {
        val now = System.currentTimeMillis()
        val last = recordedWatches[videoId]
        if (last != null && now - last < WATCH_REPEAT_MS) return
        recordedWatches[videoId] = now
        push("watch history") { YouTubeAccountApi.recordWatch(videoId) }
    }

    private const val WATCH_REPEAT_MS = 10 * 60 * 1000L

    /**
     * Copies the account's YouTube watch history into MyTube's, newest first. Rows already here keep
     * their own progress, as bulkSaveHistoryEntries never overwrites one. Returns how many were read.
     */
    suspend fun importWatchHistory(
        context: Context,
        pages: Int = FULL_HISTORY_PAGES,
    ): Result<Int> =
        YouTubeAccountApi.watchHistory(pages).map { watched ->
            val now = System.currentTimeMillis()
            ViewHistory.getInstance(context).bulkSaveHistoryEntries(
                watched.mapIndexed { index, video ->
                    VideoHistoryEntry(
                        videoId = video.id,
                        position = 0L,
                        duration = video.duration * 1000L,
                        timestamp = now - (index + 1) * 1_000L,
                        title = video.title,
                        thumbnailUrl = video.thumbnailUrl,
                        channelName = video.channelName,
                        channelId = video.channelId,
                        isMusic = video.isMusic,
                        isShort = video.isShort,
                    )
                },
            )
            watched.size
        }

    data class ImportResult(
        val history: Int,
        val channels: Int,
        val likes: Int,
        val watchLater: Int,
        val playlists: Int,
        val failures: List<String>,
    )

    /** Copies the account's library into Flow. Each part fails on its own, so one refusal keeps the rest. */
    suspend fun importAll(
        context: Context,
        playlists: PlaylistRepository,
    ): ImportResult {
        val failures = mutableListOf<String>()

        val watched = importWatchHistory(context).onFailure { failures += "history: ${it.message}" }.getOrDefault(0)

        val channels =
            YouTubeAccountApi
                .subscribedChannels()
                .onFailure { failures += "subscriptions: ${it.message}" }
                .getOrDefault(emptyList())
        SubscriptionRepository.getInstance(context).subscribeAll(
            channels.map { ChannelSubscription(channelId = it.id, channelName = it.name, channelThumbnail = it.thumbnailUrl) },
        )

        val liked =
            YouTubeAccountApi
                .playlistVideos(YouTubeAccountApi.LIKED_VIDEOS)
                .onFailure { failures += "likes: ${it.message}" }
                .getOrDefault(emptyList())
        val newLikes =
            LikedVideosRepository.getInstance(context).importLikes(
                liked.map {
                    LikedVideoInfo(
                        videoId = it.id,
                        title = it.title,
                        thumbnail = it.thumbnailUrl,
                        channelName = it.channelName,
                        isMusic = it.isMusic,
                        channelId = it.channelId,
                        durationSeconds = it.duration,
                    )
                },
            )

        val watchLater =
            YouTubeAccountApi
                .playlistVideos(YouTubeAccountApi.WATCH_LATER)
                .onFailure { failures += "Watch later: ${it.message}" }
                .getOrDefault(emptyList())
        val addedToWatchLater = playlists.importIntoFixedList(PlaylistRepository.WATCH_LATER_ID, watchLater)

        val accountPlaylists =
            YouTubeAccountApi
                .playlists()
                .onFailure { failures += "playlists: ${it.message}" }
                .getOrDefault(emptyList())
        val createdAt = System.currentTimeMillis()
        var importedPlaylists = 0
        accountPlaylists.forEachIndexed { index, playlist ->
            // Already imported and still in the library: edits made in Flow have been pushed up since.
            val known = YouTubeAccount.localPlaylistFor(playlist.id)
            if (known != null && playlists.getPlaylistEntity(known) != null) return@forEachIndexed
            val videos =
                YouTubeAccountApi
                    .playlistVideos(playlist.id)
                    .onFailure { failures += "${playlist.name}: ${it.message}" }
                    .getOrNull() ?: return@forEachIndexed
            val localId = playlists.importPlaylist(playlist.name, playlist.description, videos, createdAt = createdAt + index)
            YouTubeAccount.link(context, localId, playlist.id)
            importedPlaylists++
        }

        return ImportResult(watched, channels.size, newLikes.size, addedToWatchLater, importedPlaylists, failures)
    }
}
