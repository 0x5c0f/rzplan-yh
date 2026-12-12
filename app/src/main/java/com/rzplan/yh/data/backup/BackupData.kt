package com.rzplan.yh.data.backup

import com.rzplan.yh.data.EntryType
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.data.LocationEntity
import com.rzplan.yh.data.WeatherSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * 备份文件结构（JSON，一个文件装全 App 可迁移数据）。
 *
 * 只装「数据 + 可迁移配置」：账单、天气地点、天气数据源配置、首页模块布局。
 * 不装 WebDAV 账号密码——那是本机凭据，换了网盘账号就失效，也避免密码随文件外流。
 */
data class BackupPayload(
    val schema: Int = SCHEMA,
    val appVersion: String,
    val createdAt: Long,
    val entries: List<EntryEntity>,
    val locations: List<LocationEntity>,
    /** null = 文件里没这段（恢复时保留本机现状），空列表 = 明确要求清空 */
    val weather: WeatherSettings?,
    val moduleOrder: List<String>?,
    val hiddenModules: List<String>?
) {
    companion object {
        const val SCHEMA = 1
        const val DEFAULT_FILE_PREFIX = "rzplan-yh-"
        /** 旧版本的命名前缀，列表时一并认，避免老备份看不见 */
        const val LEGACY_FILE_PREFIX = "yh-backup-"
        const val FILE_EXT = ".json"
    }
}

/** 云端（或本机）一份备份文件的元信息，列表页只读这些，不下载正文 */
data class BackupFileMeta(
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    /** 解析文件名得到的备份时间（yyyyMMdd-HHmm），解析不到为 0 */
    val sortKey: Long = parseSortKey(name)
) {
    companion object {
        /** 展示与清理共用的排序：新→旧；文件名解析失败时退回服务器修改时间，两者都没有才排最后 */
        fun sortNewestFirst(list: List<BackupFileMeta>): List<BackupFileMeta> = list.sortedWith(
            compareByDescending<BackupFileMeta> { it.sortKey > 0 }
                .thenByDescending { if (it.sortKey > 0) it.sortKey else it.lastModified }
                .thenByDescending { it.name }
        )

        fun parseSortKey(name: String): Long {
            // yh-backup-20261211-210412.json → 20261211210412
            val m = Regex("""(?:rzplan-yh|yh-backup)-(\d{8})-(\d{4,6})""").find(name) ?: return 0L
            return (m.groupValues[1] + m.groupValues[2].padEnd(6, '0')).toLongOrNull() ?: 0L
        }
    }
}

/** 备份 JSON 编解码：不引入序列化库，用系统自带的 org.json */
object BackupCodec {

    fun encode(p: BackupPayload): String {
        val root = JSONObject()
        root.put("schema", p.schema)
        root.put("appVersion", p.appVersion)
        root.put("createdAt", p.createdAt)

        val entries = JSONArray()
        p.entries.forEach { e ->
            entries.put(
                JSONObject()
                    .put("id", e.id)
                    .put("type", e.type)
                    .put("amountFen", e.amountFen)
                    .put("category", e.category)
                    .put("subCategory", e.subCategory ?: JSONObject.NULL)
                    .put("note", e.note)
                    .put("dateTime", e.dateTime)
                    .put("createdAt", e.createdAt)
            )
        }
        root.put("entries", entries)

        val locations = JSONArray()
        p.locations.forEach { l ->
            locations.put(
                JSONObject()
                    .put("id", l.id)
                    .put("name", l.name)
                    .put("cityKeyword", l.cityKeyword)
                    .put("lat", l.lat ?: JSONObject.NULL)
                    .put("lng", l.lng ?: JSONObject.NULL)
                    .put("source", l.source)
                    .put("isDefault", l.isDefault)
                    .put("createdAt", l.createdAt)
            )
        }
        root.put("locations", locations)

        p.weather?.let { w ->
        root.put(
            "weather", JSONObject()
                .put("providerId", w.providerId)
                .put("key", w.key)
                .put("host", w.host)
                .put("fontScale", w.fontScale.toDouble())
        )
        }
        p.moduleOrder?.let { root.put("moduleOrder", JSONArray(it)) }
        p.hiddenModules?.let { root.put("hiddenModules", JSONArray(it)) }
        return root.toString()
    }

    /** 解析失败抛异常，由调用方转成用户可读的错误提示 */
    fun decode(text: String): BackupPayload {
        val root = JSONObject(text)
        val schema = root.optInt("schema", 1)
        require(schema <= BackupPayload.SCHEMA) { "备份来自更新的版本（schema=$schema），请先升级应用" }

        val entries = mutableListOf<EntryEntity>()
        val ea = root.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until ea.length()) {
            val o = ea.getJSONObject(i)
            entries += EntryEntity(
                id = o.optLong("id", 0L),
                type = o.optString("type", EntryType.EXPENSE),
                amountFen = o.optLong("amountFen", 0L),
                category = o.optString("category", "other"),
                subCategory = if (o.isNull("subCategory")) null else o.optString("subCategory").ifBlank { null },
                note = o.optString("note", ""),
                dateTime = o.optLong("dateTime", 0L),
                createdAt = o.optLong("createdAt", 0L)
            )
        }

        val locations = mutableListOf<LocationEntity>()
        val la = root.optJSONArray("locations") ?: JSONArray()
        for (i in 0 until la.length()) {
            val o = la.getJSONObject(i)
            locations += LocationEntity(
                id = o.optLong("id", 0L),
                name = o.optString("name", "未命名地点"),
                cityKeyword = o.optString("cityKeyword", ""),
                lat = if (o.isNull("lat")) null else o.optDouble("lat"),
                lng = if (o.isNull("lng")) null else o.optDouble("lng"),
                source = o.optString("source", "free"),
                isDefault = o.optBoolean("isDefault", false),
                createdAt = o.optLong("createdAt", 0L)
            )
        }

        // 缺字段一律解析成 null：恢复时代表「文件没带这项，保留本机现状」，
        // 否则一份旧文件就能把本机已有的和风 Key 冲成空串，而且再也找不回来
        val weather = root.optJSONObject("weather")?.let { w ->
            WeatherSettings(
                providerId = w.optString("providerId", ""),
                key = w.optString("key", ""),
                host = w.optString("host", ""),
                fontScale = w.optDouble("fontScale", 1.0).toFloat()
            )
        }

        return BackupPayload(
            schema = schema,
            appVersion = root.optString("appVersion", ""),
            createdAt = root.optLong("createdAt", 0L),
            entries = entries,
            locations = locations,
            weather = weather,
            moduleOrder = root.optJSONArray("moduleOrder")?.toStringList(),
            hiddenModules = root.optJSONArray("hiddenModules")?.toStringList()
        )
    }

    private fun JSONArray.toStringList(): List<String> {
        val out = mutableListOf<String>()
        for (i in 0 until length()) out += optString(i, "")
        return out.filter { it.isNotBlank() }
    }
}