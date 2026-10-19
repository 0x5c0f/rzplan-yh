package com.rzplan.yh.data.weather

/**
 * 根据用户选择返回对应的天气数据源实例。
 */
object WeatherProviderFactory {

    private val free = FreeWeatherProvider()
    private val heweather = HeWeatherProvider()

    /** 全部可用数据源（用于设置页展示） */
    val all: List<WeatherProvider> = listOf(free, heweather)

    /** 默认数据源：免费兜底 */
    val default: WeatherProvider get() = free

    fun byId(id: String?): WeatherProvider {
        return all.firstOrNull { it.id == id } ?: default
    }
}
