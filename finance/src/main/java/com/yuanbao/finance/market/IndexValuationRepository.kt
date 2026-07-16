package com.yuanbao.finance.market

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class ValuationZone(val label: String) {
    LOW("低估"),
    FAIR_LOW("偏低"),
    FAIR("合理"),
    FAIR_HIGH("偏高"),
    HIGH("高估")
}

data class IndexValuation(
    val id: String,
    val name: String,
    val ticker: String,
    val market: String,
    val price: Double,
    val dailyChangePercent: Double,
    val pe: Double,
    val pb: Double?,
    val percentile: Int,
    val zone: ValuationZone,
    val updatedAt: Long,
    val isLive: Boolean,
    val source: String
)

/**
 * Daily index snapshot repository.
 *
 * Public quote fields supply the latest price and valuation multiple. The displayed percentage is
 * deliberately named "valuation temperature": it maps the current P/E into a documented long-run
 * calibration band and must not be presented as an exchange-published statistic.
 */
class IndexValuationRepository(context: Context) {
    private val preferences = context.getSharedPreferences("index_valuation_cache", Context.MODE_PRIVATE)

    suspend fun load(forceRefresh: Boolean = false): List<IndexValuation> = withContext(Dispatchers.IO) {
        val cached = readCache()
        val cachedToday = cached.firstOrNull()?.updatedAt?.let(::localDate) == LocalDate.now()
        if (!forceRefresh && cached.isNotEmpty() && cachedToday) return@withContext cached

        val now = System.currentTimeMillis()
        val refreshed = profiles.map { profile ->
            runCatching { fetch(profile, now) }.getOrElse {
                cached.firstOrNull { it.id == profile.id } ?: profile.fallback(now)
            }
        }
        if (refreshed.any { it.isLive }) writeCache(refreshed)
        refreshed
    }

    private fun fetch(profile: IndexProfile, now: Long): IndexValuation {
        val fields = "f43,f57,f58,f162,f167,f169,f170"
        val url = URL("https://push2.eastmoney.com/api/qt/stock/get?secid=${profile.secid}&fields=$fields")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 7_000
            readTimeout = 7_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "YuanbaoFinance/1.0 Android")
        }
        try {
            if (connection.responseCode !in 200..299) error("Quote HTTP ${connection.responseCode}")
            val payload = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val data = JSONObject(payload).optJSONObject("data") ?: error("Quote payload has no data")
            val pe = data.scaledNumber("f162")?.takeIf { it > 0 } ?: profile.fallbackPe
            val percentile = profile.temperature(pe)
            return IndexValuation(
                id = profile.id,
                name = profile.name,
                ticker = profile.ticker,
                market = profile.market,
                price = data.scaledNumber("f43") ?: 0.0,
                dailyChangePercent = data.scaledNumber("f170") ?: 0.0,
                pe = pe,
                pb = data.scaledNumber("f167")?.takeIf { it > 0 } ?: profile.fallbackPb,
                percentile = percentile,
                zone = zoneFor(percentile),
                updatedAt = now,
                isLive = true,
                source = "东方财富公开行情 · 区间温度由本机计算"
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun readCache(): List<IndexValuation> {
        val raw = preferences.getString(CACHE_KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        IndexValuation(
                            id = item.getString("id"),
                            name = item.getString("name"),
                            ticker = item.getString("ticker"),
                            market = item.getString("market"),
                            price = item.optDouble("price"),
                            dailyChangePercent = item.optDouble("change"),
                            pe = item.optDouble("pe"),
                            pb = item.optDouble("pb").takeUnless { it.isNaN() || it <= 0 },
                            percentile = item.getInt("percentile"),
                            zone = ValuationZone.valueOf(item.getString("zone")),
                            updatedAt = item.getLong("updatedAt"),
                            isLive = item.optBoolean("isLive"),
                            source = item.optString("source")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeCache(items: List<IndexValuation>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("ticker", item.ticker)
                    .put("market", item.market)
                    .put("price", item.price)
                    .put("change", item.dailyChangePercent)
                    .put("pe", item.pe)
                    .put("pb", item.pb)
                    .put("percentile", item.percentile)
                    .put("zone", item.zone.name)
                    .put("updatedAt", item.updatedAt)
                    .put("isLive", item.isLive)
                    .put("source", item.source)
            )
        }
        preferences.edit().putString(CACHE_KEY, array.toString()).apply()
    }

    private fun JSONObject.scaledNumber(key: String): Double? {
        val value = optDouble(key, Double.NaN)
        if (!value.isFinite() || value == -1.0) return null
        return if (kotlin.math.abs(value) >= 100.0) value / 100.0 else value
    }

    private fun localDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    private data class IndexProfile(
        val id: String,
        val name: String,
        val ticker: String,
        val market: String,
        val secid: String,
        val lowerBandPe: Double,
        val upperBandPe: Double,
        val fallbackPe: Double,
        val fallbackPb: Double?
    ) {
        fun temperature(pe: Double): Int {
            val progress = (pe - lowerBandPe) / (upperBandPe - lowerBandPe)
            return (10 + progress * 80).roundToInt().coerceIn(1, 99)
        }

        fun fallback(now: Long): IndexValuation {
            val percentile = temperature(fallbackPe)
            return IndexValuation(
                id = id,
                name = name,
                ticker = ticker,
                market = market,
                price = 0.0,
                dailyChangePercent = 0.0,
                pe = fallbackPe,
                pb = fallbackPb,
                percentile = percentile,
                zone = zoneFor(percentile),
                updatedAt = now,
                isLive = false,
                source = "离线参考基准 · 联网后自动更新"
            )
        }
    }

    companion object {
        private const val CACHE_KEY = "daily_index_valuations_v1"

        private val profiles = listOf(
            IndexProfile("ndx", "纳斯达克100", "NDX", "美国", "100.NDX", 18.0, 36.0, 28.0, 7.0),
            IndexProfile("spx", "标普500", "SPX", "美国", "100.SPX", 15.0, 28.0, 22.0, 4.5),
            IndexProfile("hstech", "恒生科技", "HSTECH", "香港", "116.HSTECH", 18.0, 45.0, 27.0, 2.8),
            IndexProfile("csi300", "沪深300", "000300", "中国", "1.000300", 10.0, 17.0, 13.0, 1.4),
            IndexProfile("cyb50", "创业板50", "399673", "中国", "0.399673", 25.0, 60.0, 38.0, 4.0)
        )

        private fun zoneFor(percentile: Int): ValuationZone = when {
            percentile <= 20 -> ValuationZone.LOW
            percentile <= 40 -> ValuationZone.FAIR_LOW
            percentile <= 60 -> ValuationZone.FAIR
            percentile <= 80 -> ValuationZone.FAIR_HIGH
            else -> ValuationZone.HIGH
        }
    }
}
