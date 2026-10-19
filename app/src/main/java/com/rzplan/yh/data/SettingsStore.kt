package com.rzplan.yh.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * 用户设置持久化：天气数据源选择、和风 API Key 与专属 API Host（仅存本机，不上传）。
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val PROVIDER = stringPreferencesKey("weather_provider")
        val HEWEATHER_KEY = stringPreferencesKey("heweather_key")
        val HEWEATHER_HOST = stringPreferencesKey("heweather_host")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    val selectedProviderId: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.PROVIDER] ?: "free" }

    val heweatherKey: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.HEWEATHER_KEY] ?: "" }

    val heweatherHost: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.HEWEATHER_HOST] ?: "" }

    /** 关爱版全局字体缩放：1.0=标准，>1=放大（老年阅读） */
    val fontScale: Flow<Float> = context.settingsDataStore.data
        .map { it[Keys.FONT_SCALE] ?: 1f }

    suspend fun setProvider(id: String) {
        context.settingsDataStore.edit { it[Keys.PROVIDER] = id }
    }

    suspend fun setHeWeatherKey(key: String) {
        context.settingsDataStore.edit { it[Keys.HEWEATHER_KEY] = key.trim() }
    }

    suspend fun setHeWeatherHost(host: String) {
        context.settingsDataStore.edit { it[Keys.HEWEATHER_HOST] = host.trim() }
    }

    suspend fun setFontScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.FONT_SCALE] = scale }
    }
}
