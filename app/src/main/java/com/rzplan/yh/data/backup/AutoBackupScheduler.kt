package com.rzplan.yh.data.backup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.rzplan.yh.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * 自动备份的定时器。
 *
 * 用 AlarmManager 的一次性 `setAndAllowWhileIdle` 而不是 setInexactRepeating：
 * 后者在 Doze 下会被整体推迟到维护窗口，间隔变得不可预期；一次性闹钟每次执行完再排下一次，
 * 既能穿过 Doze，也不依赖应用进程是否还活着（进程被清掉照样会拉起 Receiver）。
 *
 * 对外只有 suspend 接口 + 一个 ensure()：不在主线程里 runBlocking 读 DataStore。
 */
object AutoBackupScheduler {

    private const val REQUEST_CODE = 1001

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, BackupAlarmReceiver::class.java)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }

    /** 按当前设置排下一次：开启就按间隔排，关闭就取消 */
    suspend fun sync(context: Context, enabled: Boolean, intervalHours: Int) {
        if (enabled) schedule(context, intervalHours) else cancel(context)
    }

    suspend fun schedule(context: Context, intervalHours: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val span = BackupIntervals.millis(intervalHours)
        val pi = pending(context)
        am.cancel(pi)
        // 用 ELAPSED_REALTIME_WAKEUP：时间是单调递增的，用户改系统时间、跨时区都不会把它推歪
        val triggerAt = SystemClock.elapsedRealtime() + span
        try {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            // 个别 ROM 限制，退回普通闹钟，最多晚一点
            am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
        }
        // 界面上显示的是墙上时间，单独存一份
        SettingsStore(context).setNextBackupAt(System.currentTimeMillis() + span)
    }

    suspend fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
        SettingsStore(context).setNextBackupAt(0L)
    }

    /**
     * 应用每次启动时校准一次（不阻塞主线程），解决两类「漏跑」：
     * 1) 升级/被系统清过闹钟 —— 设置开着就重排；
     * 2) 关机、离线、ROM 静默清理期间错过的间隔 —— 上次备份已超期就先补一次，再按间隔排下一次。
     * 这样即使某些国产 ROM 拦了闹钟，只要用户打开过应用，数据也会补上。
     */
    fun ensure(context: Context) {
        val app = context.applicationContext
        scope.launch {
            try {
                val store = SettingsStore(app)
                val cfg = store.davConfig.first()
                if (!cfg.auto || !cfg.configured) return@launch
                val overdue = cfg.lastBackupAt > 0 &&
                    System.currentTimeMillis() - cfg.lastBackupAt >= BackupIntervals.millis(cfg.intervalHours)
                if (overdue) AutoBackupRunner.runNow(app)
                schedule(app, cfg.intervalHours)
            } catch (_: Exception) {
                // 校准失败不影响用户使用，下次启动再试
            }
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
                runBlocking {
                    val store = SettingsStore(app)
                    val cfg = store.davConfig.first()
                    if (!cfg.auto || !cfg.configured) {
                        AutoBackupScheduler.cancel(app)
                        return@runBlocking
                    }
                    AutoBackupScheduler.schedule(app, cfg.intervalHours)
                    AutoBackupRunner.runNow(app)
                }
            } catch (_: Exception) {
                // 静默：后台失败不打扰用户，间隔到了会再试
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