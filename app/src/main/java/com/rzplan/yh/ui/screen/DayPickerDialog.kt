package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
