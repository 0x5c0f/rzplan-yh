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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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

private val LIGHT_FILL = Color(0xFFF1F5FC)
private val DANGER = Color(0xFFE05A5A)

private fun fenToText(fen: Long): String =
    if (fen % 100 == 0L) (fen / 100).toString()
    else String.format(Locale.CHINA, "%.2f", fen / 100.0)

/**
 * 明细里的记录编辑：弹窗形式。
 * 版式与「记一笔」对齐（类型 tab + 时间胶囊 + 金额卡含备注），底部按钮固定不随内容滚动。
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
    var showDateTime by remember { mutableStateOf(false) }

    val children = AccountCategories.find(type, big)?.children.orEmpty()
    // 内容区高度上限：留出顶部类型行与底部按钮的空间，超出就滚动，按钮不会被顶出窗口
    val contentMax = LocalConfiguration.current.screenHeightDp.dp * 0.52f

    fun build(): EntryEntity = entry.copy(
        type = type,
        amountFen = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong(),
        category = big,
        subCategory = if (children.isNotEmpty()) sub else null,
        note = note.trim(),
        dateTime = dt
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {

                // 收支类型 + 时间胶囊（与记一笔同款）
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        AccountCategories.TYPE_EXPENSE to "支出",
                        AccountCategories.TYPE_INCOME to "收入",
                        AccountCategories.TYPE_OTHER to "其他"
                    ).forEach { (t, label) ->
                        val sel = type == t
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (!sel) {
                                        type = t
                                        big = AccountCategories.byType(t).first().key
                                        sub = null
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) MaterialTheme.colorScheme.onBackground else TextSecondary
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .height(3.dp)
                                    .width(if (sel) 18.dp else 0.dp)
                                    .background(BluePrimary, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(BlueLight.copy(alpha = 0.7f))
                            .clickable { showDateTime = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(dt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = BluePrimary
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 滚动内容：金额卡（含备注）+ 分类
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = contentMax)
                        .verticalScroll(rememberScrollState())
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LIGHT_FILL.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "¥",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextField(
                                    value = amountText,
                                    onValueChange = { v ->
                                        val filtered = v.filter { it.isDigit() || it == '.' }
                                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 12) amountText = filtered
                                    },
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = BlueLight, thickness = 1.dp)
                            TextField(
                                value = note,
                                onValueChange = { note = it },
                                placeholder = { Text("点击添加备注", color = TextSecondary.copy(alpha = 0.6f)) },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("分类", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccountCategories.byType(type).forEach { cat ->
                            val sel = cat.key == big
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) BluePrimary else LIGHT_FILL)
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
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            children.forEach { child ->
                                val sel = child.key == sub
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) BluePrimary else LIGHT_FILL)
                                        .clickable { sub = if (sel) null else child.key }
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
                    Spacer(Modifier.height(6.dp))
                }

                // 底部固定：删除 / 取消 / 保存
                HorizontalDivider(color = BlueLight)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onDelete(entry) }) {
                        Text("删除", color = DANGER)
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

    if (showDateTime) {
        DateTimeWheelDialog(
            initialMillis = dt,
            onDismiss = { showDateTime = false },
            onConfirm = {
                dt = it
                showDateTime = false
            }
        )
    }
}
