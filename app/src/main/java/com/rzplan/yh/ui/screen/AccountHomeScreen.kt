package com.rzplan.yh.ui.screen

import com.rzplan.yh.ui.util.Money
import com.rzplan.yh.data.EntryType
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.rzplan.yh.ui.components.SelectChip
import com.rzplan.yh.ui.util.DateFmt
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale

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
@Composable
fun AccountHomeScreen(
    viewModel: AccountViewModel
) {
    var masked by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<EntryEntity?>(null) }
    var range by remember { mutableStateOf(RangeFilter.TODAY) }
    // 指定单日查询：非空时优先，忽略上面的范围胶囊
    var customDay by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val entries by viewModel.allEntries.collectAsState(initial = emptyList())

    val (todayStart, todayEnd) = viewModel.todayRange()
    val (monthStart, monthEnd) = viewModel.monthRange()

    // 三项汇总一次遍历算完：原来是三次 filter + sumOf，切范围或切打码就全表扫三遍
    val sums = remember(entries, todayStart, todayEnd, monthStart, monthEnd) {
        var todayExp = 0L
        var monthExp = 0L
        var monthInc = 0L
        for (e in entries) {
            val t = e.dateTime
            if (e.type == EntryType.EXPENSE) {
                if (t in todayStart..todayEnd) todayExp += e.amountFen
                if (t in monthStart..monthEnd) monthExp += e.amountFen
            } else if (e.type == EntryType.INCOME && t in monthStart..monthEnd) {
                monthInc += e.amountFen
            }
        }
        Triple(todayExp / 100.0, monthExp / 100.0, monthInc / 100.0)
    }
    val todayExpense = sums.first
    val monthExpense = sums.second
    val monthIncome = sums.third

    val weekStart = remember(todayStart) {
        Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    }

    // 每天有多少笔，供月历打点
    val dayCounts = remember(entries) {
        entries.groupingBy { DateFmt.day(it.dateTime) }.eachCount()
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
                    if (masked) "****" else Money.plain(todayExpense),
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
                            if (masked) "****" else Money.plain(monthExpense),
                            color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("本月收入（元）", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (masked) "****" else Money.plain(monthIncome),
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
                SelectChip(
                    label = DateFmt.monthDay(day),
                    selected = true,
                    onClick = { customDay = null },
                    unselectedBg = Color.White.copy(alpha = 0.85f),
                    horizontalPadding = 13.dp,
                    corner = 14.dp
                )
            }
            RangeFilter.entries.forEach { f ->
                SelectChip(
                    label = f.label,
                    selected = customDay == null && f == range,
                    onClick = {
                        customDay = null
                        range = f
                    },
                    unselectedBg = Color.White.copy(alpha = 0.85f),
                    horizontalPadding = 13.dp,
                    corner = 14.dp
                )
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
        DayPickerDialog(
            initialMillis = customDay ?: System.currentTimeMillis(),
            dayCounts = dayCounts,
            onDismiss = { showDatePicker = false },
            onConfirm = { day ->
                customDay = day
                showDatePicker = false
            }
        )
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
            val sign = if (entry.type == EntryType.EXPENSE) "-" else if (entry.type == EntryType.INCOME) "+" else ""
            Text(
                "$sign${Money.plain(entry.amountFen)}",
                fontWeight = FontWeight.Bold,
                color = if (entry.type == EntryType.EXPENSE) Color.Black else BluePrimary
            )
        }
        Spacer(Modifier.height(2.dp))
        val time = DateFmt.dateTime(entry.dateTime)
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
