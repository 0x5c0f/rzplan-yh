package com.rzplan.yh.data.backup

import com.rzplan.yh.data.EntryType
import android.content.Context
import androidx.room.withTransaction
import com.rzplan.yh.BuildConfig
import com.rzplan.yh.data.AppDatabase
import com.rzplan.yh.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份的唯一出入口：把数据库 + 设置收拢成一份 JSON，或把一份 JSON 写回数据库。
 *
 * UI 层只和它打交道，不直接碰 DAO / DataStore；WebDAV 传输交给 [WebDavClient]。
 */
/** 库里的现状：账单条数、支出合计、收入合计、地点数（单位与备份文件一致，都是分） */
data class DbStats(
    val entryCount: Int,
    val expenseFen: Long,
    val incomeFen: Long,
    val locationCount: Int
)

class BackupRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val settings = SettingsStore(appContext)

    private val fileTs = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)

    /**
     * 当前全量数据 + 可迁移配置。
     * 账单与地点放在同一个 Room 事务里读，配置项一次读全，尽量让快照落在同一时间点上
     * （否则可能出现「账单是新的、布局是旧的」这种自相矛盾的备份）。
     */
    suspend fun snapshot(): BackupPayload = withContext(Dispatchers.IO) {
        val cfg = settings.davConfig.first() // 触发一次读取，避免 DataStore 首次初始化落在事务里
        val (entries, locations) = db.withTransaction {
            db.entryDao().allOnce() to db.locationDao().allOnce()
        }
        BackupPayload(
            appVersion = BuildConfig.VERSION_NAME,
            createdAt = System.currentTimeMillis(),
            entries = entries,
            locations = locations,
            weather = settings.snapshotWeather(),
            moduleOrder = settings.moduleOrder.first(),
            hiddenModules = settings.hiddenModules.first().toList()
        )
    }

    suspend fun snapshotJson(): String = BackupCodec.encode(snapshot())

    /** 本机当前数据的一份统计快照，供「校验备份」和本机数据对比用（只读） */
    suspend fun currentStats(): DbStats = withContext(Dispatchers.IO) {
        val entries = db.entryDao().allOnce()
        DbStats(
            entryCount = entries.size,
            expenseFen = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountFen },
            incomeFen = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountFen },
            locationCount = db.locationDao().allOnce().size
        )
    }

    fun fileName(atMillis: Long = System.currentTimeMillis()): String =
        BackupPayload.DEFAULT_FILE_PREFIX + fileTs.format(Date(atMillis)) + BackupPayload.FILE_EXT

    /**
     * 恢复：库 + 配置一起换，任何一步失败都退回恢复前的样子。
     *
     * Room 事务管不到 DataStore，所以这里做的是「补偿式事务」：先存下旧数据，再依次写库、写配置；
     * 中途抛异常就把两边都还原再抛给调用方。宁可什么都没变，也不留「账单已换、配置还是旧的」这种半截状态。
     */
    suspend fun restore(payload: BackupPayload) = withContext(Dispatchers.IO) {
        val prevEntries = db.entryDao().allOnce()
        val prevLocations = db.locationDao().allOnce()
        val prevWeather = settings.snapshotWeather()
        val prevOrder = settings.moduleOrder.first()
        val prevHidden = settings.hiddenModules.first()

        try {
            db.withTransaction {
                db.entryDao().clearAll()
                if (payload.entries.isNotEmpty()) db.entryDao().insertAll(payload.entries)
                db.locationDao().clearAll()
                if (payload.locations.isNotEmpty()) db.locationDao().insertAll(payload.locations)
            }
            // 配置项按「文件里有才写」处理：null = 保留本机现状
            payload.weather?.let { settings.restoreWeather(it) }
            payload.moduleOrder?.let { if (it.isNotEmpty()) settings.setModuleOrder(it) }
            payload.hiddenModules?.let { settings.setHiddenModules(it.toSet()) }
        } catch (e: Exception) {
            runCatching {
                db.withTransaction {
                    db.entryDao().clearAll()
                    if (prevEntries.isNotEmpty()) db.entryDao().insertAll(prevEntries)
                    db.locationDao().clearAll()
                    if (prevLocations.isNotEmpty()) db.locationDao().insertAll(prevLocations)
                }
                settings.restoreWeather(prevWeather)
                settings.setModuleOrder(prevOrder)
                settings.setHiddenModules(prevHidden)
            }
            throw e
        }
    }

    suspend fun restoreFromJson(text: String) = restore(BackupCodec.decode(text))

    /**
     * 按「最多保留 N 份」清理网盘：list() 已按时间倒序，超出部分删最旧的。
     * 返回实际删掉的份数；maxFiles<=0 表示不限制。单份删除失败不影响其他，整体不抛异常。
     */
    suspend fun prune(client: WebDavClient, maxFiles: Int): Int = withContext(Dispatchers.IO) {
        if (maxFiles <= 0) return@withContext 0
        val files = client.list()
        if (files.size <= maxFiles) return@withContext 0
        var deleted = 0
        files.drop(maxFiles).forEach { meta ->
            runCatching { client.delete(meta.name) }.onSuccess { deleted++ }
        }
        deleted
    }

    suspend fun readLocal(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        appContext.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw IllegalStateException("无法读取所选文件")
    }

    /** 导出到本机：中途失败就把半截文件删掉，别留一个打不开的 .json 冒充备份 */
    suspend fun writeLocal(uri: android.net.Uri, text: String): Int = withContext(Dispatchers.IO) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        try {
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("无法写入所选文件")
            bytes.size
        } catch (e: Exception) {
            runCatching { appContext.contentResolver.delete(uri, null, null) }
            throw e
        }
    }
}