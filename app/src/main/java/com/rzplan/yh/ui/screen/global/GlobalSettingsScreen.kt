package com.rzplan.yh.ui.screen.global

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.ui.components.Hb
import com.rzplan.yh.ui.components.HbCard
import com.rzplan.yh.ui.components.HbGroup
import com.rzplan.yh.ui.components.HbNavBar
import com.rzplan.yh.ui.components.HbRow
import com.rzplan.yh.ui.components.HbTip

/**
 * 全局设置首页：只放跨模块的通用设置。
 * 天气的数据源、记账的分类仍留在各自模块里，不在这里重复。
 */
@Composable
fun GlobalSettingsScreen(
    moduleCount: Int,
    backupConfigured: Boolean,
    lastBackupText: String,
    versionName: String,
    onBack: () -> Unit,
    onOpenHomeLayout: () -> Unit,
    onOpenBackup: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(Hb.Bg).statusBarsPadding().navigationBarsPadding()) {
        HbNavBar(title = "设置", onBack = onBack)

        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            HbGroup("首页")
            HbCard {
                HbRow(
                    title = "首页布局",
                    subtitle = "开关模块、调整顺序",
                    icon = {
                        Icon(Icons.Default.GridView, contentDescription = null, tint = Hb.Blue, modifier = Modifier.size(18.dp))
                    },
                    value = "$moduleCount 个模块",
                    showChevron = true,
                    onClick = onOpenHomeLayout
                )
            }

            HbGroup("数据")
            HbCard {
                HbRow(
                    title = "备份与恢复",
                    subtitle = if (backupConfigured) "WebDAV 网盘 · 上次备份 ${lastBackupText.ifBlank { "—" }}"
                    else "连上个人网盘，账目才真正属于自己",
                    icon = {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = Hb.Blue, modifier = Modifier.size(18.dp))
                    },
                    value = if (backupConfigured) "已连接" else "未配置",
                    valueColor = if (backupConfigured) Hb.Green else Hb.Warn,
                    showChevron = true,
                    onClick = onOpenBackup
                )
            }

            HbGroup("关于")
            HbCard {
                HbRow(
                    title = "版本",
                    value = "v$versionName"
                )
                HbRow(
                    title = "归零计划（rzplan）",
                    subtitle = "面向个人的轻量工具箱",
                    showChevron = true,
                    divider = true
                )
            }

            HbTip("这里只放跨模块的通用设置。天气的数据源仍在天气模块里，记账的分类仍在记账模块里。")
            Spacer(Modifier.height(10.dp))
        }
    }
}