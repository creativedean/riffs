// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextLimitTest {
    private val limit = TextLimit.TITLE

    // Outside the basic plane: one code point, two UTF-16 units.
    private val note = "🎵"

    @Test
    fun each_limit_is_counted_in_code_points() {
        assertThat(TextLimit.TITLE.allows(note.repeat(200))).isTrue()
        assertThat(TextLimit.TITLE.allows(note.repeat(201))).isFalse()
        assertThat(TextLimit.NOTES.allows(note.repeat(10_000))).isTrue()
        assertThat(TextLimit.NOTES.allows(note.repeat(10_001))).isFalse()
    }

    @Test
    fun an_edit_within_the_limit_is_kept_as_typed() {
        assertThat(limit.limit(previous = "a".repeat(199), edited = "a".repeat(200))).isEqualTo("a".repeat(200))
    }

    @Test
    fun a_full_field_takes_nothing_more() {
        val full = "a".repeat(200)

        assertThat(limit.limit(full, "${full}b")).isEqualTo(full)
        assertThat(limit.limit(full, "b$full")).isEqualTo(full)
    }

    @Test
    fun a_paste_in_the_middle_is_cut_and_the_text_around_it_is_kept() {
        val previous = "a".repeat(100) + "z".repeat(98)
        val edited = "a".repeat(100) + "bcd" + "z".repeat(98)

        assertThat(limit.limit(previous, edited)).isEqualTo("a".repeat(100) + "bc" + "z".repeat(98))
    }

    @Test
    fun a_cut_never_splits_a_character() {
        assertThat(limit.limit("", note.repeat(201))).isEqualTo(note.repeat(200))
    }

    // 😀 and 😁 share the high surrogate; 😀 and 🨀 share the low one.
    @Test
    fun a_cut_next_to_characters_sharing_a_high_surrogate_keeps_them_whole() {
        val previous = "a".repeat(198) + "😀"
        val edited = "a".repeat(198) + "😁xyz"

        assertThat(limit.limit(previous, edited)).isEqualTo("a".repeat(198) + "😁x")
    }

    @Test
    fun a_cut_next_to_characters_sharing_a_low_surrogate_keeps_them_whole() {
        val previous = "a" + "b".repeat(199) + "😀"
        val edited = "a" + "c".repeat(199) + "🨀"

        assertThat(limit.limit(previous, edited)).isEqualTo("a" + "c".repeat(199))
    }

    @Test
    fun a_paste_before_a_character_sharing_its_low_surrogate_is_cut_whole() {
        val previous = "a".repeat(197) + "😀"
        val edited = "a".repeat(197) + "bc🨀😀"

        assertThat(limit.limit(previous, edited)).isEqualTo("a".repeat(197) + "bc😀")
    }

    @Test
    fun a_stored_text_above_the_limit_can_be_shortened_but_not_extended() {
        val stored = "a".repeat(300)

        assertThat(limit.limit(stored, "a".repeat(299))).isEqualTo("a".repeat(299))
        assertThat(limit.limit(stored, "a".repeat(301))).isEqualTo(stored)
    }
}
