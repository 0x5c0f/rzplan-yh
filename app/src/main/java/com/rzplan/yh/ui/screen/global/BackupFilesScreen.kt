package com.rzplan.yh.ui.screen.global

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.data.backup.BackupFileMeta
import com.rzplan.yh.data.backup.BackupPayload
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.components.Hb
import com.rzplan.yh.ui.components.HbButton
import com.rzplan.yh.ui.components.HbButtonStyle
import com.rzplan.yh.ui.components.HbDialog
import com.rzplan.yh.ui.components.HbDialogActions
import com.rzplan.yh.ui.components.HbDialogHint
import com.rzplan.yh.ui.components.HbDialogTitle
import com.rzplan.yh.ui.components.HbNavBar
import com.rzplan.yh.ui.components.HbPickSheet
import com.rzplan.yh.ui.components.HbTip

/**
 * 备份文件管理：独立一页（不是弹窗），一行一份备份，
 * 点正文区恢复、点右侧「删除」单独删，和原型一致。
 */
@Composable
fun BackupFilesScreen(
    viewModel: GlobalSettingsViewModel,
    onBack: () -> Unit
) {
    val ui by viewModel.backupUi.collectAsState()
    val verifyResult by viewModel.verify.collectAsState()
    val context = LocalContext.current
    var restoreTarget by remember { mutableStateOf<BackupPayload?>(null) }
    var restoreSource by remember { mutableStateOf("") }
    var maxDialog by remember { mutableStateOf(false) }
    // 待确认删除的备份：删除不可撤销，先弹确认再真正删
    var deleteTarget by remember { mutableStateOf<BackupFileMeta?>(null) }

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
    LaunchedEffect(Unit) { viewModel.loadFiles() }

    Column(modifier = Modifier.fillMaxSize().background(Hb.Bg).statusBarsPadding().navigationBarsPadding()) {
        HbNavBar(title = "备份文件管理", onBack = onBack)

        // 与备份与恢复页同一条进度槽：校验/读取都在本页就能看到反馈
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
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 13.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { maxDialog = true }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "最多保留",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Hb.Text
                        )
                        Text(
                            "现有 ${ui.files.size} 份 · 超出后自动删最旧的一份",
                            fontSize = 11.5.sp,
                            color = Hb.Sub,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Text(
                        if (ui.maxFiles <= 0) "不限制" else "${ui.maxFiles} 份",
                        fontSize = 13.sp,
                        color = Hb.Sub
                    )
                }
            }

            if (ui.files.isEmpty()) {
                HbTip(
                    if (ui.busy) "正在读取网盘…" else "网盘里还没有备份文件。回到上一页点「立即备份」。",
                    modifier = Modifier.fillMaxWidth().padding(top = 50.dp),
                    align = TextAlign.Center
                )
            } else {
                HbTip("按备份时间从新到旧排列。点一行恢复这份备份；「校验」只读比对，不改动任何数据；右侧「删除」只删这一份。")

                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Column {
                        ui.files.forEachIndexed { index, f ->
                            if (index != 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp)
                                        .height(1.dp)
                                        .background(Hb.Line)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(Hb.BlueLight, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        tint = Hb.Blue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(11.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            viewModel.loadRemoteForRestore(f.name) { payload ->
                                                restoreTarget = payload
                                                restoreSource = f.name
                                            }
                                        }
                                ) {
                                    Text(
                                        f.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Hb.Text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val verifyingThis = ui.verifying == f.name
                                    Text(
                                        if (verifyingThis) "正在校验…"
                                        else "${if (f.sortKey > 0) nameToTime(f.name) else formatTime(f.lastModified)} · ${formatSize(f.sizeBytes)}",
                                        fontSize = 11.sp,
                                        color = if (verifyingThis) Hb.Blue else Hb.Sub,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                                val verifyingThis = ui.verifying == f.name
                                Text(
                                    if (verifyingThis) "校验中" else "校验",
                                    fontSize = 11.5.sp,
                                    color = if (verifyingThis) Hb.Sub else Hb.Blue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !ui.busy) { viewModel.verifyRemoteFile(f.name) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                Text(
                                    "删除",
                                    fontSize = 11.5.sp,
                                    color = Hb.Red,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !ui.busy) { deleteTarget = f }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                HbTip("文件名按备份时间命名，同一秒不会重名。保留份数在上一页「最多保留」里设，超出会自动删最旧的。")
            }
        }
    }

    if (maxDialog) {
        val values = listOf(5, 10, 20, 0)
        HbPickSheet(
            title = "最多保留几份",
            hint = "网盘现有 ${ui.files.size} 份 · 每次备份完成后清理，只删最旧的",
            options = values.map { if (it == 0) "不限制" else "最多 $it 份" },
            selected = values.indexOfFirst { it == ui.maxFiles }.coerceAtLeast(0),
            onPick = {
                maxDialog = false
                viewModel.setMaxFiles(values[it])
            },
            onDismiss = { maxDialog = false }
        )
    }

    verifyResult?.let { r ->
        VerifyResultDialog(
            result = r,
            onDismiss = { viewModel.clearVerify() },
            onGoRestore = {
                viewModel.clearVerify()
                viewModel.loadRemoteForRestore(r.fileName) { payload ->
                    restoreTarget = payload
                    restoreSource = r.fileName
                }
            }
        )
    }

    deleteTarget?.let { f ->
        DeleteConfirmDialog(
            file = f,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                viewModel.deleteRemote(f.name)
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

/** rzplan-yh-20261211-210412.json → 12-11 21:04；旧前缀 yh-backup- 同样识别 */
private val NAME_TS = Regex("""(\d{8})-(\d{4,6})""")

private fun nameToTime(name: String): String {
    val m = NAME_TS.find(name) ?: return name
    val date = m.groupValues[1]
    val time = m.groupValues[2]
    return "${date.substring(4, 6)}-${date.substring(6, 8)} ${time.substring(0, 2)}:${time.substring(2, 4)}"
}
/**
 * 删除单份备份前的确认。
 *
 * 删除只动网盘上这一个文件，但删完就找不回来（自动清理也没法「撤销」），
 * 所以写清「删的是哪份、本机数据不受影响」，主按钮用危险色而不是主蓝，
 * 避免和「确认恢复」误触同一个条件反射。
 */
@Composable
private fun DeleteConfirmDialog(
    file: BackupFileMeta,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val timeText = if (file.sortKey > 0) nameToTime(file.name) else formatTime(file.lastModified)
    HbDialog(onDismiss = onDismiss) {
        HbDialogTitle("删除这份备份？")
        HbDialogHint("删除后网盘上这份文件就找不回来了")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF7F9FE))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                file.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Hb.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$timeText · ${formatSize(file.sizeBytes)}",
                fontSize = 11.sp,
                color = Hb.Sub,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFDEEEA))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                "只删网盘上的这一份，手机上的账单和天气地点都不受影响。",
                fontSize = 11.5.sp,
                color = Color(0xFFB23B2A),
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        HbDialogActions {
            HbButton(
                text = "取消",
                style = HbButtonStyle.Ghost,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onDismiss
            )
            HbButton(
                text = "删除",
                style = HbButtonStyle.Danger,
                height = 44.dp,
                corner = 13.dp,
                modifier = Modifier.weight(1f),
                onClick = onConfirm
            )
        }
    }
}
