package com.yuanbao.finance

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yuanbao.finance.data.FinanceAppGraph
import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.DcaPlan
import com.yuanbao.finance.domain.model.PortfolioHolding
import com.yuanbao.finance.ocr.ScreenshotParseResult
import com.yuanbao.finance.ui.model.IndexValuationUiModel
import com.yuanbao.finance.ui.model.NewsCategoryUiModel
import com.yuanbao.finance.ui.model.ValuationFilterUiModel
import com.yuanbao.finance.ui.model.ValuationLevel
import com.yuanbao.finance.ui.screen.news.NewsScreen
import com.yuanbao.finance.ui.screen.portfolio.PortfolioScreen
import com.yuanbao.finance.ui.screen.settings.SettingsScreen
import com.yuanbao.finance.ui.screen.valuation.ValuationScreen
import com.yuanbao.finance.ui.theme.YuanbaoFinanceTheme
import com.yuanbao.finance.ui.viewmodel.FinanceViewModel
import com.yuanbao.finance.ui.viewmodel.FinanceViewModelFactory
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FinanceAppGraph.init(this)
        setContent {
            YuanbaoFinanceTheme {
                YuanbaoFinanceContent()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    VALUATION("估值", Icons.Outlined.Assessment),
    PORTFOLIO("仓位", Icons.Outlined.AccountBalanceWallet),
    NEWS("要闻", Icons.Outlined.Newspaper),
    SETTINGS("设置", Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YuanbaoFinanceContent() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: FinanceViewModel = viewModel(
        factory = FinanceViewModelFactory(application, FinanceAppGraph.repository)
    )
    val portfolio by viewModel.portfolio.collectAsState()
    val valuationItems by viewModel.valuationItems.collectAsState()
    val valuationOverview by viewModel.valuationOverview.collectAsState()
    val valuationRefreshing by viewModel.valuationRefreshing.collectAsState()
    val valuationError by viewModel.valuationError.collectAsState()
    val newsItems by viewModel.newsItems.collectAsState()
    val newsRefreshing by viewModel.newsRefreshing.collectAsState()
    val newsError by viewModel.newsError.collectAsState()
    val isImporting by viewModel.isImporting.collectAsState()
    val importMessage by viewModel.importMessage.collectAsState()
    val pendingImport by viewModel.pendingImport.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val backupBusy by viewModel.backupBusy.collectAsState()
    val backupMessage by viewModel.backupMessage.collectAsState()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.VALUATION) }
    var valuationFilter by rememberSaveable { mutableStateOf("all") }
    var newsCategory by rememberSaveable { mutableStateOf("all") }
    var holdingEditorOpen by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<PortfolioHolding?>(null) }
    var dcaHolding by remember { mutableStateOf<PortfolioHolding?>(null) }
    var indexDetail by remember { mutableStateOf<IndexValuationUiModel?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val valuationFilters = listOf(
        ValuationFilterUiModel("all", "全部", valuationItems.size),
        ValuationFilterUiModel("low", "偏低", valuationItems.count { it.level <= ValuationLevel.LOW }),
        ValuationFilterUiModel("fair", "适中", valuationItems.count { it.level == ValuationLevel.FAIR }),
        ValuationFilterUiModel("high", "偏高", valuationItems.count { it.level >= ValuationLevel.HIGH })
    )
    val visibleValuations = when (valuationFilter) {
        "low" -> valuationItems.filter { it.level <= ValuationLevel.LOW }
        "fair" -> valuationItems.filter { it.level == ValuationLevel.FAIR }
        "high" -> valuationItems.filter { it.level >= ValuationLevel.HIGH }
        else -> valuationItems
    }
    val newsCategories = listOf(
        NewsCategoryUiModel("all", "全部", newsItems.size),
        NewsCategoryUiModel("event", "大事件", newsItems.count { it.categoryLabel == "大事件" }),
        NewsCategoryUiModel("trend", "风向", newsItems.count { it.categoryLabel == "风向" }),
        NewsCategoryUiModel("policy", "政策", newsItems.count { it.categoryLabel == "政策" })
    )
    val visibleNews = when (newsCategory) {
        "event" -> newsItems.filter { it.categoryLabel == "大事件" }
        "trend" -> newsItems.filter { it.categoryLabel == "风向" }
        "policy" -> newsItems.filter { it.categoryLabel == "政策" }
        else -> newsItems
    }

    val screenshotLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> uri?.let(viewModel::recognizeScreenshot) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                            ?: error("Cannot open backup destination")
                    }
                }.onSuccess { snackbarHostState.showSnackbar("备份已导出") }
                    .onFailure { snackbarHostState.showSnackbar("备份导出失败") }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (raw == null) snackbarHostState.showSnackbar("无法读取备份")
                else viewModel.importBackupJson(raw)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    fun openUrl(url: String?) {
        if (url.isNullOrBlank()) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { scope.launch { snackbarHostState.showSnackbar("无法打开链接") } }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("元宝理财", fontWeight = FontWeight.SemiBold)
                        Text(
                            selectedTab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    when (selectedTab) {
                        MainTab.VALUATION -> IconButton(
                            onClick = { viewModel.refreshValuations(force = true) },
                            enabled = !valuationRefreshing
                        ) { Icon(Icons.Outlined.Refresh, contentDescription = "更新估值") }
                        MainTab.NEWS -> IconButton(
                            onClick = viewModel::refreshNews,
                            enabled = !newsRefreshing
                        ) { Icon(Icons.Outlined.Refresh, contentDescription = "更新要闻") }
                        else -> Unit
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            MainTab.VALUATION -> ValuationScreen(
                overview = valuationOverview,
                filters = valuationFilters,
                selectedFilterId = valuationFilter,
                indices = visibleValuations,
                isRefreshing = valuationRefreshing,
                errorMessage = valuationError,
                onFilterSelected = { valuationFilter = it },
                onRefresh = { viewModel.refreshValuations(force = true) },
                onIndexClick = { id -> indexDetail = valuationItems.firstOrNull { it.id == id } },
                modifier = Modifier.padding(padding)
            )
            MainTab.PORTFOLIO -> PortfolioScreen(
                summary = portfolio.summary,
                holdings = portfolio.holdings,
                allocation = portfolio.allocation,
                riskScore = portfolio.riskScore,
                isImporting = isImporting,
                importMessage = importMessage,
                onScreenshotImport = { screenshotLauncher.launch(arrayOf("image/*")) },
                onManualAdd = {
                    editingHolding = null
                    holdingEditorOpen = true
                },
                onLoadDemo = viewModel::loadDemoPortfolio,
                onHoldingClick = { id ->
                    editingHolding = portfolio.rawHoldings.firstOrNull { it.id.toString() == id }
                    holdingEditorOpen = editingHolding != null
                },
                onDcaEdit = { id -> dcaHolding = portfolio.rawHoldings.firstOrNull { it.id.toString() == id } },
                modifier = Modifier.padding(padding)
            )
            MainTab.NEWS -> NewsScreen(
                categories = newsCategories,
                selectedCategoryId = newsCategory,
                news = visibleNews,
                isRefreshing = newsRefreshing,
                errorMessage = newsError,
                onCategorySelected = { newsCategory = it },
                onItemOpen = { openUrl(viewModel.newsUrl(it)) },
                onRefresh = viewModel::refreshNews,
                modifier = Modifier.padding(padding)
            )
            MainTab.SETTINGS -> SettingsScreen(
                settings = settings,
                isBackupBusy = backupBusy,
                backupMessage = backupMessage,
                onExportBackup = { exportLauncher.launch("yuanbao-finance-backup.json") },
                onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                onDisclosureClick = { openUrl(viewModel.disclosureUrl(it)) },
                modifier = Modifier.padding(padding)
            )
        }
    }

    pendingImport?.let { result ->
        ImportReviewDialog(
            result = result,
            onDismiss = viewModel::dismissPendingImport,
            onConfirm = viewModel::confirmPendingImport
        )
    }
    if (holdingEditorOpen) {
        HoldingEditorDialog(
            holding = editingHolding,
            onDismiss = { holdingEditorOpen = false },
            onSave = { name, code, type, marketValue, costValue ->
                viewModel.saveManualHolding(
                    existingId = editingHolding?.id ?: 0L,
                    name = name,
                    code = code,
                    assetType = type,
                    marketValueMinor = marketValue,
                    costValueMinor = costValue
                )
                holdingEditorOpen = false
            },
            onDelete = editingHolding?.let { holding ->
                {
                    viewModel.deleteHolding(holding.id)
                    holdingEditorOpen = false
                }
            }
        )
    }
    dcaHolding?.let { holding ->
        DcaPlanDialog(
            holding = holding,
            plan = portfolio.rawPlans.firstOrNull { it.holdingId == holding.id },
            onDismiss = { dcaHolding = null },
            onSave = { amount, enabled ->
                viewModel.saveDcaPlan(holding.id, amount, enabled)
                dcaHolding = null
            }
        )
    }
    indexDetail?.let { item ->
        IndexDetailDialog(item = item, onDismiss = { indexDetail = null })
    }
}

@Composable
private fun ImportReviewDialog(
    result: ScreenshotParseResult,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("核对识别结果") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "识别来源：${sourceLabel(result)} · 平均置信度 ${(result.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(result.holdings) { draft ->
                        Column {
                            Text(draft.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOfNotNull(draft.code, moneyText(draft.marketValueMinor), "置信度 ${(draft.confidence * 100).toInt()}%")
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                    }
                }
                Text(
                    "请以原理财软件为准。导入只会新增或更新识别项，不会删除其他持仓。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("确认添加") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoldingEditorDialog(
    holding: PortfolioHolding?,
    onDismiss: () -> Unit,
    onSave: (String, String?, AssetType, Long, Long?) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember(holding?.id) { mutableStateOf(holding?.name.orEmpty()) }
    var code by remember(holding?.id) { mutableStateOf(holding?.code.orEmpty()) }
    var value by remember(holding?.id) { mutableStateOf(holding?.marketValueMinor?.let(::minorToInput).orEmpty()) }
    var cost by remember(holding?.id) { mutableStateOf(holding?.costValueMinor?.let(::minorToInput).orEmpty()) }
    var type by remember(holding?.id) { mutableStateOf(holding?.assetType ?: AssetType.INDEX_FUND) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    val valueMinor = yuanToMinor(value)
    val costMinor = cost.takeIf { it.isNotBlank() }?.let(::yuanToMinor)
    val valid = name.isNotBlank() && valueMinor != null && valueMinor >= 0 && (cost.isBlank() || costMinor != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (holding == null) "手动添加持仓" else "编辑持仓") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("代码（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column {
                    OutlinedTextField(
                        value = assetTypeLabel(type),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("资产类型") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = { typeMenuOpen = true }) { Text("更改类型") }
                    DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                        AssetType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(assetTypeLabel(option)) },
                                onClick = { type = option; typeMenuOpen = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("当前金额（元）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cost,
                        onValueChange = { cost = it },
                        label = { Text("成本（可选）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("删除此持仓", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, code.takeIf(String::isNotBlank), type, valueMinor!!, costMinor) },
                enabled = valid
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun DcaPlanDialog(
    holding: PortfolioHolding,
    plan: DcaPlan?,
    onDismiss: () -> Unit,
    onSave: (Long, Boolean) -> Unit
) {
    var amount by remember(holding.id, plan?.id) { mutableStateOf(plan?.amountMinor?.let(::minorToInput).orEmpty()) }
    var enabled by remember(holding.id, plan?.id) { mutableStateOf(plan?.enabled ?: true) }
    val amountMinor = yuanToMinor(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${holding.name} · 计划投入") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("每个A股交易日金额（元）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("启用计划")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text(
                    "应用会在A股交易日把金额加入本地模拟账本，不会下单、扣款或确认基金份额；真实持仓以销售机构或券商成交为准。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (plan != null) {
                    TextButton(onClick = { onSave(0L, false) }) { Text("删除计划") }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(amountMinor!!, enabled) },
                enabled = amountMinor != null && amountMinor > 0L
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun IndexDetailDialog(item: IndexValuationUiModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("估值温度 ${item.positionPercent}% · ${item.level.label}", style = MaterialTheme.typography.titleMedium)
                Text("${item.peText} · ${item.pbText} · 日变动 ${item.dailyChangeText}")
                Text(item.explanation)
                Text(
                    "区间温度是当前估值指标在预设校准带中的位置，不等同指数商发布的历史分位，也不代表未来涨跌概率。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } }
    )
}

private fun yuanToMinor(raw: String): Long? = runCatching {
    BigDecimal(raw.trim().replace(",", ""))
        .movePointRight(2)
        .setScale(0, RoundingMode.HALF_UP)
        .longValueExact()
}.getOrNull()

private fun minorToInput(minor: Long): String = BigDecimal.valueOf(minor, 2).stripTrailingZeros().toPlainString()

private fun moneyText(minor: Long): String = NumberFormat.getCurrencyInstance(Locale.CHINA).format(BigDecimal.valueOf(minor, 2))

private fun sourceLabel(result: ScreenshotParseResult): String = when (result.source.name) {
    "ALIPAY" -> "支付宝"
    "TONGHUASHUN" -> "同花顺"
    else -> "自动判断"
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
