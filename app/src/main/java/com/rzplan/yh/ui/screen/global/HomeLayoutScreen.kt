package com.rzplan.yh.ui.screen.global

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.ModuleRegistry
import com.rzplan.yh.ui.components.DragReorderColumn
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary

/**
 * 设置 → 首页布局：与工作台内联编辑完全独立的一页。
 * 改完点「完成」或返回都回到设置，不会跳回首页。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLayoutScreen(
    viewModel: GlobalSettingsViewModel,
    onBack: () -> Unit
) {
    val modules by viewModel.layoutModules.collectAsState()
    val hidden by viewModel.hiddenModules.collectAsState()
    val orderIds = modules.map { it.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("首页布局") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回设置")
                    }
                },
                actions = {
                    TextButton(onClick = onBack) { Text("完成", color = BluePrimary) }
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
            Text(
                "关掉只是不在首页出现，数据都还在。按住右侧 ≡ 可上下拖动调整顺序，改动立即生效。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    DragReorderColumn(
                        itemCount = modules.size,
                        onMove = { from, to -> viewModel.moveModule(orderIds, from, to) }
                    ) { index, handle ->
                        val m = modules[index]
                        val shown = !hidden.contains(m.id)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(BlueLight.copy(alpha = if (shown) 1f else 0.4f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    m.icon,
                                    contentDescription = null,
                                    tint = BluePrimary.copy(alpha = if (shown) 1f else 0.4f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    m.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (shown) MaterialTheme.colorScheme.onSurface else TextSecondary.copy(alpha = 0.6f)
                                )
                                Text(
                                    if (shown) "显示在首页" else "已从首页隐藏",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = shown,
                                onCheckedChange = { viewModel.setModuleVisible(m.id, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = BluePrimary)
                            )
                            Icon(
                                Icons.Default.DragHandle,
                                contentDescription = "拖动排序${m.name}",
                                tint = TextSecondary.copy(alpha = 0.6f),
                                modifier = handle.padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                            )
                        }
                        if (index != modules.size - 1) {
                            HorizontalDivider(color = BlueLight, modifier = Modifier.padding(start = 14.dp))
                        }
                    }

                    // 规划中的模块：固定在最下方，不可开关不可拖
                    ModuleRegistry.all.filter { !it.available }.forEach { m ->
                        HorizontalDivider(color = BlueLight, modifier = Modifier.padding(start = 14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(BlueLight.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(m.icon, contentDescription = null, tint = BluePrimary.copy(alpha = 0.4f), modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.name, style = MaterialTheme.typography.titleMedium, color = TextSecondary.copy(alpha = 0.7f))
                                Text(m.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary.copy(alpha = 0.7f))
                            }
                            Text("规划中", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "首页也可以长按卡片直接改，两种方式共用同一份布局。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}