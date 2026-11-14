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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.data.EntryEntity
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

private const val KEY_H = 48
private const val KEY_GAP = 6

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

/** 金额（分）转输入文本：整元不带小数，否则两位 */
private fun fenToText(fen: Long): String =
    if (fen % 100 == 0L) (fen / 100).toString() else String.format(Locale.CHINA, "%.2f", fen / 100.0)

/**
 * 记一笔。[editingEntry] 非空时为编辑模式，字段全部预填。
 * onClose：关闭/保存后回明细列表。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEntryScreen(
    viewModel: AccountViewModel,
    onClose: () -> Unit,
    editingEntry: EntryEntity? = null
) {
    val context = LocalContext.current
    val init = editingEntry

    var type by remember(init) { mutableStateOf(init?.type ?: AccountCategories.TYPE_EXPENSE) }
    var amountText by remember(init) { mutableStateOf(init?.let { fenToText(it.amountFen) } ?: "") }
    var bigCategory by remember(init) {
        mutableStateOf(init?.category ?: AccountCategories.byType(init?.type ?: AccountCategories.TYPE_EXPENSE).first().key)
    }
    var subCategory by remember(init) { mutableStateOf(init?.subCategory) }
    var note by remember(init) { mutableStateOf(init?.note ?: "") }
    var dateTime by remember(init) { mutableStateOf(init?.dateTime ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    // 编辑进入时金额是预填的：第一次按数字直接覆盖，避免"改不动"
    var replaceOnDigit by remember(init) { mutableStateOf(init != null) }

    fun switchType(t: String) {
        if (t == type) return
        type = t
        bigCategory = AccountCategories.byType(t).first().key
        subCategory = null
        replaceOnDigit = false
    }

    val displayAmount = if (amountText.isEmpty()) "0.00" else amountText
    val cents = ((amountText.toDoubleOrNull() ?: 0.0) * 100).roundToLong()
    val canSave = cents > 0

    fun press(key: String) {
        when (key) {
            "back" -> {
                amountText = amountText.dropLast(1)
                replaceOnDigit = false
            }
            "." -> {
                if (replaceOnDigit) {
                    amountText = "0."
                    replaceOnDigit = false
                } else if (!amountText.contains(".")) {
                    amountText = if (amountText.isEmpty()) "0." else "$amountText."
                }
            }
            else -> {
                if (replaceOnDigit) {
                    amountText = ""
                    replaceOnDigit = false
                }
                val dotIdx = amountText.indexOf(".")
                if (dotIdx >= 0 && amountText.length - dotIdx - 1 >= 2) return
                if (dotIdx < 0 && amountText.length >= 9) return
                amountText = if (amountText == "0") key else amountText + key
            }
        }
    }

    fun doSave(stay: Boolean) {
        if (!canSave) return
        if (init != null) {
            // 编辑：subCategory 只有当大类型确有子分类时才存
            val sub = if (AccountCategories.hasChildren(type, bigCategory)) subCategory else null
            viewModel.updateEntry(
                init.copy(
                    type = type,
                    amountFen = cents,
                    category = bigCategory,
                    subCategory = sub,
                    note = note.trim(),
                    dateTime = dateTime
                )
            )
            viewModel.clearEdit()
            onClose()
        } else {
            val sub = if (AccountCategories.hasChildren(type, bigCategory)) subCategory else null
            viewModel.saveEntry(type, cents, bigCategory, sub, note.trim(), dateTime)
            if (stay) {
                amountText = ""
                note = ""
                subCategory = null
                dateTime = System.currentTimeMillis()
                replaceOnDigit = false
            } else onClose()
        }
    }

    val isToday = remember(dateTime) {
        val c1 = Calendar.getInstance().apply { timeInMillis = dateTime }
        val c2 = Calendar.getInstance()
        c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    val cats = AccountCategories.byType(type)
    val children = AccountCategories.find(type, bigCategory)?.children.orEmpty()
    val listState = rememberLazyListState()

    // 选中项自动滚入可视区（编辑预填时尤其重要）
    LaunchedEffect(type, bigCategory) {
        val idx = cats.indexOfFirst { it.key == bigCategory }
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF6FAFF), Color(0xFFEDF3FF), Color(0xFFE4EEFF))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)) {

            // ── 顶部：关闭 + 类型 + 日期（只到年月日） ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "关闭",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onClose() }
                        .padding(6.dp)
                )
                listOf(
                    AccountCategories.TYPE_EXPENSE to "支出",
                    AccountCategories.TYPE_INCOME to "收入",
                    AccountCategories.TYPE_OTHER to "其他"
                ).forEach { (t, label) ->
                    Column(
                        modifier = Modifier
                            .clickable { switchType(t) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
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
                                .width(if (type == t) 22.dp else 0.dp)
                                .background(BluePrimary, RoundedCornerShape(2.dp))
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                M3Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.9f),
                    shadowElevation = 1.dp
                ) {
                    Text(
                        if (isToday) "今天" else SimpleDateFormat("M月d日", Locale.CHINA).format(Date(dateTime)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // ── 上半区（可滚动，保证子分类永远可见可点） ──
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("¥", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                displayAmount,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (amountText.isEmpty()) TextSecondary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.onBackground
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
                                    .size(24.dp)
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
                                    .size(24.dp)
                                    .clickable {
                                        Toast.makeText(context, "识图记账将在后续版本支持", Toast.LENGTH_SHORT).show()
                                    }
                            )
                            Spacer(Modifier.width(2.dp))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 一级分类
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(cats.size) { i ->
                        val cat = cats[i]
                        val selected = cat.key == bigCategory
                        Column(
                            modifier = Modifier
                                .width(60.dp)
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
                                    .size(42.dp)
                                    .background(if (selected) BluePrimary else Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconFor(cat.key),
                                    contentDescription = cat.label,
                                    tint = if (selected) Color.White else BluePrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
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

                // 二级分类
                if (children.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "选择「${AccountCategories.find(type, bigCategory)?.label ?: ""}」的子类型",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                children.forEach { child ->
                                    val selected = child.key == subCategory
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(if (selected) BluePrimary else Color.White)
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) BluePrimary else BlueLight,
                                                shape = RoundedCornerShape(13.dp)
                                            )
                                            .clickable { subCategory = child.key }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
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
                Spacer(Modifier.height(4.dp))
            }

            // ── 键盘：固定高度，不用 weight，避免无界测量导致卡死 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((KEY_H * 4 + KEY_GAP * 3).dp),
                horizontalArrangement = Arrangement.spacedBy(KEY_GAP.dp)
            ) {
                Column(modifier = Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(KEY_GAP.dp)) {
                    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP.dp)) {
                            row.forEach { k -> KeyButton(k, Modifier.weight(1f)) { press(k) } }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP.dp)) {
                        KeyButton(".", Modifier.weight(1f)) { press(".") }
                        KeyButton("0", Modifier.weight(1f)) { press("0") }
                        KeyButton("再记一笔", Modifier.weight(1f), small = true, enabled = canSave) { doSave(true) }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    KeyButton(null, Modifier.fillMaxWidth()) { press("back") }
                    Spacer(Modifier.height(KEY_GAP.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((KEY_H * 3 + KEY_GAP * 2).dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    if (canSave) listOf(Color(0xFF5A94FF), BluePrimary, BlueDark)
                                    else listOf(Color(0xFFC9D7F2), Color(0xFFB7C7E8))
                                )
                            )
                            .clickable(enabled = canSave) { doSave(false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (init != null) "保存" else "完成", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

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

/** 键帽：白色半透明 + 圆角 + 轻阴影，涟漪按圆角裁剪 */
@Composable
private fun KeyButton(
    label: String?,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    M3Surface(
        onClick = onClick,
        modifier = modifier.height(KEY_H.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = if (enabled) 0.95f else 0.55f),
        shadowElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                label == null -> Icon(Icons.Default.Backspace, contentDescription = "删除", tint = TextSecondary, modifier = Modifier.size(20.dp))
                small -> Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                else -> Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}
