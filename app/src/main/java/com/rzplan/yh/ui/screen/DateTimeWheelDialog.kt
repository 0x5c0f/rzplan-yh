package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.util.Calendar

private val ITEM_H = 40.dp
private val WHEEL_H = ITEM_H * 3
private const val START_YEAR = 2020
private const val END_YEAR = 2035

/**
 * 年月日时分一体滚轮：一个弹窗里一次选完，不再"先选日期、再点下一步选时刻"。
 */
@Composable
fun DateTimeWheelDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val cal = remember(initialMillis) { Calendar.getInstance().apply { timeInMillis = initialMillis } }
    var year by remember { mutableStateOf(cal.get(Calendar.YEAR).coerceIn(START_YEAR, END_YEAR)) }
    var month by remember { mutableStateOf(cal.get(Calendar.MONTH) + 1) }
    var day by remember { mutableStateOf(cal.get(Calendar.DAY_OF_MONTH)) }
    var hour by remember { mutableStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableStateOf(cal.get(Calendar.MINUTE)) }

    val daysInMonth = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (day > daysInMonth) day = daysInMonth

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Text(
                    "选择日期时间",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    String.format("%d年%02d月%02d日 %02d:%02d", year, month, day, hour, minute),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelColumn(
                        count = END_YEAR - START_YEAR + 1,
                        startValue = START_YEAR,
                        selectedValue = year,
                        suffix = "年",
                        modifier = Modifier.weight(1.4f)
                    ) { year = it }

                    WheelColumn(
                        count = 12,
                        startValue = 1,
                        selectedValue = month,
                        suffix = "月",
                        modifier = Modifier.weight(1f)
                    ) { month = it }

                    // 年月变化时日列重建，避免 31 号不存在的月份出错
                    key(year, month) {
                        WheelColumn(
                            count = daysInMonth,
                            startValue = 1,
                            selectedValue = day.coerceIn(1, daysInMonth),
                            suffix = "日",
                            modifier = Modifier.weight(1f)
                        ) { day = it }
                    }

                    Text(":", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    WheelColumn(
                        count = 24,
                        startValue = 0,
                        selectedValue = hour,
                        twoDigit = true,
                        modifier = Modifier.weight(1f)
                    ) { hour = it }

                    WheelColumn(
                        count = 60,
                        startValue = 0,
                        selectedValue = minute,
                        twoDigit = true,
                        modifier = Modifier.weight(1f)
                    ) { minute = it }
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
                    TextButton(onClick = {
                        val c = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month - 1)
                            set(Calendar.DAY_OF_MONTH, day)
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                        }
                        onConfirm(c.timeInMillis)
                    }) { Text("确定", color = BluePrimary, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/**
 * 单列滚轮：数值范围 startValue..(startValue+count-1)，选中项 = 视口中间那一项。
 */
@Composable
private fun WheelColumn(
    count: Int,
    startValue: Int,
    selectedValue: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
    twoDigit: Boolean = false,
    onSelect: (Int) -> Unit
) {
    val initIndex = (selectedValue - startValue).coerceIn(0, (count - 1).coerceAtLeast(0))
    val state = rememberLazyListState(initialFirstVisibleItemIndex = initIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val halfItemPx = with(LocalDensity.current) { (ITEM_H / 2).toPx() }

    val index by remember {
        derivedStateOf {
            val i = state.firstVisibleItemIndex
            val extra = if (state.firstVisibleItemScrollOffset > halfItemPx) 1 else 0
            (i + extra).coerceIn(0, count - 1)
        }
    }

    LaunchedEffect(index) { onSelect(startValue + index) }

    Box(modifier = modifier.height(WHEEL_H)) {
        // 中间高亮条
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(ITEM_H)
                .background(BlueLight.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = ITEM_H),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(count) { i ->
                val value = startValue + i
                val selected = i == index
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ITEM_H),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (twoDigit) String.format("%02d", value) else "$value$suffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) BluePrimary else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
