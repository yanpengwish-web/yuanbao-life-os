package com.yuanbao.finance

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.yuanbao.finance.data.FinanceAppGraph
import com.yuanbao.finance.worker.FinanceDailyWorker
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class YuanbaoFinanceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FinanceAppGraph.init(this)
        scheduleFinanceMaintenance()
    }

    private fun scheduleFinanceMaintenance() {
        val workManager = WorkManager.getInstance(this)
        workManager.enqueueUniqueWork(
            CATCH_UP_WORK,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<FinanceDailyWorker>().build()
        )

        val now = ZonedDateTime.now()
        var nextRun = now.withHour(16).withMinute(10).withSecond(0).withNano(0)
        if (!nextRun.isAfter(now)) nextRun = nextRun.plusDays(1)
        val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1)
        val periodic = PeriodicWorkRequestBuilder<FinanceDailyWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            DAILY_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
    }

    companion object {
        private const val CATCH_UP_WORK = "yuanbao-finance-dca-catch-up"
        private const val DAILY_WORK = "yuanbao-finance-daily-maintenance"
    }
}
