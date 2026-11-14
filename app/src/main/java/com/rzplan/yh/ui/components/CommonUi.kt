package com.rzplan.yh.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.TextSecondary

/** 分类 chip / 筛选胶囊的浅色底 */
val ChipLightFill = Color(0xFFF3F7FF)

/** 危险操作（删除）用的红 */
val DangerRed = Color(0xFFE05A5A)

/**
 * 金额输入卡：¥ + 大号金额 + 分割线 + 备注，记一笔与编辑弹窗共用。
 * trailing 用来挂相机/相册这类附加图标。
 */
@Composable
fun AmountInputCard(
    amountText: String,
    onAmountChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    elevation: Dp = 2.dp,
    amountStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("¥", style = amountStyle, fontWeight = FontWeight.Bold)
                TextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 12) onAmountChange(filtered)
                    },
                    placeholder = {
                        Text("0.00", style = amountStyle, color = TextSecondary.copy(alpha = 0.45f))
                    },
                    textStyle = amountStyle.copy(fontWeight = FontWeight.Bold),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = transparentFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = BlueLight, thickness = 1.dp)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = note,
                    onValueChange = onNoteChange,
                    placeholder = { Text("点击添加备注", color = TextSecondary.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = transparentFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke(this)
            }
        }
    }
}

/** 透明底、无下划线的输入框配色 */
@Composable
fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent
)

/**
 * 可选胶囊：分类 chip、子类型 chip、时间范围筛选共用。
 * 先 clip 再 clickable，涟漪不会露出方形底。
 */
@Composable
fun SelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unselectedBg: Color = ChipLightFill,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 6.dp,
    corner: Dp = 12.dp,
    showBorder: Boolean = false
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) BluePrimary else unselectedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color.White else TextSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
