// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

private const val TITLE_CODE_POINTS = 200
private const val NOTES_CODE_POINTS = 10_000

/** The longest name and notes, in code points: the unit of `maxLength` in the backup schema. */
internal enum class TextLimit(
    private val maxCodePoints: Int,
) {
    TITLE(TITLE_CODE_POINTS),
    NOTES(NOTES_CODE_POINTS),
    ;

    fun allows(text: String): Boolean = text.codePointLength() <= maxCodePoints

    /**
     * What a field holds after the user turns [previous] into [edited]: what was inserted is cut to
     * fit, never the text around it. A [previous] already above the limit can only get shorter.
     */
    fun limit(
        previous: String,
        edited: String,
    ): String {
        if (allows(edited) || edited.codePointLength() < previous.codePointLength()) return edited
        // Both stdlib functions back off rather than split a surrogate pair.
        val start = previous.commonPrefixWith(edited).length
        val end = previous.substring(start).commonSuffixWith(edited.substring(start)).length
        val before = edited.substring(0, start)
        val after = edited.substring(edited.length - end)
        val room = maxCodePoints - before.codePointLength() - after.codePointLength()
        val inserted = edited.substring(start, edited.length - end)
        return if (room <= 0) previous else before + inserted.take(inserted.offsetByCodePoints(0, room)) + after
    }

    private fun String.codePointLength(): Int = codePointCount(0, length)
}
