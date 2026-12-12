package com.rzplan.yh.data.backup

import android.content.Context
import com.rzplan.yh.data.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * 自动备份的实际执行体：读配置 → 打包 → 上传 → 按上限清理。
 *
 * 由 AlarmManager 的定时闹钟（BackupAlarmReceiver）驱动，不再依赖「应用退出」这个信号——
 * 各 ROM 对进程退出的判定差异很大，靠它触发基本靠运气。失败静默，下个间隔会再试。
 */
object AutoBackupRunner {

    fun runNow(context: Context) {
        val app = context.applicationContext
        runBlocking {
            try {
                val settings = SettingsStore(app)
                val cfg = settings.davConfig.first()
                if (!cfg.configured || !cfg.auto) return@runBlocking

                val password = settings.davPassword.first()
                val repo = BackupRepository(app)
                val json = repo.snapshotJson()
                val client = WebDavClient(cfg.url, cfg.user, password)
                client.upload(repo.fileName(), json)
                settings.markBackupDone(json.toByteArray(Charsets.UTF_8).size.toLong())
                // 顺手按「最多保留」清理，避免自动备份把网盘堆满
                runCatching { repo.prune(client, cfg.maxFiles) }
            } catch (_: Exception) {
                // 自动备份失败不打扰用户
            }
        }
    }
}
