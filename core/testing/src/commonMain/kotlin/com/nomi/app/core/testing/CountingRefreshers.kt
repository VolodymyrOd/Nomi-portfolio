package com.nomi.app.core.testing

import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.gateway.WidgetRefresher

class CountingWidgetRefresher : WidgetRefresher {
    var refreshCount = 0
        private set

    override suspend fun refresh() {
        refreshCount++
    }
}

class CountingReminderRefresher : ReminderRefresher {
    var refreshCount = 0
        private set

    override suspend fun refresh() {
        refreshCount++
    }
}
