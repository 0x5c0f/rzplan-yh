package com.rzplan.yh.ui.screen

import com.rzplan.yh.ui.util.DateRange
import com.rzplan.yh.ui.util.Money
import com.rzplan.yh.data.EntryType
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.components.SelectChip
import com.rzplan.yh.ui.theme.BlueDark
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import com.rzplan.yh.ui.util.DateFmt
import java.util.Calendar
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class PeriodMode(val label: String) {
    WEEK("周"), MONTH("月"), YEAR("年"), CUSTOM("自定义")
}

/** 统计区间：start 含、end 不含 */
private data class Span(val start: Long, val end: Long, val title: String, val days: Int)

/** 趋势图的一根柱子 */
private data class Bucket(val label: String, val detail: String, val fen: Long, val start: Long)

private val GREEN = Color(0xFF3FAE7A)

@Composable
fun ReportScreen(viewModel: AccountViewModel) {
    val entries by viewModel.allEntries.collectAsState(initial = emptyList())

    var mode by remember { mutableStateOf(PeriodMode.MONTH) }
    var anchor by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var type by remember { mutableStateOf(EntryType.EXPENSE) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }
    var showRangePicker by remember { mutableStateOf(false) }
    var showPeriodPicker by remember { mutableStateOf(false) }

    val span = remember(mode, anchor, customStart, customEnd) {
        spanOf(mode, anchor, customStart, customEnd)
    }
    val prevSpan = remember(mode, anchor, customStart, customEnd) {
        prevSpanOf(mode, anchor, span)
    }

    val typeLabel = if (type == EntryType.EXPENSE) "支出" else "收入"
    val inSpan = remember(entries, span) { entries.filter { it.dateTime in span.start until span.end } }
    val expenseList = remember(inSpan) { inSpan.filter { it.type == EntryType.EXPENSE } }
    val incomeList = remember(inSpan) { inSpan.filter { it.type == EntryType.INCOME } }

    val totalExpense = expenseList.sumOf { it.amountFen }
    val totalIncome = incomeList.sumOf { it.amountFen }
    val balance = totalIncome - totalExpense

    val filtered = if (type == EntryType.EXPENSE) expenseList else incomeList
    val total = if (type == EntryType.EXPENSE) totalExpense else totalIncome
    val prevTotal = remember(entries, prevSpan, type) {
        entries.filter { it.type == type && it.dateTime in prevSpan.start until prevSpan.end }
            .sumOf { it.amountFen }
    }
    val deltaPct = if (prevTotal > 0L) (total - prevTotal) * 100.0 / prevTotal else null
    val showDelta = (mode == PeriodMode.WEEK || mode == PeriodMode.MONTH) && deltaPct != null

    val now = System.currentTimeMillis()
    val effectiveDays = remember(span, now) { elapsedDays(span, now) }
    val avg = if (effectiveDays > 0) total / 100.0 / effectiveDays else 0.0
    val count = filtered.size
    val perAvg = if (count > 0) total / 100.0 / count else 0.0
    val maxEntry = filtered.maxByOrNull { it.amountFen }

    val buckets = remember(span, mode, filtered) { buildBuckets(span, mode, filtered) }
    val dayCounts = remember(entries) { entries.groupingBy { DateFmt.day(it.dateTime) }.eachCount() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // 周期 + 收支类型
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PeriodMode.entries.forEach { m ->
                    SelectChip(
                        label = m.label,
                        selected = mode == m,
                        onClick = {
                            mode = m
                            anchor = System.currentTimeMillis()
                            if (m == PeriodMode.CUSTOM && customStart == null) {
                                val cal = Calendar.getInstance()
                                val to = startOfDay(cal.timeInMillis)
                                val from = Calendar.getInstance().apply {
                                    timeInMillis = to
                                    add(Calendar.DAY_OF_MONTH, -6)
                                }.timeInMillis
                                customStart = from
                                customEnd = to
                            }
                        },
                        unselectedBg = BlueLight,
                        horizontalPadding = if (m == PeriodMode.CUSTOM) 12.dp else 14.dp,
                        verticalPadding = 6.dp,
                        corner = 15.dp
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            TypeSwitch(current = type, onSwitch = { type = it })
        }

        Spacer(Modifier.height(10.dp))

        // 区间导航：可回看历史周期
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { anchor = shiftAnchor(mode, anchor, -1) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "上一期", tint = TextSecondary)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        if (mode == PeriodMode.CUSTOM) showRangePicker = true else showPeriodPicker = true
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    span.title,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = "选择周期",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { anchor = shiftAnchor(mode, anchor, 1) },
                enabled = !isFuturePeriod(mode, anchor),
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "下一期",
                    tint = if (isFuturePeriod(mode, anchor)) TextSecondary.copy(alpha = 0.3f) else TextSecondary
                )
            }
            if (mode != PeriodMode.CUSTOM && !isCurrentPeriod(mode, anchor)) {
                Text(
                    "回到最新",
                    fontSize = 10.sp,
                    color = BluePrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { anchor = System.currentTimeMillis() }
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 汇总卡
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF5A94FF), BluePrimary, BlueDark)),
                    RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column {
                Text(
                    if (type == EntryType.EXPENSE) "本期支出（元）" else "本期收入（元）",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        String.format(Locale.CHINA, "%,.2f", total / 100.0),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    // 只有周/月做环比更贴合使用习惯；年和自定义不显示，
                    // 但照样占住这一行的高度，切周期时卡片不会上下跳
                    Text(
                        if (!showDelta) " "
                        else String.format(
                            Locale.CHINA, "%s%.1f%%",
                            if (deltaPct!! >= 0) "↑" else "↓",
                            kotlin.math.abs(deltaPct)
                        ),
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    if (showDelta) "较上一${unitName(mode)}" else " ",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    SummaryMini("收入", totalIncome, Modifier.weight(1f))
                    SummaryMini("支出", totalExpense, Modifier.weight(1f))
                    SummaryMini("结余", balance, Modifier.weight(1f), highlight = true)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("日均（元）", fmtMoney(avg), Modifier.weight(1f))
            KpiCard("笔数", count.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("单笔平均（元）", fmtMoney(perAvg), Modifier.weight(1f))
            KpiCard("最高一笔（元）", fmtMoney((maxEntry?.amountFen ?: 0L) / 100.0), Modifier.weight(1f))
        }
        if (maxEntry != null) {
            Text(
                "最高一笔：" + viewModel.categoryLabel(maxEntry.type, maxEntry.category, maxEntry.subCategory) +
                    " · " + DateFmt.dateTime(maxEntry.dateTime),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 5.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        SectionCard("${typeLabel}趋势") {
            if (buckets.isEmpty() || buckets.all { it.fen == 0L }) {
                Text("这段时间还没有${typeLabel}记录", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } else {
                TrendChart(buckets = buckets, mode = mode, totalFen = total)
            }
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("${typeLabel}构成") {
            CategoryRank(
                entries = filtered,
                totalFen = total.coerceAtLeast(1L),
                labelOf = { key -> viewModel.categoryLabel(type, key, null) }
            )
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("本期小结") {
            InsightText(
                typeLabel = typeLabel,
                total = total,
                deltaPct = deltaPct,
                unit = unitName(mode),
                topCategory = topCategoryOf(filtered, viewModel, type),
                peak = buckets.maxByOrNull { it.fen },
                emptyDays = if (mode == PeriodMode.MONTH) buckets.count { it.fen == 0L } else null,
                count = count
            )
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showPeriodPicker && mode != PeriodMode.CUSTOM) {
        PeriodPickDialog(
            mode = mode,
            anchor = anchor,
            onDismiss = { showPeriodPicker = false },
            onPick = { ms ->
                anchor = ms
                showPeriodPicker = false
            }
        )
    }

    if (showRangePicker) {
        DayRangePickerDialog(
            initialStart = customStart,
            initialEnd = customEnd,
            dayCounts = dayCounts,
            onDismiss = { showRangePicker = false },
            onConfirm = { s, e ->
                customStart = s
                customEnd = e
                mode = PeriodMode.CUSTOM
                showRangePicker = false
            }
        )
    }
}

// ───────────────────────── 区间计算 ─────────────────────────

private fun startOfDay(ms: Long): Long = DateRange.startOfDay(ms)

private fun spanOf(mode: PeriodMode, anchor: Long, cs: Long?, ce: Long?): Span {
    val cal = Calendar.getInstance().apply { timeInMillis = startOfDay(anchor) }
    return when (mode) {
        PeriodMode.WEEK -> {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            cal.add(Calendar.DAY_OF_MONTH, -(if (dow == Calendar.SUNDAY) 6 else dow - 2))
            val start = cal.timeInMillis
            val m1 = cal.get(Calendar.MONTH) + 1
            val d1 = cal.get(Calendar.DAY_OF_MONTH)
            cal.add(Calendar.DAY_OF_MONTH, 6)
            val m2 = cal.get(Calendar.MONTH) + 1
            val d2 = cal.get(Calendar.DAY_OF_MONTH)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            Span(start, cal.timeInMillis, "${m1}月${d1}日 - ${m2}月${d2}日", 7)
        }

        PeriodMode.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = cal.timeInMillis
            val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val title = DateFmt.yearMonth(start)
            cal.add(Calendar.MONTH, 1)
            Span(start, cal.timeInMillis, title, days)
        }

        PeriodMode.YEAR -> {
            val y = cal.get(Calendar.YEAR)
            cal.set(Calendar.DAY_OF_YEAR, 1)
            val start = cal.timeInMillis
            cal.add(Calendar.YEAR, 1)
            Span(start, cal.timeInMillis, "${y}年", if ((cal.timeInMillis - start) / 86_400_000L > 365) 366 else 365)
        }

        PeriodMode.CUSTOM -> {
            val base = cs ?: System.currentTimeMillis()
            val s = startOfDay(base)
            val e = startOfDay(ce ?: base)
            val end = Calendar.getInstance().apply {
                timeInMillis = e
                add(Calendar.DAY_OF_MONTH, 1)
            }.timeInMillis
            val days = ((end - s) / 86_400_000L).toInt().coerceAtLeast(1)
            val title = if (s == e) DateFmt.monthDay(s) else "${DateFmt.monthDay(s)} - ${DateFmt.monthDay(e)}"
            Span(s, end, title, days)
        }
    }
}

/** 上一期，用于环比 */
private fun prevSpanOf(mode: PeriodMode, anchor: Long, cur: Span): Span = when (mode) {
    PeriodMode.WEEK -> spanOf(PeriodMode.WEEK, shiftAnchor(PeriodMode.WEEK, anchor, -1), null, null)
    PeriodMode.MONTH -> spanOf(PeriodMode.MONTH, shiftAnchor(PeriodMode.MONTH, anchor, -1), null, null)
    PeriodMode.YEAR -> spanOf(PeriodMode.YEAR, shiftAnchor(PeriodMode.YEAR, anchor, -1), null, null)
    PeriodMode.CUSTOM -> {
        val len = cur.end - cur.start
        Span(cur.start - len, cur.start, "", cur.days)
    }
}

private fun shiftAnchor(mode: PeriodMode, anchor: Long, delta: Int): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = anchor }
    when (mode) {
        PeriodMode.WEEK -> cal.add(Calendar.DAY_OF_MONTH, 7 * delta)
        PeriodMode.MONTH -> cal.add(Calendar.MONTH, delta)
        PeriodMode.YEAR -> cal.add(Calendar.YEAR, delta)
        PeriodMode.CUSTOM -> cal.add(Calendar.DAY_OF_MONTH, delta)
    }
    return cal.timeInMillis
}

private fun isCurrentPeriod(mode: PeriodMode, anchor: Long): Boolean {
    val span = spanOf(mode, anchor, null, null)
    val now = System.currentTimeMillis()
    return now >= span.start && now < span.end
}

private fun isFuturePeriod(mode: PeriodMode, anchor: Long): Boolean {
    val now = System.currentTimeMillis()
    return when (mode) {
        PeriodMode.WEEK -> startOfDay(anchor) + 7L * 86_400_000L > now
        PeriodMode.MONTH -> Calendar.getInstance().apply {
            timeInMillis = anchor
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }.timeInMillis > now

        PeriodMode.YEAR -> Calendar.getInstance().apply {
            timeInMillis = anchor
            set(Calendar.DAY_OF_YEAR, 1)
            add(Calendar.YEAR, 1)
        }.timeInMillis > now

        PeriodMode.CUSTOM -> true
    }
}

/** 已过天数：本期没结束时按已过天数算日均 */
private fun elapsedDays(span: Span, now: Long): Int {
    if (now >= span.end) return span.days
    val elapsed = ((startOfDay(now) + 86_400_000L - span.start) / 86_400_000L).toInt()
    return elapsed.coerceIn(1, span.days)
}

private fun unitName(mode: PeriodMode): String = when (mode) {
    PeriodMode.WEEK -> "周"
    PeriodMode.MONTH -> "月"
    PeriodMode.YEAR -> "年"
    PeriodMode.CUSTOM -> "期"
}

// ───────────────────────── 分桶 ─────────────────────────

private fun buildBuckets(span: Span, mode: PeriodMode, entries: List<EntryEntity>): List<Bucket> {
    // 第一步只算「桶的边界 + 文案」，第二步一次遍历把所有账单二分落到桶里。
    // 原来是每个桶都 filter 一遍全表，月视图 31 个桶就是 31 次 O(n)。
    data class Frame(val label: String, val detail: String, val from: Long, val to: Long)

    val frames = mutableListOf<Frame>()
    val cal = Calendar.getInstance().apply { timeInMillis = span.start }

    when (mode) {
        PeriodMode.WEEK -> repeat(7) {
            val from = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val to = cal.timeInMillis
            val label = when (Calendar.getInstance().apply { timeInMillis = from }.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "一"
                Calendar.TUESDAY -> "二"
                Calendar.WEDNESDAY -> "三"
                Calendar.THURSDAY -> "四"
                Calendar.FRIDAY -> "五"
                Calendar.SATURDAY -> "六"
                else -> "日"
            }
            frames += Frame(label, DateFmt.monthDay(from), from, to)
        }

        PeriodMode.MONTH -> repeat(span.days) { i ->
            val from = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val to = cal.timeInMillis
            frames += Frame("${i + 1}", DateFmt.monthDay(from), from, to)
        }

        PeriodMode.YEAR -> repeat(12) { i ->
            val from = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val to = cal.timeInMillis
            frames += Frame("${i + 1}", DateFmt.yearMonth(from), from, to)
        }

        PeriodMode.CUSTOM -> {
            when {
                span.days <= 31 -> while (cal.timeInMillis < span.end) {
                    val from = cal.timeInMillis
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                    val to = min(cal.timeInMillis, span.end)
                    frames += Frame(
                        "${Calendar.getInstance().apply { timeInMillis = from }.get(Calendar.DAY_OF_MONTH)}",
                        DateFmt.monthDay(from), from, to
                    )
                }

                span.days <= 120 -> while (cal.timeInMillis < span.end) {
                    val from = cal.timeInMillis
                    cal.add(Calendar.DAY_OF_MONTH, 7)
                    val to = min(cal.timeInMillis, span.end)
                    frames += Frame(
                        DateFmt.monthDay(from),
                        "${DateFmt.monthDay(from)} - ${DateFmt.monthDay(to - 1)}",
                        from, to
                    )
                }

                else -> while (cal.timeInMillis < span.end) {
                    val from = cal.timeInMillis
                    cal.add(Calendar.MONTH, 1)
                    val to = min(cal.timeInMillis, span.end)
                    frames += Frame(
                        "${Calendar.getInstance().apply { timeInMillis = from }.get(Calendar.MONTH) + 1}月",
                        DateFmt.yearMonth(from), from, to
                    )
                }
            }
        }
    }

    // 桶边界单调递增（含自定义区间最后一段被 span.end 截断），二分即可定位
    val sums = LongArray(frames.size)
    for (e in entries) {
        var lo = 0
        var hi = frames.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val f = frames[mid]
            when {
                e.dateTime < f.from -> hi = mid - 1
                e.dateTime >= f.to -> lo = mid + 1
                else -> { sums[mid] += e.amountFen; break }
            }
        }
    }

    return frames.mapIndexed { i, f -> Bucket(f.label, f.detail, sums[i], f.from) }
}

// ───────────────────────── 趋势图 ─────────────────────────

@Composable
private fun TrendChart(buckets: List<Bucket>, mode: PeriodMode, totalFen: Long) {
    val maxFen = buckets.maxOfOrNull { it.fen } ?: 0L
    val avgFen = totalFen / buckets.size.coerceAtLeast(1)
    var selected by remember(buckets) {
        mutableIntStateOf(buckets.indexOfFirst { it.fen == maxFen }.coerceAtLeast(0))
    }
    val chartH = 132.dp
    val barMaxH = 104f

    Column {
        val cur = buckets.getOrNull(selected)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                cur?.detail ?: "",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Text(
                Money.grouped(cur?.fen ?: 0L) + " 元",
                style = MaterialTheme.typography.bodySmall,
                color = BluePrimary,
                fontWeight = FontWeight.Bold
            )
            if (totalFen > 0L && cur != null) {
                Text(
                    String.format(Locale.CHINA, "  %.1f%%", cur.fen * 100.0 / totalFen),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        Text(
            "点柱子看当期金额",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.75f)
        )
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            // 纵轴刻度
            Column(
                modifier = Modifier.width(36.dp).height(chartH),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                AxisLabel(compactAmount(maxFen))
                AxisLabel(compactAmount(maxFen / 2))
                AxisLabel("0")
            }
            Spacer(Modifier.width(4.dp))

            Box(modifier = Modifier.weight(1f).height(chartH)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val grid = BlueLight.copy(alpha = 0.95f)
                    drawLine(grid, Offset(0f, 1f), Offset(w, 1f), strokeWidth = 1f)
                    drawLine(grid, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1f)
                    drawLine(grid, Offset(0f, h - 1f), Offset(w, h - 1f), strokeWidth = 1f)
                    if (maxFen > 0L && avgFen > 0L) {
                        val y = h - h * (avgFen.toFloat() / maxFen)
                        if (y > 2f && y < h - 2f) {
                            drawLine(
                                color = GREEN.copy(alpha = 0.85f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                    buckets.forEachIndexed { i, b ->
                        val ratio = if (maxFen <= 0L) 0f else b.fen.toFloat() / maxFen
                        val barH = if (b.fen <= 0L) 2.dp else (barMaxH * ratio).dp.coerceAtLeast(4.dp)
                        val isSel = i == selected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable { selected = i },
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val barBrush: Brush = when {
                                b.fen <= 0L -> Brush.linearGradient(listOf(BlueLight, BlueLight))
                                isSel -> Brush.verticalGradient(listOf(BlueDark, BluePrimary))
                                else -> Brush.verticalGradient(
                                    listOf(BluePrimary.copy(alpha = 0.85f), BluePrimary.copy(alpha = 0.35f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (buckets.size > 16) 1.dp else 2.dp)
                                    .height(barH)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(barBrush)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        AxisLabelRow(
            buckets = buckets,
            mode = mode,
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp)
        )

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(14.dp).height(2.dp).background(GREEN))
            Spacer(Modifier.width(4.dp))
            Text("虚线为平均线", fontSize = 9.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text("单位：元", fontSize = 9.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun AxisLabel(text: String) {
    Text(text, fontSize = 9.sp, color = TextSecondary, maxLines = 1)
}

/**
 * 横轴刻度：按柱子的实际位置摆放，文字宽度不受单根柱子宽度限制，
 * 否则刻度会被父容器宽度裁掉只剩头一位数字。
 */
@Composable
private fun AxisLabelRow(buckets: List<Bucket>, mode: PeriodMode, modifier: Modifier = Modifier) {
    val shown = remember(buckets, mode) {
        buckets.indices.filter { showLabel(it, buckets.size, mode) }
    }
    Layout(
        content = {
            shown.forEach { i ->
                Text(buckets[i].label, fontSize = 9.sp, color = TextSecondary, maxLines = 1)
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val cell = if (buckets.isEmpty()) 0f else width.toFloat() / buckets.size
        val placeables = measurables.map { it.measure(Constraints()) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { k, p ->
                val idx = shown[k]
                val centerX = cell * (idx + 0.5f)
                val x = (centerX - p.width / 2f).roundToInt()
                    .coerceIn(0, (width - p.width).coerceAtLeast(0))
                p.place(x, 0)
            }
        }
    }
}

/** 横轴刻度抽稀，避免挤成一团 */
private fun showLabel(index: Int, size: Int, mode: PeriodMode): Boolean = when {
    size <= 8 -> true
    mode == PeriodMode.YEAR -> true
    else -> {
        // 等距取 6~7 个刻度：起点一定标，步长向上取整，避免末尾两个日期挤在一起
        val step = ((size + 5) / 6).coerceAtLeast(1)
        index % step == 0 || index == size - 1
    }
}

/** 金额缩写，让纵轴刻度放得下 */
private fun compactAmount(fen: Long): String {
    val yuan = fen / 100.0
    return when {
        yuan <= 0 -> "0"
        yuan >= 10000 -> String.format(Locale.CHINA, "%.1f万", yuan / 10000)
        else -> String.format(Locale.CHINA, "%.0f", yuan)
    }
}

// ───────────────────────── 分类排行 ─────────────────────────

@Composable
private fun CategoryRank(
    entries: List<EntryEntity>,
    totalFen: Long,
    labelOf: (String) -> String
) {
    if (entries.isEmpty()) {
        Text("暂无数据", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }
    val groups = entries.groupBy { it.category }
        .mapValues { g -> g.value.sumOf { it.amountFen } }
        .toList()
        .sortedByDescending { it.second }

    Column {
        groups.forEachIndexed { i, item ->
            val key = item.first
            val fen = item.second
            val pct = fen * 100.0 / totalFen
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(16.dp))
                    Text(labelOf(key), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        String.format(Locale.CHINA, "%.1f%%", pct),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        String.format(Locale.CHINA, "%,.2f", fen / 100.0),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BlueLight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct.toFloat().coerceIn(0f, 1f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i == 0) BluePrimary else BluePrimary.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

// ───────────────────────── 文字小结 ─────────────────────────

@Composable
private fun InsightText(
    typeLabel: String,
    total: Long,
    deltaPct: Double?,
    unit: String,
    topCategory: Pair<String, Long>?,
    peak: Bucket?,
    emptyDays: Int?,
    count: Int
) {
    if (count == 0) {
        Text("这段时间还没有记录。", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }
    val lines = mutableListOf<String>()
    lines += if (deltaPct == null) {
        "本期${typeLabel} ${fmtMoney(total / 100.0)} 元，上一${unit}没有可比数据。"
    } else if (deltaPct >= 0) {
        "本期${typeLabel} ${fmtMoney(total / 100.0)} 元，比上一${unit}多 ${String.format(Locale.CHINA, "%.1f", deltaPct)}%。"
    } else {
        "本期${typeLabel} ${fmtMoney(total / 100.0)} 元，比上一${unit}少 ${String.format(Locale.CHINA, "%.1f", -deltaPct)}%。"
    }
    topCategory?.let { (label, fen) ->
        val pct = if (total > 0) fen * 100.0 / total else 0.0
        lines += "花得最多的是「$label」，${fmtMoney(fen / 100.0)} 元，占 ${String.format(Locale.CHINA, "%.1f", pct)}%。"
    }
    peak?.let { if (it.fen > 0) lines += "${it.detail} 最集中，花了 ${fmtMoney(it.fen / 100.0)} 元。" }
    if (emptyDays != null && emptyDays > 0) lines += "本期有 $emptyDays 天没有记账。"

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { t ->
            Row {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp, end = 6.dp)
                        .size(4.dp)
                        .background(BluePrimary, RoundedCornerShape(2.dp))
                )
                Text(t, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun topCategoryOf(
    entries: List<EntryEntity>,
    viewModel: AccountViewModel,
    type: String
): Pair<String, Long>? {
    val top = entries.groupBy { it.category }
        .mapValues { g -> g.value.sumOf { it.amountFen } }
        .maxByOrNull { it.value } ?: return null
    return viewModel.categoryLabel(type, top.key, null) to top.value
}

// ───────────────────────── 小卡片 ─────────────────────────

@Composable
private fun SummaryMini(label: String, fen: Long, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(modifier = modifier) {
        Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(2.dp))
        Text(
            fmtMoney(fen / 100.0),
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(5.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BluePrimary)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

private fun fmtMoney(v: Double): String = Money.grouped(v)

/** 收入 / 支出 切换：当前项字号放大加粗，另一项缩小变灰 */
@Composable
private fun TypeSwitch(current: String, onSwitch: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TypeWord(
            text = "收入",
            active = current == EntryType.INCOME,
            onClick = { onSwitch(EntryType.INCOME) }
        )
        Text(
            "/",
            color = TextSecondary.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        TypeWord(
            text = "支出",
            active = current == EntryType.EXPENSE,
            onClick = { onSwitch(EntryType.EXPENSE) }
        )
    }
}

@Composable
private fun TypeWord(text: String, active: Boolean, onClick: () -> Unit) {
    Text(
        text,
        fontSize = if (active) 17.sp else 13.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        color = if (active) BluePrimary else TextSecondary.copy(alpha = 0.65f),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp)
    )
}