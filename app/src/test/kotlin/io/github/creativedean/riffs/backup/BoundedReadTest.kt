// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.InputStream

class BoundedReadTest {
    @Test
    fun a_read_above_the_limit_stops_after_the_first_extra_byte() {
        val source = OneByteAtATime(100)

        val outcome = source.readBounded(10)

        assertThat(outcome).isEqualTo(ReadOutcome.TooLarge)
        assertThat(source.consumed).isEqualTo(11)
    }

    @Test
    fun a_chunked_read_above_the_limit_stops_after_the_first_extra_byte() {
        val source = Chunked(100)

        val outcome = source.readBounded(10)

        assertThat(outcome).isEqualTo(ReadOutcome.TooLarge)
        assertThat(source.consumed).isEqualTo(11)
    }

    @Test
    fun a_read_at_the_limit_returns_the_bytes() {
        val source = OneByteAtATime(10)

        val outcome = source.readBounded(10)

        assertThat((outcome as ReadOutcome.Content).bytes).hasLength(10)
        assertThat(source.consumed).isEqualTo(10)
    }
}

private class Chunked(
    private val size: Int,
) : InputStream() {
    var consumed: Int = 0
        private set

    override fun read(): Int = next()

    override fun read(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (consumed >= size) return -1
        val count = minOf(length, size - consumed, 64)
        repeat(count) {
            bytes[offset + it] = 'A'.code.toByte()
            consumed += 1
        }
        return count
    }

    private fun next(): Int {
        if (consumed >= size) return -1
        consumed += 1
        return 'A'.code
    }
}

private class OneByteAtATime(
    private val size: Int,
) : InputStream() {
    var consumed: Int = 0
        private set

    override fun read(): Int = next()

    override fun read(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        val value = next()
        if (value == -1) return -1
        bytes[offset] = value.toByte()
        return 1
    }

    private fun next(): Int {
        if (consumed >= size) return -1
        consumed += 1
        return 'A'.code
    }
}
