package com.rzplan.yh.data.backup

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
class BackupRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val settings = SettingsStore(appContext)

    private val fileTs = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)

    /** 当前全量数据 + 可迁移配置 */
    suspend fun snapshot(): BackupPayload = withContext(Dispatchers.IO) {
        BackupPayload(
            appVersion = BuildConfig.VERSION_NAME,
            createdAt = System.currentTimeMillis(),
            entries = db.entryDao().allOnce(),
            locations = db.locationDao().allOnce(),
            weather = settings.snapshotWeather(),
            moduleOrder = settings.moduleOrder.first(),
            hiddenModules = settings.hiddenModules.first().toList()
        )
    }

    suspend fun snapshotJson(): String = BackupCodec.encode(snapshot())

    fun fileName(atMillis: Long = System.currentTimeMillis()): String =
        BackupPayload.DEFAULT_FILE_PREFIX + fileTs.format(Date(atMillis)) + BackupPayload.FILE_EXT

    /** 恢复：整表替换 + 恢复配置，放在一个事务里，失败则不动现有数据 */
    suspend fun restore(payload: BackupPayload) = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.entryDao().clearAll()
            if (payload.entries.isNotEmpty()) db.entryDao().insertAll(payload.entries)
            db.locationDao().clearAll()
            if (payload.locations.isNotEmpty()) db.locationDao().insertAll(payload.locations)
        }
        settings.restoreWeather(payload.weather)
        if (payload.moduleOrder.isNotEmpty()) settings.setModuleOrder(payload.moduleOrder)
        settings.setHiddenModules(payload.hiddenModules.toSet())
    }

    suspend fun restoreFromJson(text: String) = restore(BackupCodec.decode(text))

    suspend fun readLocal(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        appContext.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw IllegalStateException("无法读取所选文件")
    }

    suspend fun writeLocal(uri: android.net.Uri, text: String): Int = withContext(Dispatchers.IO) {
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
            text.toByteArray(Charsets.UTF_8).size
        } ?: throw IllegalStateException("无法写入所选文件")
    }
}