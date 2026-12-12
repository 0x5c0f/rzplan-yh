package com.rzplan.yh.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * 全 App 设置持久化（DataStore，单例文件 settings）。
 *
 * 分三组键，互不依赖：
 *  - 天气：数据源、和风 Key 与专属 Host、字体缩放
 *  - 首页：模块顺序、被隐藏的模块
 *  - 备份：WebDAV 账号、自动备份开关与配额、上次备份信息
 *
 * 备份文件里只包含「数据」与「首页/天气这类可迁移配置」，
 * 不包含 WebDAV 账号密码（属于本机凭据，换机应重新填写）。
 */
class SettingsStore(private val context: Context) {

    private object Weather {
        val PROVIDER = stringPreferencesKey("weather_provider")
        val HEWEATHER_KEY = stringPreferencesKey("heweather_key")
        val HEWEATHER_HOST = stringPreferencesKey("heweather_host")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    private object Home {
        val ORDER = stringPreferencesKey("module_order")
        val HIDDEN = stringPreferencesKey("module_hidden")
    }

    private object Backup {
        val DAV_URL = stringPreferencesKey("dav_url")
        val DAV_USER = stringPreferencesKey("dav_user")
        val DAV_PASSWORD = stringPreferencesKey("dav_password")
        val AUTO = booleanPreferencesKey("dav_auto")
        /** 自动备份间隔（小时） */
        val INTERVAL_HOURS = intPreferencesKey("dav_interval_hours")
        /** 下一次自动备份的时间点（毫秒），用于界面显示「下次备份」 */
        val NEXT_TIME = stringPreferencesKey("dav_next_time")
        /** 网盘里最多保留几份，0 表示不限制 */
        val MAX_FILES = intPreferencesKey("dav_max_files")
        val LAST_TIME = stringPreferencesKey("dav_last_time")
        val LAST_SIZE = stringPreferencesKey("dav_last_size")
        val TODAY_DATE = stringPreferencesKey("dav_today_date")
        val TODAY_COUNT = intPreferencesKey("dav_today_count")
    }

    private val data: Flow<Preferences> = context.settingsDataStore.data

    /* ---------------- 天气 ---------------- */

    val selectedProviderId: Flow<String> = data.map { it[Weather.PROVIDER] ?: "free" }
    val heweatherKey: Flow<String> = data.map { it[Weather.HEWEATHER_KEY] ?: "" }
    val heweatherHost: Flow<String> = data.map { it[Weather.HEWEATHER_HOST] ?: "" }

    /** 关爱版字体缩放：1.0=标准，>1=放大（仅作用于天气模块） */
    val fontScale: Flow<Float> = data.map { it[Weather.FONT_SCALE] ?: 1f }

    suspend fun setProvider(id: String) = edit { it[Weather.PROVIDER] = id }
    suspend fun setHeWeatherKey(key: String) = edit { it[Weather.HEWEATHER_KEY] = key.trim() }
    suspend fun setHeWeatherHost(host: String) = edit { it[Weather.HEWEATHER_HOST] = host.trim() }
    suspend fun setFontScale(scale: Float) = edit { it[Weather.FONT_SCALE] = scale }

    suspend fun snapshotWeather(): WeatherSettings {
        val p = data.first()
        return WeatherSettings(
            providerId = p[Weather.PROVIDER] ?: "free",
            key = p[Weather.HEWEATHER_KEY] ?: "",
            host = p[Weather.HEWEATHER_HOST] ?: "",
            fontScale = p[Weather.FONT_SCALE] ?: 1f
        )
    }

    suspend fun restoreWeather(s: WeatherSettings) = edit {
        it[Weather.PROVIDER] = s.providerId
        it[Weather.HEWEATHER_KEY] = s.key
        it[Weather.HEWEATHER_HOST] = s.host
        it[Weather.FONT_SCALE] = s.fontScale
    }

    /* ---------------- 首页模块 ---------------- */

    /** 模块全量顺序（逗号分隔的 id）；空表示用默认顺序 */
    val moduleOrder: Flow<List<String>> = data.map { it[Home.ORDER].toCsv() }
    /** 被隐藏的模块 id */
    val hiddenModules: Flow<Set<String>> = data.map { it[Home.HIDDEN].toCsv().toSet() }

    suspend fun setModuleOrder(order: List<String>) = edit { it[Home.ORDER] = order.joinToString(",") }
    suspend fun setHiddenModules(hidden: Set<String>) = edit { it[Home.HIDDEN] = hidden.joinToString(",") }

    /* ---------------- WebDAV ---------------- */

    val davUrl: Flow<String> = data.map { it[Backup.DAV_URL] ?: "" }
    val davUser: Flow<String> = data.map { it[Backup.DAV_USER] ?: "" }
    /** 授权密码：仅存本机，不写入备份文件，也不在界面上回显 */
    val davPassword: Flow<String> = data.map { it[Backup.DAV_PASSWORD] ?: "" }
    val autoBackup: Flow<Boolean> = data.map { it[Backup.AUTO] ?: false }
    val intervalHours: Flow<Int> = data.map { sanitizeInterval(it[Backup.INTERVAL_HOURS]) }
    val maxFiles: Flow<Int> = data.map { it[Backup.MAX_FILES] ?: DEFAULT_MAX_FILES }
    val lastBackupAt: Flow<Long> = data.map { it[Backup.LAST_TIME]?.toLongOrNull() ?: 0L }
    val lastBackupSize: Flow<Long> = data.map { it[Backup.LAST_SIZE]?.toLongOrNull() ?: 0L }

    /** 一次性读出 WebDAV 全部配置，避免 UI 层同时 combine 七八个 Flow */
    val davConfig: Flow<DavConfig> = data.map { p ->
        DavConfig(
            url = p[Backup.DAV_URL] ?: "",
            user = p[Backup.DAV_USER] ?: "",
            hasPassword = !p[Backup.DAV_PASSWORD].isNullOrBlank(),
            auto = p[Backup.AUTO] ?: false,
            intervalHours = sanitizeInterval(p[Backup.INTERVAL_HOURS]),
            maxFiles = p[Backup.MAX_FILES] ?: DEFAULT_MAX_FILES,
            lastBackupAt = p[Backup.LAST_TIME]?.toLongOrNull() ?: 0L,
            lastBackupSize = p[Backup.LAST_SIZE]?.toLongOrNull() ?: 0L,
            nextBackupAt = p[Backup.NEXT_TIME]?.toLongOrNull() ?: 0L
        )
    }

    suspend fun setDavConfig(url: String, user: String, password: String) = edit {
        it[Backup.DAV_URL] = url.trim()
        it[Backup.DAV_USER] = user.trim()
        if (password.isNotEmpty()) it[Backup.DAV_PASSWORD] = password
    }

    suspend fun clearDavConfig() = edit {
        it.remove(Backup.DAV_URL)
        it.remove(Backup.DAV_USER)
        it.remove(Backup.DAV_PASSWORD)
    }

    suspend fun setAutoBackup(on: Boolean) = edit { it[Backup.AUTO] = on }
    /** 自动备份间隔：6 / 12 / 24 / 48 小时，其他值夹到 1～168 */
    suspend fun setIntervalHours(h: Int) = edit { it[Backup.INTERVAL_HOURS] = h.coerceIn(1, 168) }

    suspend fun setNextBackupAt(atMillis: Long) = edit { it[Backup.NEXT_TIME] = atMillis.toString() }

    /** 最多保留份数：0 = 不限制，其余限制在 1～99 */
    suspend fun setMaxFiles(n: Int) = edit { it[Backup.MAX_FILES] = if (n <= 0) 0 else n.coerceIn(1, 99) }
    suspend fun markBackupDone(sizeBytes: Long, atMillis: Long = System.currentTimeMillis()) = edit {
        it[Backup.LAST_TIME] = atMillis.toString()
        it[Backup.LAST_SIZE] = sizeBytes.toString()
    }

    /* ---------------- 内部 ---------------- */

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { block(it) }
    }

    companion object {
        /** 默认保留 10 份，够回溯近一个月的自动备份 */
        const val DEFAULT_MAX_FILES = 10
        /** 默认每 12 小时自动备份一次 */
        const val DEFAULT_INTERVAL_HOURS = 12
        /** 可选间隔：6 小时 / 12 小时 / 1 天 / 7 天 */
        val INTERVAL_CHOICES = intArrayOf(6, 12, 24, 168)

        /** 老版本存过 48 之类的值，统一夹回可选集合，避免下拉里没有任何一项被选中 */
        fun sanitizeInterval(raw: Int?): Int =
            if (raw != null && INTERVAL_CHOICES.contains(raw)) raw else DEFAULT_INTERVAL_HOURS
    }

    private fun dayStamp(): String {
        val c = java.util.Calendar.getInstance()
        return "%04d%02d%02d".format(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
    }

    private fun String?.toCsv(): List<String> =
        this?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}

/** WebDAV 配置快照（密码只给"有没有"，不回显内容） */
data class DavConfig(
    val url: String,
    val user: String,
    val hasPassword: Boolean,
    val auto: Boolean,
    val intervalHours: Int,
    val maxFiles: Int,
    val lastBackupAt: Long,
    val lastBackupSize: Long,
    val nextBackupAt: Long
) {
    val configured: Boolean get() = url.isNotBlank() && user.isNotBlank() && hasPassword
}

/** 天气相关配置快照，用于备份与恢复 */
data class WeatherSettings(
    val providerId: String,
    val key: String,
    val host: String,
    val fontScale: Float
)