package com.rzplan.yh.ui.screen.global

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.backup.BackupFileMeta
import com.rzplan.yh.data.backup.BackupPayload
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份与恢复：一屏平铺的列表，不拆成多张卡片流。
 * WebDAV 五件事 + 本机两项，所有状态（上次备份、文件数、是否自动）都直接显示在行上。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: GlobalSettingsViewModel,
    onBack: () -> Unit
) {
    val ui by viewModel.backupUi.collectAsState()
    val context = LocalContext.current

    var davDialog by remember { mutableStateOf(false) }
    var filesDialog by remember { mutableStateOf(false) }
    var limitDialog by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<BackupPayload?>(null) }
    var restoreSource by remember { mutableStateOf("") }

    // 一次性提示
    LaunchedEffect(ui.toast) {
        ui.toast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }
    LaunchedEffect(ui.error) {
        ui.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportLocal(it) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.importLocal(it) { payload ->
                restoreTarget = payload
                restoreSource = "本机文件"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("备份与恢复") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回设置")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface, titleContentColor = TextSecondary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 顶部状态条：上次备份 / 未配置
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (ui.lastAt > 0) "上次备份 ${formatTime(ui.lastAt)}" else "还没有备份过",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (ui.configured) {
                                    "${formatSize(ui.lastSize)} · 网盘里 ${ui.files.size} 份"
                                } else {
                                    "连上个人网盘后，账目才真正属于你自己"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (ui.busy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = BluePrimary)
                        } else {
                            Text(
                                if (ui.configured) (if (ui.auto) "自动开" else "自动关") else "未配置",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ui.configured) Color(0xFF12A05C) else Color(0xFFD98324)
                            )
                        }
                    }
                    if (ui.busy && ui.progress != null) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BluePrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(ui.progress!!, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "WebDAV 网盘",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column {
                    BackupRow(
                        title = "网盘参数配置",
                        subtitle = if (ui.configured) ui.url else "地址、账号、授权密码",
                        value = if (ui.configured) "已配置" else "未配置",
                        valueColor = if (ui.configured) Color(0xFF12A05C) else Color(0xFFD98324),
                        onClick = { davDialog = true }
                    )
                    BackupRow(
                        title = "立即备份",
                        subtitle = "把当前所有数据传到网盘",
                        value = null,
                        onClick = { viewModel.backupNow() }
                    )
                    BackupRow(
                        title = "从备份恢复",
                        subtitle = "选一份备份覆盖当前数据",
                        value = null,
                        onClick = {
                            if (ui.configured) {
                                viewModel.loadFiles()
                                filesDialog = true
                            } else davDialog = true
                        }
                    )
                    BackupRow(
                        title = "备份文件管理",
                        subtitle = "查看和删除网盘里的备份",
                        value = if (ui.configured) "${ui.files.size} 份" else null,
                        onClick = {
                            if (ui.configured) {
                                viewModel.loadFiles()
                                filesDialog = true
                            } else davDialog = true
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("自动备份", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "正常退出应用时备份一次",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = ui.auto,
                            onCheckedChange = { viewModel.setAuto(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = BluePrimary)
                        )
                    }
                    if (ui.auto) {
                        HorizontalDivider(color = BlueLight, modifier = Modifier.padding(start = 16.dp))
                        BackupRow(
                            title = "每天最多",
                            subtitle = "超出后当天不再自动备份，省流量",
                            value = if (ui.dailyLimit >= 99) "不限制" else "${ui.dailyLimit} 次",
                            onClick = { limitDialog = true }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "本机备份（断网时也能恢复）",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column {
                    BackupRow(
                        title = "导出到本机",
                        subtitle = "保存到手机文件，换机时可拷贝",
                        value = null,
                        onClick = {
                            exportLauncher.launch("一盒备份-${formatFileDate(System.currentTimeMillis())}.json")
                        }
                    )
                    BackupRow(
                        title = "从本机文件恢复",
                        subtitle = "选择之前导出的 .json",
                        value = null,
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "一次备份包含：天气的地点与数据源、记账的全部账单与设置。恢复是整体覆盖，不做合并。网盘账号密码只存在本机，不写进备份文件。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }

    if (davDialog) {
        DavConfigDialog(
            initialUrl = ui.url,
            initialUser = ui.user,
            onDismiss = { davDialog = false },
            onConfirm = { url, user, pwd ->
                davDialog = false
                viewModel.saveDavConfig(url, user, pwd)
            }
        )
    }

    if (filesDialog) {
        BackupFilesDialog(
            files = ui.files,
            busy = ui.busy,
            onDismiss = { filesDialog = false },
            onRefresh = { viewModel.loadFiles() },
            onDelete = { viewModel.deleteRemote(it) },
            onRestore = { name ->
                viewModel.loadRemoteForRestore(name) { payload ->
                    restoreTarget = payload
                    restoreSource = name
                }
            }
        )
    }

    if (limitDialog) {
        DailyLimitDialog(
            current = ui.dailyLimit,
            onDismiss = { limitDialog = false },
            onPick = {
                limitDialog = false
                viewModel.setDailyLimit(it)
            }
        )
    }

    restoreTarget?.let { payload ->
        RestoreConfirmDialog(
            payload = payload,
            source = restoreSource,
            onDismiss = { restoreTarget = null },
            onConfirm = {
                restoreTarget = null
                viewModel.restore(payload)
            }
        )
    }
}

@Composable
private fun BackupRow(
    title: String,
    subtitle: String?,
    value: String?,
    valueColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = valueColor ?: TextSecondary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun DavConfigDialog(
    initialUrl: String,
    initialUser: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl.ifBlank { "https://dav.jianguoyun.com/dav/" }) }
    var user by remember { mutableStateOf(initialUser) }
    var pwd by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("WebDAV 配置", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "填网盘提供的 WebDAV 地址，一般以 /dav/ 结尾",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("服务器地址") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("授权账号") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text("授权密码，不是登录密码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "授权密码要在网盘的「安全选项 → 第三方应用管理」里单独生成；坚果云、Nextcloud 都支持。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(url, user, pwd) }) { Text("保存并测试") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun BackupFilesDialog(
    files: List<BackupFileMeta>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: (String) -> Unit,
    onRestore: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("备份文件管理", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                if (files.isEmpty()) {
                    Text(
                        if (busy) "正在读取网盘…" else "网盘里还没有备份文件，先点「立即备份」。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        "点一行可以恢复这份备份，右侧图标可单独删除。",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    files.forEach { f ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRestore(f.name) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = BluePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    f.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Text(
                                    "${formatSize(f.sizeBytes)} · ${if (f.lastModified > 0) formatTime(f.lastModified) else "时间未知"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(onClick = { onDelete(f.name) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "删除${f.name}",
                                    tint = Color(0xFFE05A5A),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = BlueLight)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRefresh) { Text("刷新") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

@Composable
private fun DailyLimitDialog(
    current: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("每天最多自动备份", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "自动备份只在正常退出应用时触发，次数用完当天就不再传。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                listOf(2, 4, 8, 99).forEach { n ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(n) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (n >= 99) "不限制" else "每天 $n 次",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (n == current) BluePrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

@Composable
private fun RestoreConfirmDialog(
    payload: BackupPayload,
    source: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("恢复这份备份？", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "恢复会用备份里的数据整体替换当前数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                InfoLine("来源", source)
                InfoLine("备份时间", if (payload.createdAt > 0) formatTime(payload.createdAt) else "未知")
                InfoLine("账单", "${payload.entries.size} 笔")
                InfoLine("天气地点", "${payload.locations.size} 个")
                InfoLine("版本", payload.appVersion.ifBlank { "未知" })
                Spacer(Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6EA)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        "当前设备上的账单会被覆盖，且不能撤回。建议先点「立即备份」留一份现在的。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB4601F),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("确认恢复") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("先不恢复") } }
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(80.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

private fun formatFileDate(millis: Long): String =
    SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date(millis))

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "${bytes}B"
    bytes < 1024 * 1024 -> "${bytes / 1024}KB"
    else -> String.format(Locale.US, "%.1fMB", bytes / 1024f / 1024f)
}