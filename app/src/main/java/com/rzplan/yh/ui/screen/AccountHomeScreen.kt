package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 明细页时间范围筛选 */
private enum class RangeFilter(val label: String) {
    TODAY("今天"),
    WEEK("近 7 天"),
    MONTH("本月")
}

/**
 * 记账首页：今日支出 / 本月支出 / 本月收入概览，金额默认打码。
 * 记录列表可滚动，默认只看本月，避免后期积累后一屏拉不完。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountHomeScreen(
    viewModel: AccountViewModel
) {
    var masked by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<EntryEntity?>(null) }
    var range by remember { mutableStateOf(RangeFilter.MONTH) }
    // 指定单日查询：非空时优先，忽略上面的范围胶囊
    var customDay by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val entries by viewModel.allEntries.collectAsState(initial = emptyList())

    val (todayStart, todayEnd) = viewModel.todayRange()
    val (monthStart, monthEnd) = viewModel.monthRange()

    val todayExpense = entries.filter {
        it.type == "expense" && it.dateTime in todayStart..todayEnd
    }.sumOf { it.amountFen } / 100.0

    val monthExpense = entries.filter {
        it.type == "expense" && it.dateTime in monthStart..monthEnd
    }.sumOf { it.amountFen } / 100.0

    val monthIncome = entries.filter {
        it.type == "income" && it.dateTime in monthStart..monthEnd
    }.sumOf { it.amountFen } / 100.0

    val weekStart = remember(todayStart) {
        Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    }

    val filtered = remember(entries, range, customDay, todayStart, weekStart, monthStart) {
        val day = customDay
        if (day != null) {
            val end = Calendar.getInstance().apply {
                timeInMillis = day
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            entries.filter { it.dateTime in day until end }
        } else {
            val from = when (range) {
                RangeFilter.TODAY -> todayStart
                RangeFilter.WEEK -> weekStart
                RangeFilter.MONTH -> monthStart
            }
            entries.filter { it.dateTime >= from }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))

        // 概览大卡片
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BluePrimary, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "今日支出（元）",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { masked = !masked }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            if (masked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (masked) "显示金额" else "隐藏金额",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                Text(
                    if (masked) "****" else String.format(Locale.CHINA, "%.2f", todayExpense),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本月支出（元）", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (masked) "****" else String.format(Locale.CHINA, "%.2f", monthExpense),
                            color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("本月收入（元）", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (masked) "****" else String.format(Locale.CHINA, "%.2f", monthIncome),
                            color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 标题 + 时间范围筛选
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("明细记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text("共 ${filtered.size} 笔", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = "按日期查询",
                    tint = if (customDay != null) BluePrimary else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 指定某一天时，先显示这天的胶囊，点一下取消
            customDay?.let { day ->
                FilterChipBox(selected = true, label = SimpleDateFormat("M月d日", Locale.CHINA).format(Date(day))) {
                    customDay = null
                }
            }
            RangeFilter.entries.forEach { f ->
                FilterChipBox(selected = customDay == null && f == range, label = f.label) {
                    customDay = null
                    range = f
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("✈️", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        entries.isEmpty() -> "暂无记录~"
                        customDay != null -> "这一天没有记录"
                        else -> "这段时间没有记录"
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(16.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { e ->
                    EntryRow(
                        entry = e,
                        categoryText = viewModel.categoryLabel(e.type, e.category, e.subCategory),
                        onClick = { editing = e }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = customDay ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { utcMillis ->
                        // M3 DatePicker 的毫秒是按 UTC 午夜算的，转回本地 0 点
                        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                        customDay = Calendar.getInstance().apply {
                            clear()
                            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
                        }.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = dpState) }
    }

    editing?.let { e ->
        EditEntryDialog(
            entry = e,
            onDismiss = { editing = null },
            onSave = {
                viewModel.updateEntry(it)
                editing = null
            },
            onDelete = {
                viewModel.deleteEntry(it)
                editing = null
            }
        )
    }
}

@Composable
private fun EntryRow(
    entry: EntryEntity,
    categoryText: String,
    onClick: () -> Unit
) {
    val df = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                categoryText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val sign = if (entry.type == "expense") "-" else if (entry.type == "income") "+" else ""
            Text(
                "$sign${String.format(Locale.CHINA, "%.2f", entry.amountFen / 100.0)}",
                fontWeight = FontWeight.Bold,
                color = if (entry.type == "expense") Color.Black else BluePrimary
            )
        }
        Spacer(Modifier.height(2.dp))
        val time = df.format(Date(entry.dateTime))
        Text(
            if (entry.note.isNotBlank()) "${entry.note} · $time" else time,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BlueLight.copy(alpha = 0.7f))
        )
    }
}

/** 筛选胶囊：先 clip 再 clickable，涟漪才是圆角，不会露出方形底 */
@Composable
private fun FilterChipBox(selected: Boolean, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) BluePrimary else Color.White.copy(alpha = 0.85f))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color.White else TextSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
