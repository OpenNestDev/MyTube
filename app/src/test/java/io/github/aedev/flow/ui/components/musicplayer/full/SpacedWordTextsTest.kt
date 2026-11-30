package io.github.aedev.flow.ui.components.musicplayer.full

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SpacedWordTextsTest {
    @Test
    fun `trimmed words take back the spaces of their line`() {
        val words = spacedWordTexts(listOf("Saanson", "se", "aaye"), "Saanson se aaye")

        assertThat(words.joinToString("")).isEqualTo("Saanson se aaye")
    }

    @Test
    fun `syllables of one word stay joined`() {
        assertThat(spacedWordTexts(listOf("Sur", "real", "love"), "Surreal love")).containsExactly("Sur", "real ", "love").inOrder()
    }

    @Test
    fun `a word the line does not spell still gets a space`() {
        assertThat(spacedWordTexts(listOf("a", "b"), "x").joinToString("")).isEqualTo("a b")
    }
}
