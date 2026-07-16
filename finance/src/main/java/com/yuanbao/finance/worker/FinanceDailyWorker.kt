package com.yuanbao.finance.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yuanbao.finance.data.FinanceAppGraph
import com.yuanbao.finance.domain.trading.OfficialTradingCalendars
import com.yuanbao.finance.market.IndexValuationRepository
import java.time.LocalDate

class FinanceDailyWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        FinanceAppGraph.init(applicationContext)
        return runCatching {
            FinanceAppGraph.repository.applyDcaThrough(
                throughDate = LocalDate.now(),
                calendar = OfficialTradingCalendars.chinaA()
            )
            // Quote refresh is best-effort; planned contributions must still run while offline.
            runCatching { IndexValuationRepository(applicationContext).load(forceRefresh = true) }
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
