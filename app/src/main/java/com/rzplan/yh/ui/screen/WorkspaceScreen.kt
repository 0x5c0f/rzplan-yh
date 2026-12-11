@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.ui.AppModule
import com.rzplan.yh.ui.ModuleRegistry
import com.rzplan.yh.ui.WorkspaceViewModel
import com.rzplan.yh.ui.components.DragReorderColumn
import com.rzplan.yh.ui.components.Hb
import com.rzplan.yh.ui.components.HbButton
import com.rzplan.yh.ui.components.HbButtonStyle
import com.rzplan.yh.ui.components.HbRow
import java.util.Calendar

/**
 * 「一盒」工作台首页。
 *
 * 版式与已验收原型一致：品牌头 + 日期 + 圆形齿轮；卡片里直接放模块的真实数据
 * （天气温度、本月收支），点卡片进模块，长按进编辑态。
 */
@Composable
fun WorkspaceScreen(
    modules: List<AppModule>,
    weather: WorkspaceViewModel.WeatherBrief?,
    money: WorkspaceViewModel.MoneyBrief,
    onOpenModule: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onLayoutChanged: (order: List<String>, hidden: Set<String>) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    var local by remember { mutableStateOf(modules) }

    LaunchedEffect(modules, editing) {
        if (!editing) local = modules
    }
    LaunchedEffect(Unit) { onRefresh() }

    fun persist(list: List<AppModule>) {
        val visibleIds = list.map { it.id }
        val hidden = ModuleRegistry.available.map { it.id }.toSet() - visibleIds.toSet()
        onLayoutChanged(visibleIds, hidden)
    }

    Box(modifier = Modifier.fillMaxSize().background(Hb.Bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = if (editing) 76.dp else 18.dp)
        ) {
            WorkspaceHeader(editing = editing, onOpenSettings = onOpenSettings)

            if (local.isEmpty()) {
                EmptyModuleCard(editing = editing, onAdd = { sheetOpen = true })
            } else {
                DragReorderColumn(
                    itemCount = local.size,
                    onMove = { from, to ->
                        val list = local.toMutableList()
                        list.add(to, list.removeAt(from))
                        local = list
                        persist(list)
                    },
                    spacing = 14.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) { index, handle ->
                    val module = local[index]
                    ModuleCard(
                        module = module,
                        editing = editing,
                        weather = weather,
                        money = money,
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

            Text(
                if (editing) "被移除的模块不会删数据，只是在首页不显示，随时能加回来。"
                else "长按任意卡片，可以调整首页显示哪些模块。",
                fontSize = 11.5.sp,
                color = Hb.Sub,
                lineHeight = 19.sp,
                modifier = Modifier.padding(start = 26.dp, end = 26.dp, top = 10.dp)
            )
        }

        // 编辑态底部操作条：向上渐隐，不留硬边
        if (editing) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Hb.Bg.copy(alpha = 0f), Hb.Bg.copy(alpha = 0.94f), Hb.Bg)
                        )
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 18.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HbButton(
                        text = "添加模块",
                        style = HbButtonStyle.Ghost,
                        height = 46.dp,
                        modifier = Modifier.weight(1f),
                        onClick = { sheetOpen = true }
                    )
                    HbButton(
                        text = "完成",
                        style = HbButtonStyle.Primary,
                        height = 46.dp,
                        modifier = Modifier.weight(1f),
                        onClick = { editing = false }
                    )
                }
            }
        }
    }

    if (sheetOpen) {
        ModuleSheet(
            modules = local,
            onDismiss = { sheetOpen = false },
            onAdd = { m ->
                if (local.none { it.id == m.id }) {
                    val list = local + m
                    local = list
                    persist(list)
                }
            }
        )
    }
}

@Composable
private fun WorkspaceHeader(editing: Boolean, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text("一盒", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Hb.Text)
        Spacer(Modifier.weight(1f))
        if (editing) {
            Text("拖动可调整顺序", fontSize = 12.sp, color = Hb.Sub, modifier = Modifier.padding(bottom = 4.dp))
        } else {
            Text(todayLabel(), fontSize = 12.sp, color = Hb.Sub, modifier = Modifier.padding(bottom = 4.dp))
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(8.dp, RoundedCornerShape(13.dp), spotColor = Color(0x3313285A), ambientColor = Color(0x1A13285A))
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.White)
                    .combinedClickable(onClick = onOpenSettings, onLongClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Settings, contentDescription = "设置", tint = Hb.Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun todayLabel(): String {
    val cal = Calendar.getInstance()
    val week = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")
    return "${cal.get(Calendar.MONTH) + 1}月${cal.get(Calendar.DAY_OF_MONTH)}日 ${week[cal.get(Calendar.DAY_OF_WEEK) - 1]}"
}

@Composable
private fun ModuleCard(
    module: AppModule,
    editing: Boolean,
    weather: WorkspaceViewModel.WeatherBrief?,
    money: WorkspaceViewModel.MoneyBrief,
    handleModifier: Modifier,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (editing) 8.dp else 3.dp, shape, spotColor = Color(0x1A13285A), ambientColor = Color(0x0D13285A))
            .clip(shape)
            .background(Color.White)
            .then(if (editing) Modifier.border(1.5.dp, Hb.Ring, shape) else Modifier)
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    module.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Hb.Sub,
                    letterSpacing = 0.4.sp
                )
                Spacer(Modifier.weight(1f))
                if (!editing) {
                    Text(
                        if (module.id == "account") "进入 ›" else "详情 ›",
                        fontSize = 11.sp,
                        color = Color(0xFFB9C2D4)
                    )
                }
            }
            when (module.id) {
                "weather" -> WeatherBody(weather)
                "account" -> AccountBody(money)
                else -> {
                    Spacer(Modifier.height(10.dp))
                    Text(module.subtitle, fontSize = 12.sp, color = Hb.Sub)
                }
            }
            if (editing) Spacer(Modifier.height(18.dp))
        }

        if (editing) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(24.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Hb.Text)
                    .combinedClickable(onClick = onRemove, onLongClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Text("×", fontSize = 14.sp, color = Color.White, lineHeight = 14.sp)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .then(handleModifier),
                contentAlignment = Alignment.Center
            ) {
                Text("≡ 拖动", fontSize = 12.sp, color = Hb.Grip, letterSpacing = 2.sp, lineHeight = 12.sp)
            }
        }
    }
}

@Composable
private fun WeatherBody(weather: WorkspaceViewModel.WeatherBrief?) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                weather?.place ?: "还没有添加地点",
                fontSize = 12.5.sp,
                color = Hb.Sub
            )
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    if (weather != null) weather.tempC.toString() else "--",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-2).sp,
                    lineHeight = 46.sp,
                    color = Hb.Text,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "°",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Hb.Sub,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
            }
            Text(
                weather?.condition ?: "点进来添加地点、选数据源",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Hb.Text,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                weatherEmoji(weather?.condition),
                fontSize = 30.sp,
                lineHeight = 34.sp
            )
            Text(
                buildString {
                    if (weather?.humidity != null) append("湿度 ${weather.humidity}%")
                    if (weather?.wind != null) {
                        if (isNotEmpty()) append("\n")
                        append(weather.wind)
                    }
                    if (isEmpty()) append("点进来看\n多日预报")
                },
                fontSize = 11.5.sp,
                color = Hb.Sub,
                lineHeight = 18.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun AccountBody(money: WorkspaceViewModel.MoneyBrief) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text("本月支出", fontSize = 11.5.sp, color = Hb.Sub)
            Text(
                moneyText(money.expenseFen),
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Hb.Text,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("本月收入", fontSize = 11.5.sp, color = Hb.Sub)
            Text(
                moneyText(money.incomeFen),
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Hb.Green,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
    Text(
        "结余 ${moneyText(money.incomeFen - money.expenseFen)} · 本月 ${money.count} 笔",
        fontSize = 11.5.sp,
        color = Hb.Sub,
        modifier = Modifier.padding(top = 12.dp)
    )
}

internal fun moneyText(fen: Long): String {
    val sign = if (fen < 0) "-" else ""
    val abs = kotlin.math.abs(fen)
    val whole = abs / 100
    val cents = abs % 100
    val grouped = whole.toString().reversed().chunked(3).joinToString(",").reversed()
    return "$sign¥$grouped.${cents.toString().padStart(2, '0')}"
}

private fun weatherEmoji(condition: String?): String {
    val c = condition ?: return "⛅"
    return when {
        c.contains("雷") -> "⛈"
        c.contains("雨") && c.contains("雪") -> "🌨"
        c.contains("雨") -> "🌧"
        c.contains("雪") -> "🌨"
        c.contains("雾") || c.contains("霾") -> "🌫"
        c.contains("阴") -> "☁️"
        c.contains("多云") -> "⛅"
        c.contains("晴") -> "☀️"
        else -> "⛅"
    }
}

@Composable
private fun EmptyModuleCard(editing: Boolean, onAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, Color(0xFFD8DECE), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("首页还没有模块", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Hb.Sub)
            Text(
                if (editing) "点下方「添加模块」把天气或记账放回来" else "把天气或记账放回来，数据一直都在",
                fontSize = 11.5.sp,
                color = Color(0xFFAEB7C6),
                modifier = Modifier.padding(top = 4.dp, bottom = if (editing) 0.dp else 12.dp)
            )
            if (!editing) {
                Text(
                    "添加模块",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Hb.Blue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(onClick = onAdd, onLongClick = {})
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** 添加模块：底部弹层，行结构与设置页一致，右侧直接显示「添加 / 已添加 / 规划中」 */
@Composable
private fun ModuleSheet(
    modules: List<AppModule>,
    onDismiss: () -> Unit,
    onAdd: (AppModule) -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFFE3E8F2))
                )
            }
        }
    ) {
        Column(modifier = Modifier.padding(bottom = 22.dp)) {
            Text(
                "添加模块",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Hb.Text,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                "首页显示 ${modules.size} 个模块",
                fontSize = 11.5.sp,
                color = Hb.Sub,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
                textAlign = TextAlign.Center
            )
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                ModuleRegistry.all.forEachIndexed { index, m ->
                    val inHome = modules.any { it.id == m.id }
                    HbRow(
                        title = m.name,
                        subtitle = m.subtitle,
                        icon = { Icon(m.icon, contentDescription = null, tint = Hb.Blue, modifier = Modifier.size(19.dp)) },
                        value = when {
                            !m.available -> "规划中"
                            inHome -> "已添加"
                            else -> "添加"
                        },
                        valueColor = when {
                            !m.available -> Hb.Faint
                            inHome -> Hb.Green
                            else -> Hb.Blue
                        },
                        valueBold = !inHome && m.available,
                        divider = index != 0,
                        onClick = if (m.available && !inHome) ({ onAdd(m) }) else null
                    )
                }
            }
            HbButton(
                text = "关闭",
                style = HbButtonStyle.Ghost,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth(),
                onClick = onDismiss
            )
        }
    }
}