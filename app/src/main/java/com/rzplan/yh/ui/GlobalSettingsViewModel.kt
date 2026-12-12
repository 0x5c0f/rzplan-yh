package com.rzplan.yh.ui

import com.rzplan.yh.data.EntryType
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rzplan.yh.data.SettingsStore
import com.rzplan.yh.data.backup.BackupFileMeta
import com.rzplan.yh.data.backup.AutoBackupScheduler
import com.rzplan.yh.data.backup.BackupRepository
import com.rzplan.yh.data.backup.WebDavClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * 全局设置的唯一状态源：首页模块布局 + WebDAV 备份。
 * 天气自身的设置仍由 WeatherViewModel 管，两边互不引用。
 */
class GlobalSettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val repo: BackupRepository = BackupRepository(app)

    /* ---------------- 首页模块 ---------------- */

    val orderedModules: StateFlow<List<AppModule>> = combine(
        settings.moduleOrder,
        settings.hiddenModules
    ) { order, hidden ->
        val safeOrder = ModuleRegistry.sanitizeOrder(order)
        val safeHidden = ModuleRegistry.sanitizeHidden(hidden)
        safeOrder.filter { !safeHidden.contains(it) }.mapNotNull { ModuleRegistry.byId(it) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ModuleRegistry.available)

    val hiddenModules: StateFlow<Set<String>> = settings.hiddenModules
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** 布局页用：全部可开关模块，按首页顺序排列（隐藏的也在这里，由 UI 标灰） */
    val layoutModules: StateFlow<List<AppModule>> = settings.moduleOrder
        .map { order -> ModuleRegistry.sanitizeOrder(order).mapNotNull { ModuleRegistry.byId(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ModuleRegistry.available)

    /** 拖动排序：order 传当前这一屏的完整顺序，落库后由 Flow 回流刷新 */
    fun moveModule(order: List<String>, from: Int, to: Int) {
        if (from !in order.indices || to !in order.indices || from == to) return
        val list = order.toMutableList()
        list.add(to, list.removeAt(from))
        viewModelScope.launch { settings.setModuleOrder(list) }
    }

    fun setModuleVisible(id: String, visible: Boolean) {
        viewModelScope.launch {
            val hidden = settings.hiddenModules.first().toMutableSet()
            if (visible) hidden.remove(id) else hidden.add(id)
            settings.setHiddenModules(hidden)
        }
    }

    /** 工作台编辑态用：直接给最终顺序 + 隐藏集合 */
    fun saveLayout(order: List<String>, hidden: Set<String>) {
        viewModelScope.launch {
            settings.setModuleOrder(order)
            settings.setHiddenModules(hidden)
        }
    }

    /* ---------------- 备份 ---------------- */

    data class BackupUi(
        val busy: Boolean = false,
        val progress: String? = null,
        /** 正在校验的那份文件名，列表行据此就地显示「校验中」 */
        val verifying: String? = null,
        val files: List<BackupFileMeta> = emptyList(),
        val configured: Boolean = false,
        val lastAt: Long = 0L,
        val lastSize: Long = 0L,
        val auto: Boolean = false,
        val intervalHours: Int = com.rzplan.yh.data.backup.BackupIntervals.DEFAULT_HOURS,
        /** 下一次自动备份（墙上时间，毫秒）；0 表示未排 */
        val nextAt: Long = 0L,
        /** 网盘最多保留几份，0 = 不限制 */
        val maxFiles: Int = SettingsStore.DEFAULT_MAX_FILES,
        val url: String = "",
        val user: String = "",
        val hasPassword: Boolean = false,
        val toast: String? = null,
        val error: String? = null
    )

    /** 只读校验结果：文件里的统计 vs 本机库里的统计 */
    data class VerifyResult(
        val fileName: String,
        val appVersion: String,
        val entries: Int,
        val dbEntries: Int,
        val expenseFen: Long,
        val dbExpenseFen: Long,
        val incomeFen: Long,
        val dbIncomeFen: Long,
        val locations: Int,
        val dbLocations: Int
    ) {
        /** 完全一致：条数、收支合计、地点数全部对得上 */
        val identical: Boolean
            get() = entries == dbEntries && expenseFen == dbExpenseFen &&
                incomeFen == dbIncomeFen && locations == dbLocations
    }

    private val _backupUi = MutableStateFlow(BackupUi())
    val backupUi: StateFlow<BackupUi> = _backupUi.asStateFlow()

    init {
        viewModelScope.launch {
            settings.davConfig.collect { c ->
                _backupUi.value = _backupUi.value.copy(
                    configured = c.configured,
                    url = c.url,
                    user = c.user,
                    hasPassword = c.hasPassword,
                    auto = c.auto,
                    intervalHours = c.intervalHours,
                    nextAt = c.nextBackupAt,
                    maxFiles = c.maxFiles,
                    lastAt = c.lastBackupAt,
                    lastSize = c.lastBackupSize
                )
            }
        }
    }

    private suspend fun clientOrNull(): WebDavClient? {
        val url = settings.davUrl.first()
        val user = settings.davUser.first()
        val pwd = settings.davPassword.first()
        if (url.isBlank() || user.isBlank() || pwd.isBlank()) return null
        return WebDavClient(url, user, pwd)
    }

    /**
     * 保存配置：只做校验与落库，「能不能连上」交给 dialog 里的「测试连接」单独做，
     * 两者分开后用户可以先把参数存下来再慢慢排查网络。
     * 密码留空时沿用已保存的那一份，避免每次改地址都要重输授权密码。
     */
    fun saveDavConfig(url: String, user: String, password: String) {
        if (url.isBlank() || user.isBlank()) {
            _backupUi.value = _backupUi.value.copy(error = "服务器地址和授权账号都要填")
            return
        }
        viewModelScope.launch {
            val existing = settings.davPassword.first()
            if (password.isBlank() && existing.isBlank()) {
                _backupUi.value = _backupUi.value.copy(error = "授权密码不能为空")
                return@launch
            }
            settings.setDavConfig(url, user, password)
            _backupUi.value = _backupUi.value.copy(toast = "已保存 WebDAV 配置")
            loadFiles()
        }
    }

    /** 测试连接：结果回给弹窗内联展示（成功显示耗时），不写库 */
    fun testDav(url: String, user: String, password: String, onResult: (Boolean, String) -> Unit) {
        if (url.isBlank() || user.isBlank()) {
            onResult(false, "服务器地址和授权账号都要填")
            return
        }
        viewModelScope.launch {
            try {
                val pwd = if (password.isBlank()) settings.davPassword.first() else password
                if (pwd.isBlank()) {
                    onResult(false, "授权密码不能为空")
                    return@launch
                }
                val cost = WebDavClient(url, user, pwd).test()
                onResult(true, "连接成功 · ${cost}ms · 目录可写")
            } catch (e: Exception) {
                onResult(false, e.friendly())
            }
        }
    }

    fun loadFiles() {
        viewModelScope.launch {
            val client = clientOrNull() ?: return@launch
            _backupUi.value = _backupUi.value.copy(busy = true, progress = "正在读取网盘…")
            try {
                val list = BackupFileMeta.sortNewestFirst(client.list())
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, files = list)
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = e.friendly())
            }
        }
    }

    /* ---------------- 校验（只读） ---------------- */

    /** 文件里的统计 vs 本机统计：只读比对，不写库 */
    private suspend fun compare(fileName: String, payload: com.rzplan.yh.data.backup.BackupPayload): VerifyResult {
        val now = repo.currentStats()
        return VerifyResult(
            fileName = fileName,
            appVersion = payload.appVersion,
            entries = payload.entries.size,
            dbEntries = now.entryCount,
            expenseFen = payload.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountFen },
            dbExpenseFen = now.expenseFen,
            incomeFen = payload.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountFen },
            dbIncomeFen = now.incomeFen,
            locations = payload.locations.size,
            dbLocations = now.locationCount
        )
    }

    private val _verify = MutableStateFlow<VerifyResult?>(null)
    val verify: StateFlow<VerifyResult?> = _verify.asStateFlow()

    /** 校验指定的那一份备份：只下载解析，不写库 */
    fun verifyRemoteFile(name: String) {
        if (_backupUi.value.busy) return
        viewModelScope.launch {
            val client = clientOrNull()
            if (client == null) {
                _backupUi.value = _backupUi.value.copy(error = "还没有配置 WebDAV 网盘")
                return@launch
            }
            _backupUi.value = _backupUi.value.copy(
                busy = true, verifying = name, progress = "正在校验 $name…", error = null
            )
            try {
                val payload = com.rzplan.yh.data.backup.BackupCodec.decode(client.download(name))
                _verify.value = compare(name, payload)
                _backupUi.value = _backupUi.value.copy(busy = false, verifying = null, progress = null)
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(
                    busy = false, verifying = null, progress = null, error = e.friendly()
                )
            }
        }
    }

    /** 校验网盘里最新的一份备份：只下载解析，不写库 */
    fun verifyRemoteLatest() {
        if (_backupUi.value.busy) return
        viewModelScope.launch {
            val client = clientOrNull()
            if (client == null) {
                _backupUi.value = _backupUi.value.copy(error = "还没有配置 WebDAV 网盘")
                return@launch
            }
            _backupUi.value = _backupUi.value.copy(busy = true, verifying = null, progress = "正在读取最近一份备份…", error = null)
            try {
                val newest = client.list().firstOrNull()
                if (newest == null) {
                    _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = "网盘里还没有备份文件，先点「立即备份」")
                    return@launch
                }
                _backupUi.value = _backupUi.value.copy(progress = "正在解析 ${newest.name}…")
                val payload = com.rzplan.yh.data.backup.BackupCodec.decode(client.download(newest.name))
                val result = compare(newest.name, payload)
                _verify.value = result
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null)
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = e.friendly())
            }
        }
    }

    fun clearVerify() { _verify.value = null }

    fun backupNow() {
        if (_backupUi.value.busy) return
        viewModelScope.launch {
            val client = clientOrNull()
            if (client == null) {
                _backupUi.value = _backupUi.value.copy(error = "还没有配置 WebDAV 网盘")
                return@launch
            }
            _backupUi.value = _backupUi.value.copy(busy = true, verifying = null, progress = "正在打包数据…", error = null)
            try {
                val json = repo.snapshotJson()
                val name = repo.fileName()
                _backupUi.value = _backupUi.value.copy(progress = "正在上传…")
                client.upload(name, json)
                val size = json.toByteArray(Charsets.UTF_8).size.toLong()
                settings.markBackupDone(size)
                val max = _backupUi.value.maxFiles
                val pruned = if (max > 0) repo.prune(client, max) else 0
                _backupUi.value = _backupUi.value.copy(
                    busy = false,
                    progress = null,
                    toast = if (pruned > 0) "备份完成 · ${size / 1024}KB · 已清理 $pruned 份旧备份"
                    else "备份完成 · ${size / 1024}KB"
                )
                loadFiles()
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = e.friendly())
            }
        }
    }

    /**
     * 删除网盘上的单份备份。
     *
     * 这里必须占 busy：删除和备份/恢复/读取共用同一个网盘方向，并发时会出现
     * 「删到一半又被上传带回来」或重复点删除拿 404。busy 期间 UI 的删除入口禁用、
     * 3dp 进度槽亮起，删完统一在 finally 释放。
     */
    fun deleteRemote(name: String) {
        if (_backupUi.value.busy) return
        viewModelScope.launch {
            _backupUi.value = _backupUi.value.copy(busy = true)
            try {
                val client = clientOrNull()
                if (client == null) {
                    _backupUi.value = _backupUi.value.copy(error = "还没有配置 WebDAV 网盘")
                    return@launch
                }
                client.delete(name)
                _backupUi.value = _backupUi.value.copy(files = _backupUi.value.files.filterNot { it.name == name }, toast = "已删除该备份")
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(error = e.friendly())
            } finally {
                _backupUi.value = _backupUi.value.copy(busy = false)
            }
        }
    }

    /** 恢复：先下载解析出摘要给用户确认，确认后再真正写库 */
    fun loadRemoteForRestore(name: String, onReady: (com.rzplan.yh.data.backup.BackupPayload) -> Unit) {
        viewModelScope.launch {
            val client = clientOrNull() ?: return@launch
            _backupUi.value = _backupUi.value.copy(busy = true, progress = "正在读取备份…")
            try {
                val payload = com.rzplan.yh.data.backup.BackupCodec.decode(client.download(name))
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null)
                onReady(payload)
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = e.friendly())
            }
        }
    }

    fun restore(payload: com.rzplan.yh.data.backup.BackupPayload) {
        viewModelScope.launch {
            _backupUi.value = _backupUi.value.copy(busy = true, progress = "正在恢复…")
            try {
                repo.restore(payload)
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, toast = "恢复完成，重启应用后生效")
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(busy = false, progress = null, error = e.friendly())
            }
        }
    }

    fun exportLocal(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repo.snapshotJson()
                val size = repo.writeLocal(uri, json)
                settings.markBackupDone(size.toLong())
                _backupUi.value = _backupUi.value.copy(toast = "已导出到本机 · ${size / 1024}KB")
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(error = "导出失败：${e.message ?: "未知错误"}")
            }
        }
    }

    fun importLocal(uri: Uri, onReady: (com.rzplan.yh.data.backup.BackupPayload) -> Unit) {
        viewModelScope.launch {
            try {
                onReady(com.rzplan.yh.data.backup.BackupCodec.decode(repo.readLocal(uri)))
            } catch (e: Exception) {
                _backupUi.value = _backupUi.value.copy(error = "读取失败：${e.message ?: "文件不是一盒的备份"}")
            }
        }
    }

    fun setAuto(on: Boolean) = viewModelScope.launch {
        settings.setAutoBackup(on)
        val h = settings.intervalHours.first()
        AutoBackupScheduler.sync(getApplication(), on, h)
    }
    fun setMaxFiles(n: Int) {
        viewModelScope.launch { settings.setMaxFiles(n) }
    }

    /** 改间隔：开着自动备份时立刻按新间隔重排下一次 */
    fun setIntervalHours(h: Int) = viewModelScope.launch {
        settings.setIntervalHours(h)
        val auto = settings.autoBackup.first()
        AutoBackupScheduler.sync(getApplication(), auto, settings.intervalHours.first())
    }

    fun clearToast() { _backupUi.value = _backupUi.value.copy(toast = null) }
    fun clearError() { _backupUi.value = _backupUi.value.copy(error = null) }

    private fun Exception.friendly(): String {
        val msg = message ?: "操作失败"
        return when {
            msg.contains("CLEARTEXT", ignoreCase = true) ->
                "这个地址是 http，Android 不允许明文连接，请改用 https 或网盘提供的 https 地址"
            this is IOException -> msg
            else -> msg
        }
    }
}