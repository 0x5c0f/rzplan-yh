package com.rzplan.yh.data.backup

import android.content.Context
import com.rzplan.yh.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 「正常退出应用时自动备份一次」。
 *
 * 不做定时任务：Android 后台限制下定时唤醒不可靠，反而更容易被用户当成偷跑流量。
 * 次数由「每天最多 N 次」控制，失败静默——自动备份不该弹窗打扰。
 */
object AutoBackupRunner {

    fun maybeRun(context: Context) {
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsStore(app)
                val cfg = settings.davConfig.first()
                if (!cfg.configured || !cfg.auto) return@launch
                if (settings.todayAutoCount() >= cfg.dailyLimit) return@launch

                val password = settings.davPassword.first()
                val repo = BackupRepository(app)
                val json = repo.snapshotJson()
                val client = WebDavClient(cfg.url, cfg.user, password)
                client.upload(repo.fileName(), json)
                settings.markBackupDone(json.toByteArray(Charsets.UTF_8).size.toLong())
                // 顺手按「最多保留」清理，避免自动备份把网盘堆满
                runCatching { repo.prune(client, cfg.maxFiles) }
                settings.bumpAutoCount()
            } catch (_: Exception) {
                // 自动备份失败不打扰用户，下次退出还会再试
            }
        }
    }
}