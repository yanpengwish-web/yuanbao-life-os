package com.yuanbao.finance.domain.analysis

import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.PortfolioHolding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioAnalyzerTest {
    @Test
    fun weightedExposureWithinConfiguredBandIsReasonable() {
        val analysis = PortfolioAnalyzer.analyze(
            holdings = listOf(
                holding(1, "现金", AssetType.CASH, 50_000L),
                holding(2, "沪深300", AssetType.INDEX_FUND, 40_000L),
                holding(3, "短债", AssetType.BOND_FUND, 10_000L)
            ),
            policy = PortfolioPolicy(
                targetRiskExposureRatio = 0.50,
                toleranceRatio = 0.10,
                maxSingleFundRatio = 0.90,
                minimumNonCashHoldingCount = 2
            )
        )

        assertEquals(PositionAssessment.REASONABLE, analysis.assessment)
        assertEquals(100_000L, analysis.totalAssetsMinor)
        assertEquals(50_000L, analysis.nonCashInvestedMinor)
        assertEquals(0.50, analysis.positionRatio, 0.0001)
        assertEquals(0.415, analysis.riskExposureRatio, 0.0001)
        assertEquals(8_500L, analysis.suggestedRiskAssetChangeMinor)
        assertTrue(analysis.diversificationIsReasonable)
        assertTrue(analysis.calculationSteps.any { it.key == "weighted_risk_assets" })
    }

    @Test
    fun highStockPositionReportsReductionAndConcentration() {
        val analysis = PortfolioAnalyzer.analyze(
            holdings = listOf(
                holding(1, "现金", AssetType.CASH, 10_000L),
                holding(2, "单一股票", AssetType.STOCK, 90_000L)
            ),
            policy = PortfolioPolicy(
                targetRiskExposureRatio = 0.50,
                toleranceRatio = 0.05,
                maxSingleStockRatio = 0.20,
                minimumNonCashHoldingCount = 1
            )
        )

        assertEquals(PositionAssessment.ABOVE_TARGET, analysis.assessment)
        assertEquals(0.90, analysis.riskExposureRatio, 0.0001)
        assertEquals(-40_000L, analysis.suggestedRiskAssetChangeMinor)
        assertEquals("单一股票", analysis.concentrationFindings.single().label)
        assertFalse(analysis.diversificationIsReasonable)
        assertTrue("CONCENTRATION_LIMIT_EXCEEDED" in analysis.warnings)
    }

    @Test
    fun protectedReserveChangesRiskBudgetAndReportsCashShortfall() {
        val analysis = PortfolioAnalyzer.analyze(
            holdings = listOf(
                holding(1, "现金", AssetType.CASH, 10_000L),
                holding(2, "宽基指数", AssetType.INDEX_FUND, 50_000L)
            ),
            untrackedCashMinor = 40_000L,
            policy = PortfolioPolicy(
                targetRiskExposureRatio = 0.50,
                toleranceRatio = 0.05,
                minimumCashReserveMinor = 60_000L,
                maxSingleFundRatio = 1.0,
                minimumNonCashHoldingCount = 1
            )
        )

        // Total 100,000 - protected reserve 60,000 = 40,000 risk budget; 50,000 is 125%.
        assertEquals(1.25, analysis.riskExposureRatio, 0.0001)
        assertEquals(PositionAssessment.ABOVE_TARGET, analysis.assessment)
        assertEquals(10_000L, analysis.cashReserveShortfallMinor)
        assertTrue("CASH_RESERVE_SHORTFALL" in analysis.warnings)
        assertTrue("RISK_EXPOSURE_EXCEEDS_DISCRETIONARY_ASSETS" in analysis.warnings)
    }

    @Test
    fun emptyPortfolioHasExplicitEmptyAssessment() {
        val analysis = PortfolioAnalyzer.analyze(
            holdings = emptyList(),
            policy = PortfolioPolicy.forRiskProfile(RiskProfile.BALANCED)
        )

        assertEquals(PositionAssessment.EMPTY, analysis.assessment)
        assertEquals(0L, analysis.totalAssetsMinor)
        assertTrue("EMPTY_PORTFOLIO" in analysis.warnings)
    }

    @Test
    fun riskyHoldingWithFullyProtectedAssetsIsNotReportedAsReasonable() {
        val analysis = PortfolioAnalyzer.analyze(
            holdings = listOf(holding(1, "股票", AssetType.STOCK, 100_000L)),
            policy = PortfolioPolicy(
                targetRiskExposureRatio = 0.50,
                minimumCashReserveMinor = 100_000L,
                minimumNonCashHoldingCount = 1
            )
        )

        assertEquals(PositionAssessment.ABOVE_TARGET, analysis.assessment)
        assertEquals(-100_000L, analysis.suggestedRiskAssetChangeMinor)
        assertTrue("NO_DISCRETIONARY_BASE_WITH_RISK_ASSETS" in analysis.warnings)
    }

    private fun holding(
        id: Long,
        name: String,
        type: AssetType,
        amountMinor: Long
    ) = PortfolioHolding(
        id = id,
        name = name,
        assetType = type,
        marketValueMinor = amountMinor
    )
}
