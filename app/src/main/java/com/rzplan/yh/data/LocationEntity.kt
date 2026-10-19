package com.rzplan.yh.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 用户自定义地点（老家、亲戚家等农村点）。
 * 免费兜底路径用 cityKeyword（行政区/城市名），精确路径用 lat/lng。
 */
@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 用户自定义名，如「爷爷家」 */
    val name: String,
    /** 行政区/城市名关键词，中国天气网兜底查询用，如「湖南 平江」 */
    val cityKeyword: String,
    /** 精确经纬度（可选），和风精确查询用 */
    val lat: Double? = null,
    val lng: Double? = null,
    /** 数据源："free" 免费县级 / "heweather" 和风精确。每个地点独立可选 */
    val source: String = "free",
    /** 是否为默认选中地点 */
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
