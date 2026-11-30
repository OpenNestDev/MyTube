package io.github.aedev.flow.data.account

import io.github.aedev.flow.innertube.models.AccountInfo
import android.content.Context
import io.github.aedev.flow.data.profile.ProfileFiles
import io.github.aedev.flow.innertube.YouTube
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The signed-in YouTube session: the cookie jar copied out of the sign-in WebView, which InnerTube
 * turns into a SAPISIDHASH Authorization header, plus the account's dataSyncId. It lives in its own
 * per-profile preferences file, which the backup rules (an allowlist) never include, so the session
 * does not leave the device. The cookie is the Google session itself, so only this class reads it.
 */
object YouTubeAccount {
    private const val PREFS_NAME = "youtube_account"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_DATA_SYNC_ID = "data_sync_id"
    private const val KEY_LINKED_PLAYLISTS = "linked_playlists"

    /** Imported playlists: Flow's local id to the account playlist it came from. */
    @Volatile
    private var linkedPlaylists: Map<String, String> = emptyMap()

    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    /** The signed-in account's name, email and avatar once fetched; null signed out or before then. */
    val info = MutableStateFlow<AccountInfo?>(null)

    private fun prefs(context: Context) =
        context.getSharedPreferences(ProfileFiles.sharedPreferencesName(context, PREFS_NAME), Context.MODE_PRIVATE)

    /** Applies the stored session at startup; reads a small file, so call it off the main thread. */
    fun restore(context: Context) {
        val prefs = prefs(context)
        apply(prefs.getString(KEY_COOKIE, null), prefs.getString(KEY_DATA_SYNC_ID, null))
        linkedPlaylists = decodeLinks(prefs.getString(KEY_LINKED_PLAYLISTS, null))
    }

    /** The account playlist a local playlist mirrors, or null for one of Flow's own. */
    fun remotePlaylistFor(localId: String): String? = linkedPlaylists[localId]

    fun localPlaylistFor(remoteId: String): String? = linkedPlaylists.entries.firstOrNull { it.value == remoteId }?.key

    fun link(
        context: Context,
        localId: String,
        remoteId: String,
    ) {
        linkedPlaylists = linkedPlaylists + (localId to remoteId)
        prefs(context).edit().putString(KEY_LINKED_PLAYLISTS, encodeLinks(linkedPlaylists)).apply()
    }

    internal fun encodeLinks(links: Map<String, String>): String = links.entries.joinToString(",") { "${it.key}=${it.value}" }

    internal fun decodeLinks(stored: String?): Map<String, String> =
        stored
            .orEmpty()
            .split(',')
            .mapNotNull { entry -> entry.split('=', limit = 2).takeIf { it.size == 2 && it.all(String::isNotBlank) }?.let { it[0] to it[1] } }
            .toMap()

    fun save(
        context: Context,
        cookie: String,
        dataSyncId: String?,
    ) {
        prefs(context).edit().putString(KEY_COOKIE, cookie).putString(KEY_DATA_SYNC_ID, dataSyncId).apply()
        apply(cookie, dataSyncId)
    }

    fun signOut(context: Context) {
        prefs(context).edit().clear().apply()
        linkedPlaylists = emptyMap()
        apply(null, null)
    }

    private fun apply(
        cookie: String?,
        dataSyncId: String?,
    ) {
        val session = cookie?.takeIf { "SAPISID=" in it }
        YouTube.cookie = session
        YouTube.dataSyncId = session?.let { dataSyncId?.let(::onBehalfOfUser) }
        YouTube.useLoginForBrowse = session != null
        _signedIn.value = session != null
        if (session == null) info.value = null
    }

    /**
     * yt.config_.DATASYNC_ID is "<id>||" for the account itself and "<a>||<b>" when a brand channel
     * is active, where onBehalfOfUser wants the part after the bars.
     */
    internal fun onBehalfOfUser(raw: String): String? =
        when {
            "||" !in raw -> raw
            raw.endsWith("||") -> raw.substringBefore("||")
            else -> raw.substringAfter("||")
        }.takeIf { it.isNotBlank() }
}
