// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

/**
 * The behaviour every [Scheduler] has to honour, run against the in-memory fake on the JVM and
 * against the `AlarmManager` adapter under Robolectric (docs/testing.md §1): at most one alarm per
 * item, replaced when it moves, and cancelled on request.
 */
abstract class SchedulerContract {
    /** A fresh scheduler with no alarms. */
    internal abstract fun newScheduler(): Scheduler

    /** The local key of the alarm held for each item right now. */
    internal abstract fun pending(): Map<String, LocalDateTime>

    @Test
    fun scheduling_an_item_holds_one_alarm_for_its_local_key() {
        newScheduler().schedule(FIRST, KEY)

        assertThat(pending()).containsExactly(FIRST, KEY)
    }

    @Test
    fun scheduling_the_same_item_again_replaces_its_alarm_and_never_adds_a_second() {
        val scheduler = newScheduler()
        scheduler.schedule(FIRST, KEY)
        scheduler.schedule(FIRST, KEY.plusDays(1))
        scheduler.schedule(FIRST, KEY.plusDays(1))

        assertThat(pending()).containsExactly(FIRST, KEY.plusDays(1))
    }

    @Test
    fun two_items_keep_their_own_alarms() {
        val scheduler = newScheduler()
        scheduler.schedule(FIRST, KEY)
        scheduler.schedule(SECOND, KEY.plusHours(1))

        assertThat(pending()).containsExactly(FIRST, KEY, SECOND, KEY.plusHours(1))
    }

    @Test
    fun cancelling_removes_only_that_items_alarm() {
        val scheduler = newScheduler()
        scheduler.schedule(FIRST, KEY)
        scheduler.schedule(SECOND, KEY)
        scheduler.cancel(FIRST)
        scheduler.cancel("never-scheduled")

        assertThat(pending()).containsExactly(SECOND, KEY)
    }

    private companion object {
        const val FIRST = "item-1"
        const val SECOND = "item-2"
        val KEY: LocalDateTime = LocalDateTime.parse("2026-11-20T18:30")
    }
}
