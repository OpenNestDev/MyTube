package io.github.aedev.flow.data.account

import io.github.aedev.flow.innertube.YouTubeAccountApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeAccountTest {
    @Test
    fun commentParamsMatchWhatYoutubeComSends() {
        // 12 0b <video id> 2a 02 08 00 50 01: field 2 the id, field 5 {1: 0}, field 10 = 1.
        assertEquals("EgtkUXc0dzlXZ1hjUSoCCABQAQ%3D%3D", YouTubeAccountApi.createCommentParams("dQw4w9WgXcQ"))
    }

    @Test
    fun dataSyncIdPicksTheIdentityToActFor() {
        assertEquals("user", YouTubeAccount.onBehalfOfUser("user||"))
        assertEquals("brand", YouTubeAccount.onBehalfOfUser("user||brand"))
        assertEquals("plain", YouTubeAccount.onBehalfOfUser("plain"))
        assertNull(YouTubeAccount.onBehalfOfUser("||"))
    }

    @Test
    fun playlistLinksRoundTripAndSkipJunk() {
        val links = mapOf("1700000000000" to "PLabc", "1700000000001" to "PLdef")
        assertEquals(links, YouTubeAccount.decodeLinks(YouTubeAccount.encodeLinks(links)))
        assertEquals(mapOf("a" to "b"), YouTubeAccount.decodeLinks("a=b,,=x,y=,broken"))
        assertEquals(emptyMap<String, String>(), YouTubeAccount.decodeLinks(null))
    }
}
