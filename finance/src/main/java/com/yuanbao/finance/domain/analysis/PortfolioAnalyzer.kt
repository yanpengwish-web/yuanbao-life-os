package com.yuanbao.finance.domain.analysis

import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.PortfolioHolding
import kotlin.math.roundToLong

enum class RiskProfile(val targetRiskExposureRatio: Double) {
    CONSERVATIVE(0.25),
    BALANCED(0.50),
    GROWTH(0.70),
    AGGRESSIVE(0.85)
}

/**
 * All ratios use 0.0..1.0 rather than percentages. The defaults are policy choices,
 * not investment promises, and callers can override every threshold.
 */
data class PortfolioPolicy(
    val targetRiskExposureRatio: Double,
    val toleranceRatio: Double = 0.10,
    val minimumCashReserveMinor: Long = 0L,
    val maxSingleStockRatio: Double = 0.10,
    val maxSingleFundRatio: Double = 0.30,
    val minimumNonCashHoldingCount: Int = 3
) {
    init {
        require(targetRiskExposureRatio in 0.0..1.0)
        require(toleranceRatio in 0.0..1.0)
        require(minimumCashReserveMinor >= 0L)
        require(maxSingleStockRatio in 0.0..1.0)
        require(maxSingleFundRatio in 0.0..1.0)
        require(minimumNonCashHoldingCount >= 1)
    }

    val lowerRiskExposureRatio: Double
        get() = (targetRiskExposureRatio - toleranceRatio).coerceAtLeast(0.0)

    val upperRiskExposureRatio: Double
        get() = (targetRiskExposureRatio + toleranceRatio).coerceAtMost(1.0)

    companion object {
        fun forRiskProfile(
            profile: RiskProfile,
            minimumCashReserveMinor: Long = 0L
        ): PortfolioPolicy = PortfolioPolicy(
            targetRiskExposureRatio = profile.targetRiskExposureRatio,
            minimumCashReserveMinor = minimumCashReserveMinor
        )
    }
}

enum class PositionAssessment {
    EMPTY,
    BELOW_TARGET,
    REASONABLE,
    ABOVE_TARGET
}

data class AllocationSlice(
    val holdingId: Long,
    val label: String,
    val amountMinor: Long,
    val portfolioRatio: Double,
    val assetType: AssetType
)

data class ConcentrationFinding(
    val holdingId: Long,
    val label: String,
    val actualRatio: Double,
    val allowedRatio: Double
)

data class CalculationStep(
    val key: String,
    val formula: String,
    val value: Double,
    val explanation: String
)

data class PortfolioAnalysis(
    val assessment: PositionAssessment,
    val totalAssetsMinor: Long,
    val nonCashInvestedMinor: Long,
    val liquidCashMinor: Long,
    val cashReserveShortfallMinor: Long,
    /** Non-cash holdings divided by all assets. */
    val positionRatio: Double,
    /** Sum(value * risk weight) divided by assets above the protected cash reserve. */
    val riskExposureRatio: Double,
    val targetLowerRatio: Double,
    val targetUpperRatio: Double,
    /** Positive means add risk assets; negative means reduce them. */
    val suggestedRiskAssetChangeMinor: Long,
    val allocation: List<AllocationSlice>,
    val concentrationFindings: List<ConcentrationFinding>,
    val diversificationIsReasonable: Boolean,
    val calculationSteps: List<CalculationStep>,
    val warnings: List<String>
)

/**
 * Deterministic and auditable portfolio analysis. It does not forecast returns.
 * A holding's risk exposure is market value multiplied by its explicit/default risk weight.
 */
object PortfolioAnalyzer {
    fun analyze(
        holdings: List<PortfolioHolding>,
        policy: PortfolioPolicy,
        untrackedCashMinor: Long = 0L
    ): PortfolioAnalysis {
        require(untrackedCashMinor >= 0L) { "Untracked cash cannot be negative" }

        val holdingTotal = holdings.sumOf { it.marketValueMinor }
        val totalAssets = safeAdd(holdingTotal, untrackedCashMinor)
        val cashEquivalentHoldings = holdings
            .filter { it.assetType.countsAsCashReserve }
            .sumOf { it.marketValueMinor }
        val liquidCash = safeAdd(cashEquivalentHoldings, untrackedCashMinor)
        val nonCash = holdings
            .filterNot { it.assetType.countsAsCashReserve }
            .sumOf { it.marketValueMinor }

        if (totalAssets == 0L) {
            return PortfolioAnalysis(
                assessment = PositionAssessment.EMPTY,
                totalAssetsMinor = 0L,
                nonCashInvestedMinor = 0L,
                liquidCashMinor = 0L,
                cashReserveShortfallMinor = policy.minimumCashReserveMinor,
                positionRatio = 0.0,
                riskExposureRatio = 0.0,
                targetLowerRatio = policy.lowerRiskExposureRatio,
                targetUpperRatio = policy.upperRiskExposureRatio,
                suggestedRiskAssetChangeMinor = 0L,
                allocation = emptyList(),
                concentrationFindings = emptyList(),
                diversificationIsReasonable = false,
                calculationSteps = emptyList(),
                warnings = listOf("EMPTY_PORTFOLIO")
            )
        }

        val protectedReserve = policy.minimumCashReserveMinor.coerceAtMost(totalAssets)
        val riskBudgetBase = (totalAssets - protectedReserve).coerceAtLeast(0L)
        val weightedRiskMinor = holdings.sumOf {
            it.marketValueMinor.toDouble() * it.effectiveRiskWeight
        }
        val hasRiskWithoutBudgetBase = riskBudgetBase == 0L && weightedRiskMinor > 0.0
        val riskExposure = when {
            riskBudgetBase > 0L -> weightedRiskMinor / riskBudgetBase.toDouble()
            hasRiskWithoutBudgetBase -> 1.0
            else -> 0.0
        }
        val targetRiskMinor = riskBudgetBase.toDouble() * policy.targetRiskExposureRatio
        val suggestedChange = (targetRiskMinor - weightedRiskMinor).roundToLong()
        val positionRatio = nonCash.toDouble() / totalAssets.toDouble()

        val assessment = when {
            hasRiskWithoutBudgetBase -> PositionAssessment.ABOVE_TARGET
            riskBudgetBase == 0L -> PositionAssessment.REASONABLE
            riskExposure < policy.lowerRiskExposureRatio -> PositionAssessment.BELOW_TARGET
            riskExposure > policy.upperRiskExposureRatio -> PositionAssessment.ABOVE_TARGET
            else -> PositionAssessment.REASONABLE
        }

        val allocation = holdings
            .filter { it.marketValueMinor > 0L }
            .sortedByDescending { it.marketValueMinor }
            .map {
                AllocationSlice(
                    holdingId = it.id,
                    label = it.name,
                    amountMinor = it.marketValueMinor,
                    portfolioRatio = it.marketValueMinor.toDouble() / totalAssets.toDouble(),
                    assetType = it.assetType
                )
            }

        val concentrationBase = nonCash.coerceAtLeast(1L)
        val concentrationFindings = holdings
            .asSequence()
            .filterNot { it.assetType.countsAsCashReserve }
            .map { holding ->
                val actual = holding.marketValueMinor.toDouble() / concentrationBase.toDouble()
                val allowed = if (holding.assetType == AssetType.STOCK) {
                    policy.maxSingleStockRatio
                } else {
                    policy.maxSingleFundRatio
                }
                Triple(holding, actual, allowed)
            }
            .filter { (_, actual, allowed) -> actual > allowed }
            .map { (holding, actual, allowed) ->
                ConcentrationFinding(holding.id, holding.name, actual, allowed)
            }
            .sortedByDescending { it.actualRatio - it.allowedRatio }
            .toList()

        val nonCashHoldingCount = holdings.count {
            !it.assetType.countsAsCashReserve && it.marketValueMinor > 0L
        }
        val diversificationIsReasonable =
            concentrationFindings.isEmpty() && nonCashHoldingCount >= policy.minimumNonCashHoldingCount
        val cashShortfall = (policy.minimumCashReserveMinor - liquidCash).coerceAtLeast(0L)
        val warnings = buildList {
            if (cashShortfall > 0L) add("CASH_RESERVE_SHORTFALL")
            if (concentrationFindings.isNotEmpty()) add("CONCENTRATION_LIMIT_EXCEEDED")
            if (nonCashHoldingCount in 1 until policy.minimumNonCashHoldingCount) {
                add("TOO_FEW_NON_CASH_HOLDINGS")
            }
            if (holdings.any { it.assetType == AssetType.OTHER }) add("UNKNOWN_ASSET_RISK_WEIGHT")
            if (riskExposure > 1.0) add("RISK_EXPOSURE_EXCEEDS_DISCRETIONARY_ASSETS")
            if (hasRiskWithoutBudgetBase) add("NO_DISCRETIONARY_BASE_WITH_RISK_ASSETS")
        }

        val steps = listOf(
            CalculationStep(
                key = "position_ratio",
                formula = "nonCashInvested / totalAssets",
                value = positionRatio,
                explanation = "$nonCash / $totalAssets"
            ),
            CalculationStep(
                key = "weighted_risk_assets",
                formula = "sum(holdingMarketValue * holdingRiskWeight)",
                value = weightedRiskMinor,
                explanation = holdings.joinToString(" + ") {
                    "${it.marketValueMinor}*${it.effectiveRiskWeight}"
                }
            ),
            CalculationStep(
                key = "risk_budget_base",
                formula = "totalAssets - protectedCashReserve",
                value = riskBudgetBase.toDouble(),
                explanation = "$totalAssets - $protectedReserve"
            ),
            CalculationStep(
                key = "risk_exposure_ratio",
                formula = "weightedRiskAssets / riskBudgetBase",
                value = riskExposure,
                explanation = if (riskBudgetBase == 0L) "No discretionary assets" else {
                    "$weightedRiskMinor / $riskBudgetBase"
                }
            ),
            CalculationStep(
                key = "target_adjustment",
                formula = "riskBudgetBase * targetRatio - weightedRiskAssets",
                value = suggestedChange.toDouble(),
                explanation = "$riskBudgetBase*${policy.targetRiskExposureRatio} - $weightedRiskMinor"
            )
        )

        return PortfolioAnalysis(
            assessment = assessment,
            totalAssetsMinor = totalAssets,
            nonCashInvestedMinor = nonCash,
            liquidCashMinor = liquidCash,
            cashReserveShortfallMinor = cashShortfall,
            positionRatio = positionRatio,
            riskExposureRatio = riskExposure,
            targetLowerRatio = policy.lowerRiskExposureRatio,
            targetUpperRatio = policy.upperRiskExposureRatio,
            suggestedRiskAssetChangeMinor = suggestedChange,
            allocation = allocation,
            concentrationFindings = concentrationFindings,
            diversificationIsReasonable = diversificationIsReasonable,
            calculationSteps = steps,
            warnings = warnings
        )
    }

    private fun safeAdd(left: Long, right: Long): Long {
        if (right > 0L && left > Long.MAX_VALUE - right) {
            throw IllegalArgumentException("Portfolio amount is too large")
        }
        return left + right
    }
}
