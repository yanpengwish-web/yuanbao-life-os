package com.yuanbao.finance.data.repository

import androidx.room.withTransaction
import com.yuanbao.finance.data.db.FinanceDatabase
import com.yuanbao.finance.data.entity.DcaContributionEntity
import com.yuanbao.finance.data.entity.DcaPlanEntity
import com.yuanbao.finance.data.entity.HoldingEntity
import com.yuanbao.finance.data.entity.IndexValuationEntity
import com.yuanbao.finance.data.entity.MarketNewsEntity
import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.Currency
import com.yuanbao.finance.domain.model.DcaContribution
import com.yuanbao.finance.domain.model.DcaFrequency
import com.yuanbao.finance.domain.model.DcaPlan
import com.yuanbao.finance.domain.model.HoldingDraft
import com.yuanbao.finance.domain.model.HoldingSource
import com.yuanbao.finance.domain.model.IndexValuation
import com.yuanbao.finance.domain.model.Market
import com.yuanbao.finance.domain.model.MarketNews
import com.yuanbao.finance.domain.model.NewsCategory
import com.yuanbao.finance.domain.model.NewsImportance
import com.yuanbao.finance.domain.model.PortfolioHolding
import com.yuanbao.finance.domain.model.ValuationBand
import com.yuanbao.finance.domain.trading.DcaScheduler
import com.yuanbao.finance.domain.trading.TradingDayCalendar
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class HoldingImportReport(
    val inserted: Int,
    val updated: Int,
    val skipped: Int,
    val holdingIds: List<Long>,
    val warnings: List<String>
)

data class DcaApplyReport(
    val appliedContributionCount: Int,
    val totalAddedMinor: Long,
    val appliedDates: List<LocalDate>,
    val hasMoreCatchUpWork: Boolean,
    val missingHoldingPlanIds: List<Long>
)

class FinanceRepository(private val database: FinanceDatabase) {
    private val dao = database.financeDao()

    fun observeHoldings(): Flow<List<PortfolioHolding>> =
        dao.observeHoldings().map { rows -> rows.map(HoldingEntity::toDomain) }

    suspend fun getHoldingsNow(): List<PortfolioHolding> =
        dao.getHoldingsNow().map(HoldingEntity::toDomain)

    suspend fun saveHolding(
        holding: PortfolioHolding,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Long {
        val normalized = holding.copy(
            name = holding.name.trim(),
            code = holding.code.normalizedCode(),
            accountName = holding.accountName.normalizedAccount(),
            updatedAtEpochMillis = nowEpochMillis
        )
        return if (normalized.id == 0L) {
            dao.insertHolding(normalized.toEntity(createdAtEpochMillis = nowEpochMillis))
        } else {
            val existing = dao.getHolding(normalized.id)
                ?: throw IllegalArgumentException("Holding ${normalized.id} does not exist")
            dao.updateHolding(
                normalized.toEntity(createdAtEpochMillis = existing.createdAtEpochMillis)
            )
            normalized.id
        }
    }

    suspend fun deleteHolding(id: Long) {
        dao.getHolding(id)?.let { dao.deleteHolding(it) }
    }

    /**
     * OCR imports are merge-only: an incomplete screenshot never deletes holdings that were not seen.
     * Code + account is preferred as the stable key, then exact normalized name + account.
     */
    suspend fun importHoldings(
        drafts: List<HoldingDraft>,
        accountName: String? = null,
        minimumConfidence: Double = 0.50,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): HoldingImportReport = database.withTransaction {
        require(minimumConfidence in 0.0..1.0)
        val normalizedAccount = accountName.normalizedAccount()
        var inserted = 0
        var updated = 0
        var skipped = 0
        val ids = mutableListOf<Long>()
        val warnings = mutableListOf<String>()

        drafts.forEach { draft ->
            if (draft.confidence < minimumConfidence || draft.marketValueMinor < 0L) {
                skipped += 1
                warnings += "SKIPPED_LOW_CONFIDENCE:${draft.name}"
                return@forEach
            }

            val code = draft.code.normalizedCode()
            val name = draft.name.trim()
            val existing = code?.let { dao.findHoldingByCode(it, normalizedAccount) }
                ?: dao.findHoldingByName(name, normalizedAccount)
            if (existing == null) {
                val id = dao.insertHolding(
                    HoldingEntity(
                        name = name,
                        code = code,
                        assetType = draft.assetType.name,
                        market = draft.market.name,
                        currency = draft.currency.name,
                        marketValueMinor = draft.marketValueMinor,
                        costValueMinor = draft.costValueMinor,
                        quantity = draft.quantity,
                        source = draft.source.name,
                        accountName = normalizedAccount,
                        createdAtEpochMillis = nowEpochMillis,
                        updatedAtEpochMillis = nowEpochMillis
                    )
                )
                inserted += 1
                ids += id
            } else {
                dao.updateHolding(
                    existing.copy(
                        name = name,
                        code = code ?: existing.code,
                        assetType = draft.assetType.name,
                        market = draft.market.name,
                        currency = draft.currency.name,
                        marketValueMinor = draft.marketValueMinor,
                        costValueMinor = draft.costValueMinor ?: existing.costValueMinor,
                        quantity = draft.quantity ?: existing.quantity,
                        source = draft.source.name,
                        updatedAtEpochMillis = nowEpochMillis
                    )
                )
                updated += 1
                ids += existing.id
            }
        }

        HoldingImportReport(inserted, updated, skipped, ids, warnings)
    }

    fun observeDcaPlans(): Flow<List<DcaPlan>> =
        dao.observeDcaPlans().map { rows -> rows.map(DcaPlanEntity::toDomain) }

    fun observeDcaContributions(planId: Long): Flow<List<DcaContribution>> =
        dao.observeContributions(planId).map { rows -> rows.map(DcaContributionEntity::toDomain) }

    suspend fun saveDcaPlan(
        plan: DcaPlan,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Long {
        require(dao.getHolding(plan.holdingId) != null) { "DCA holding does not exist" }
        val normalized = plan.copy(updatedAtEpochMillis = nowEpochMillis)
        return if (plan.id == 0L) {
            dao.insertDcaPlan(normalized.toEntity(createdAtEpochMillis = nowEpochMillis))
        } else {
            dao.updateDcaPlan(normalized.toEntity(createdAtEpochMillis = plan.createdAtEpochMillis))
            plan.id
        }
    }

    suspend fun deleteDcaPlan(planId: Long) = dao.deleteDcaPlan(planId)

    /** Safe to call repeatedly: the unique plan/date ledger makes each contribution idempotent. */
    suspend fun applyDcaThrough(
        throughDate: LocalDate,
        calendar: TradingDayCalendar,
        perPlanCatchUpLimit: Int = 366,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): DcaApplyReport = database.withTransaction {
        var appliedCount = 0
        var totalAdded = 0L
        var hasMore = false
        val appliedDates = linkedSetOf<LocalDate>()
        val missingHoldings = mutableListOf<Long>()

        dao.getEnabledDcaPlans().forEach { entity ->
            if (dao.getHolding(entity.holdingId) == null) {
                missingHoldings += entity.id
                return@forEach
            }
            val due = DcaScheduler.dueDates(
                plan = entity.toDomain(),
                throughDate = throughDate,
                calendar = calendar,
                limit = perPlanCatchUpLimit
            )
            hasMore = hasMore || due.hasMore
            due.dates.forEach { date ->
                val contributionId = dao.insertContribution(
                    DcaContributionEntity(
                        planId = entity.id,
                        holdingId = entity.holdingId,
                        tradingDateEpochDay = date.toEpochDay(),
                        amountMinor = entity.amountMinor,
                        createdAtEpochMillis = nowEpochMillis
                    )
                )
                if (contributionId != -1L) {
                    val rows = dao.addContributionToHolding(
                        holdingId = entity.holdingId,
                        amountMinor = entity.amountMinor,
                        updatedAtEpochMillis = nowEpochMillis
                    )
                    check(rows == 1) { "DCA holding disappeared during transaction" }
                    appliedCount += 1
                    totalAdded += entity.amountMinor
                    appliedDates += date
                }
            }
            due.dates.lastOrNull()?.let { lastDate ->
                dao.updateDcaLastApplied(entity.id, lastDate.toEpochDay(), nowEpochMillis)
            }
        }

        DcaApplyReport(
            appliedContributionCount = appliedCount,
            totalAddedMinor = totalAdded,
            appliedDates = appliedDates.toList().sorted(),
            hasMoreCatchUpWork = hasMore,
            missingHoldingPlanIds = missingHoldings
        )
    }

    fun observeIndexValuations(): Flow<List<IndexValuation>> =
        dao.observeIndexValuations().map { rows -> rows.map(IndexValuationEntity::toDomain) }

    suspend fun replaceIndexValuations(valuations: List<IndexValuation>) {
        database.withTransaction {
            dao.deleteAllIndexValuations()
            dao.upsertIndexValuations(valuations.map(IndexValuation::toEntity))
        }
    }

    fun observeMarketNews(limit: Int = 100): Flow<List<MarketNews>> {
        require(limit > 0)
        return dao.observeMarketNews(limit).map { rows -> rows.map(MarketNewsEntity::toDomain) }
    }

    suspend fun upsertMarketNews(news: List<MarketNews>) {
        dao.upsertMarketNews(news.map(MarketNews::toEntity))
    }

    suspend fun pruneMarketNews(olderThanEpochMillis: Long) {
        dao.deleteNewsOlderThan(olderThanEpochMillis)
    }
}

private fun String?.normalizedCode(): String? = this
    ?.trim()
    ?.uppercase()
    ?.replace(" ", "")
    ?.takeIf(String::isNotBlank)

private fun String?.normalizedAccount(): String? = this?.trim()?.takeIf(String::isNotBlank)

private fun HoldingEntity.toDomain() = PortfolioHolding(
    id = id,
    name = name,
    code = code,
    assetType = enumValueOrDefault(assetType, AssetType.OTHER),
    market = enumValueOrDefault(market, Market.OTHER),
    currency = enumValueOrDefault(currency, Currency.CNY),
    marketValueMinor = marketValueMinor,
    costValueMinor = costValueMinor,
    quantity = quantity,
    source = enumValueOrDefault(source, HoldingSource.IMPORT),
    accountName = accountName,
    riskWeightOverride = riskWeightOverride,
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun PortfolioHolding.toEntity(createdAtEpochMillis: Long) = HoldingEntity(
    id = id,
    name = name,
    code = code,
    assetType = assetType.name,
    market = market.name,
    currency = currency.name,
    marketValueMinor = marketValueMinor,
    costValueMinor = costValueMinor,
    quantity = quantity,
    source = source.name,
    accountName = accountName,
    riskWeightOverride = riskWeightOverride,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun DcaPlanEntity.toDomain() = DcaPlan(
    id = id,
    holdingId = holdingId,
    amountMinor = amountMinor,
    frequency = enumValueOrDefault(frequency, DcaFrequency.EVERY_TRADING_DAY),
    enabled = enabled,
    startDate = LocalDate.ofEpochDay(startDateEpochDay),
    lastAppliedDate = lastAppliedDateEpochDay?.let(LocalDate::ofEpochDay),
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun DcaPlan.toEntity(createdAtEpochMillis: Long) = DcaPlanEntity(
    id = id,
    holdingId = holdingId,
    amountMinor = amountMinor,
    frequency = frequency.name,
    enabled = enabled,
    startDateEpochDay = startDate.toEpochDay(),
    lastAppliedDateEpochDay = lastAppliedDate?.toEpochDay(),
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun DcaContributionEntity.toDomain() = DcaContribution(
    id = id,
    planId = planId,
    holdingId = holdingId,
    tradingDate = LocalDate.ofEpochDay(tradingDateEpochDay),
    amountMinor = amountMinor,
    createdAtEpochMillis = createdAtEpochMillis
)

private fun IndexValuation.toEntity() = IndexValuationEntity(
    indexCode = indexCode,
    displayName = displayName,
    market = market.name,
    valuationPercentile = valuationPercentile,
    peTtm = peTtm,
    pbMrq = pbMrq,
    band = band.name,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    asOfDateEpochDay = asOfDate.toEpochDay(),
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun IndexValuationEntity.toDomain() = IndexValuation(
    indexCode = indexCode,
    displayName = displayName,
    market = enumValueOrDefault(market, Market.OTHER),
    valuationPercentile = valuationPercentile,
    peTtm = peTtm,
    pbMrq = pbMrq,
    band = enumValueOrDefault(band, ValuationBand.UNKNOWN),
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    asOfDate = LocalDate.ofEpochDay(asOfDateEpochDay),
    updatedAtEpochMillis = updatedAtEpochMillis
)

private fun MarketNews.toEntity() = MarketNewsEntity(
    id = id,
    title = title,
    summary = summary,
    category = category.name,
    importance = importance.name,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    publishedAtEpochMillis = publishedAtEpochMillis,
    fetchedAtEpochMillis = fetchedAtEpochMillis
)

private fun MarketNewsEntity.toDomain() = MarketNews(
    id = id,
    title = title,
    summary = summary,
    category = enumValueOrDefault(category, NewsCategory.OTHER),
    importance = enumValueOrDefault(importance, NewsImportance.NORMAL),
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    publishedAtEpochMillis = publishedAtEpochMillis,
    fetchedAtEpochMillis = fetchedAtEpochMillis
)

private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback

