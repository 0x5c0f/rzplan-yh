package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backspace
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
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.theme.BlueDark
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntryScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    onSavedStay: () -> Unit
) {
    var type by remember { mutableStateOf(AccountCategories.TYPE_EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AccountCategories.expense.first().key) }
    var note by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    // 切换 type 时重置分类为该类型第一个
    fun switchType(t: String) {
        type = t
        selectedCategory = AccountCategories.byType(t).first().key
    }

    val displayAmount = if (amountText.isEmpty()) "0.00" else amountText
    val cents = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong()
    val canSave = cents > 0

    fun press(key: String) {
        when (key) {
            "back" -> if (amountText.isNotEmpty()) amountText = amountText.dropLast(1)
            "." -> if (!amountText.contains(".")) amountText = if (amountText.isEmpty()) "0." else "$amountText."
            else -> {
                if (amountText.contains(".")) {
                    val decimals = amountText.substringAfter(".")
                    if (decimals.length >= 2) return
                }
                amountText = if (amountText == "0") key else amountText + key
            }
        }
    }

    fun save(stay: Boolean) {
        if (!canSave) return
        viewModel.saveEntry(type, cents, selectedCategory, note.trim(), dateTime)
        if (stay) {
            amountText = ""
            note = ""
            dateTime = System.currentTimeMillis()
            onSavedStay()
        } else onBack()
    }

    val df = SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA)
    val isToday = remember(dateTime) {
        val c1 = Calendar.getInstance().apply { timeInMillis = dateTime }
        val c2 = Calendar.getInstance()
        c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
            // 支出 / 收入 / 其他
            TabRow(selectedTabIndex = when (type) {
                AccountCategories.TYPE_EXPENSE -> 0
                AccountCategories.TYPE_INCOME -> 1
                else -> 2
            }, containerColor = Surface) {
                listOf(
                    AccountCategories.TYPE_EXPENSE to "支出",
                    AccountCategories.TYPE_INCOME to "收入",
                    AccountCategories.TYPE_OTHER to "其他"
                ).forEachIndexed { i, (t, label) ->
                    Tab(
                        selected = type == t,
                        onClick = { switchType(t) },
                        text = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 金额 + 当前分类
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        AccountCategories.labelOf(type, selectedCategory),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BluePrimary
                    )
                    Text(
                        "¥ $displayAmount",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    if (isToday) "今天 ${SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(dateTime))}"
                    else df.format(Date(dateTime)),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(8.dp))

            // 分类网格
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(AccountCategories.byType(type)) { cat ->
                    val selected = cat.key == selectedCategory
                    Column(
                        modifier = Modifier
                            .clickable { selectedCategory = cat.key }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (selected) BluePrimary else BlueLight,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                iconFor(cat.key),
                                contentDescription = cat.label,
                                tint = if (selected) Color.White else BluePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            cat.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) BluePrimary else TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 备注
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            // 键盘区（Material You 质感面板）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFEDF3FF), Color(0xFFF9FBFF))
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { k ->
                                    KeyButton(k, Modifier.weight(1f)) { press(k) }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyButton(".", Modifier.weight(1f)) { press(".") }
                            KeyButton("0", Modifier.weight(1f)) { press("0") }
                            KeyButton(null, Modifier.weight(1f)) { press("back") }
                        }
                    }
                    // 右侧列：日期 + 完成
                    Column(modifier = Modifier.width(82.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        M3Surface(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.95f),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("日期", color = BluePrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (isToday) "今天" else SimpleDateFormat("M/d", Locale.CHINA).format(Date(dateTime)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(154.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        if (canSave) listOf(Color(0xFF4D8CFF), BluePrimary, BlueDark)
                                        else listOf(Color(0xFFC3D3F0), Color(0xFFB0C2E6))
                                    )
                                )
                                .clickable(enabled = canSave) { save(stay = false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "完成",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { save(stay = true) }, enabled = canSave) { Text("再记一笔") }
            }
            Spacer(Modifier.height(4.dp))
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateTime)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val c = Calendar.getInstance()
                        val old = Calendar.getInstance().apply { timeInMillis = dateTime }
                        c.timeInMillis = millis
                        c.set(Calendar.HOUR_OF_DAY, old.get(Calendar.HOUR_OF_DAY))
                        c.set(Calendar.MINUTE, old.get(Calendar.MINUTE))
                        dateTime = c.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** 键盘按键：M3 Surface(onClick) 保证涟漪按圆角裁剪，白色半透明 + 轻阴影形成浮起质感 */
@Composable
private fun KeyButton(label: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    M3Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.95f),
        shadowElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (label == null) {
                Icon(Icons.Default.Backspace, contentDescription = "删除", tint = TextSecondary)
            } else {
                Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}
