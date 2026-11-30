package io.github.aedev.flow.innertube

import io.github.aedev.flow.data.model.Channel
import io.github.aedev.flow.data.model.Playlist
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.innertube.pages.renderer.FEED_ITEM_PARSERS
import io.github.aedev.flow.innertube.pages.renderer.FeedItem
import io.github.aedev.flow.innertube.pages.renderer.FeedItemOwner
import io.github.aedev.flow.innertube.pages.renderer.distinctKey
import io.github.aedev.flow.innertube.pages.renderer.toFeedItem
import io.github.aedev.flow.innertube.pages.toVideoPlaylistPage
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * What a signed-in account adds on www.youtube.com: its home feed, its subscriptions, its
 * playlists, rating, Watch later and comments. Every call goes through [InnerTube.accountWebPost],
 * which is the only request that carries the session to the main site, and fails when signed out.
 */
object YouTubeAccountApi {
    private const val MAX_PAGES = 20

    private val innerTube get() = YouTube.accountInnerTube

    /** One page of the account's youtube.com Home: its videos, its Shorts shelf, and the token for the next page. */
    data class HomePage(
        val videos: List<Video>,
        val shorts: List<Video>,
        val continuation: String?,
    )

    /** The account's own Home feed, as youtube.com shows it to that account; [continuation] for the next page. */
    suspend fun homePage(continuation: String? = null): Result<HomePage> =
        runCatching {
            val page =
                innerTube.accountWebPost(
                    "browse",
                    if (continuation == null) browseFields(browseId = "FEwhat_to_watch") else browseFields(continuation = continuation),
                )
            val items = page.feedItems()
            HomePage(
                videos = items.filterIsInstance<FeedItem.VideoItem>().map { it.video },
                shorts = items.filterIsInstance<FeedItem.ShortItem>().map { it.video },
                continuation = page.findContinuation()?.takeIf { it != continuation },
            )
        }

    /**
     * Adds [videoId] to the account's watch history, as youtube.com does when a video starts: a
     * signed-in player request for the video's tracking URL, then a ping to it. That history is what
     * YouTube's recommendations learn from.
     */
    suspend fun recordWatch(videoId: String): Result<Unit> =
        runCatching {
            val player =
                innerTube.accountWebPost(
                    "player",
                    buildJsonObject {
                        put("videoId", videoId)
                        put("contentCheckOk", true)
                        put("racyCheckOk", true)
                    },
                )
            val url =
                player
                    .findObjects("videostatsPlaybackUrl")
                    .firstNotNullOfOrNull { (it["baseUrl"] as? JsonPrimitive)?.contentOrNull }
                    ?: error("YouTube sent no playback tracking for $videoId")
            val cpn = (1..16).map { CPN_ALPHABET.random() }.joinToString("")
            innerTube.accountWebGet(url, mapOf("ver" to "2", "c" to "WEB", "cpn" to cpn))
        }

    private const val CPN_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"

    /** The account's watch history (youtube.com/feed/history), newest first, Shorts flagged as such. */
    suspend fun watchHistory(pages: Int = HISTORY_PAGES): Result<List<Video>> =
        runCatching {
            browsePages("FEhistory", maxPages = pages)
                .flatMap { it.feedItems() }
                .mapNotNull {
                    when (it) {
                        is FeedItem.VideoItem -> it.video
                        is FeedItem.ShortItem -> it.video.copy(isShort = true)
                        else -> null
                    }
                }.distinctBy { it.id }
        }

    private const val HISTORY_PAGES = 8

    /** Every channel the account subscribes to (youtube.com/feed/channels). */
    suspend fun subscribedChannels(): Result<List<Channel>> =
        runCatching {
            browsePages("FEchannels")
                .flatMap { it.feedItems() }
                .filterIsInstance<FeedItem.RelatedChannelItem>()
                .map { it.channel }
                .distinctBy { it.id }
        }

    /** The account's playlists, its own and saved ones (youtube.com/feed/playlists). */
    suspend fun playlists(): Result<List<Playlist>> =
        runCatching {
            browsePages("FEplaylist_aggregation")
                .flatMap { it.feedItems() }
                .filterIsInstance<FeedItem.PlaylistItem>()
                .map { it.playlist }
                .filter { it.id != WATCH_LATER && it.id != LIKED_VIDEOS }
                .distinctBy { it.id }
        }

    /** Every video of one of the account's playlists, Watch later ("WL") and Liked ("LL") included. */
    suspend fun playlistVideos(playlistId: String): Result<List<Video>> =
        runCatching {
            val videos = mutableListOf<Video>()
            var page = innerTube.accountWebPost("browse", browseFields(browseId = "VL$playlistId")).toVideoPlaylistPage()
            videos += page.videos
            repeat(MAX_PAGES) {
                val next = page.continuation ?: return@runCatching videos.distinctBy { it.id }
                page = innerTube.accountWebPost("browse", browseFields(continuation = next)).toVideoPlaylistPage()
                videos += page.videos
            }
            videos.distinctBy { it.id }
        }

    /** Likes, dislikes or clears the account's rating of [videoId]. */
    suspend fun rate(
        videoId: String,
        rating: Rating,
    ): Result<Unit> =
        runCatching {
            innerTube.accountWebPost(
                rating.path,
                buildJsonObject { putJsonObject("target") { put("videoId", videoId) } },
            )
        }

    suspend fun addToPlaylist(
        playlistId: String,
        videoId: String,
    ): Result<Unit> =
        runCatching {
            innerTube.accountWebPost(
                "browse/edit_playlist",
                buildJsonObject {
                    put("playlistId", playlistId.removePrefix("VL"))
                    putJsonArray("actions") {
                        addJsonObject {
                            put("action", "ACTION_ADD_VIDEO")
                            put("addedVideoId", videoId)
                        }
                    }
                },
            )
        }

    suspend fun removeFromPlaylist(
        playlistId: String,
        videoId: String,
    ): Result<Unit> =
        runCatching {
            innerTube.accountWebPost(
                "browse/edit_playlist",
                buildJsonObject {
                    put("playlistId", playlistId.removePrefix("VL"))
                    putJsonArray("actions") {
                        addJsonObject {
                            put("action", "ACTION_REMOVE_VIDEO_BY_VIDEO_ID")
                            put("removedVideoId", videoId)
                        }
                    }
                },
            )
        }

    /** Posts [text] as a top-level comment on [videoId]. */
    suspend fun postComment(
        videoId: String,
        text: String,
    ): Result<Unit> =
        runCatching {
            val response =
                innerTube.accountWebPost(
                    "comment/create_comment",
                    buildJsonObject {
                        put("commentText", text)
                        put("createCommentParams", createCommentParams(videoId))
                    },
                )
            val status = response.findString("status")
            check(status == null || status == "STATUS_SUCCEEDED") { "YouTube refused the comment ($status)" }
        }

    enum class Rating(
        val path: String,
    ) {
        LIKE("like/like"),
        DISLIKE("like/dislike"),
        NONE("like/removelike"),
    }

    const val WATCH_LATER = "WL"
    const val LIKED_VIDEOS = "LL"

    /**
     * The protobuf youtube.com sends as createCommentParams: field 2 the video id, field 5 an empty
     * options message ({1: 0}), field 10 = 1. Signed-out responses leave it out, so it is built here.
     */
    internal fun createCommentParams(videoId: String): String {
        val id = videoId.toByteArray()
        require(id.size < 128) { "Video id too long" }
        val bytes = byteArrayOf(0x12, id.size.toByte()) + id + byteArrayOf(0x2a, 0x02, 0x08, 0x00, 0x50, 0x01)
        // youtube.com hands this value around percent-encoded, padding included.
        return java.util.Base64.getEncoder().encodeToString(bytes).replace("=", "%3D")
    }

    /**
     * The account's past searches, newest first, as youtube.com lists them under an empty search box:
     * the search-box suggest host asked with nothing typed, signed in, and with the personal-suggest
     * token from a signed-in page. Rows of type 35 or subtype 39 are the account's own searches.
     */
    suspend fun searchHistory(): Result<List<String>> =
        runCatching {
            val cached = suggestToken != null
            val rows = personalRows(suggestToken())
            // A stale token answers with nothing rather than failing, so an empty answer gets one fresh try.
            if (rows.isEmpty() && cached) personalRows(suggestToken(fresh = true)) else rows
        }

    /** Removes [query] from the account's search history, as the ✕ beside it on youtube.com does. */
    suspend fun removeSearch(query: String): Result<Unit> =
        runCatching {
            innerTube.accountWebGet(
                "$SUGGEST_HOST/complete/deleteitems",
                mapOf("client" to "youtube", "ds" to "yt", "delq" to query, "tok" to suggestToken()),
            ).also { check(it.status.value in 200..299) { "Delete answered ${it.status.value}" } }
        }

    private const val SUGGEST_HOST = "https://suggestqueries-clients6.youtube.com"
    private const val PERSONAL_TYPE = 35
    private const val PERSONAL_SUBTYPE = 39
    private const val TOKEN_TTL_MS = 10 * 60_000L
    private var suggestToken: Pair<String, Long>? = null

    /** The personal-suggest token a signed-in youtube.com page carries, kept for a few minutes. */
    private suspend fun suggestToken(fresh: Boolean = false): String {
        suggestToken?.takeIf { !fresh && System.currentTimeMillis() - it.second < TOKEN_TTL_MS }?.let { return it.first }
        val page = innerTube.accountWebGet("https://www.youtube.com/account", emptyMap()).bodyAsText()
        val marker = "\"PSUGGEST_TOKEN\":\""
        val start = page.indexOf(marker).also { check(it >= 0) { "No search history token" } } + marker.length
        val token = page.substring(start, page.indexOf('"', start))
        check(token.isNotEmpty() && token.length <= 256 && token.all { it.isLetterOrDigit() || it == '-' || it == '_' }) { "Bad search history token" }
        suggestToken = token to System.currentTimeMillis()
        return token
    }

    private suspend fun personalRows(token: String): List<String> {
        val body =
            innerTube
                .accountWebGet(
                    "$SUGGEST_HOST/complete/search",
                    mapOf(
                        "client" to "youtube",
                        "ds" to "yt",
                        "gs_ri" to "youtube",
                        "hl" to innerTube.locale.hl,
                        "gl" to innerTube.locale.gl,
                        "q" to "",
                        "xhr" to "t",
                        "tok" to token,
                    ),
                ).bodyAsText()
        val start = body.indexOf('[')
        val end = body.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val rows = (kotlinx.serialization.json.Json.parseToJsonElement(body.substring(start, end + 1)) as? JsonArray)?.getOrNull(1) as? JsonArray ?: return emptyList()
        return rows
            .mapNotNull { row ->
                val cells = row as? JsonArray ?: return@mapNotNull null
                val text = (cells.getOrNull(0) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                val type = (cells.getOrNull(1) as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
                val subtypes = (cells.getOrNull(2) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toIntOrNull() }.orEmpty()
                text.takeIf { type == PERSONAL_TYPE || PERSONAL_SUBTYPE in subtypes }
            }.distinctBy { it.lowercase() }
    }

    private suspend fun browsePages(
        browseId: String,
        maxPages: Int = MAX_PAGES,
    ): List<JsonElement> {
        val pages = mutableListOf(innerTube.accountWebPost("browse", browseFields(browseId = browseId)))
        val seen = HashSet<String>()
        while (pages.size < maxPages) {
            val token = pages.last().findContinuation()?.takeIf(seen::add) ?: break
            pages += innerTube.accountWebPost("browse", browseFields(continuation = token))
        }
        return pages
    }

    private fun browseFields(
        browseId: String? = null,
        continuation: String? = null,
    ) = buildJsonObject {
        browseId?.let { put("browseId", it) }
        continuation?.let { put("continuation", it) }
    }

    /** Every list entry anywhere in the page that a feed parser recognises, in page order. */
    private fun JsonElement.feedItems(): List<FeedItem> {
        val out = mutableListOf<FeedItem>()
        fun walk(element: JsonElement) {
            when (element) {
                is JsonObject -> {
                    val item =
                        if ("richItemRenderer" in element || FEED_ITEM_PARSERS.keys.any { it in element }) {
                            element.toFeedItem(FeedItemOwner())
                        } else {
                            null
                        }
                    if (item != null) out += item else element.values.forEach(::walk)
                }
                is JsonArray -> element.forEach(::walk)
                else -> Unit
            }
        }
        walk(this)
        return out.distinctBy { it.distinctKey() }
    }

    private fun JsonElement.findContinuation(): String? =
        findObjects("continuationCommand").firstNotNullOfOrNull { (it["token"] as? JsonPrimitive)?.contentOrNull }

    private fun JsonElement.findString(key: String): String? {
        when (this) {
            is JsonObject -> {
                (this[key] as? JsonPrimitive)?.contentOrNull?.let { return it }
                values.forEach { it.findString(key)?.let { found -> return found } }
            }
            is JsonArray -> forEach { it.findString(key)?.let { found -> return found } }
            else -> Unit
        }
        return null
    }

    private fun JsonElement.findObjects(key: String): List<JsonObject> {
        val out = mutableListOf<JsonObject>()
        fun walk(element: JsonElement) {
            when (element) {
                is JsonObject -> element.forEach { (k, v) -> if (k == key && v is JsonObject) out += v else walk(v) }
                is JsonArray -> element.forEach(::walk)
                else -> Unit
            }
        }
        walk(this)
        return out
    }
}
