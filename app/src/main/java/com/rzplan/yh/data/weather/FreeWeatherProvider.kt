package com.rzplan.yh.data.weather

import com.rzplan.yh.data.LocationEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 免费兜底数据源：中国天气网（weather.com.cn），无需 Key。
 * - 搜索：toy1.weather.com.cn/search，需先种 cookie + Referer
 * - 天气：d1.weather.com.cn/weather_index/{code}.html，一次返回实时(dataSK)+5天预报(fc)
 * 精度到县级，界面标注「邻近县城参考」。
 */
class FreeWeatherProvider : WeatherProvider {

    override val id = "free"
    override val displayName = "中国天气网（免费）"
    override val requiresKey = false
    override val accuracyLabel = "邻近县城参考"
    override val description = "免 Key，按最近县城查询，精度到县级，开箱即用"

    private val home = "http://www.weather.com.cn/"

    override suspend fun getWeather(location: LocationEntity, apiKey: String?): WeatherResult {
        if (location.cityKeyword.isBlank()) {
            return WeatherResult.Error("该地点缺少城市/区县，请重新选择地点")
        }
        return try {
            val code = searchCityCode(location.cityKeyword)
                ?: return WeatherResult.Error("未找到「${location.cityKeyword}」对应的县城，请重新搜索选择")

            // 首选 weather_index：一次拿实时 + 5天预报
            val indexRaw = fetchWeatherIndex(code)
            if (indexRaw != null) {
                val rt = parseRealtime(indexRaw)
                if (rt != null) {
                    val daily = parseDaily(indexRaw)
                    return WeatherResult.Success(
                        WeatherInfo(
                            locationName = location.name,
                            source = displayName,
                            accuracy = accuracyLabel,
                            tempC = rt.temp,
                            condition = rt.condition,
                            humidity = rt.humidity,
                            windDir = rt.windDir,
                            windScale = rt.windScale,
                            daily = daily,
                            dailyDays = 5
                        )
                    )
                }
            }

            // 回退：仅实时
            val rt = fetchRealtime(code)
                ?: return WeatherResult.Error("免费数据源实时数据获取失败，请稍后重试")
            WeatherResult.Success(
                WeatherInfo(
                    locationName = location.name,
                    source = displayName,
                    accuracy = accuracyLabel,
                    tempC = rt.temp,
                    condition = rt.condition,
                    humidity = rt.humidity,
                    windDir = rt.windDir,
                    windScale = rt.windScale,
                    daily = emptyList()
                )
            )
        } catch (e: Exception) {
            WeatherResult.Error("免费数据源查询失败：${e.message ?: "网络异常"}")
        }
    }

    override suspend fun search(keyword: String, apiKey: String?): List<PlaceCandidate> {
        val kw = keyword.trim()
        if (kw.isEmpty()) return emptyList()
        return try {
            seedCookie()
            val encoded = java.net.URLEncoder.encode(kw, "UTF-8")
            val raw = HttpClient.get("http://toy1.weather.com.cn/search?cityname=$encoded", home)
            parseCandidates(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun seedCookie() {
        try { HttpClient.get(home, home) } catch (_: Exception) { /* 忽略 */ }
    }

    private suspend fun searchCityCode(keyword: String): String? {
        seedCookie()
        val encoded = java.net.URLEncoder.encode(keyword, "UTF-8")
        val raw = HttpClient.get("http://toy1.weather.com.cn/search?cityname=$encoded", home)
        return Regex("\\d{9}").find(raw)?.value
    }

    /** weather_index：含 dataSK(实时) + fc(5天预报) */
    private suspend fun fetchWeatherIndex(code: String): String? = try {
        HttpClient.get("http://d1.weather.com.cn/weather_index/$code.html?_=${System.currentTimeMillis()}", home)
    } catch (_: Exception) { null }

    /** 回退实时：sk_2d */
    private suspend fun fetchRealtime(code: String): Realtime? = try {
        val raw = HttpClient.get("http://d1.weather.com.cn/sk_2d/$code.html?_=${System.currentTimeMillis()}", home)
        val json = stripJsPrefix(raw, "var dataSK=") ?: return null
        Realtime(
            temp = json.optString("temp", "0").toFloatOrNull() ?: 0f,
            condition = json.optString("weather", "未知").ifBlank { "未知" },
            humidity = json.optString("SD", "").replace("%", "").toIntOrNull(),
            windDir = json.optString("WD").ifBlank { null },
            windScale = json.optString("WS").ifBlank { null }
        )
    } catch (_: Exception) { null }

    /** 从 weather_index 原始串提取 dataSK 实时 */
    private fun parseRealtime(raw: String): Realtime? {
        val json = extractVar(raw, "dataSK") ?: return null
        return Realtime(
            temp = json.optString("temp", "0").toFloatOrNull() ?: 0f,
            condition = json.optString("weather", "未知").ifBlank { "未知" },
            humidity = json.optString("SD", "").replace("%", "").toIntOrNull(),
            windDir = json.optString("WD").ifBlank { null },
            windScale = json.optString("WS").ifBlank { null }
        )
    }

    /** 从 weather_index 原始串提取 fc 5天预报 */
    private fun parseDaily(raw: String): List<DailyForecast> {
        val fc = extractVar(raw, "fc") ?: return emptyList()
        val arr = fc.optJSONArray("f") ?: return emptyList()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val fmt = SimpleDateFormat("yyyy/M/d", Locale.getDefault())
        val outFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return (0 until arr.length()).mapNotNull { i ->
            val d = arr.optJSONObject(i) ?: return@mapNotNull null
            val fi = d.optString("fi", "") // 形如 10/3
            val date = try {
                fmt.parse("$year/$fi")?.let { outFmt.format(it) }
            } catch (_: Exception) { null } ?: fi
            val fa = d.optString("fa", "")
            DailyForecast(
                date = date,
                dayCondition = weatherCodeText(fa),
                tempMinC = d.optString("fd", "0").toFloatOrNull() ?: 0f,
                tempMaxC = d.optString("fc", "0").toFloatOrNull() ?: 0f
            )
        }
    }

    /** 中国天气网天气代码 → 文字 */
    private fun weatherCodeText(code: String): String = when (code) {
        "00" -> "晴"
        "01" -> "多云"
        "02" -> "阴"
        "03" -> "阵雨"
        "04" -> "雷阵雨"
        "05" -> "雷阵雨伴有冰雹"
        "06" -> "雨夹雪"
        "07" -> "小雨"
        "08" -> "中雨"
        "09" -> "大雨"
        "10" -> "暴雨"
        "11" -> "大暴雨"
        "12" -> "特大暴雨"
        "13" -> "阵雪"
        "14" -> "小雪"
        "15" -> "中雪"
        "16" -> "大雪"
        "17" -> "暴雪"
        "18" -> "雾"
        "19" -> "冻雨"
        "20" -> "沙尘暴"
        "21" -> "小到中雨"
        "22" -> "中到大雨"
        "23" -> "大到暴雨"
        "24" -> "暴雨到大暴雨"
        "25" -> "大暴雨到特大暴雨"
        "26" -> "小到中雪"
        "27" -> "中到大雪"
        "28" -> "大到暴雪"
        "29" -> "浮尘"
        "30" -> "扬沙"
        "31" -> "强沙尘暴"
        "53" -> "霾"
        else -> "未知"
    }

    /** 从多段 JSONP 中提取 `var name = {...}` */
    private fun extractVar(raw: String, varName: String): JSONObject? {
        val marker = "var $varName ="
        val idx = raw.indexOf(marker)
        if (idx < 0) return null
        var s = raw.substring(idx + marker.length).trim()
        val nextVar = s.indexOf(";var ")
        val end = if (nextVar >= 0) nextVar else s.length
        s = s.substring(0, end).trim().removeSuffix(";")
        return try { JSONObject(s) } catch (_: Exception) { null }
    }

    private fun stripJsPrefix(raw: String, prefix: String): JSONObject? {
        val idx = raw.indexOf(prefix)
        if (idx < 0) return null
        var s = raw.substring(idx + prefix.length).trim()
        if (s.startsWith("=")) s = s.substring(1).trim()
        val end = s.indexOf(';')
        if (end >= 0) s = s.substring(0, end).trim()
        return try { JSONObject(s) } catch (_: Exception) { null }
    }

    private fun parseCandidates(raw: String): List<PlaceCandidate> {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        return try {
            val arr = JSONArray(raw.substring(start, end + 1))
            val seen = LinkedHashSet<String>()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val ref = o.optString("ref", "")
                val parts = ref.split("~")
                if (parts.size < 3) return@mapNotNull null
                val name = parts[2].ifBlank { return@mapNotNull null }
                val combined = "$name|$ref"
                if (combined.contains("景点") || combined.contains("历史街区")) return@mapNotNull null
                val province = parts.lastOrNull()?.takeIf { it.isNotBlank() }
                val key = "$province|$name"
                if (!seen.add(key)) return@mapNotNull null
                PlaceCandidate(
                    name = name,
                    province = province,
                    levelLabel = "区县",
                    source = "free"
                )
            }.take(8)
        } catch (_: Exception) { emptyList() }
    }

    private data class Realtime(
        val temp: Float,
        val condition: String,
        val humidity: Int?,
        val windDir: String?,
        val windScale: String?
    )
}
