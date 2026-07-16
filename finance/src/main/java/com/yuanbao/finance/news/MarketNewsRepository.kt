package com.yuanbao.finance.news

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class NewsCategory(val label: String) {
    EVENT("大事件"),
    TREND("风向"),
    POLICY("政策")
}

data class MarketNews(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val publishedAt: Long,
    val category: NewsCategory,
    val url: String,
    val isOfficial: Boolean = false
)

class MarketNewsRepository {
    suspend fun load(): List<MarketNews> = withContext(Dispatchers.IO) {
        val live = runCatching { fetchFinanceFeed() }.getOrDefault(emptyList())
        (officialHighlights + live)
            .distinctBy { it.url.ifBlank { it.title } }
            .sortedByDescending { it.publishedAt }
    }

    private fun fetchFinanceFeed(): List<MarketNews> {
        val endpoint = "https://feed.mix.sina.com.cn/api/roll/get?pageid=153&lid=2516&k=&num=20&page=1&r=0"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7_000
            readTimeout = 7_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "YuanbaoFinance/1.0 Android")
        }
        try {
            if (connection.responseCode !in 200..299) error("News HTTP ${connection.responseCode}")
            val payload = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val data = JSONObject(payload)
                .optJSONObject("result")
                ?.optJSONArray("data") ?: return emptyList()
            return buildList {
                for (index in 0 until data.length()) {
                    val item = data.optJSONObject(index) ?: continue
                    val title = item.optString("title").trim()
                    val url = item.optString("url").trim()
                    if (title.isBlank() || url.isBlank()) continue
                    add(
                        MarketNews(
                            id = item.optString("oid", url),
                            title = title,
                            summary = item.optString("intro").stripHtml().ifBlank { "点击查看原文与完整背景" },
                            source = item.optString("author").ifBlank { "新浪财经" },
                            publishedAt = item.optLong("ctime").let { if (it > 0) it * 1_000 else System.currentTimeMillis() },
                            category = categoryFor(title + item.optString("intro")),
                            url = url
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun categoryFor(text: String): NewsCategory = when {
        policyWords.any(text::contains) -> NewsCategory.POLICY
        eventWords.any(text::contains) -> NewsCategory.EVENT
        else -> NewsCategory.TREND
    }

    private fun String.stripHtml(): String =
        replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        private val policyWords = listOf("政策", "证监", "监管", "央行", "国务院", "办法", "意见", "征求")
        private val eventWords = listOf("暴跌", "大涨", "暂停", "立案", "并购", "上市", "退市", "关税", "冲突")

        private fun date(value: String): Long = LocalDateTime.parse(
            "$value 09:00",
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        ).atZone(ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()

        private val officialHighlights = listOf(
            MarketNews(
                id = "csrc-refinancing-20260703",
                title = "证监会就完善上市公司再融资规则公开征求意见",
                summary = "拟建立定向增发储架发行制度、优化小额快速再融资，并强化可转债监管要求。",
                source = "中国证监会",
                publishedAt = date("2026-07-03"),
                category = NewsCategory.POLICY,
                url = "https://www.csrc.gov.cn/csrc/c100028/c7643223/content.shtml",
                isOfficial = true
            ),
            MarketNews(
                id = "csrc-lujiazui-20260617",
                title = "资本市场将进一步健全投融资相协调功能",
                summary = "证监会提出深化两创板改革、支持主动 ETF 与商业不动产 REITs 试点等方向。",
                source = "中国证监会",
                publishedAt = date("2026-06-17"),
                category = NewsCategory.TREND,
                url = "https://www.csrc.gov.cn/csrc/c106311/c7639684/content.shtml",
                isOfficial = true
            ),
            MarketNews(
                id = "csrc-derivatives-20260515",
                title = "《衍生品交易监督管理办法（试行）》发布",
                summary = "关注衍生品业务规范、风险管理和投资者保护要求。",
                source = "中国证监会",
                publishedAt = date("2026-05-15"),
                category = NewsCategory.POLICY,
                url = "https://www.csrc.gov.cn/csrc/c100028/c7632835/content.shtml",
                isOfficial = true
            )
        )
    }
}
