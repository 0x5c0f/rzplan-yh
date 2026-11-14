package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private fun fenToText(fen: Long): String =
    if (fen % 100 == 0L) (fen / 100).toString()
    else String.format(Locale.CHINA, "%.2f", fen / 100.0)

/**
 * 明细里的记录编辑：弹窗形式（不做页面跳转）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditEntryDialog(
    entry: EntryEntity,
    onDismiss: () -> Unit,
    onSave: (EntryEntity) -> Unit,
    onDelete: (EntryEntity) -> Unit
) {
    var type by remember(entry) { mutableStateOf(entry.type) }
    var amountText by remember(entry) { mutableStateOf(fenToText(entry.amountFen)) }
    var big by remember(entry) { mutableStateOf(entry.category) }
    var sub by remember(entry) { mutableStateOf(entry.subCategory) }
    var note by remember(entry) { mutableStateOf(entry.note) }
    var dt by remember(entry) { mutableStateOf(entry.dateTime) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val children = AccountCategories.find(type, big)?.children.orEmpty()

    fun build(): EntryEntity = entry.copy(
        type = type,
        amountFen = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong(),
        category = big,
        subCategory = if (children.isNotEmpty()) sub else null,
        note = note.trim(),
        dateTime = dt
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(
                modifier = Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    "编辑记录",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                // 收支类型
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AccountCategories.TYPE_EXPENSE to "支出",
                        AccountCategories.TYPE_INCOME to "收入",
                        AccountCategories.TYPE_OTHER to "其他"
                    ).forEach { (t, label) ->
                        val sel = type == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) BluePrimary else BlueLight)
                                .clickable {
                                    if (!sel) {
                                        type = t
                                        big = AccountCategories.byType(t).first().key
                                        sub = null
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (sel) Color.White else TextSecondary,
                                fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // 金额
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v ->
                        // 只留数字和一个小数点
                        val filtered = v.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) amountText = filtered
                    },
                    label = { Text("金额（元）") },
                    prefix = { Text("¥") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                // 分类：大类型 + 子类型
                Text("分类", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountCategories.byType(type).forEach { cat ->
                        val sel = cat.key == big
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) BluePrimary else Color(0xFFF1F5FC))
                                .clickable {
                                    if (big != cat.key) {
                                        big = cat.key
                                        sub = null
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                cat.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sel) Color.White else TextSecondary
                            )
                        }
                    }
                }
                if (children.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("子类型", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        children.forEach { child ->
                            val sel = child.key == sub
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) BluePrimary else Color(0xFFF1F5FC))
                                    .clickable { sub = child.key }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    child.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (sel) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // 备注
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                // 日期 + 时刻（日期只到日，时刻单独可调）
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showDate = true }) {
                        Text(
                            SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(dt)),
                            color = BluePrimary
                        )
                    }
                    TextButton(onClick = { showTime = true }) {
                        Text(
                            SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(dt)),
                            color = BluePrimary
                        )
                    }
                }

                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = BlueLight)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onDelete(entry) }) {
                        Text("删除", color = Color(0xFFE05A5A))
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
                    TextButton(onClick = { onSave(build()) }) {
                        Text("保存", color = BluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dt)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val old = Calendar.getInstance().apply { timeInMillis = dt }
                        val c = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, old.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, old.get(Calendar.MINUTE))
                        }
                        dt = c.timeInMillis
                    }
                    showDate = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("取消") } }
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val cal = Calendar.getInstance().apply { timeInMillis = dt }
        val state = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    val c = Calendar.getInstance().apply {
                        timeInMillis = dt
                        set(Calendar.HOUR_OF_DAY, state.hour)
                        set(Calendar.MINUTE, state.minute)
                        set(Calendar.SECOND, 0)
                    }
                    dt = c.timeInMillis
                    showTime = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("取消") } },
            text = {
                Column {
                    TimePicker(state = state)
                }
            }
        )
    }
}
