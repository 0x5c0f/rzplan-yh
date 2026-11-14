package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.data.EntryEntity
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/** 记账首页：今日支出 / 本月支出 / 本月收入概览，金额默认打码；记录可点击编辑 */
@Composable
fun AccountHomeScreen(viewModel: AccountViewModel) {
    var masked by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<EntryEntity?>(null) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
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

        Spacer(Modifier.height(24.dp))

        // 最近记录
        if (entries.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("✈️", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(8.dp))
                Text("暂无记录~", color = TextSecondary, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("最近记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text("点击可编辑", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.height(8.dp))
            entries.take(20).forEach { e ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editing = e }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(viewModel.categoryLabel(e.type, e.category), fontWeight = FontWeight.Medium)
                        val df = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
                        Text(df.format(Date(e.dateTime)), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    val sign = if (e.type == "expense") "-" else if (e.type == "income") "+" else ""
                    Text(
                        "$sign${String.format(Locale.CHINA, "%.2f", e.amountFen / 100.0)}",
                        fontWeight = FontWeight.Bold,
                        color = if (e.type == "expense") Color.Black else BluePrimary
                    )
                }
            }
        }
    }

    editing?.let { entry ->
        EditEntryDialog(entry = entry, viewModel = viewModel, onDismiss = { editing = null })
    }
}

/** 编辑一条记录：可改类型/金额/分类/备注/日期，也可删除 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditEntryDialog(
    entry: EntryEntity,
    viewModel: AccountViewModel,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(entry.type) }
    var amountText by remember { mutableStateOf(String.format(Locale.CHINA, "%.2f", entry.amountFen / 100.0)) }
    var category by remember { mutableStateOf(entry.category) }
    var note by remember { mutableStateOf(entry.note) }
    var dateTime by remember { mutableStateOf(entry.dateTime) }
    var showDatePicker by remember { mutableStateOf(false) }

    val valid = (amountText.toDoubleOrNull() ?: 0.0) > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑记录") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AccountCategories.TYPE_EXPENSE to "支出",
                        AccountCategories.TYPE_INCOME to "收入",
                        AccountCategories.TYPE_OTHER to "其他"
                    ).forEach { (t, label) ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                category = AccountCategories.byType(t).first().key
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("金额") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountCategories.byType(type).forEach { cat ->
                        FilterChip(
                            selected = category == cat.key,
                            onClick = { category = cat.key },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showDatePicker = true }) {
                    Text(
                        "日期：" + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(dateTime)),
                        color = BluePrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val cents = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong()
                    viewModel.updateEntry(
                        entry.copy(
                            type = type,
                            amountFen = cents,
                            category = category,
                            note = note.trim(),
                            dateTime = dateTime
                        )
                    )
                    onDismiss()
                }
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    viewModel.deleteEntry(entry)
                    onDismiss()
                }) { Text("删除", color = Color(0xFFE5484D)) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateTime)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val old = Calendar.getInstance().apply { timeInMillis = dateTime }
                        val c = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, old.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, old.get(Calendar.MINUTE))
                        }
                        dateTime = c.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = pickerState) }
    }
}
