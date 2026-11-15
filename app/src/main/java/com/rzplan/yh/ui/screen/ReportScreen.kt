package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.components.SelectChip
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Divider
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale

private enum class Period(val label: String) { WEEK("周"), MONTH("月"), YEAR("年") }

@Composable
fun ReportScreen(viewModel: AccountViewModel) {
    val entries by viewModel.allEntries.collectAsState(initial = emptyList())
    var period by remember { mutableStateOf(Period.MONTH) }
    var type by remember { mutableStateOf("expense") }

    val (start, end, days) = remember(period) { rangeOf(period) }
    val filtered = entries.filter { it.type == type && it.dateTime in start until end }

    val total = filtered.sumOf { it.amountFen } / 100.0
    val count = filtered.size
    val avg = if (days > 0) total / days else 0.0
    val max = (filtered.maxOfOrNull { it.amountFen } ?: 0L) / 100.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 周期切换：改用胶囊，避免 TabRow 的方形涟漪
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Period.entries.forEach { p ->
                SelectChip(
                    label = p.label,
                    selected = period == p,
                    onClick = { period = p },
                    unselectedBg = BlueLight,
                    horizontalPadding = 26.dp,
                    verticalPadding = 7.dp,
                    corner = 16.dp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // 支出/收入切换
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("expense" to "支出", "income" to "收入").forEach { (t, label) ->
                val sel = type == t
                M3Surface(
                    onClick = { type = t },
                    shape = RoundedCornerShape(16.dp),
                    color = if (sel) BluePrimary else BlueLight
                ) {
                    Text(
                        label,
                        color = if (sel) Color.White else BluePrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // KPI 四宫格
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard("总${if (type == "expense") "支出" else "收入"}(元)", fmt(total), Modifier.weight(1f))
            KpiCard("日均(元)", fmt(avg), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard("笔数", count.toString(), Modifier.weight(1f))
            KpiCard("最高单笔(元)", fmt(max), Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))

        // 趋势图占位
        SectionCard("支出趋势") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(BlueLight, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("趋势图（后续版本）", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(16.dp))

        // 分类构成
        SectionCard("分类构成") {
            if (filtered.isEmpty()) {
                Text("暂无数据", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } else {
                val byCat = filtered.groupBy { it.category }
                    .mapValues { it.value.sumOf { e -> e.amountFen } }
                    .toList()
                    .sortedByDescending { it.second }
                val sum = byCat.sumOf { it.second }.coerceAtLeast(1L)
                byCat.forEach { (key, fen) ->
                    val pct = fen * 100.0 / sum
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(viewModel.categoryLabel(type, key), modifier = Modifier.weight(1f))
                        Text(
                            String.format(Locale.CHINA, "%.1f%%", pct),
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(String.format(Locale.CHINA, "%.2f", fen / 100.0), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private fun fmt(v: Double): String = String.format(Locale.CHINA, "%.2f", v)

/** 返回周期起止（end 为开区间）与天数 */
private fun rangeOf(period: Period): Triple<Long, Long, Int> {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
    return when (period) {
        Period.WEEK -> {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val offset = (if (dow == Calendar.SUNDAY) 6 else dow - 2)
            cal.add(Calendar.DAY_OF_MONTH, -offset)
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 7)
            Triple(start, cal.timeInMillis, 7)
        }
        Period.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = cal.timeInMillis
            val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.add(Calendar.MONTH, 1)
            Triple(start, cal.timeInMillis, days)
        }
        Period.YEAR -> {
            cal.set(Calendar.DAY_OF_YEAR, 1)
            val start = cal.timeInMillis
            cal.add(Calendar.YEAR, 1)
            Triple(start, cal.timeInMillis, 365)
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Surface, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BluePrimary)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
