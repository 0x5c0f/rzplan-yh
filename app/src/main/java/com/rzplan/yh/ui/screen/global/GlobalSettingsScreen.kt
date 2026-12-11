package com.rzplan.yh.ui.screen.global

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary

/**
 * 全局设置首页：只放跨模块的通用设置。
 * 天气的数据源、记账的分类仍留在各自模块里，不在这里重复。
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
            GroupTitle("首页")
            SettingsCard {
                SettingsRow(
                    icon = { Icon(Icons.Default.GridView, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(22.dp)) },
                    title = "首页布局",
                    subtitle = "开关模块、调整顺序",
                    value = "$moduleCount 个模块",
                    onClick = onOpenHomeLayout
                )
            }

            Spacer(Modifier.height(8.dp))
            GroupTitle("数据")
            SettingsCard {
                SettingsRow(
                    icon = { Icon(Icons.Default.Cloud, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(22.dp)) },
                    title = "备份与恢复",
                    subtitle = if (backupConfigured) "WebDAV 网盘 · $lastBackupText" else "连上个人网盘，账目才真正属于自己",
                    value = if (backupConfigured) "已连接" else "未配置",
                    valueColor = if (backupConfigured) Color(0xFF12A05C) else Color(0xFFD98324),
                    onClick = onOpenBackup
                )
            }

            Spacer(Modifier.height(8.dp))
            GroupTitle("关于")
            SettingsCard {
                SettingsRow(
                    icon = null,
                    title = "版本",
                    subtitle = null,
                    value = "v$versionName"
                )
                HorizontalDivider(color = BlueLight, modifier = Modifier.padding(start = 16.dp))
                SettingsRow(
                    icon = null,
                    title = "归零计划（rzplan）",
                    subtitle = "面向个人的轻量工具箱",
                    value = null
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "这里只放跨模块的通用设置。天气的数据源仍在天气模块里，记账的分类仍在记账模块里。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
internal fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 6.dp)
    )
}

@Composable
internal fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun SettingsRow(
    icon: (@Composable () -> Unit)?,
    title: String,
    subtitle: String?,
    value: String?,
    valueColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(BlueLight, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) { icon() }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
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
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}