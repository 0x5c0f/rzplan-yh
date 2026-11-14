package com.rzplan.yh.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Insert
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Delete
    suspend fun delete(entry: EntryEntity)

    @Query("SELECT * FROM entries ORDER BY dateTime DESC")
    fun all(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE dateTime >= :start AND dateTime < :end ORDER BY dateTime DESC")
    fun inRange(start: Long, end: Long): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun byId(id: Long): EntryEntity?

    @Query("SELECT COALESCE(SUM(amountFen), 0) FROM entries WHERE type = :type AND dateTime >= :start AND dateTime < :end")
    fun sumByType(type: String, start: Long, end: Long): Flow<Long>
}
