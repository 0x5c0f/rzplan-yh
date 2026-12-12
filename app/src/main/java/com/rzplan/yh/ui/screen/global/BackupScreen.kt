package com.rzplan.yh.ui.screen.global

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.data.backup.BackupPayload
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.components.Hb
import com.rzplan.yh.ui.components.HbButton
import com.rzplan.yh.ui.components.HbButtonStyle
import com.rzplan.yh.ui.components.HbCard
import com.rzplan.yh.ui.components.HbDialog
import com.rzplan.yh.ui.components.HbDialogActions
import com.rzplan.yh.ui.components.HbDialogHint
import com.rzplan.yh.ui.components.HbDialogTitle
import com.rzplan.yh.ui.components.HbField
import com.rzplan.yh.ui.components.HbGroup
import com.rzplan.yh.ui.components.HbNavBar
import com.rzplan.yh.ui.components.HbRow
import com.rzplan.yh.ui.components.HbSwitch
import com.rzplan.yh.ui.components.HbTip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份与恢复：一屏平铺的列表，不拆成多张卡片流。
 * WebDAV 五件事 + 本机两项，所有状态（上次备份、文件数、是否自动）都直接显示在行上。
 */
@Composable
fun BackupScreen(
    viewModel: GlobalSettingsViewModel,
    onBack: () -> Unit,
    onOpenFiles: () -> Unit
) {
    val ui by viewModel.backupUi.collectAsState()
    val verifyResult by viewModel.verify.collectAsState()
    val context = LocalContext.current

    var davDialog by remember { mutableStateOf(false) }
    var limitDialog by remember { mutableStateOf(false) }
    var maxDialog by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<BackupPayload?>(null) }
    var restoreSource by remember { mutableStateOf("") }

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
    LaunchedEffect(Unit) { if (ui.configured) viewModel.loadFiles() }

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

    Column(modifier = Modifier.fillMaxSize().background(Hb.Bg).statusBarsPadding().navigationBarsPadding()) {
        HbNavBar(title = "备份与恢复", onBack = onBack)

        // 页面级进度：3dp 槽位恒定存在，空闲时透明，备份时才有内容，因此不会推挤下方任何卡片
        Box(modifier = Modifier.fillMaxWidth().height(3.dp)) {
            if (ui.busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    color = Hb.Blue,
                    trackColor = Color(0xFFE3E9F5)
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // 顶部状态条：高度恒定 78dp，备份时只替换文案，不撑开
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 13.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(78.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Hb.BlueLight, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = Hb.Blue, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (ui.busy) (ui.progress ?: "正在备份…")
                            else if (ui.lastAt > 0) "上次备份 ${formatTime(ui.lastAt)}" else "还没有备份过",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Hb.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (ui.busy) "备份中，可以先去别的页面"
                            else if (ui.configured) {
                                "${formatSize(ui.lastSize)} · ${hostLabel(ui.url)} · 共 ${ui.files.size} 份"
                            } else {
                                "连上个人网盘后，账目才真正属于你自己"
                            },
                            fontSize = 11.5.sp,
                            color = Hb.Sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Text(
                        if (ui.configured) (if (ui.auto) "自动开" else "自动关") else "未配置",
                        fontSize = 13.sp,
                        color = if (ui.configured) Hb.Green else Hb.Warn
                    )
                }
            }

            HbGroup("WebDAV 网盘", trailing = if (ui.configured) "${hostLabel(ui.url)} · 已连接" else "未配置")
            HbCard {
                HbRow(
                    title = "网盘参数配置",
                    subtitle = "地址、账号、授权密码",
                    value = if (ui.configured) "已配置" else "未配置",
                    valueColor = if (ui.configured) Hb.Green else Hb.Warn,
                    onClick = { davDialog = true }
                )
                HbRow(
                    title = "立即备份",
                    subtitle = "把当前所有数据传到网盘",
                    divider = true,
                    onClick = { if (ui.configured) viewModel.backupNow() else davDialog = true }
                )
                HbRow(
                    title = "从备份恢复",
                    subtitle = "选一份备份覆盖当前数据",
                    divider = true,
                    onClick = {
                        if (ui.configured) {
                            viewModel.loadFiles()
                            onOpenFiles()
                        } else davDialog = true
                    }
                )
                HbRow(
                    title = "备份文件管理",
                    subtitle = "查看和删除网盘里的备份",
                    value = if (ui.configured) "${ui.files.size} 份" else "—",
                    divider = true,
                    onClick = {
                        if (ui.configured) {
                            viewModel.loadFiles()
                            onOpenFiles()
                        } else davDialog = true
                    }
                )
                HbRow(
                    title = "最多保留",
                    subtitle = "超出后自动删最旧的一份",
                    value = if (ui.maxFiles <= 0) "不限制" else "${ui.maxFiles} 份",
                    divider = true,
                    onClick = { if (ui.configured) maxDialog = true else davDialog = true }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("自动备份", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Hb.Text)
                        Text(
                            "正常退出应用时备份一次",
                            fontSize = 11.5.sp,
                            color = Hb.Sub,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    HbSwitch(
                        checked = ui.auto,
                        enabled = ui.configured,
                        onCheckedChange = { viewModel.setAuto(it) }
                    )
                }
                if (ui.auto && ui.configured) {
                    HbRow(
                        title = "每天最多",
                        subtitle = "超出后当天不再自动备份，省流量",
                        value = if (ui.dailyLimit >= 99) "不限制" else "${ui.dailyLimit} 次",
                        divider = true,
                        onClick = { limitDialog = true }
                    )
                }
            }

            HbGroup("本机备份", trailing = "断网时也能恢复")
            HbCard {
                HbRow(
                    title = "导出到本机",
                    subtitle = "保存到手机文件，换机时可拷贝",
                    onClick = {
                        exportLauncher.launch("一盒备份-${formatFileDate(System.currentTimeMillis())}.json")
                    }
                )
                HbRow(
                    title = "从本机文件恢复",
                    subtitle = "选择之前导出的 .json",
                    divider = true,
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                )
            }

            HbTip("一次备份包含：天气的地点与数据源、记账的全部账单与分类设置、首页模块布局。恢复是整体覆盖，不做合并；网盘密码只存在本机，不写进备份文件。")
        }
    }

    if (davDialog) {
        DavConfigDialog(
            initialUrl = ui.url,
            initialUser = ui.user,
            onDismiss = { davDialog = false },
            onTest = { url, user, pwd, cb -> viewModel.testDav(url, user, pwd, cb) },
            onConfirm = { url, user, pwd ->
                davDialog = false
                viewModel.saveDavConfig(url, user, pwd)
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

    if (maxDialog) {
        MaxFilesDialog(
            current = ui.maxFiles,
            onDismiss = { maxDialog = false },
            onPick = {
                maxDialog = false
                viewModel.setMaxFiles(it)
            }
        )
    }

    verifyResult?.let { r ->
        VerifyResultDialog(
            result = r,
            onDismiss = { viewModel.clearVerify() },
            onGoRestore = {
                viewModel.clearVerify()
                viewModel.loadFiles()
                onOpenFiles()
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

/* ---------------- 弹窗 ---------------- */

@Composable
internal fun DavConfigDialog(
    initialUrl: String,
    initialUser: String,
    onDismiss: () -> Unit,
    onTest: (String, String, String, (Boolean, String) -> Unit) -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var user by remember { mutableStateOf(initialUser) }
    var pwd by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("WebDAV 配置")
        HbDialogHint("填网盘提供的 WebDAV 地址，一般以 /dav/ 结尾")

        HbField(
            value = url,
            onValueChange = { url = it; result = null },
            label = "服务器地址"
        )
        Spacer(Modifier.height(9.dp))
        HbField(
            value = user,
            onValueChange = { user = it; result = null },
            label = "授权账号"
        )
        Spacer(Modifier.height(9.dp))
        HbField(
            value = pwd,
            onValueChange = { pwd = it; result = null },
            label = "授权密码",
            isPassword = true
        )
        result?.let { (ok, msg) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (ok) Color(0xFFEAF8F0) else Color(0xFFFDEEEA))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    msg,
                    fontSize = 11.5.sp,
                    color = if (ok) Hb.Green else Hb.Red,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        HbDialogActions {
            HbButton(
                text = if (testing) "测试中…" else "测试连接",
                style = HbButtonStyle.Ghost,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                enabled = !testing,
                onClick = {
                    testing = true
                    onTest(url, user, pwd) { ok, msg ->
                        testing = false
                        result = ok to msg
                    }
                }
            )
            HbButton(
                text = "保存",
                style = HbButtonStyle.Primary,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = { onConfirm(url, user, pwd) }
            )
        }
    }
}

@Composable
internal fun VerifyResultDialog(
    result: GlobalSettingsViewModel.VerifyResult,
    onDismiss: () -> Unit,
    onGoRestore: () -> Unit
) {
    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("校验结果")
        HbDialogHint("只读取文件做比对，没有改动任何数据")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF7F9FE))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SummaryLine("备份文件", result.fileName)
            SummaryLine("账单", "本机 ${result.dbEntries} 笔 / 备份 ${result.entries} 笔")
            SummaryLine("支出合计", money(result.dbExpenseFen) + " / " + money(result.expenseFen))
            SummaryLine("收入合计", money(result.dbIncomeFen) + " / " + money(result.incomeFen))
            SummaryLine("天气地点", "${result.dbLocations} 个 / ${result.locations} 个")
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (result.identical) Color(0xFFEAF8F0) else Color(0xFFFFF6EA))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                if (result.identical) "和本机数据完全一致，可以放心恢复"
                else "账单差 ${result.entries - result.dbEntries} 笔，合计对不上，恢复前先看清差异",
                fontSize = 11.5.sp,
                color = if (result.identical) Hb.Green else Color(0xFFB4601F),
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        HbDialogActions {
            HbButton(
                text = "关闭",
                style = HbButtonStyle.Ghost,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onDismiss
            )
            HbButton(
                text = "去恢复",
                style = HbButtonStyle.Primary,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onGoRestore
            )
        }
    }
}

@Composable
private fun MaxFilesDialog(
    current: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("网盘最多保留几份")
        HbDialogHint("每次备份完成后自动清理，只删最旧的，当前这一份永远保留")
        listOf(5, 10, 20, 0).forEach { n ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(n) }
                    .background(if (n == current) Hb.FieldBg else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (n == 0) "不限制" else "最多 $n 份",
                    fontSize = 14.sp,
                    color = if (n == current) Hb.Blue else Hb.Text,
                    fontWeight = if (n == current) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        HbButton(text = "关闭", style = HbButtonStyle.Ghost, height = 44.dp, corner = 13.dp, onClick = onDismiss)
    }
}

@Composable
private fun DailyLimitDialog(
    current: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("每天最多自动备份")
        HbDialogHint("自动备份只在正常退出应用时触发，次数用完当天就不再传")
        listOf(2, 4, 8, 99).forEach { n ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(n) }
                    .background(if (n == current) Hb.FieldBg else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (n >= 99) "不限制" else "每天 $n 次",
                    fontSize = 14.sp,
                    color = if (n == current) Hb.Blue else Hb.Text,
                    fontWeight = if (n == current) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        HbButton(text = "关闭", style = HbButtonStyle.Ghost, height = 44.dp, corner = 13.dp, onClick = onDismiss)
    }
}

@Composable
internal fun RestoreConfirmDialog(
    payload: BackupPayload,
    source: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("恢复这份备份？")
        HbDialogHint("恢复会用备份里的数据整体替换当前数据")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF7F9FE))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SummaryLine("来源", source)
            SummaryLine("备份时间", if (payload.createdAt > 0) formatTime(payload.createdAt) else "未知")
            SummaryLine("账单", "${payload.entries.size} 笔")
            SummaryLine("天气地点", "${payload.locations.size} 个")
            SummaryLine("版本", payload.appVersion.ifBlank { "未知" })
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFF6EA))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                "当前设备上的账单会被覆盖，而且不能撤回。建议先点「立即备份」留一份现在的。",
                fontSize = 11.5.sp,
                color = Color(0xFFB4601F),
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        HbDialogActions {
            HbButton(
                text = "先不恢复",
                style = HbButtonStyle.Ghost,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onDismiss
            )
            HbButton(
                text = "确认恢复",
                style = HbButtonStyle.Primary,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onConfirm
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, fontSize = 12.5.sp, color = Hb.Sub, modifier = Modifier.width(88.dp))
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Hb.Text,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

/* ---------------- 工具 ---------------- */

internal fun formatTime(millis: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

internal fun formatFileDate(millis: Long): String =
    SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date(millis))

/** 分 → ¥12,480.36 */
internal fun money(fen: Long): String {
    val negative = fen < 0
    val abs = kotlin.math.abs(fen)
    val yuan = abs / 100
    val cents = abs % 100
    val grouped = "%,d".format(yuan)
    return (if (negative) "-¥" else "¥") + grouped + "." + String.format(Locale.US, "%02d", cents)
}

internal fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "${bytes}B"
    bytes < 1024 * 1024 -> "${bytes / 1024}KB"
    else -> String.format(Locale.US, "%.1fMB", bytes / 1024f / 1024f)
}

/** 从地址里认出常用网盘的名字，认不出就显示域名 */
internal fun hostLabel(url: String): String {
    val host = runCatching { java.net.URI(url.trim()).host ?: "" }.getOrDefault("")
    return when {
        host.contains("jianguoyun") -> "坚果云"
        host.contains("nextcloud") -> "Nextcloud"
        host.contains("teracloud") -> "TeraCloud"
        host.contains("aliyundrive") || host.contains("alipan") -> "阿里云盘"
        host.isNotBlank() -> host
        else -> "网盘"
    }
}