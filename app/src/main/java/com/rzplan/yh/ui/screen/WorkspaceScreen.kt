package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.ui.AppModule
import com.rzplan.yh.ui.ModuleRegistry
import com.rzplan.yh.ui.components.DragReorderColumn
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary

/**
 * 「一盒」工作台首页。
 *
 * 两种编辑方式共用同一份布局数据：
 *  - 首页长按任意卡片 → 卡片级内联编辑（右上角 ×、底部添加/完成、按住手柄排序）
 *  - 设置 → 首页布局 → 独立的开关列表页
 * 本页只负责展示与编辑手势，持久化交给上层回调。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    modules: List<AppModule>,
    onOpenModule: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onLayoutChanged: (order: List<String>, hidden: Set<String>) -> Unit,
    versionName: String = com.rzplan.yh.BuildConfig.VERSION_NAME
) {
    var editing by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    var local by remember { mutableStateOf(modules) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 非编辑态跟着数据走；编辑态以本地顺序为准，避免落库回流打断拖动手势
    LaunchedEffect(modules, editing) {
        if (!editing) local = modules
    }

    fun persist(list: List<AppModule>) {
        val visibleIds = list.map { it.id }
        val hidden = ModuleRegistry.available.map { it.id }.toSet() - visibleIds.toSet()
        onLayoutChanged(visibleIds, hidden)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = if (editing) 92.dp else 20.dp)
        ) {
            // 品牌头 + 入口
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(BluePrimary, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("一", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("一盒", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("归零计划 · 工具箱", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (!editing) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置", tint = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                if (editing) "拖动右侧手柄可调整顺序" else "功能模块",
                style = MaterialTheme.typography.titleMedium,
                color = if (editing) TextSecondary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))

            if (local.isEmpty()) {
                EmptyModuleCard(onAdd = { sheetOpen = true })
            } else {
                DragReorderColumn(
                    itemCount = local.size,
                    onMove = { from, to ->
                        val list = local.toMutableList()
                        list.add(to, list.removeAt(from))
                        local = list
                        persist(list)
                    },
                    spacing = 12.dp
                ) { index, handle ->
                    val module = local[index]
                    ModuleCard(
                        module = module,
                        editing = editing,
                        handleModifier = handle,
                        onOpen = { if (!editing) onOpenModule(module.id) },
                        onLongPress = { editing = true },
                        onRemove = {
                            val list = local.filterNot { it.id == module.id }
                            local = list
                            persist(list)
                        }
                    )
                }
            }

            if (!editing) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "长按任意卡片可调整首页模块",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "归零计划（rzplan）· 一盒 · v$versionName",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        // 编辑态底部操作条
        if (editing) {
            Surface(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { sheetOpen = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = BluePrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("添加模块", color = BluePrimary)
                    }
                    Button(
                        onClick = { editing = false },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("完成") }
                }
            }
        }
    }

    if (sheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
                Text("添加模块", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "首页现在显示 ${local.size} 个模块",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                ModuleRegistry.all.forEach { m ->
                    val inHome = local.any { it.id == m.id }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).background(BlueLight, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(m.icon, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.titleMedium)
                            Text(m.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        when {
                            !m.available -> Text("规划中", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            inHome -> Text("已添加", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            else -> TextButton(onClick = {
                                val list = local + m
                                local = list
                                persist(list)
                            }) { Text("添加", color = BluePrimary) }
                        }
                    }
                    HorizontalDivider(color = BlueLight)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ModuleCard(
    module: AppModule,
    editing: Boolean,
    handleModifier: Modifier,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
        colors = CardDefaults.cardColors(
            containerColor = if (editing) BlueLight.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (editing) 0.dp else 2.dp)
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(56.dp).background(BlueLight, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(module.icon, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(module.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(module.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (!editing) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "进入${module.name}", tint = TextSecondary)
                } else {
                    Icon(
                        Icons.Default.DragHandle,
                        contentDescription = "拖动排序",
                        tint = TextSecondary.copy(alpha = 0.7f),
                        modifier = handleModifier.padding(6.dp)
                    )
                }
            }
            if (editing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1F2329))
                        .combinedClickable(onClick = onRemove, onLongClick = {}),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "从首页移除", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyModuleCard(onAdd: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, BlueLight)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("首页还没有模块", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text("把天气或记账加回来，数据一直都在", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onAdd) { Text("添加模块", color = BluePrimary) }
        }
    }
}