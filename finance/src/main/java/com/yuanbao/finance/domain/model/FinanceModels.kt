package com.yuanbao.finance.domain.model

import java.time.LocalDate

/**
 * Amounts in the finance core are stored in the currency's minor unit (fen/cents).
 * This keeps persistence and DCA arithmetic exact; UI code may format them as needed.
 */
enum class Currency {
    CNY,
    HKD,
    USD
}

enum class Market {
    CHINA_A,
    HONG_KONG,
    UNITED_STATES,
    GLOBAL,
    OTHER
}

/**
 * [defaultRiskWeight] is a transparent, deliberately conservative exposure proxy.
 * It is configurable per holding when a more precise look-through weight is available.
 */
enum class AssetType(val defaultRiskWeight: Double, val countsAsCashReserve: Boolean = false) {
    STOCK(1.00),
    INDEX_FUND(1.00),
    EQUITY_FUND(0.95),
    BALANCED_FUND(0.60),
    BOND_FUND(0.15),
    MONEY_MARKET(0.02, countsAsCashReserve = true),
    CASH(0.00, countsAsCashReserve = true),
    REIT(0.70),
    COMMODITY(0.50),
    OTHER(0.50)
}

enum class HoldingSource {
    MANUAL,
    ALIPAY,
    TONGHUASHUN,
    OCR,
    IMPORT
}

data class PortfolioHolding(
    val id: Long = 0,
    val name: String,
    val code: String? = null,
    val assetType: AssetType = AssetType.OTHER,
    val market: Market = Market.OTHER,
    val currency: Currency = Currency.CNY,
    val marketValueMinor: Long,
    val costValueMinor: Long? = null,
    val quantity: Double? = null,
    val source: HoldingSource = HoldingSource.MANUAL,
    val accountName: String? = null,
    val riskWeightOverride: Double? = null,
    val updatedAtEpochMillis: Long = 0L
) {
    init {
        require(name.isNotBlank()) { "Holding name cannot be blank" }
        require(marketValueMinor >= 0L) { "Market value cannot be negative" }
        require(costValueMinor == null || costValueMinor >= 0L) { "Cost value cannot be negative" }
        require(quantity == null || quantity >= 0.0) { "Quantity cannot be negative" }
        require(riskWeightOverride == null || riskWeightOverride in 0.0..1.0) {
            "Risk weight override must be between 0 and 1"
        }
    }

    val effectiveRiskWeight: Double
        get() = riskWeightOverride ?: assetType.defaultRiskWeight
}

/** A parser-friendly holding that has not been persisted yet. */
data class HoldingDraft(
    val name: String,
    val code: String? = null,
    val assetType: AssetType = AssetType.OTHER,
    val market: Market = Market.OTHER,
    val currency: Currency = Currency.CNY,
    val marketValueMinor: Long,
    val costValueMinor: Long? = null,
    val quantity: Double? = null,
    val source: HoldingSource = HoldingSource.OCR,
    val confidence: Double = 1.0,
    val rawText: String = ""
) {
    init {
        require(name.isNotBlank()) { "Holding name cannot be blank" }
        require(marketValueMinor >= 0L) { "Market value cannot be negative" }
        require(costValueMinor == null || costValueMinor >= 0L) { "Cost value cannot be negative" }
        require(quantity == null || quantity >= 0.0) { "Quantity cannot be negative" }
        require(confidence in 0.0..1.0) { "Confidence must be between 0 and 1" }
    }
}

enum class DcaFrequency {
    EVERY_TRADING_DAY
}

data class DcaPlan(
    val id: Long = 0,
    val holdingId: Long,
    val amountMinor: Long,
    val frequency: DcaFrequency = DcaFrequency.EVERY_TRADING_DAY,
    val enabled: Boolean = true,
    val startDate: LocalDate,
    val lastAppliedDate: LocalDate? = null,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L
) {
    init {
        require(holdingId > 0L) { "A DCA plan must reference a persisted holding" }
        require(amountMinor > 0L) { "DCA amount must be positive" }
        require(lastAppliedDate == null || !lastAppliedDate.isBefore(startDate.minusDays(1))) {
            "Last-applied date cannot precede the plan start"
        }
    }
}

data class DcaContribution(
    val id: Long = 0,
    val planId: Long,
    val holdingId: Long,
    val tradingDate: LocalDate,
    val amountMinor: Long,
    val createdAtEpochMillis: Long
)

enum class ValuationBand {
    VERY_LOW,
    LOW,
    FAIR,
    HIGH,
    VERY_HIGH,
    UNKNOWN;

    companion object {
        fun fromPercentile(percentile: Double?): ValuationBand = when {
            percentile == null || percentile.isNaN() -> UNKNOWN
            percentile < 0.0 || percentile > 100.0 -> UNKNOWN
            percentile <= 20.0 -> VERY_LOW
            percentile <= 40.0 -> LOW
            percentile <= 60.0 -> FAIR
            percentile <= 80.0 -> HIGH
            else -> VERY_HIGH
        }
    }
}

data class IndexValuation(
    val indexCode: String,
    val displayName: String,
    val market: Market,
    /** Historical valuation percentile on a 0..100 scale. */
    val valuationPercentile: Double,
    val peTtm: Double? = null,
    val pbMrq: Double? = null,
    val band: ValuationBand = ValuationBand.fromPercentile(valuationPercentile),
    val sourceName: String,
    val sourceUrl: String? = null,
    val asOfDate: LocalDate,
    val updatedAtEpochMillis: Long
) {
    init {
        require(indexCode.isNotBlank()) { "Index code cannot be blank" }
        require(displayName.isNotBlank()) { "Index name cannot be blank" }
        require(valuationPercentile in 0.0..100.0) { "Valuation percentile must be 0..100" }
        require(peTtm == null || peTtm >= 0.0) { "PE cannot be negative" }
        require(pbMrq == null || pbMrq >= 0.0) { "PB cannot be negative" }
        require(sourceName.isNotBlank()) { "Valuation source is required" }
    }
}

enum class NewsCategory {
    MAJOR_EVENT,
    MARKET_DIRECTION,
    POLICY,
    OTHER
}

enum class NewsImportance {
    LOW,
    NORMAL,
    HIGH
}

data class MarketNews(
    val id: String,
    val title: String,
    val summary: String,
    val category: NewsCategory,
    val importance: NewsImportance = NewsImportance.NORMAL,
    val sourceName: String,
    val sourceUrl: String? = null,
    val publishedAtEpochMillis: Long,
    val fetchedAtEpochMillis: Long
) {
    init {
        require(id.isNotBlank()) { "News id cannot be blank" }
        require(title.isNotBlank()) { "News title cannot be blank" }
        require(sourceName.isNotBlank()) { "News source cannot be blank" }
    }
}

