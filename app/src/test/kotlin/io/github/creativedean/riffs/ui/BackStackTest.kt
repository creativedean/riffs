// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackStackTest {
    private val detail = Destination.Detail("a")

    @Test
    fun it_starts_on_the_reminders_list_and_cannot_pop_it() {
        val stack = BackStack()

        assertThat(stack.current).isEqualTo(Destination.Reminders)
        assertThat(stack.canPop).isFalse()
        assertThat(stack.pop()).isEqualTo(stack)
    }

    @Test
    fun a_pushed_destination_is_current_and_pop_returns_to_the_previous_one() {
        val stack = BackStack().push(Destination.Create)

        assertThat(stack.current).isEqualTo(Destination.Create)
        assertThat(stack.canPop).isTrue()
        assertThat(stack.pop().current).isEqualTo(Destination.Reminders)
    }

    @Test
    fun a_created_reminder_replaces_the_form_with_its_detail() {
        val stack = BackStack().push(Destination.Create).replaceCurrent(detail)

        assertThat(stack.entries).containsExactly(Destination.Reminders, detail).inOrder()
    }

    @Test
    fun a_reminder_that_is_gone_leaves_no_screen_of_it_behind() {
        val stack =
            BackStack()
                .push(Destination.Detail("b"))
                .push(detail)
                .push(Destination.Edit("a"))
                .push(Destination.Postpone("a"))
                .without("a")

        assertThat(stack.entries).containsExactly(Destination.Reminders, Destination.Detail("b")).inOrder()
    }

    @Test
    fun removing_a_reminder_never_empties_the_stack() {
        val stack = BackStack().push(detail).without("a")

        assertThat(stack.entries).containsExactly(Destination.Reminders)
    }

    @Test
    fun the_stack_survives_the_save_and_restore_of_the_process() {
        val stack =
            BackStack()
                .push(
                    detail,
                ).push(Destination.Edit("a"))
                .push(Destination.Postpone("a"))
                .push(Destination.Create)
                .push(Destination.Settings)
                .push(Destination.About)

        assertThat(BackStack.restore(stack.save())).isEqualTo(stack)
    }

    @Test
    fun an_unreadable_saved_stack_falls_back_to_the_list() {
        assertThat(BackStack.restore(listOf("detail:a", "unknown"))).isEqualTo(BackStack())
        assertThat(BackStack.restore(emptyList())).isEqualTo(BackStack())
    }

    @Test
    fun opening_a_reminder_from_a_notification_puts_its_detail_over_the_list() {
        val stack = BackStack.opening("a")

        assertThat(stack.entries).containsExactly(Destination.Reminders, Destination.Detail("a")).inOrder()
        assertThat(stack.pop().current).isEqualTo(Destination.Reminders)
    }

    @Test
    fun opening_nothing_starts_on_the_list() {
        assertThat(BackStack.opening(null)).isEqualTo(BackStack())
    }
}
