package com.yuanbao.finance.ocr

import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.Currency
import com.yuanbao.finance.domain.model.HoldingDraft
import com.yuanbao.finance.domain.model.HoldingSource
import com.yuanbao.finance.domain.model.Market
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import kotlin.math.abs

enum class ScreenshotSource {
    ALIPAY,
    TONGHUASHUN,
    UNKNOWN
}

enum class ParseWarningCode {
    UNKNOWN_SOURCE,
    NO_HOLDINGS,
    LOW_CONFIDENCE,
    TOTAL_MISMATCH
}

data class ParseWarning(
    val code: ParseWarningCode,
    val message: String
)

data class ScreenshotParseResult(
    val source: ScreenshotSource,
    val holdings: List<HoldingDraft>,
    val totalValueMinor: Long?,
    val totalIsDerived: Boolean,
    val confidence: Double,
    val warnings: List<ParseWarning>,
    val normalizedLines: List<String>
)

/**
 * Heuristic parser for noisy Alipay and Tonghuashun OCR. It intentionally returns confidence
 * and warnings instead of silently claiming every number is a market value.
 */
class PortfolioScreenshotParser {
    fun parse(
        screenshot: RecognizedScreenshot,
        sourceHint: ScreenshotSource = ScreenshotSource.UNKNOWN
    ): ScreenshotParseResult = parse(screenshot.orderedLineTexts(), sourceHint)

    fun parse(
        rawText: String,
        sourceHint: ScreenshotSource = ScreenshotSource.UNKNOWN
    ): ScreenshotParseResult = parse(rawText.lineSequence().toList(), sourceHint)

    fun parse(
        rawLines: List<String>,
        sourceHint: ScreenshotSource = ScreenshotSource.UNKNOWN
    ): ScreenshotParseResult {
        val lines = rawLines
            .flatMap { it.lineSequence().toList() }
            .map(::normalizeLine)
            .filter(String::isNotBlank)
        val source = if (sourceHint != ScreenshotSource.UNKNOWN) sourceHint else detectSource(lines)
        val codeAnchors = findCodeAnchors(lines)
        val parsed = mutableListOf<ParsedCandidate>()
        val coveredValueLines = mutableSetOf<Int>()

        codeAnchors.forEachIndexed { position, anchor ->
            val previousAnchorIndex = codeAnchors.getOrNull(position - 1)?.lineIndex ?: -1
            val nextAnchorIndex = codeAnchors.getOrNull(position + 1)?.lineIndex
            val start = maxOf(previousAnchorIndex + 1, anchor.lineIndex - 3, 0)
            var end = minOf(lines.lastIndex, nextAnchorIndex?.minus(1) ?: (anchor.lineIndex + 9))
            if (nextAnchorIndex != null && end >= 0 && isPlausibleName(lines[end])) end -= 1
            if (end < anchor.lineIndex) end = anchor.lineIndex
            parseCodeAnchoredCandidate(lines, anchor, start, end, source)?.let { candidate ->
                parsed += candidate
                candidate.valueLineIndex?.let(coveredValueLines::add)
            }
        }

        // Alipay sometimes hides the fund code. A labelled amount still gives a safe record anchor.
        lines.indices.forEach { index ->
            if (index in coveredValueLines || !isHoldingValueLabel(lines[index])) return@forEach
            if (isTotalLabel(lines[index])) return@forEach
            parseValueAnchoredCandidate(lines, index, source)?.let(parsed::add)
        }

        val holdings = deduplicate(parsed)
        val explicitTotal = extractExplicitTotal(lines)
        val derivedTotal = holdings.sumOf { it.marketValueMinor }
        val total = explicitTotal ?: derivedTotal.takeIf { holdings.isNotEmpty() }
        val warnings = buildList {
            if (source == ScreenshotSource.UNKNOWN) {
                add(ParseWarning(ParseWarningCode.UNKNOWN_SOURCE, "Could not identify screenshot source"))
            }
            if (holdings.isEmpty()) {
                add(ParseWarning(ParseWarningCode.NO_HOLDINGS, "No reliable holding rows were found"))
            }
            val lowConfidenceNames = holdings.filter { it.confidence < 0.65 }.map { it.name }
            if (lowConfidenceNames.isNotEmpty()) {
                add(
                    ParseWarning(
                        ParseWarningCode.LOW_CONFIDENCE,
                        "Please verify: ${lowConfidenceNames.joinToString()}"
                    )
                )
            }
            if (explicitTotal != null && holdings.isNotEmpty()) {
                val difference = abs(explicitTotal - derivedTotal)
                val tolerance = maxOf(10_000L, (explicitTotal * 0.05).toLong())
                if (difference > tolerance) {
                    add(
                        ParseWarning(
                            ParseWarningCode.TOTAL_MISMATCH,
                            "Recognized rows differ from screenshot total by $difference minor units"
                        )
                    )
                }
            }
        }
        val confidence = if (holdings.isEmpty()) 0.0 else holdings.map { it.confidence }.average()

        return ScreenshotParseResult(
            source = source,
            holdings = holdings,
            totalValueMinor = total,
            totalIsDerived = explicitTotal == null && total != null,
            confidence = confidence,
            warnings = warnings,
            normalizedLines = lines
        )
    }

    /** Parses ￥1,234.56, -12.3, 1.25万 and 0.8亿 into fen/cents. */
    fun parseMoneyMinor(raw: String): Long? {
        var text = normalizeLine(raw)
        if (text.isBlank() || '%' in text) return null
        val parenthesesNegative = text.startsWith('(') && text.endsWith(')')
        val unitMultiplier = when {
            '亿' in text -> BigDecimal("100000000")
            '万' in text -> BigDecimal("10000")
            else -> BigDecimal.ONE
        }
        text = text
            .replace("人民币", "")
            .replace("港元", "")
            .replace("美元", "")
            .replace("CNY", "", ignoreCase = true)
            .replace("HKD", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace("¥", "")
            .replace("￥", "")
            .replace("$", "")
            .replace("元", "")
            .replace("万", "")
            .replace("亿", "")
            .replace(",", "")
            .replace(" ", "")
            .replace("−", "-")
            .removePrefix("+")
            .removeSurrounding("(", ")")
        val numeric = NUMBER_ONLY.matchEntire(text)?.value ?: return null
        return runCatching {
            var amount = BigDecimal(numeric)
            if (parenthesesNegative) amount = amount.negate()
            amount.multiply(unitMultiplier)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }

    private fun parseCodeAnchoredCandidate(
        lines: List<String>,
        anchor: CodeAnchor,
        start: Int,
        end: Int,
        source: ScreenshotSource
    ): ParsedCandidate? {
        val inlineName = cleanName(lines[anchor.lineIndex].replace(anchor.rawCode, ""))
            .takeIf(::isPlausibleName)
        val name = inlineName
            ?: (anchor.lineIndex - 1 downTo start)
                .map { cleanName(lines[it]) }
                .firstOrNull(::isPlausibleName)
            ?: (anchor.lineIndex + 1..minOf(end, anchor.lineIndex + 2))
                .map { cleanName(lines[it]) }
                .firstOrNull(::isPlausibleName)
            ?: return null
        val value = findHoldingValue(lines, anchor.lineIndex, end, anchor.normalizedCode)
            ?: findHoldingValue(lines, start, end, anchor.normalizedCode)
            ?: return null
        if (value.amountMinor < 0L) return null
        val block = lines.subList(start, end + 1)
        val cost = findLabelledMoney(block, COST_LABELS)?.amountMinor?.takeIf { it >= 0L }
        val quantity = findQuantity(block)
        val confidence = (
            0.35 +
                0.15 + // code
                (if (value.explicitLabel) 0.25 else 0.08) +
                (if (source != ScreenshotSource.UNKNOWN) 0.10 else 0.0) +
                (if (inlineName != null) 0.10 else 0.05)
            ).coerceIn(0.0, 0.99)
        return ParsedCandidate(
            draft = HoldingDraft(
                name = name,
                code = anchor.normalizedCode,
                assetType = inferAssetType(name, anchor.normalizedCode, source),
                market = inferMarket(name, anchor.normalizedCode),
                currency = inferCurrency(block),
                marketValueMinor = value.amountMinor,
                costValueMinor = cost,
                quantity = quantity,
                source = source.toHoldingSource(),
                confidence = confidence,
                rawText = block.joinToString("\n")
            ),
            valueLineIndex = value.lineIndex
        )
    }

    private fun parseValueAnchoredCandidate(
        lines: List<String>,
        valueLabelIndex: Int,
        source: ScreenshotSource
    ): ParsedCandidate? {
        val start = maxOf(0, valueLabelIndex - 4)
        val end = minOf(lines.lastIndex, valueLabelIndex + 3)
        val name = (valueLabelIndex - 1 downTo start)
            .map { cleanName(lines[it]) }
            .firstOrNull(::isPlausibleName)
            ?: return null
        val value = findLabelledMoneyAt(lines, valueLabelIndex) ?: return null
        if (value.amountMinor < 0L) return null
        val block = lines.subList(start, end + 1)
        val code = block.asSequence().mapNotNull(::extractCode).firstOrNull()?.normalizedCode
        return ParsedCandidate(
            draft = HoldingDraft(
                name = name,
                code = code,
                assetType = inferAssetType(name, code, source),
                market = inferMarket(name, code),
                currency = inferCurrency(block),
                marketValueMinor = value.amountMinor,
                costValueMinor = findLabelledMoney(block, COST_LABELS)?.amountMinor?.takeIf { it >= 0L },
                quantity = findQuantity(block),
                source = source.toHoldingSource(),
                confidence = (if (source == ScreenshotSource.UNKNOWN) 0.64 else 0.74),
                rawText = block.joinToString("\n")
            ),
            valueLineIndex = value.lineIndex
        )
    }

    private fun findHoldingValue(
        lines: List<String>,
        start: Int,
        end: Int,
        codeToIgnore: String?
    ): MoneyCandidate? {
        for (index in start..end) {
            if (isHoldingValueLabel(lines[index]) && !isTotalLabel(lines[index])) {
                findLabelledMoneyAt(lines, index)?.let { return it.copy(explicitLabel = true) }
            }
        }

        return (start..end)
            .asSequence()
            .filterNot { index -> shouldIgnoreAsMarketValue(lines[index]) }
            .flatMap { index ->
                moneyTokens(lines[index]).map { token ->
                    MoneyCandidate(
                        amountMinor = parseMoneyMinor(token) ?: Long.MIN_VALUE,
                        lineIndex = index,
                        explicitLabel = false,
                        token = token
                    )
                }
            }
            .filter { it.amountMinor >= 0L }
            .filterNot { codeToIgnore != null && normalizeCode(it.token) == codeToIgnore }
            .filter { tokenLooksMonetary(it.token, it.amountMinor) }
            .maxByOrNull { it.amountMinor }
    }

    private fun findLabelledMoneyAt(lines: List<String>, labelIndex: Int): MoneyCandidate? {
        val line = lines[labelIndex]
        val sameLineTail = HOLDING_VALUE_LABELS.find(line)?.range?.last?.let { line.drop(it + 1) }
            ?: TOTAL_LABELS.find(line)?.range?.last?.let { line.drop(it + 1) }
            ?: COST_LABELS.find(line)?.range?.last?.let { line.drop(it + 1) }
        sameLineTail?.let { tail ->
            moneyTokens(tail).firstNotNullOfOrNull { token ->
                parseMoneyMinor(token)?.let {
                    MoneyCandidate(it, labelIndex, explicitLabel = true, token = token)
                }
            }?.let { return it }
        }
        for (index in labelIndex + 1..minOf(lines.lastIndex, labelIndex + 2)) {
            if (isPlausibleName(lines[index]) || extractCode(lines[index]) != null) continue
            moneyTokens(lines[index]).firstNotNullOfOrNull { token ->
                parseMoneyMinor(token)?.let {
                    MoneyCandidate(it, index, explicitLabel = true, token = token)
                }
            }?.let { return it }
        }
        return null
    }

    private fun findLabelledMoney(lines: List<String>, labels: Regex): MoneyCandidate? {
        lines.forEachIndexed { index, line ->
            if (!labels.containsMatchIn(line)) return@forEachIndexed
            val tail = labels.find(line)?.range?.last?.let { line.drop(it + 1) }.orEmpty()
            moneyTokens(tail).firstNotNullOfOrNull { token ->
                parseMoneyMinor(token)?.let { MoneyCandidate(it, index, true, token) }
            }?.let { return it }
            lines.getOrNull(index + 1)?.let { next ->
                moneyTokens(next).firstNotNullOfOrNull { token ->
                    parseMoneyMinor(token)?.let { MoneyCandidate(it, index + 1, true, token) }
                }?.let { return it }
            }
        }
        return null
    }

    private fun findQuantity(block: List<String>): Double? {
        block.forEachIndexed { index, line ->
            val match = QUANTITY_LABELS.find(line) ?: return@forEachIndexed
            val candidates = sequenceOf(line.drop(match.range.last + 1), block.getOrNull(index + 1).orEmpty())
            candidates.forEach { candidate ->
                val number = DECIMAL_NUMBER.find(candidate)?.value
                    ?.replace(",", "")
                    ?.toDoubleOrNull()
                    ?: return@forEach
                val multiplier = if ('万' in candidate) 10_000.0 else 1.0
                return number * multiplier
            }
        }
        return null
    }

    private fun findCodeAnchors(lines: List<String>): List<CodeAnchor> = lines.mapIndexedNotNull { index, line ->
        extractCode(line)?.copy(lineIndex = index)
    }

    private fun extractCode(line: String): CodeAnchor? {
        if (isHoldingValueLabel(line) || isTotalLabel(line) || NO_CODE_LABELS.containsMatchIn(line)) {
            return null
        }
        EXPLICIT_MARKET_CODE.find(line)?.let { match ->
            val digits = match.groupValues[2].ifBlank { match.groupValues[3] }
            return CodeAnchor(-1, match.value, digits.uppercase())
        }
        SIX_DIGIT_CODE.find(line)?.let { match ->
            val rest = line.replace(match.value, "").trim()
            val numericOnlyLine = rest.isBlank()
            val nameOnLine = isPlausibleName(cleanName(rest))
            if (numericOnlyLine || nameOnLine) {
                return CodeAnchor(-1, match.value, match.value)
            }
        }
        US_MARKET_CODE.find(line)?.let { match ->
            return CodeAnchor(-1, match.value, match.groupValues[1].uppercase())
        }
        return null
    }

    private fun extractExplicitTotal(lines: List<String>): Long? {
        lines.forEachIndexed { index, line ->
            if (!isTotalLabel(line)) return@forEachIndexed
            findLabelledMoneyAt(lines, index)?.amountMinor?.takeIf { it >= 0L }?.let { return it }
        }
        return null
    }

    private fun deduplicate(candidates: List<ParsedCandidate>): List<HoldingDraft> {
        val chosen = linkedMapOf<String, HoldingDraft>()
        candidates.forEach { candidate ->
            val draft = candidate.draft
            val key = draft.code?.let { "code:${normalizeCode(it)}" }
                ?: "name:${normalizeNameKey(draft.name)}"
            val current = chosen[key]
            chosen[key] = when {
                current == null -> draft
                draft.confidence > current.confidence -> draft.copy(
                    costValueMinor = draft.costValueMinor ?: current.costValueMinor,
                    quantity = draft.quantity ?: current.quantity
                )
                else -> current.copy(
                    costValueMinor = current.costValueMinor ?: draft.costValueMinor,
                    quantity = current.quantity ?: draft.quantity
                )
            }
        }
        return chosen.values.toList()
    }

    private fun detectSource(lines: List<String>): ScreenshotSource {
        val text = lines.joinToString(" ")
        val alipayScore = ALIPAY_MARKERS.count { it in text }
        val tonghuashunScore = TONGHUASHUN_MARKERS.count { it in text }
        return when {
            alipayScore == 0 && tonghuashunScore == 0 -> ScreenshotSource.UNKNOWN
            alipayScore > tonghuashunScore -> ScreenshotSource.ALIPAY
            tonghuashunScore > alipayScore -> ScreenshotSource.TONGHUASHUN
            "支付宝" in text || "蚂蚁财富" in text -> ScreenshotSource.ALIPAY
            else -> ScreenshotSource.TONGHUASHUN
        }
    }

    private fun inferAssetType(name: String, code: String?, source: ScreenshotSource): AssetType {
        val upper = name.uppercase()
        return when {
            listOf("现金", "活期").any { it in name } -> AssetType.CASH
            listOf("余额宝", "货币", "现金宝").any { it in name } -> AssetType.MONEY_MARKET
            listOf("纯债", "债券", "短债", "中短债").any { it in name } -> AssetType.BOND_FUND
            listOf("混合", "灵活配置").any { it in name } -> AssetType.BALANCED_FUND
            listOf("ETF", "LOF", "指数", "联接", "沪深", "中证", "创业板", "科创", "恒生", "纳指", "标普")
                .any { it in upper } -> AssetType.INDEX_FUND
            listOf("股票型", "权益", "基金").any { it in name } -> AssetType.EQUITY_FUND
            source == ScreenshotSource.ALIPAY -> AssetType.EQUITY_FUND
            code?.length == 6 && (code.startsWith("5") || code.startsWith("1")) -> AssetType.INDEX_FUND
            source == ScreenshotSource.TONGHUASHUN -> AssetType.STOCK
            else -> AssetType.OTHER
        }
    }

    private fun inferMarket(name: String, code: String?): Market = when {
        listOf("纳斯达克", "纳指", "标普", "NASDAQ", "S&P").any { it in name.uppercase() } ->
            Market.UNITED_STATES
        listOf("恒生", "港股", "H股").any { it in name } -> Market.HONG_KONG
        code?.length == 6 -> Market.CHINA_A
        code?.length == 5 -> Market.HONG_KONG
        code?.all(Char::isLetter) == true -> Market.UNITED_STATES
        listOf("全球", "QDII").any { it in name.uppercase() } -> Market.GLOBAL
        else -> Market.OTHER
    }

    private fun inferCurrency(block: List<String>): Currency {
        val text = block.joinToString(" ").uppercase()
        return when {
            "HK$" in text || "HKD" in text || "港元" in text -> Currency.HKD
            "US$" in text || "USD" in text || "美元" in text -> Currency.USD
            else -> Currency.CNY
        }
    }

    private fun ScreenshotSource.toHoldingSource(): HoldingSource = when (this) {
        ScreenshotSource.ALIPAY -> HoldingSource.ALIPAY
        ScreenshotSource.TONGHUASHUN -> HoldingSource.TONGHUASHUN
        ScreenshotSource.UNKNOWN -> HoldingSource.OCR
    }

    private fun isHoldingValueLabel(line: String): Boolean = HOLDING_VALUE_LABELS.containsMatchIn(line)

    private fun isTotalLabel(line: String): Boolean = TOTAL_LABELS.containsMatchIn(line)

    private fun shouldIgnoreAsMarketValue(line: String): Boolean =
        '%' in line || NON_VALUE_LABELS.containsMatchIn(line) || isTotalLabel(line)

    private fun cleanName(raw: String): String = raw
        .replace(MARKET_DECORATION, " ")
        .replace(Regex("""^[|:：·•/\\—_-]+|[|:：·•/\\—_-]+$"""), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun isPlausibleName(value: String): Boolean {
        val text = value.trim()
        if (text.length !in 2..48) return false
        if (!text.any { it.isLetter() }) return false
        if (GENERIC_UI_LINE.matches(text)) return false
        if (isHoldingValueLabel(text) || isTotalLabel(text)) return false
        if (
            NON_NAME_LABELS.containsMatchIn(text) &&
            (DECIMAL_NUMBER.containsMatchIn(text) || METRIC_ONLY_LINE.matches(text))
        ) return false
        if (MONEY_TOKEN.matches(text)) return false
        return true
    }

    private fun moneyTokens(line: String): List<String> = MONEY_TOKEN.findAll(line).map { it.value.trim() }.toList()

    private fun tokenLooksMonetary(token: String, amountMinor: Long): Boolean {
        if (token.any { it in setOf(',', '.', '¥', '￥', '$', '万', '亿', '元') }) return true
        return amountMinor >= 100_000L
    }

    private fun normalizeCode(raw: String): String = raw
        .uppercase()
        .replace(Regex("(?i)^(SH|SZ|BJ|HK)[.:-]?"), "")
        .replace(Regex("(?i)[.:-]?(SH|SZ|BJ|HK)$"), "")
        .replace(" ", "")

    private fun normalizeNameKey(raw: String): String = normalizeLine(raw)
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]"), "")

    private data class CodeAnchor(
        val lineIndex: Int,
        val rawCode: String,
        val normalizedCode: String
    )

    private data class MoneyCandidate(
        val amountMinor: Long,
        val lineIndex: Int,
        val explicitLabel: Boolean,
        val token: String
    )

    private data class ParsedCandidate(
        val draft: HoldingDraft,
        val valueLineIndex: Int?
    )

    companion object {
        private val ALIPAY_MARKERS = listOf("支付宝", "蚂蚁财富", "余额宝", "基金详情", "持有收益")
        private val TONGHUASHUN_MARKERS = listOf("同花顺", "持仓股票", "持股", "成本价", "可用/持仓")

        private val HOLDING_VALUE_LABELS = Regex(
            "持有金额|持仓市值|参考市值|最新市值|当前市值|证券市值|基金市值|市值"
        )
        private val TOTAL_LABELS = Regex("总资产|资产总额|总市值|持仓总市值|持仓总额|合计市值|账户资产")
        private val COST_LABELS = Regex("成本金额|持仓成本|参考成本|投入本金|本金|买入金额")
        private val QUANTITY_LABELS = Regex("持仓数量|持股数|持有份额|基金份额|可用数量|数量|份额")
        private val NON_VALUE_LABELS = Regex("收益|盈亏|成本|现价|净值|涨跌|数量|份额|占比|可用|昨日|今日")
        private val NON_NAME_LABELS = Regex("收益|盈亏|成本|现价|净值|涨跌|数量|份额|占比|可用|金额|资产")
        private val METRIC_ONLY_LINE = Regex(
            "^(?:昨日|今日|累计|持有|参考)?(?:收益|盈亏|成本|现价|净值|涨跌|数量|份额|占比|可用|金额|资产)" +
                "(?:\\([^)]*\\))?:?$"
        )
        private val NO_CODE_LABELS = Regex("收益|盈亏|金额|市值|资产|数量|份额|净值|成本|现价|日期")
        private val GENERIC_UI_LINE = Regex(
            "(?i)^(支付宝|蚂蚁财富|同花顺|基金|股票|持仓|我的持仓|全部持仓|股票持仓|基金持仓|" +
                "资产|交易|行情|首页|自选|总览|详情|返回|更多|全部|人民币|元|编辑|完成)$"
        )
        private val MARKET_DECORATION = Regex("(?i)\\b(沪A|深A|京A|SH|SZ|BJ|HK|NASDAQ|NYSE)\\b")
        private val EXPLICIT_MARKET_CODE = Regex(
            "(?i)(?<![A-Z0-9])(SH|SZ|BJ|HK)[. :_-]?(\\d{5,6})|" +
                "(?<![A-Z0-9])(\\d{5,6})[. :_-]?(SH|SZ|BJ|HK)(?![A-Z0-9])"
        )
        private val SIX_DIGIT_CODE = Regex("(?<!\\d)\\d{6}(?!\\d)")
        private val US_MARKET_CODE = Regex("(?i)(?:NASDAQ|NYSE|US)[. :_-]?([A-Z]{1,5})(?![A-Z])")
        private val DECIMAL_NUMBER = Regex("\\d+(?:,\\d{3})*(?:\\.\\d+)?")
        private val NUMBER_ONLY = Regex("[-+]?\\d+(?:\\.\\d+)?")
        private val MONEY_TOKEN = Regex(
            "(?<![A-Za-z0-9])(?:[+\\-−]?\\s*)?(?:[¥￥$]\\s*)?" +
                "(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d{1,4})?\\s*" +
                "(?:万|亿)?\\s*(?:元|人民币|港元|美元)?(?![\\d%])"
        )

        private fun normalizeLine(raw: String): String = Normalizer
            .normalize(raw, Normalizer.Form.NFKC)
            .replace('\u00A0', ' ')
            .replace('：', ':')
            .replace(Regex("[\\t ]+"), " ")
            .trim()
    }
}
