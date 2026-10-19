package com.rzplan.yh.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 天气查询结果本地缓存：key=地点ID，payload=WeatherInfo 的 JSON 快照，用于断网/失败时离线回退 */
@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val key: String,
    val payload: String,
    val updatedAt: Long
)
