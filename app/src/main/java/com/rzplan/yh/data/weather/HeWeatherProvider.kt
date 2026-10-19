package com.rzplan.yh.data.weather

import com.rzplan.yh.data.LocationEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 精确数据源：和风天气（QWeather），按精确经纬度查询，需 API Key。
 * - 自动在 devapi（开发版）/ api（正式版）两个 Host 间回退，兼容两种 Key
 * - 后端错误（如 Invalid Host、Key 无权限）透传给用户，便于排查
 * - 免费个人额度可覆盖个人使用，精度到村镇级农村点
 */
class HeWeatherProvider : WeatherProvider {

    override val id = "heweather"
    override val displayName = "和风天气（精确）"
    override val requiresKey = true
    override val accuracyLabel = "村镇级"
    override val description = "按精确经纬度查询，精度到村镇级，需填写和风天气 API Key"

    /** 用户专属 API Host（和风控制台设置里查看，形如 abc.xyz.qweatherapi.com）。
     *  和风 2025 起为每个开发者分配独立 Host，用公共域名会报 Invalid Host 403 */
    var configuredHost: String? = null

    /** 请求 Host 顺序：用户专属 Host → 开发版公共 → 正式公共 */
    private val fallbackHosts = listOf("https://devapi.qweather.com", "https://api.qweather.com")

    private fun candidateHosts(): List<String> {
        val list = mutableListOf<String>()
        configuredHost?.takeIf { it.isNotBlank() }?.let {
            list += if (it.startsWith("http")) it.removeSuffix("/") else "https://$it".removeSuffix("/")
        }
        list += fallbackHosts
        return list
    }

    /** 请求并自动回退 Host；所有 Host 都失败则抛出最后一个后端错误 */
    private suspend fun apiGet(path: String, query: String, key: String): JSONObject {
        var lastDetail = "请求失败"
        for (host in candidateHosts()) {
            try {
                val raw = HttpClient.get("$host$path?$query&key=$key")
                val json = JSONObject(raw)
                val err = json.optJSONObject("error")
                if (err != null) {
                    lastDetail = err.optString("detail").ifBlank { err.optString("title") }
                    continue
                }
                return json
            } catch (e: Exception) {
                lastDetail = e.message ?: "网络异常"
            }
        }
        throw IOException(lastDetail)
    }

    override suspend fun getWeather(location: LocationEntity, apiKey: String?): WeatherResult {
        if (apiKey.isNullOrBlank()) {
            return WeatherResult.Error("未配置和风天气 API Key，请到设置页填写")
        }
        val lat = location.lat
        val lng = location.lng
        if (lat == null || lng == null) {
            return WeatherResult.Error("该地点缺少经纬度，请到地点页编辑补充（填上经纬度后按精确点查询）")
        }
        return try {
            val loc = "$lng,$lat"
            val nowJson = apiGet("/v7/weather/now", "location=$loc", apiKey)
            val now = nowJson.optJSONObject("now")
            val temp = now?.optString("temp", "0")?.toFloatOrNull() ?: 0f
            val condition = now?.optString("text", "未知") ?: "未知"
            val humidity = now?.optString("humidity")?.toIntOrNull()
            val windDir = now?.optString("windDir")?.ifBlank { null }
            val windScale = now?.optString("windScale")?.ifBlank { null }

            // 未来预报：按 30d → 15d → 7d → 3d 依次尝试，取第一个有权限的档（免费 key 会回退到 7 天）
            var daily: List<DailyForecast> = emptyList()
            var dailyDays = 0
            val attempts = listOf("30d" to 30, "15d" to 15, "7d" to 7, "3d" to 3)
            for ((endpoint, days) in attempts) {
                try {
                    val dj = apiGet("/v7/weather/$endpoint", "location=$loc", apiKey)
                    val parsed = parseDaily(dj)
                    if (parsed.isNotEmpty()) {
                        daily = parsed
                        dailyDays = days
                        break
                    }
                } catch (_: Exception) { /* 无权限或无数据，回退下一档 */ }
            }

            // 逐小时预报（未来24h）
            val hourly = try {
                val hJson = apiGet("/v7/weather/24h", "location=$loc", apiKey)
                hJson.optJSONArray("hourly").let { arr ->
                    if (arr == null) emptyList() else {
                        val list = (0 until arr.length()).map { i -> arr.getJSONObject(i) }
                        val baseDate = list.firstOrNull()?.optString("fxTime", "")?.substringBefore("T")
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        list.map { h ->
                            val fx = h.optString("fxTime", "")
                            val dayLabel = if (baseDate != null) {
                                runCatching {
                                    val off = ((fmt.parse(fx.substringBefore("T"))!!.time
                                            - fmt.parse(baseDate)!!.time) / 86_400_000L).toInt()
                                    when (off) { 0 -> "今天"; 1 -> "明天"; 2 -> "后天"; else -> null }
                                }.getOrNull()
                            } else null
                            HourlyForecast(
                                time = fx.let { t ->
                                    val i = t.indexOf('T')
                                    if (i >= 0 && t.length > i + 5) t.substring(i + 1, i + 6) else t
                                },
                                condition = h.optString("text", "未知"),
                                tempC = h.optString("temp", "0").toFloatOrNull() ?: 0f,
                                pop = h.optString("pop").toIntOrNull(),
                                dayLabel = dayLabel
                            )
                        }
                    }
                }
            } catch (_: Exception) { emptyList() }

            // 分钟级降水摘要（未来2小时）
            val minuteSummary = try {
                val mJson = apiGet("/v7/minutely/5m", "location=$loc", apiKey)
                mJson.optString("summary").ifBlank { null }
            } catch (_: Exception) { null }

            WeatherResult.Success(
                WeatherInfo(
                    locationName = location.name,
                    source = displayName,
                    accuracy = accuracyLabel,
                    tempC = temp,
                    condition = condition,
                    humidity = humidity,
                    windDir = windDir,
                    windScale = windScale,
                    daily = daily,
                    dailyDays = dailyDays,
                    hourly = hourly,
                    minuteSummary = minuteSummary
                )
            )
        } catch (e: Exception) {
            WeatherResult.Error("和风天气查询失败：${e.message ?: "网络异常"}")
        }
    }

    /** 解析逐天预报的 daily 数组 */
    private fun parseDaily(json: JSONObject): List<DailyForecast> {
        val arr: JSONArray = json.optJSONArray("daily") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val d = arr.optJSONObject(i) ?: return@mapNotNull null
            DailyForecast(
                date = d.optString("fxDate", ""),
                dayCondition = d.optString("textDay", "未知"),
                tempMinC = d.optString("tempMin", "0").toFloatOrNull() ?: 0f,
                tempMaxC = d.optString("tempMax", "0").toFloatOrNull() ?: 0f
            )
        }
    }

    override suspend fun search(keyword: String, apiKey: String?): List<PlaceCandidate> {
        if (apiKey.isNullOrBlank()) return emptyList()
        val kw = keyword.trim()
        if (kw.isEmpty()) return emptyList()
        val encoded = java.net.URLEncoder.encode(kw, "UTF-8")
        // 和风城市搜索正确路径为 /geo/v2/city/lookup（/v7/geo/lookup 会 404）
        val json = apiGet("/geo/v2/city/lookup", "location=$encoded", apiKey)
        val arr = json.optJSONArray("location") ?: return emptyList()
        val seen = LinkedHashSet<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            // geo/v2 的 type 为字符串（city/district/…），剔除国家/省级
            val type = o.optString("type", "")
            if (type == "country" || type == "province") return@mapNotNull null
            val lat = o.optString("lat").toDoubleOrNull()
            val lng = o.optString("lon").toDoubleOrNull()
            if (lat == null || lng == null) return@mapNotNull null
            val name = o.optString("name", "").ifBlank { return@mapNotNull null }
            val province = o.optString("adm1").ifBlank { null }
            val city = o.optString("adm2").ifBlank { null }
            val key = "$name|$lat|$lng"
            if (!seen.add(key)) return@mapNotNull null
            PlaceCandidate(
                name = name,
                province = province,
                city = city,
                levelLabel = if (type == "city" || type == "district") "市/区县" else "地点",
                lat = lat,
                lng = lng,
                source = "heweather"
            )
        }.take(8)
    }
}
