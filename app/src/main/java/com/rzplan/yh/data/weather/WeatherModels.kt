package com.rzplan.yh.data.weather

/**
 * 通用天气模型：屏蔽各数据源字段差异，由各 Provider 负责映射。
 */
data class WeatherInfo(
    val locationName: String,     // 显示的地点名
    val source: String,           // 数据源名
    val accuracy: String,         // 精度标注，如「邻近县城参考」「精确农村点」
    val tempC: Float,             // 实时温度（摄氏度）
    val condition: String,        // 天气现象文字，如「晴」「小雨」
    val humidity: Int? = null,    // 相对湿度 %
    val windDir: String? = null,  // 风向
    val windScale: String? = null,// 风力
    val updatedAt: Long = System.currentTimeMillis(),
    val daily: List<DailyForecast> = emptyList(),
    val dailyDays: Int? = null,         // 未来预报天数（和风：3/7/15/30；免费源：5）
    val hourly: List<HourlyForecast> = emptyList(),
    val minuteSummary: String? = null,  // 分钟级降水摘要，如「降雨还将持续120分钟」
    val fromCache: Boolean = false      // 是否为断网/失败时的本地缓存回退数据
)

data class DailyForecast(
    val date: String,             // yyyy-MM-dd
    val dayCondition: String,     // 白天天气
    val tempMinC: Float,
    val tempMaxC: Float
)

data class HourlyForecast(
    val time: String,             // HH:mm
    val condition: String,        // 天气现象
    val tempC: Float,
    val pop: Int? = null,         // 降水概率 %
    val dayLabel: String? = null  // 「今天」「明天」「后天」（跨日标识）
)

/** 统一查询结果：成功携带数据，失败携带可读错误信息 */
sealed class WeatherResult {
    data class Success(val info: WeatherInfo) : WeatherResult()
    data class Error(val message: String) : WeatherResult()
}

/**
 * 地点搜索候选（添加地点时联调数据源搜索返回）。
 * 免费源候选无经纬度（县级）；精确源候选带经纬度（村镇级）。
 */
data class PlaceCandidate(
    val name: String,          // 显示名（区县/村镇）
    val province: String? = null,
    val city: String? = null,
    val levelLabel: String? = null,  // 等级说明，如「区县」「乡镇」
    val lat: Double? = null,
    val lng: Double? = null,
    val source: String = "free"      // free / heweather
)
