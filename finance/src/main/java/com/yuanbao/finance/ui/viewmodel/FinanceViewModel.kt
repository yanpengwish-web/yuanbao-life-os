package com.yuanbao.finance.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.yuanbao.finance.BuildConfig
import com.yuanbao.finance.data.repository.FinanceRepository
import com.yuanbao.finance.domain.analysis.PortfolioAnalysis
import com.yuanbao.finance.domain.analysis.PortfolioAnalyzer
import com.yuanbao.finance.domain.analysis.PortfolioPolicy
import com.yuanbao.finance.domain.analysis.PositionAssessment
import com.yuanbao.finance.domain.analysis.RiskProfile
import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.Currency
import com.yuanbao.finance.domain.model.DcaPlan
import com.yuanbao.finance.domain.model.HoldingDraft
import com.yuanbao.finance.domain.model.HoldingSource
import com.yuanbao.finance.domain.model.Market
import com.yuanbao.finance.domain.model.PortfolioHolding
import com.yuanbao.finance.domain.trading.OfficialTradingCalendars
import com.yuanbao.finance.market.IndexValuation
import com.yuanbao.finance.market.IndexValuationRepository
import com.yuanbao.finance.market.ValuationZone
import com.yuanbao.finance.news.MarketNews
import com.yuanbao.finance.news.MarketNewsRepository
import com.yuanbao.finance.news.NewsCategory
import com.yuanbao.finance.ocr.PortfolioScreenshotParser
import com.yuanbao.finance.ocr.ScreenshotParseResult
import com.yuanbao.finance.ocr.ScreenshotSource
import com.yuanbao.finance.ocr.ScreenshotTextRecognizer
import com.yuanbao.finance.ui.model.AllocationColorToken
import com.yuanbao.finance.ui.model.AllocationSliceUiModel
import com.yuanbao.finance.ui.model.DcaPlanUiModel
import com.yuanbao.finance.ui.model.DisclosureStatus
import com.yuanbao.finance.ui.model.DisclosureUiModel
import com.yuanbao.finance.ui.model.FinanceSettingsUiModel
import com.yuanbao.finance.ui.model.HoldingUiModel
import com.yuanbao.finance.ui.model.IndexValuationUiModel
import com.yuanbao.finance.ui.model.NewsCategoryUiModel
import com.yuanbao.finance.ui.model.NewsImportance
import com.yuanbao.finance.ui.model.NewsItemUiModel
import com.yuanbao.finance.ui.model.PortfolioRiskLevel
import com.yuanbao.finance.ui.model.PortfolioSummaryUiModel
import com.yuanbao.finance.ui.model.RiskScoreUiModel
import com.yuanbao.finance.ui.model.ValuationFilterUiModel
import com.yuanbao.finance.ui.model.ValuationLevel
import com.yuanbao.finance.ui.model.ValuationOverviewUiModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PortfolioScreenBundle(
    val rawHoldings: List<PortfolioHolding> = emptyList(),
    val rawPlans: List<DcaPlan> = emptyList(),
    val summary: PortfolioSummaryUiModel? = null,
    val holdings: List<HoldingUiModel> = emptyList(),
    val allocation: List<AllocationSliceUiModel> = emptyList(),
    val riskScore: RiskScoreUiModel? = null
)

class FinanceViewModel(
    application: Application,
    private val repository: FinanceRepository
) : AndroidViewModel(application) {
    private val valuationRepository = IndexValuationRepository(application)
    private val newsRepository = MarketNewsRepository()
    private val parser = PortfolioScreenshotParser()
    private val preferences = application.getSharedPreferences("finance_settings", 0)
    private val analysisPolicy = PortfolioPolicy.forRiskProfile(RiskProfile.BALANCED)

    val portfolio: StateFlow<PortfolioScreenBundle> = combine(
        repository.observeHoldings(),
        repository.observeDcaPlans()
    ) { holdings, plans -> buildPortfolioBundle(holdings, plans) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PortfolioScreenBundle())

    private val _valuationItems = MutableStateFlow<List<IndexValuationUiModel>>(emptyList())
    val valuationItems = _valuationItems.asStateFlow()
    private val _valuationOverview = MutableStateFlow<ValuationOverviewUiModel?>(null)
    val valuationOverview = _valuationOverview.asStateFlow()
    private val _valuationRefreshing = MutableStateFlow(false)
    val valuationRefreshing = _valuationRefreshing.asStateFlow()
    private val _valuationError = MutableStateFlow<String?>(null)
    val valuationError = _valuationError.asStateFlow()

    private val _newsItems = MutableStateFlow<List<NewsItemUiModel>>(emptyList())
    val newsItems = _newsItems.asStateFlow()
    private val _rawNews = MutableStateFlow<List<MarketNews>>(emptyList())
    private val _newsRefreshing = MutableStateFlow(false)
    val newsRefreshing = _newsRefreshing.asStateFlow()
    private val _newsError = MutableStateFlow<String?>(null)
    val newsError = _newsError.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting = _isImporting.asStateFlow()
    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage = _importMessage.asStateFlow()
    private val _pendingImport = MutableStateFlow<ScreenshotParseResult?>(null)
    val pendingImport = _pendingImport.asStateFlow()

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy = _backupBusy.asStateFlow()
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage = _backupMessage.asStateFlow()
    private val _lastBackupAt = MutableStateFlow(preferences.getLong(LAST_BACKUP_AT, 0L))

    val settings: StateFlow<FinanceSettingsUiModel> = combine(portfolio, _lastBackupAt) { bundle, lastBackup ->
        buildSettings(bundle.rawHoldings.size, bundle.rawPlans.size, lastBackup)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildSettings(0, 0, _lastBackupAt.value)
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        refreshValuations()
        refreshNews()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.applyDcaThrough(LocalDate.now(), OfficialTradingCalendars.chinaA())
            }
        }
    }

    fun valuationFilters(): List<ValuationFilterUiModel> {
        val items = _valuationItems.value
        return listOf(
            ValuationFilterUiModel("all", "全部", items.size),
            ValuationFilterUiModel("low", "偏低", items.count { it.level <= ValuationLevel.LOW }),
            ValuationFilterUiModel("fair", "适中", items.count { it.level == ValuationLevel.FAIR }),
            ValuationFilterUiModel("high", "偏高", items.count { it.level >= ValuationLevel.HIGH })
        )
    }

    fun filteredValuations(filterId: String): List<IndexValuationUiModel> = when (filterId) {
        "low" -> _valuationItems.value.filter { it.level <= ValuationLevel.LOW }
        "fair" -> _valuationItems.value.filter { it.level == ValuationLevel.FAIR }
        "high" -> _valuationItems.value.filter { it.level >= ValuationLevel.HIGH }
        else -> _valuationItems.value
    }

    fun refreshValuations(force: Boolean = false) {
        if (_valuationRefreshing.value) return
        viewModelScope.launch {
            _valuationRefreshing.value = true
            runCatching { valuationRepository.load(forceRefresh = force) }
                .onSuccess { values ->
                    _valuationItems.value = values.map(::toValuationUi)
                    _valuationOverview.value = buildValuationOverview(values)
                    _valuationError.value = if (values.any { it.isLive }) null
                    else "暂未连上行情源，当前显示离线参考基准"
                }
                .onFailure {
                    _valuationError.value = "估值更新失败，请稍后重试"
                }
            _valuationRefreshing.value = false
        }
    }

    fun newsCategories(): List<NewsCategoryUiModel> {
        val items = _rawNews.value
        return listOf(
            NewsCategoryUiModel("all", "全部", items.size),
            NewsCategoryUiModel("event", "大事件", items.count { it.category == NewsCategory.EVENT }),
            NewsCategoryUiModel("trend", "风向", items.count { it.category == NewsCategory.TREND }),
            NewsCategoryUiModel("policy", "政策", items.count { it.category == NewsCategory.POLICY })
        )
    }

    fun filteredNews(categoryId: String): List<NewsItemUiModel> {
        val ids = when (categoryId) {
            "event" -> _rawNews.value.filter { it.category == NewsCategory.EVENT }.map { it.id }.toSet()
            "trend" -> _rawNews.value.filter { it.category == NewsCategory.TREND }.map { it.id }.toSet()
            "policy" -> _rawNews.value.filter { it.category == NewsCategory.POLICY }.map { it.id }.toSet()
            else -> return _newsItems.value
        }
        return _newsItems.value.filter { it.id in ids }
    }

    fun newsUrl(id: String): String? = _rawNews.value.firstOrNull { it.id == id }?.url

    fun refreshNews() {
        if (_newsRefreshing.value) return
        viewModelScope.launch {
            _newsRefreshing.value = true
            runCatching { newsRepository.load() }
                .onSuccess { values ->
                    _rawNews.value = values
                    _newsItems.value = values.map(::toNewsUi)
                    _newsError.value = null
                }
                .onFailure { _newsError.value = "要闻更新失败，请稍后重试" }
            _newsRefreshing.value = false
        }
    }

    fun recognizeScreenshot(uri: Uri, sourceHint: ScreenshotSource = ScreenshotSource.UNKNOWN) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            _importMessage.value = "正在设备内识别截图…"
            runCatching {
                withContext(Dispatchers.Default) {
                    val image = InputImage.fromFilePath(getApplication(), uri)
                    ScreenshotTextRecognizer().use { recognizer ->
                        parser.parse(recognizer.recognize(image), sourceHint)
                    }
                }
            }.onSuccess { result ->
                if (result.holdings.isEmpty()) {
                    _importMessage.value = "没有识别到可靠的持仓，请换一张清晰完整的截图"
                } else {
                    _pendingImport.value = result
                    _importMessage.value = "识别到 ${result.holdings.size} 项，请核对后添加"
                }
            }.onFailure {
                _importMessage.value = "截图识别失败，请重试或手动添加"
            }
            _isImporting.value = false
        }
    }

    fun dismissPendingImport() {
        _pendingImport.value = null
    }

    fun confirmPendingImport() {
        val result = _pendingImport.value ?: return
        viewModelScope.launch {
            runCatching { repository.importHoldings(result.holdings, minimumConfidence = 0.50) }
                .onSuccess { report ->
                    _pendingImport.value = null
                    _importMessage.value = "已新增 ${report.inserted} 项、更新 ${report.updated} 项" +
                        if (report.skipped > 0) "，跳过 ${report.skipped} 项低置信度内容" else ""
                }
                .onFailure { _messages.tryEmit("导入失败：请检查识别结果") }
        }
    }

    fun saveManualHolding(
        existingId: Long = 0L,
        name: String,
        code: String?,
        assetType: AssetType,
        marketValueMinor: Long,
        costValueMinor: Long?
    ) {
        if (name.isBlank() || marketValueMinor < 0L) return
        val existing = portfolio.value.rawHoldings.firstOrNull { it.id == existingId }
        viewModelScope.launch {
            runCatching {
                repository.saveHolding(
                    PortfolioHolding(
                        id = existingId,
                        name = name.trim(),
                        code = code?.trim()?.takeIf { it.isNotBlank() },
                        assetType = assetType,
                        market = existing?.market ?: marketFor(code),
                        currency = existing?.currency ?: Currency.CNY,
                        marketValueMinor = marketValueMinor,
                        costValueMinor = costValueMinor,
                        quantity = existing?.quantity,
                        source = if (existingId == 0L) HoldingSource.MANUAL else existing?.source ?: HoldingSource.MANUAL,
                        accountName = existing?.accountName,
                        riskWeightOverride = existing?.riskWeightOverride,
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }.onSuccess { _messages.tryEmit(if (existingId == 0L) "已添加持仓" else "已更新持仓") }
                .onFailure { _messages.tryEmit("保存失败，请检查金额") }
        }
    }

    fun deleteHolding(id: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteHolding(id) }
                .onSuccess { _messages.tryEmit("已删除持仓") }
        }
    }

    fun loadDemoPortfolio() {
        val demo = listOf(
            HoldingDraft("现金备用金", assetType = AssetType.CASH, marketValueMinor = 1_800_000L, source = HoldingSource.IMPORT),
            HoldingDraft("沪深300指数基金", "000300", AssetType.INDEX_FUND, Market.CHINA_A, marketValueMinor = 3_200_000L, costValueMinor = 3_000_000L, source = HoldingSource.IMPORT),
            HoldingDraft("纳斯达克100指数基金", "NDX", AssetType.INDEX_FUND, Market.UNITED_STATES, marketValueMinor = 2_500_000L, costValueMinor = 2_300_000L, source = HoldingSource.IMPORT),
            HoldingDraft("中短债基金", assetType = AssetType.BOND_FUND, marketValueMinor = 1_500_000L, costValueMinor = 1_490_000L, source = HoldingSource.IMPORT),
            HoldingDraft("科技龙头股票", "600000", AssetType.STOCK, Market.CHINA_A, marketValueMinor = 1_000_000L, costValueMinor = 950_000L, source = HoldingSource.IMPORT)
        )
        viewModelScope.launch {
            repository.importHoldings(demo, accountName = "示例仓")
            _importMessage.value = "示例仓已载入，可随时逐项删除"
        }
    }

    fun saveDcaPlan(holdingId: Long, amountMinor: Long, enabled: Boolean) {
        val existing = portfolio.value.rawPlans.firstOrNull { it.holdingId == holdingId }
        viewModelScope.launch {
            if (amountMinor <= 0L) {
                existing?.let { repository.deleteDcaPlan(it.id) }
                _messages.tryEmit("已关闭计划定投")
                return@launch
            }
            val now = System.currentTimeMillis()
            val plan = DcaPlan(
                id = existing?.id ?: 0L,
                holdingId = holdingId,
                amountMinor = amountMinor,
                enabled = enabled,
                startDate = existing?.startDate ?: LocalDate.now(),
                lastAppliedDate = existing?.lastAppliedDate,
                createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                updatedAtEpochMillis = now
            )
            runCatching {
                repository.saveDcaPlan(plan)
                repository.applyDcaThrough(LocalDate.now(), OfficialTradingCalendars.chinaA())
            }.onSuccess {
                _messages.tryEmit("计划定投已保存；自动增加的是模拟记账，不代表真实成交")
            }.onFailure { _messages.tryEmit("定投计划保存失败") }
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        _backupBusy.value = true
        try {
            val holdings = repository.getHoldingsNow()
            val plans = portfolio.value.rawPlans
            val root = JSONObject()
                .put("kind", "yuanbao-finance-backup")
                .put("version", 1)
                .put("exportedAt", System.currentTimeMillis())
            root.put("holdings", JSONArray().apply {
                holdings.forEach { holding ->
                    put(JSONObject()
                        .put("name", holding.name)
                        .put("code", holding.code)
                        .put("assetType", holding.assetType.name)
                        .put("market", holding.market.name)
                        .put("currency", holding.currency.name)
                        .put("marketValueMinor", holding.marketValueMinor)
                        .put("costValueMinor", holding.costValueMinor)
                        .put("accountName", holding.accountName))
                }
            })
            root.put("plans", JSONArray().apply {
                plans.forEach { plan ->
                    val holding = holdings.firstOrNull { it.id == plan.holdingId } ?: return@forEach
                    put(JSONObject()
                        .put("holdingCode", holding.code)
                        .put("holdingName", holding.name)
                        .put("amountMinor", plan.amountMinor)
                        .put("enabled", plan.enabled)
                        .put("startDate", plan.startDate.toString())
                        .put("lastAppliedDate", plan.lastAppliedDate?.toString()))
                }
            })
            val now = System.currentTimeMillis()
            preferences.edit().putLong(LAST_BACKUP_AT, now).apply()
            _lastBackupAt.value = now
            _backupMessage.value = "备份内容已生成"
            root.toString(2)
        } finally {
            _backupBusy.value = false
        }
    }

    fun importBackupJson(raw: String) {
        viewModelScope.launch {
            _backupBusy.value = true
            runCatching {
                val root = JSONObject(raw)
                require(root.optString("kind") == "yuanbao-finance-backup") { "Not a Yuanbao Finance backup" }
                val array = root.getJSONArray("holdings")
                val drafts = buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        add(HoldingDraft(
                            name = item.getString("name"),
                            code = item.nullableString("code"),
                            assetType = enumOrDefault(item.optString("assetType"), AssetType.OTHER),
                            market = enumOrDefault(item.optString("market"), Market.OTHER),
                            currency = enumOrDefault(item.optString("currency"), Currency.CNY),
                            marketValueMinor = item.getLong("marketValueMinor"),
                            costValueMinor = item.nullableLong("costValueMinor"),
                            source = HoldingSource.IMPORT
                        ))
                    }
                }
                repository.importHoldings(drafts)
                val currentHoldings = repository.getHoldingsNow()
                val plans = root.optJSONArray("plans")
                if (plans != null) {
                    for (index in 0 until plans.length()) {
                        val item = plans.getJSONObject(index)
                        val code = item.nullableString("holdingCode")
                        val name = item.getString("holdingName")
                        val holding = currentHoldings.firstOrNull { (code != null && it.code == code) || it.name == name }
                            ?: continue
                        val existing = portfolio.value.rawPlans.firstOrNull { it.holdingId == holding.id }
                        repository.saveDcaPlan(DcaPlan(
                            id = existing?.id ?: 0L,
                            holdingId = holding.id,
                            amountMinor = item.getLong("amountMinor"),
                            enabled = item.optBoolean("enabled", true),
                            startDate = item.nullableString("startDate")?.let(LocalDate::parse) ?: LocalDate.now(),
                            lastAppliedDate = item.nullableString("lastAppliedDate")?.let(LocalDate::parse),
                            createdAtEpochMillis = existing?.createdAtEpochMillis ?: System.currentTimeMillis()
                        ))
                    }
                }
                drafts.size
            }.onSuccess { count ->
                _backupMessage.value = "已合并导入 $count 项持仓"
                _messages.tryEmit("备份导入完成")
            }.onFailure {
                _backupMessage.value = "无法读取该备份文件"
            }
            _backupBusy.value = false
        }
    }

    fun disclosureUrl(id: String): String? = when (id) {
        "valuation_model" -> "https://www.spglobal.com/spdji/en/methodology/article/index-mathematics-methodology/"
        "portfolio_model" -> "https://www.investor.gov/introduction-investing/getting-started/asset-allocation-diversification-and-rebalancing"
        "quote_source" -> "https://www.eastmoney.com/"
        "policy_source" -> "https://www.csrc.gov.cn/csrc/xwfb/index.shtml"
        "calendar_source" -> OfficialTradingCalendars.CHINA_A_SOURCE
        "ocr_source" -> "https://developers.google.com/ml-kit/vision/text-recognition/v2/android"
        else -> null
    }

    private fun buildPortfolioBundle(
        holdings: List<PortfolioHolding>,
        plans: List<DcaPlan>
    ): PortfolioScreenBundle {
        if (holdings.isEmpty()) return PortfolioScreenBundle(rawHoldings = holdings, rawPlans = plans)
        val analysis = PortfolioAnalyzer.analyze(holdings, analysisPolicy)
        val total = analysis.totalAssetsMinor.coerceAtLeast(1L)
        val totalCost = holdings.sumOf { it.costValueMinor ?: it.marketValueMinor }
        val profit = analysis.totalAssetsMinor - totalCost
        val summary = PortfolioSummaryUiModel(
            totalAssetsText = formatMoney(analysis.totalAssetsMinor),
            investedAssetsText = formatMoney(analysis.nonCashInvestedMinor),
            cashText = formatMoney(analysis.liquidCashMinor),
            totalProfitText = signedMoney(profit),
            totalProfitRateText = signedPercent(if (totalCost > 0) profit.toDouble() / totalCost else 0.0),
            isProfitPositive = profit >= 0,
            updatedAtText = "更新于 ${formatDateTime(holdings.maxOfOrNull { it.updatedAtEpochMillis } ?: 0L)}"
        )
        val planByHolding = plans.associateBy { it.holdingId }
        val holdingItems = holdings.map { holding ->
            val cost = holding.costValueMinor ?: holding.marketValueMinor
            val holdingProfit = holding.marketValueMinor - cost
            HoldingUiModel(
                id = holding.id.toString(),
                name = holding.name,
                code = holding.code.orEmpty(),
                typeLabel = assetTypeLabel(holding.assetType),
                marketValueText = formatMoney(holding.marketValueMinor),
                profitText = signedMoney(holdingProfit),
                profitRateText = signedPercent(if (cost > 0) holdingProfit.toDouble() / cost else 0.0),
                isProfitPositive = holdingProfit >= 0,
                weightPercent = (holding.marketValueMinor.toDouble() / total * 100).toFloat(),
                weightText = formatPercent(holding.marketValueMinor.toDouble() / total),
                dcaPlan = planByHolding[holding.id]?.let(::toDcaUi)
            )
        }
        val tokens = AllocationColorToken.entries.filter { it != AllocationColorToken.GRAY }
        val allocation = analysis.allocation.mapIndexed { index, slice ->
            AllocationSliceUiModel(
                id = slice.holdingId.toString(),
                label = slice.label,
                percent = (slice.portfolioRatio * 100).toFloat(),
                percentText = formatPercent(slice.portfolioRatio),
                amountText = formatMoney(slice.amountMinor),
                colorToken = tokens[index % tokens.size]
            )
        }
        return PortfolioScreenBundle(
            rawHoldings = holdings,
            rawPlans = plans,
            summary = summary,
            holdings = holdingItems,
            allocation = allocation,
            riskScore = toRiskScore(analysis, holdings)
        )
    }

    private fun toRiskScore(analysis: PortfolioAnalysis, holdings: List<PortfolioHolding>): RiskScoreUiModel {
        val target = (analysis.targetLowerRatio + analysis.targetUpperRatio) / 2.0
        val mismatchPenalty = (kotlin.math.abs(analysis.riskExposureRatio - target) * 70).toInt().coerceAtMost(35)
        val concentrationPenalty = (analysis.concentrationFindings.size * 12).coerceAtMost(30)
        val diversityPenalty = if (analysis.diversificationIsReasonable) 0 else 10
        val cashPenalty = if (analysis.cashReserveShortfallMinor > 0) 10 else 0
        val informationPenalty = if (holdings.any { it.assetType == AssetType.OTHER || it.currency != Currency.CNY }) 8 else 0
        val score = (100 - mismatchPenalty - concentrationPenalty - diversityPenalty - cashPenalty - informationPenalty)
            .coerceIn(0, 100)
        val level = when {
            analysis.riskExposureRatio < 0.35 -> PortfolioRiskLevel.CONSERVATIVE
            analysis.riskExposureRatio <= 0.65 -> PortfolioRiskLevel.BALANCED
            analysis.riskExposureRatio <= 0.85 -> PortfolioRiskLevel.AGGRESSIVE
            else -> PortfolioRiskLevel.HIGH_RISK
        }
        val title = when (analysis.assessment) {
            PositionAssessment.BELOW_TARGET -> "风险资产低于参考区间"
            PositionAssessment.REASONABLE -> "按当前可识别数据基本匹配"
            PositionAssessment.ABOVE_TARGET -> "风险资产高于参考区间"
            PositionAssessment.EMPTY -> "等待持仓数据"
        }
        val signals = buildList {
            add("风险暴露 ${formatPercent(analysis.riskExposureRatio)}，平衡型参考区间 ${formatPercent(analysis.targetLowerRatio)}–${formatPercent(analysis.targetUpperRatio)}")
            if (analysis.concentrationFindings.isEmpty()) add("未触发单项集中度提醒线")
            else add("${analysis.concentrationFindings.size} 项超过默认集中度提醒线")
            if (holdings.any { it.currency != Currency.CNY }) add("含外币项目：需核对截图金额是否已折算为人民币")
            if (holdings.any { it.assetType == AssetType.OTHER }) add("部分资产类型未识别，使用中性风险权重")
        }
        return RiskScoreUiModel(
            score = score,
            level = level,
            title = title,
            summary = "评分用于发现仓位偏离、集中与现金缓冲问题，不预测收益，也不是监管评级。",
            signals = signals,
            methodologyText = "风险预算暴露 + 集中度 + 分散度；10%/30%为产品默认提醒线"
        )
    }

    private fun toDcaUi(plan: DcaPlan): DcaPlanUiModel {
        val next = OfficialTradingCalendars.chinaA().nextTradingDay(LocalDate.now())
        return DcaPlanUiModel(
            enabled = plan.enabled,
            scheduleText = if (plan.enabled) "每个A股交易日计划投入" else "计划已暂停",
            amountText = formatMoney(plan.amountMinor),
            nextRunText = next.format(DATE_FORMAT)
        )
    }

    private fun toValuationUi(item: IndexValuation): IndexValuationUiModel = IndexValuationUiModel(
        id = item.id,
        name = item.name,
        code = item.ticker,
        marketLabel = item.market,
        positionPercent = item.percentile,
        level = when (item.zone) {
            ValuationZone.LOW -> ValuationLevel.VERY_LOW
            ValuationZone.FAIR_LOW -> ValuationLevel.LOW
            ValuationZone.FAIR -> ValuationLevel.FAIR
            ValuationZone.FAIR_HIGH -> ValuationLevel.HIGH
            ValuationZone.HIGH -> ValuationLevel.VERY_HIGH
        },
        peText = "PE ${item.pe.oneDecimal()}",
        pbText = item.pb?.let { "PB ${it.oneDecimal()}" } ?: "PB —",
        dailyChangeText = signedPercent(item.dailyChangePercent / 100.0),
        isDailyChangePositive = item.dailyChangePercent >= 0,
        updatedAtText = if (item.isLive) formatDateTime(item.updatedAt) else "离线参考",
        explanation = if (item.isLive) "当前PE映射至该指数的长期校准区间" else "联网后更新当前指标"
    )

    private fun buildValuationOverview(items: List<IndexValuation>): ValuationOverviewUiModel? {
        if (items.isEmpty()) return null
        return ValuationOverviewUiModel(
            updatedAtText = "更新于 ${formatDateTime(items.maxOf { it.updatedAt })}",
            marketStatusText = if (items.any { it.isLive }) "今日行情已同步" else "离线参考模式",
            lowCount = items.count { it.percentile <= 40 },
            fairCount = items.count { it.percentile in 41..60 },
            highCount = items.count { it.percentile > 60 },
            note = "温度把当前PE映射到预设校准区间，不是真实历史分位，也不是买卖信号。"
        )
    }

    private fun toNewsUi(item: MarketNews): NewsItemUiModel = NewsItemUiModel(
        id = item.id,
        title = item.title,
        summary = item.summary,
        source = item.source,
        publishedAtText = formatDateTime(item.publishedAt),
        categoryLabel = item.category.label,
        importance = when {
            item.isOfficial -> NewsImportance.IMPORTANT
            listOf("突发", "立案", "暂停", "暴跌").any(item.title::contains) -> NewsImportance.BREAKING
            else -> NewsImportance.NORMAL
        },
        tags = buildList { if (item.isOfficial) add("官方") }
    )

    private fun buildSettings(holdingCount: Int, planCount: Int, lastBackup: Long): FinanceSettingsUiModel =
        FinanceSettingsUiModel(
            valuationModel = DisclosureUiModel(
                id = "valuation_model",
                title = "估值温度模型",
                description = "当前PE/PB映射至每个指数的长期校准区间",
                detailText = "首版不冒充授权历史分位；生产级历史分位需指数商点时日度数据许可。",
                status = DisclosureStatus.DELAYED
            ),
            portfolioModel = DisclosureUiModel(
                id = "portfolio_model",
                title = "组合风险诊断",
                description = "按资产风险权重、集中度、分散度和现金缓冲计算",
                detailText = "平衡型参考暴露50%±10%；单股10%与单基金30%均为产品默认提醒线，不是监管标准。"
            ),
            dataSources = listOf(
                DisclosureUiModel("quote_source", "指数当前指标", "东方财富公开行情", "联网时每日刷新；失败时明确显示离线参考"),
                DisclosureUiModel("policy_source", "政策与官方要闻", "中国证监会", "官方原文优先，并补充财经滚动信息"),
                DisclosureUiModel("calendar_source", "A股交易日", "上海证券交易所2026休市安排", "跨年度版本需更新官方休市表"),
                DisclosureUiModel("ocr_source", "截图文字识别", "Google ML Kit 中文离线模型", "图片仅在设备内处理，不上传服务器")
            ),
            lastBackupText = if (lastBackup > 0) "上次生成：${formatDateTime(lastBackup)}" else "尚未生成备份",
            backupItemCountText = "$holdingCount 项持仓 · $planCount 个计划",
            versionText = "元宝理财 ${BuildConfig.VERSION_NAME} · 本地优先",
            privacyNote = "持仓截图仅在设备内识别。计划定投增加的是本地模拟记账，不代表券商或基金销售机构已成交。"
        )

    private fun marketFor(code: String?): Market = when {
        code.isNullOrBlank() -> Market.OTHER
        code.startsWith("HK", true) || code.length == 5 -> Market.HONG_KONG
        code.all(Char::isDigit) -> Market.CHINA_A
        else -> Market.UNITED_STATES
    }

    companion object {
        private const val LAST_BACKUP_AT = "last_backup_at"
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("MM月dd日", Locale.CHINA)
        private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.CHINA)

        private fun formatMoney(minor: Long): String = NumberFormat.getCurrencyInstance(Locale.CHINA).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }.format(BigDecimal.valueOf(minor, 2))

        private fun signedMoney(minor: Long): String = (if (minor >= 0) "+" else "-") + formatMoney(kotlin.math.abs(minor))

        private fun formatPercent(value: Double): String = "%.1f%%".format(Locale.CHINA, value * 100)

        private fun signedPercent(value: Double): String = "%+.2f%%".format(Locale.CHINA, value * 100)

        private fun formatDateTime(epochMillis: Long): String {
            if (epochMillis <= 0L) return "刚刚"
            return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(DATE_TIME_FORMAT)
        }

        private fun assetTypeLabel(type: AssetType): String = when (type) {
            AssetType.STOCK -> "股票"
            AssetType.INDEX_FUND -> "指数基金"
            AssetType.EQUITY_FUND -> "股票基金"
            AssetType.BALANCED_FUND -> "混合基金"
            AssetType.BOND_FUND -> "债券基金"
            AssetType.MONEY_MARKET -> "货币基金"
            AssetType.CASH -> "现金"
            AssetType.REIT -> "REIT"
            AssetType.COMMODITY -> "商品"
            AssetType.OTHER -> "其他"
        }

        private fun Double.oneDecimal(): String = "%.1f".format(Locale.CHINA, this)

        private fun JSONObject.nullableString(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

        private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else optLong(key)

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
            enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}

class FinanceViewModelFactory(
    private val application: Application,
    private val repository: FinanceRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(FinanceViewModel::class.java))
        return FinanceViewModel(application, repository) as T
    }
}
