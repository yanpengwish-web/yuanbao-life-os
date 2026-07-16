package com.yuanbao.finance.ui.model

import androidx.compose.runtime.Immutable

@Immutable
enum class ValuationLevel(val label: String) {
    VERY_LOW("显著低估"),
    LOW("偏低"),
    FAIR("适中"),
    HIGH("偏高"),
    VERY_HIGH("显著高估")
}

@Immutable
data class ValuationOverviewUiModel(
    val updatedAtText: String,
    val marketStatusText: String,
    val lowCount: Int,
    val fairCount: Int,
    val highCount: Int,
    val note: String = "估值用于观察长期位置，不代表短期涨跌。"
)

@Immutable
data class IndexValuationUiModel(
    val id: String,
    val name: String,
    val code: String,
    val marketLabel: String,
    val positionPercent: Int,
    val level: ValuationLevel,
    val peText: String,
    val pbText: String,
    val dailyChangeText: String,
    val isDailyChangePositive: Boolean,
    val updatedAtText: String,
    val explanation: String = ""
)

@Immutable
data class ValuationFilterUiModel(
    val id: String,
    val label: String,
    val count: Int? = null
)

@Immutable
data class PortfolioSummaryUiModel(
    val totalAssetsText: String,
    val investedAssetsText: String,
    val cashText: String,
    val totalProfitText: String,
    val totalProfitRateText: String,
    val isProfitPositive: Boolean,
    val updatedAtText: String
)

@Immutable
data class DcaPlanUiModel(
    val enabled: Boolean,
    val scheduleText: String,
    val amountText: String,
    val nextRunText: String
)

@Immutable
data class HoldingUiModel(
    val id: String,
    val name: String,
    val code: String,
    val typeLabel: String,
    val marketValueText: String,
    val profitText: String,
    val profitRateText: String,
    val isProfitPositive: Boolean,
    val weightPercent: Float,
    val weightText: String,
    val dcaPlan: DcaPlanUiModel? = null
)

@Immutable
enum class AllocationColorToken {
    GREEN,
    GOLD,
    BLUE,
    CORAL,
    PURPLE,
    SAGE,
    GRAY
}

@Immutable
data class AllocationSliceUiModel(
    val id: String,
    val label: String,
    val percent: Float,
    val percentText: String,
    val amountText: String,
    val colorToken: AllocationColorToken
)

@Immutable
enum class PortfolioRiskLevel(val label: String) {
    CONSERVATIVE("偏保守"),
    BALANCED("较均衡"),
    AGGRESSIVE("偏激进"),
    HIGH_RISK("高风险")
}

@Immutable
data class RiskScoreUiModel(
    val score: Int,
    val level: PortfolioRiskLevel,
    val title: String,
    val summary: String,
    val signals: List<String> = emptyList(),
    val methodologyText: String = "综合集中度、资产相关性、现金比例与波动风险计算"
)

@Immutable
data class NewsCategoryUiModel(
    val id: String,
    val label: String,
    val count: Int? = null
)

@Immutable
enum class NewsImportance(val label: String) {
    NORMAL("关注"),
    IMPORTANT("重要"),
    BREAKING("突发")
}

@Immutable
data class NewsItemUiModel(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val publishedAtText: String,
    val categoryLabel: String,
    val importance: NewsImportance = NewsImportance.NORMAL,
    val tags: List<String> = emptyList()
)

@Immutable
enum class DisclosureStatus {
    AVAILABLE,
    DELAYED,
    MANUAL
}

@Immutable
data class DisclosureUiModel(
    val id: String,
    val title: String,
    val description: String,
    val detailText: String = "",
    val status: DisclosureStatus = DisclosureStatus.AVAILABLE
)

@Immutable
data class FinanceSettingsUiModel(
    val valuationModel: DisclosureUiModel,
    val portfolioModel: DisclosureUiModel,
    val dataSources: List<DisclosureUiModel>,
    val lastBackupText: String,
    val backupItemCountText: String,
    val versionText: String,
    val privacyNote: String = "持仓截图仅在设备内处理；请勿上传包含身份证号、银行卡号等敏感信息的图片。"
)
