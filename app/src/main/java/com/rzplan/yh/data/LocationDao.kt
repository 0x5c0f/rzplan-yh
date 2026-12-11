package com.rzplan.yh.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {

    // 按添加顺序稳定排序；"设为当前"只切换标记，不重排列表（避免点击收藏后条目跳动）
    @Query("SELECT * FROM locations ORDER BY createdAt ASC, id ASC")
    fun getAll(): Flow<List<LocationEntity>>

    @Insert
    suspend fun insert(location: LocationEntity): Long

    @Update
    suspend fun update(location: LocationEntity)

    @Delete
    suspend fun delete(location: LocationEntity)

    @Query("UPDATE locations SET isDefault = 0")
    suspend fun clearAllDefault()

    @Query("UPDATE locations SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: Long)

    /* ---- 备份与恢复：整表读写 ---- */

    @Query("SELECT * FROM locations ORDER BY createdAt ASC, id ASC")
    suspend fun allOnce(): List<LocationEntity>

    @Insert
    suspend fun insertAll(items: List<LocationEntity>)

    @Query("DELETE FROM locations")
    suspend fun clearAll()
}
