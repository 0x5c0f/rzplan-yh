package com.rzplan.yh.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.theme.BlueDark
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/** 分类 key -> 图标 */
private fun iconFor(key: String): ImageVector = when (key) {
    "transfer" -> Icons.Default.SwapHoriz
    "consume" -> Icons.Default.ShoppingCart
    "food" -> Icons.Default.Restaurant
    "shopping" -> Icons.Default.ShoppingBag
    "housing" -> Icons.Default.Home
    "transport" -> Icons.Default.DirectionsBus
    "telecom" -> Icons.Default.Phone
    "fun" -> Icons.Default.SportsEsports
    "medical" -> Icons.Default.LocalHospital
    "education" -> Icons.Default.School
    "redpacket" -> Icons.Default.CardGiftcard
    "travel" -> Icons.Default.Flight
    "invest" -> Icons.Default.TrendingUp
    "lend" -> Icons.Default.CallMade
    "repay_debt" -> Icons.Default.CallReceived
    "beauty" -> Icons.Default.Face
    "kids" -> Icons.Default.ChildCare
    "social" -> Icons.Default.Group
    "pet" -> Icons.Default.Pets
    "payfor" -> Icons.Default.AccountBalanceWallet
    "salary" -> Icons.Default.Payments
    "finance" -> Icons.Default.Savings
    "borrow" -> Icons.Default.CallReceived
    "collect_debt" -> Icons.Default.CallMade
    "refund" -> Icons.Default.Replay
    "repay" -> Icons.Default.Sync
    "recharge" -> Icons.Default.BatteryChargingFull
    "withdraw" -> Icons.Default.AccountBalance
    else -> Icons.Default.MoreHoriz
}

/**
 * 记一笔：金额走系统数字键盘（点金额区唤起），分类是 5 列网格，
 * 底部常驻「再记一笔 / 保存」，不再自绘数字键盘（页面默认无键盘）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEntryScreen(
    viewModel: AccountViewModel,
    onSaved: () -> Unit
) {
    val context = LocalContext.current

    var type by remember { mutableStateOf(AccountCategories.TYPE_EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var bigCategory by remember {
        mutableStateOf(AccountCategories.byType(AccountCategories.TYPE_EXPENSE).first().key)
    }
    var subCategory by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    fun switchType(t: String) {
        if (t == type) return
        type = t
        bigCategory = AccountCategories.byType(t).first().key
        subCategory = null
    }

    val cents = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong()
    val canSave = cents > 0

    fun doSave(stay: Boolean) {
        if (!canSave) return
        val sub = if (AccountCategories.hasChildren(type, bigCategory)) subCategory else null
        viewModel.saveEntry(type, cents, bigCategory, sub, note.trim(), dateTime)
        if (stay) {
            amountText = ""
            note = ""
            subCategory = null
            dateTime = System.currentTimeMillis()
        } else onSaved()
    }

    val isToday = remember(dateTime) {
        val c1 = Calendar.getInstance().apply { timeInMillis = dateTime }
        val c2 = Calendar.getInstance()
        c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    val cats = AccountCategories.byType(type)
    val children = AccountCategories.find(type, bigCategory)?.children.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        // ── 顶行：收支类型 + 日期 / 时刻（分开可调） ──
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(
                AccountCategories.TYPE_EXPENSE to "支出",
                AccountCategories.TYPE_INCOME to "收入",
                AccountCategories.TYPE_OTHER to "其他"
            ).forEach { (t, label) ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { switchType(t) }
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (type == t) FontWeight.Bold else FontWeight.Normal,
                        color = if (type == t) MaterialTheme.colorScheme.onBackground else TextSecondary
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (type == t) 20.dp else 0.dp)
                            .background(BluePrimary, RoundedCornerShape(2.dp))
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            TabPill(
                text = if (isToday) "今天" else SimpleDateFormat("M月d日", Locale.CHINA).format(Date(dateTime)),
                onClick = { showDate = true }
            )
            Spacer(Modifier.width(6.dp))
            TabPill(
                text = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(dateTime)),
                onClick = { showTime = true }
            )
        }

        // ── 可滚动区：金额卡 + 分类网格 + 二级分类 ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(6.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "¥",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextField(
                            value = amountText,
                            onValueChange = { v ->
                                val f = v.filter { it.isDigit() || it == '.' }
                                if (f.count { it == '.' } <= 1 && f.length <= 12) amountText = f
                            },
                            placeholder = {
                                Text(
                                    "0.00",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextSecondary.copy(alpha = 0.45f)
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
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
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = "拍照识图",
                            tint = TextSecondary.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(22.dp)
                                .clickable {
                                    Toast.makeText(context, "识图记账将在后续版本支持", Toast.LENGTH_SHORT).show()
                                }
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "相册识图",
                            tint = TextSecondary.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(22.dp)
                                .clickable {
                                    Toast.makeText(context, "识图记账将在后续版本支持", Toast.LENGTH_SHORT).show()
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 一级分类：5 列网格
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    maxItemsInEachRow = 5,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    cats.forEach { cat ->
                        val selected = cat.key == bigCategory
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (bigCategory != cat.key) {
                                        bigCategory = cat.key
                                        subCategory = null
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(if (selected) BluePrimary else Color(0xFFF3F7FF), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconFor(cat.key),
                                    contentDescription = cat.label,
                                    tint = if (selected) Color.White else BluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                cat.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) BluePrimary else TextSecondary,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 二级分类：点大类型后展开
            if (children.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "「${AccountCategories.find(type, bigCategory)?.label ?: ""}」的子类型",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(7.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            children.forEach { child ->
                                val selected = child.key == subCategory
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (selected) BluePrimary else Color.White)
                                        .border(
                                            1.dp,
                                            if (selected) BluePrimary else BlueLight,
                                            RoundedCornerShape(13.dp)
                                        )
                                        .clickable { subCategory = child.key }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        child.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) Color.White else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // ── 底部：再记一笔 / 保存 ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { doSave(true) },
                enabled = canSave,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("再记一笔", style = MaterialTheme.typography.bodyMedium)
            }
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (canSave) listOf(Color(0xFF5A94FF), BluePrimary, BlueDark)
                            else listOf(Color(0xFFC9D7F2), Color(0xFFB7C7E8))
                        )
                    )
                    .clickable(enabled = canSave) { doSave(false) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "保存",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateTime)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val old = Calendar.getInstance().apply { timeInMillis = dateTime }
                        val c = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, old.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, old.get(Calendar.MINUTE))
                        }
                        dateTime = c.timeInMillis
                    }
                    showDate = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("取消") } }
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val cal = Calendar.getInstance().apply { timeInMillis = dateTime }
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
                        timeInMillis = dateTime
                        set(Calendar.HOUR_OF_DAY, state.hour)
                        set(Calendar.MINUTE, state.minute)
                        set(Calendar.SECOND, 0)
                    }
                    dateTime = c.timeInMillis
                    showTime = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("取消") } },
            text = {
                Column { TimePicker(state = state) }
            }
        )
    }
}

/** 顶部日期/时刻胶囊 */
@Composable
private fun TabPill(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
