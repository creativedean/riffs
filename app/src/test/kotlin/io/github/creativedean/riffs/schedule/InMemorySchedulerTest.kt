// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import java.time.LocalDateTime

class InMemorySchedulerTest : SchedulerContract() {
    private var scheduler = InMemoryScheduler()

    override fun newScheduler(): Scheduler {
        scheduler = InMemoryScheduler()
        return scheduler
    }

    override fun pending(): Map<String, LocalDateTime> = scheduler.alarms
}
