package com.rzplan.yh.data.backup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.rzplan.yh.data.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * 自动备份的定时器。
 *
 * 用 AlarmManager 的一次性 `setAndAllowWhileIdle` 而不是 setInexactRepeating：
 * 后者在 Doze 下会被整体推迟到维护窗口，间隔变得不可预期；一次性闹钟每次执行完再排下一次，
 * 既能穿过 Doze，也不依赖应用进程是否还活着（进程被清掉照样会拉起 Receiver）。
 */
object AutoBackupScheduler {

    private const val REQUEST_CODE = 1001

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, BackupAlarmReceiver::class.java)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }

    /** 按当前设置排下一次：开启就按间隔排，关闭就取消 */
    fun sync(context: Context, enabled: Boolean, intervalHours: Int) {
        if (enabled) schedule(context, intervalHours) else cancel(context)
    }

    fun schedule(context: Context, intervalHours: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val hours = intervalHours.coerceIn(1, 168)
        val at = System.currentTimeMillis() + hours * 60L * 60L * 1000L
        val pi = pending(context)
        am.cancel(pi)
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            // 个别 ROM 限制精确闹钟，退回普通闹钟，最多晚一点
            am.set(AlarmManager.RTC_WAKEUP, at, pi)
        }
        runCatching { runBlocking { SettingsStore(context).setNextBackupAt(at) } }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
        runCatching { runBlocking { SettingsStore(context).setNextBackupAt(0L) } }
    }

    /** 应用每次启动时校准一次：设置开着但没有闹钟（比如刚升级、被系统清过）就补排 */
    fun ensure(context: Context) {
        runBlocking {
            val cfg = SettingsStore(context).davConfig.first()
            if (cfg.auto && cfg.configured) schedule(context, cfg.intervalHours)
        }
    }
}

/** 定时到点：先排下一次，再真正执行备份（执行失败也不影响后面的节奏） */
class BackupAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            try {
                val store = SettingsStore(app)
                val cfg = runBlocking { store.davConfig.first() }
                if (!cfg.auto || !cfg.configured) {
                    AutoBackupScheduler.cancel(app)
                    return@Thread
                }
                AutoBackupScheduler.schedule(app, cfg.intervalHours)
                AutoBackupRunner.runNow(app)
            } catch (_: Exception) {
                // 静默：后台失败不打扰用户，下个间隔会再试
            } finally {
                pending.finish()
            }
        }.start()
    }
}

/** 重启后闹钟会被系统清空，这里补排一次 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        AutoBackupScheduler.ensure(context.applicationContext)
    }
}