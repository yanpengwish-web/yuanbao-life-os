package com.yuanbao.finance.ocr

import com.yuanbao.finance.domain.model.AssetType
import com.yuanbao.finance.domain.model.HoldingSource
import com.yuanbao.finance.domain.model.Market
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioScreenshotParserTest {
    private val parser = PortfolioScreenshotParser()

    @Test
    fun parsesAlipayFundsAndChineseAmountUnits() {
        val result = parser.parse(
            """
                支付宝
                蚂蚁财富
                我的基金
                易方达蓝筹精选混合
                005827
                持有金额(元)
                12,345.67
                广发纳斯达克100ETF联接
                270042
                持有金额: 1.25万
                总资产(元)
                24,845.67
            """.trimIndent()
        )

        assertEquals(ScreenshotSource.ALIPAY, result.source)
        assertEquals(2, result.holdings.size)
        assertEquals(2_484_567L, result.totalValueMinor)
        assertFalse(result.totalIsDerived)

        val first = result.holdings.first { it.code == "005827" }
        assertEquals("易方达蓝筹精选混合", first.name)
        assertEquals(1_234_567L, first.marketValueMinor)
        assertEquals(AssetType.BALANCED_FUND, first.assetType)
        assertEquals(HoldingSource.ALIPAY, first.source)

        val nasdaq = result.holdings.first { it.code == "270042" }
        assertEquals(1_250_000L, nasdaq.marketValueMinor)
        assertEquals(AssetType.INDEX_FUND, nasdaq.assetType)
        assertEquals(Market.UNITED_STATES, nasdaq.market)
    }

    @Test
    fun parsesTonghuashunStockRowsWithCostAndQuantity() {
        val result = parser.parse(
            """
                同花顺
                股票持仓
                贵州茅台 600519
                参考市值: 168,000.00
                持仓数量 100
                成本金额 160,000.00
                宁德时代 300750
                市值 42,500.00
                持股数 200
            """.trimIndent()
        )

        assertEquals(ScreenshotSource.TONGHUASHUN, result.source)
        assertEquals(2, result.holdings.size)
        val maotai = result.holdings.first { it.code == "600519" }
        assertEquals("贵州茅台", maotai.name)
        assertEquals(16_800_000L, maotai.marketValueMinor)
        assertEquals(16_000_000L, maotai.costValueMinor)
        assertEquals(100.0, maotai.quantity!!, 0.0)
        assertEquals(AssetType.STOCK, maotai.assetType)
        assertTrue(maotai.confidence >= 0.90)
    }

    @Test
    fun parsesAlipayHoldingWithoutVisibleFundCode() {
        val result = parser.parse(
            """
                支付宝
                余额宝
                持有金额
                ￥8,888.88
                昨日收益 0.52
            """.trimIndent()
        )

        assertEquals(1, result.holdings.size)
        val holding = result.holdings.single()
        assertEquals("余额宝", holding.name)
        assertEquals(888_888L, holding.marketValueMinor)
        assertEquals(AssetType.MONEY_MARKET, holding.assetType)
        assertTrue(result.totalIsDerived)
    }

    @Test
    fun fundNameContainingTheWordReturnIsNotMistakenForAMetricLabel() {
        val result = parser.parse(
            """
                支付宝
                南方收益宝货币A
                持有金额 2,000.00
            """.trimIndent()
        )

        assertEquals("南方收益宝货币A", result.holdings.single().name)
        assertEquals(AssetType.MONEY_MARKET, result.holdings.single().assetType)
    }

    @Test
    fun moneyParserHandlesFullWidthUnitsAndNegatives() {
        assertEquals(1_250_000L, parser.parseMoneyMinor("1.25万"))
        assertEquals(8_000_000_000L, parser.parseMoneyMinor("0.8亿"))
        assertEquals(-123_456L, parser.parseMoneyMinor("(￥1,234.56)"))
        assertEquals(null, parser.parseMoneyMinor("12.5%"))
    }

    @Test
    fun unknownNoiseReturnsWarningsInsteadOfInventingHolding() {
        val result = parser.parse("14:30  Wi-Fi  86%\n欢迎回来\n暂无数据")

        assertTrue(result.holdings.isEmpty())
        assertEquals(0.0, result.confidence, 0.0)
        assertNotNull(result.warnings.firstOrNull { it.code == ParseWarningCode.UNKNOWN_SOURCE })
        assertNotNull(result.warnings.firstOrNull { it.code == ParseWarningCode.NO_HOLDINGS })
    }
}
