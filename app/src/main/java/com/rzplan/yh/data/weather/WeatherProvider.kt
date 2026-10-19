package com.rzplan.yh.data.weather

import com.rzplan.yh.data.LocationEntity

/**
 * 天气数据源抽象：统一入参（地点）与统一出参（WeatherResult）。
 * 上层 UI 只依赖该接口，不感知具体数据源。
 */
interface WeatherProvider {
    /** 稳定标识 */
    val id: String
    /** 展示名，如「中国天气网（免费）」「和风天气」 */
    val displayName: String
    /** 是否需要 API Key */
    val requiresKey: Boolean
    /** 精度标注 */
    val accuracyLabel: String
    /** 说明文案，展示在设置页 */
    val description: String

    /**
     * 按地点查询天气。
     * @param location 用户地点
     * @param apiKey 用户配置的 Key（若 requiresKey，未配置应返回错误）
     */
    suspend fun getWeather(location: LocationEntity, apiKey: String?): WeatherResult

    /**
     * 地名搜索（添加地点时联调数据源）。
     * 免费源返回县级候选（无经纬度）；精确源返回村镇级候选（带经纬度）。
     */
    suspend fun search(keyword: String, apiKey: String?): List<PlaceCandidate>
}
