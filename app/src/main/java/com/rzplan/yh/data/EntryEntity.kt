package com.rzplan.yh.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一条收支记录。金额以"分"存储（Long），避免浮点误差。
 * type: expense / income / other
 * category: 大类型 key（见 AccountCategories）
 * subCategory: 子类型 key，可空
 */
@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,          // expense / income / other
    val amountFen: Long,      // 金额（分）
    val category: String,      // 大类型 key
    val subCategory: String? = null, // 子类型 key
    val note: String = "",     // 备注
    val dateTime: Long,        // 发生时间（epoch millis）
    val createdAt: Long = System.currentTimeMillis()
)
