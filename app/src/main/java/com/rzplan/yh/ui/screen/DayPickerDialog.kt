package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.rzplan.yh.ui.util.DateFmt
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.util.Calendar
import kotlin.math.min

/**
 * 按单日查询用的月历：有记录的日期在日期下方点一个小圆点，
 * 记录越多点越深，一眼能看出哪天有账。
 */
@Composable
fun DayPickerDialog(
    initialMillis: Long,
    dayCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    title: String = "选择日期",
    onConfirm: (Long) -> Unit
) {
    val initCal = remember(initialMillis) { Calendar.getInstance().apply { timeInMillis = initialMillis } }
    var year by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selectedDay by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                clear()
                set(initCal.get(Calendar.YEAR), initCal.get(Calendar.MONTH), initCal.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                // 月份切换
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    NavArrow("‹") {
                        if (month == 0) { month = 11; year -= 1 } else month -= 1
                    }
                    Text(
                        "${year}年${month + 1}月",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    NavArrow("›") {
                        if (month == 11) { month = 0; year += 1 } else month += 1
                    }
                }
                Spacer(Modifier.height(8.dp))

                // 星期头
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("日", "一", "二", "三", "四", "五", "六").forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                CalendarGrid(
                    year = year,
                    month = month,
                    selectedDay = selectedDay,
                    dayCounts = dayCounts,
                    onSelectDay = { selectedDay = it }
                )

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val today = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                        }
                        year = today.get(Calendar.YEAR)
                        month = today.get(Calendar.MONTH)
                        selectedDay = today.timeInMillis
                    }) { Text("今天", color = TextSecondary) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
                    TextButton(onClick = { onConfirm(selectedDay) }) {
                        Text("确定", color = BluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavArrow(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = TextSecondary)
    }
}

@Composable
private fun CalendarGrid(
    year: Int,
    month: Int,
    selectedDay: Long,
    dayCounts: Map<String, Int>,
    onSelectDay: (Long) -> Unit
) {
    val firstCal = remember(year, month) {
        Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
    }
    val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // 周日为 0
    val offset = firstCal.get(Calendar.DAY_OF_WEEK) - 1
    val cells = offset + daysInMonth
    val rows = (cells + 6) / 7

    val todayKey = DateFmt.day(System.currentTimeMillis())

    Column {
        repeat(rows) { r ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { c ->
                    val idx = r * 7 + c
                    val dayNum = idx - offset + 1
                    Box(modifier = Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..daysInMonth) {
                            val cal = Calendar.getInstance().apply {
                                clear()
                                set(year, month, dayNum)
                            }
                            val millis = cal.timeInMillis
                            val key = DateFmt.day(millis)
                            val count = dayCounts[key] ?: 0
                            val selected = selectedDay == millis
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) BluePrimary else Color.Transparent)
                                    .clickable { onSelectDay(millis) },
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected || key == todayKey) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        selected -> Color.White
                                        key == todayKey -> BluePrimary
                                        else -> MaterialTheme.colorScheme.onBackground
                                    }
                                )
                                Spacer(Modifier.height(2.dp))
                                // 有数据就打点，越多越深
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            when {
                                                count <= 0 -> Color.Transparent
                                                selected -> Color.White.copy(alpha = 0.9f)
                                                else -> BluePrimary.copy(alpha = 0.3f + 0.7f * min(count / 4f, 1f))
                                            },
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 时间段选择：一个日历里点两下就选完起止，
 * 第一次点是开始、第二次点是结束，中间自动铺一条浅蓝底，
 * 还给了近 7 天 / 近 30 天 / 本月 / 今年 的快捷范围。
 */
@Composable
fun DayRangePickerDialog(
    initialStart: Long?,
    initialEnd: Long?,
    dayCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val base = initialStart ?: System.currentTimeMillis()
    val initCal = remember(base) { Calendar.getInstance().apply { timeInMillis = base } }
    var year by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var startMs by remember { mutableStateOf(initialStart) }
    var endMs by remember { mutableStateOf(if (initialStart != null) initialEnd else null) }

    fun onTapDay(ms: Long) {
        val s = startMs
        val e = endMs
        when {
            s == null || (s != null && e != null) -> {
                startMs = ms
                endMs = null
            }
            ms < s -> {
                endMs = s
                startMs = ms
            }
            else -> endMs = ms
        }
    }

    fun quickRange(fromCal: Calendar, toCal: Calendar) {
        startMs = startOfDayLocal(fromCal.timeInMillis)
        endMs = startOfDayLocal(toCal.timeInMillis)
        year = toCal.get(Calendar.YEAR)
        month = toCal.get(Calendar.MONTH)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                Text(
                    "选择时间段",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (endMs == null) "点一下选开始，再点一下选结束"
                    else "已选好，可再点一天重新选",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                // 起止回显
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RangeEndChip(
                        label = "开始",
                        value = startMs?.let { DateFmt.monthDay(it) } ?: "未选",
                        active = endMs == null,
                        modifier = Modifier.weight(1f)
                    )
                    Text("→", color = TextSecondary, modifier = Modifier.padding(horizontal = 8.dp))
                    RangeEndChip(
                        label = "结束",
                        value = endMs?.let { DateFmt.monthDay(it) } ?: "未选",
                        active = endMs != null,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // 快捷范围
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickChip("近7天") {
                        val to = Calendar.getInstance()
                        val from = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -6) }
                        quickRange(from, to)
                    }
                    QuickChip("近30天") {
                        val to = Calendar.getInstance()
                        val from = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -29) }
                        quickRange(from, to)
                    }
                    QuickChip("本月") {
                        val to = Calendar.getInstance()
                        val from = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
                        quickRange(from, to)
                    }
                    QuickChip("今年") {
                        val to = Calendar.getInstance()
                        val from = Calendar.getInstance().apply { set(Calendar.DAY_OF_YEAR, 1) }
                        quickRange(from, to)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    NavArrow("‹") {
                        if (month == 0) { month = 11; year -= 1 } else month -= 1
                    }
                    Text(
                        "${year}年${month + 1}月",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    NavArrow("›") {
                        if (month == 11) { month = 0; year += 1 } else month += 1
                    }
                }
                Spacer(Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("日", "一", "二", "三", "四", "五", "六").forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                RangeCalendarGrid(
                    year = year,
                    month = month,
                    startMs = startMs,
                    endMs = endMs,
                    dayCounts = dayCounts,
                    onSelectDay = { onTapDay(it) }
                )

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
                    TextButton(
                        onClick = {
                            val s = startMs
                            val e = endMs
                            if (s != null && e != null) onConfirm(s, e)
                        },
                        enabled = startMs != null && endMs != null
                    ) {
                        Text(
                            "确定",
                            color = if (startMs != null && endMs != null) BluePrimary else TextSecondary.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeEndChip(label: String, value: String, active: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) BluePrimary.copy(alpha = 0.12f) else Color(0xFFF4F6FA))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (active) BluePrimary else TextSecondary
        )
    }
}

@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BlueLight)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = BluePrimary)
    }
}

@Composable
private fun RangeCalendarGrid(
    year: Int,
    month: Int,
    startMs: Long?,
    endMs: Long?,
    dayCounts: Map<String, Int>,
    onSelectDay: (Long) -> Unit
) {
    val firstCal = remember(year, month) {
        Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
    }
    val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = firstCal.get(Calendar.DAY_OF_WEEK) - 1
    val rows = (offset + daysInMonth + 6) / 7
    val todayKey = DateFmt.day(System.currentTimeMillis())
    val s = startMs?.let { startOfDayLocal(it) }
    val e = endMs?.let { startOfDayLocal(it) }

    Column {
        repeat(rows) { r ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { c ->
                    val dayNum = r * 7 + c - offset + 1
                    Box(modifier = Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..daysInMonth) {
                            val millis = Calendar.getInstance().apply {
                                clear()
                                set(year, month, dayNum)
                            }.timeInMillis
                            val key = DateFmt.day(millis)
                            val count = dayCounts[key] ?: 0
                            val isStart = s != null && millis == s
                            val isEnd = e != null && millis == e
                            val inRange = s != null && e != null && millis in s..e
                            val endpoint = isStart || isEnd

                            // 区间底：整格铺满高度，行与行之间才能连成一条；
                            // 起止格只铺半格，外侧做圆角，和圆点接上
                            if (inRange) {
                                val bandShape = when {
                                    isStart -> RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)
                                    isEnd -> RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
                                    else -> RoundedCornerShape(0.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(if (endpoint) 0.5f else 1f)
                                        .align(
                                            when {
                                                isStart -> Alignment.CenterEnd
                                                isEnd -> Alignment.CenterStart
                                                else -> Alignment.Center
                                            }
                                        )
                                        .background(BlueLight, bandShape)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (endpoint) BluePrimary else Color.Transparent)
                                    .clickable { onSelectDay(millis) }
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (endpoint || key == todayKey) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        endpoint -> Color.White
                                        inRange -> BluePrimary
                                        key == todayKey -> BluePrimary
                                        else -> MaterialTheme.colorScheme.onBackground
                                    }
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            when {
                                                count <= 0 -> Color.Transparent
                                                endpoint -> Color.White.copy(alpha = 0.9f)
                                                else -> BluePrimary.copy(alpha = 0.3f + 0.7f * min(count / 4f, 1f))
                                            },
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun startOfDayLocal(ms: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ms
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/**
 * 周 / 月 / 年 的单选切换窗：
 * 周 → 月历里点一天，跳到那一天所在的周；
 * 月 → 12 个月格；年 → 12 个年份格。点一下即生效。
 */
@Composable
internal fun PeriodPickDialog(
    mode: PeriodMode,
    anchor: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    val cal = remember(anchor) { Calendar.getInstance().apply { timeInMillis = anchor } }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                Text(
                    when (mode) {
                        PeriodMode.WEEK -> "选择周（点一天）"
                        PeriodMode.MONTH -> "选择月份"
                        PeriodMode.YEAR -> "选择年份"
                        PeriodMode.CUSTOM -> "选择时间段"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                when (mode) {
                    PeriodMode.WEEK -> WeekPickCalendar(
                        anchor = anchor,
                        onPick = onPick
                    )

                    PeriodMode.MONTH -> MonthPickGrid(
                        initYear = cal.get(Calendar.YEAR),
                        anchorMonth = cal.get(Calendar.MONTH),
                        onPick = { y, m ->
                            onPick(
                                Calendar.getInstance().apply {
                                    clear()
                                    set(y, m, 1)
                                }.timeInMillis
                            )
                        }
                    )

                    else -> YearPickGrid(
                        initYear = cal.get(Calendar.YEAR),
                        anchorYear = cal.get(Calendar.YEAR),
                        onPick = { y ->
                            onPick(
                                Calendar.getInstance().apply {
                                    clear()
                                    set(y, 0, 1)
                                }.timeInMillis
                            )
                        }
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
                }
            }
        }
    }
}

@Composable
private fun WeekPickCalendar(anchor: Long, onPick: (Long) -> Unit) {
    val a = remember(anchor) { Calendar.getInstance().apply { timeInMillis = anchor } }
    var year by remember { mutableIntStateOf(a.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(a.get(Calendar.MONTH)) }
    val anchorDay = remember(anchor) { startOfDayLocal(anchor) }
    val todayKey = DateFmt.day(System.currentTimeMillis())

    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            NavArrow("‹") { if (month == 0) { month = 11; year -= 1 } else month -= 1 }
            Text(
                "${year}年${month + 1}月",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            NavArrow("›") { if (month == 11) { month = 0; year += 1 } else month += 1 }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("日", "一", "二", "三", "四", "五", "六").forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        SingleMonthGrid(
            year = year,
            month = month,
            selected = anchorDay,
            todayKey = todayKey,
            onSelect = onPick
        )
    }
}

@Composable
private fun SingleMonthGrid(
    year: Int,
    month: Int,
    selected: Long,
    todayKey: String,
    onSelect: (Long) -> Unit
) {
    val firstCal = remember(year, month) {
        Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
    }
    val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = firstCal.get(Calendar.DAY_OF_WEEK) - 1
    val rows = (offset + daysInMonth + 6) / 7

    Column {
        repeat(rows) { r ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { c ->
                    val dayNum = r * 7 + c - offset + 1
                    Box(modifier = Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..daysInMonth) {
                            val ms = Calendar.getInstance().apply {
                                clear()
                                set(year, month, dayNum)
                            }.timeInMillis
                            val isSel = ms == selected
                            val isToday = DateFmt.day(ms) == todayKey
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) BluePrimary else Color.Transparent)
                                    .clickable { onSelect(ms) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSel -> Color.White
                                        isToday -> BluePrimary
                                        else -> MaterialTheme.colorScheme.onBackground
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthPickGrid(initYear: Int, anchorMonth: Int, onPick: (Int, Int) -> Unit) {
    var year by remember(initYear) { mutableIntStateOf(initYear) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            NavArrow("‹") { year -= 1 }
            Text(
                "${year}年",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            NavArrow("›") { year += 1 }
        }
        Spacer(Modifier.height(8.dp))
        repeat(4) { r ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { c ->
                    val m = r * 3 + c
                    val sel = year == initYear && m == anchorMonth
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) BluePrimary else BlueLight)
                            .clickable { onPick(year, m) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${m + 1}月",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sel) Color.White else BluePrimary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun YearPickGrid(initYear: Int, anchorYear: Int, onPick: (Int) -> Unit) {
    var base by remember(initYear) { mutableIntStateOf(initYear - initYear % 10) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            NavArrow("‹") { base -= 10 }
            Text(
                "${base} - ${base + 9}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            NavArrow("›") { base += 10 }
        }
        Spacer(Modifier.height(8.dp))
        repeat(3) { r ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { c ->
                    val y = base + r * 4 + c
                    val sel = y == anchorYear
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) BluePrimary else BlueLight)
                            .clickable { onPick(y) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$y",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sel) Color.White else BluePrimary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
