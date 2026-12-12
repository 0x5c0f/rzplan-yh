package com.rzplan.yh.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * 全局设置相关的视觉基元（色板 / 卡片 / 行 / 开关 / 按钮 / 弹窗）。
 *
 * 数值与已验收的 HTML 原型严格对应，改这里就能同步所有设置类页面。
 * 只服务跨模块的设置与工作台，不替换天气/记账模块自己的视觉体系。
 */
object Hb {
    val Blue = Color(0xFF2F6EFF)
    val BlueDark = Color(0xFF1B4ED8)
    val BlueLight = Color(0xFFEAF1FF)
    val Bg = Color(0xFFF2F4F9)
    val Text = Color(0xFF101828)
    val Sub = Color(0xFF8A94A6)
    val Line = Color(0xFFEDF0F6)
    val Green = Color(0xFF12A05C)
    val Red = Color(0xFFE4572E)
    val Warn = Color(0xFFD98324)
    val Ring = Color(0xFFC9D8FF)
    val Grip = Color(0xFFC6CEDD)
    val Chevron = Color(0xFFC6CEDD)
    val Faint = Color(0xFFB4BCCB)
    val Press = Color(0xFFF7F9FE)
    val FieldBg = Color(0xFFF4F6FB)
}

/* ---------------- 导航栏 ---------------- */

@Composable
fun HbNavBar(
    title: String,
    onBack: () -> Unit,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = Hb.Text,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Hb.Text,
            modifier = Modifier.padding(start = 4.dp)
        )
        if (actionText != null) {
            Spacer(Modifier.weight(1f))
            Text(
                actionText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Hb.Blue,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAction?.invoke() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

/* ---------------- 分组标题 ---------------- */

@Composable
fun HbGroup(text: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 30.dp, end = 26.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, fontSize = 12.sp, color = Hb.Sub)
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            Text(trailing, fontSize = 11.5.sp, color = Hb.Sub)
        }
    }
}

/* ---------------- 卡片 ---------------- */

@Composable
fun HbCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/* ---------------- 列表行 ---------------- */

@Composable
fun HbRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    valueBold: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    iconDim: Boolean = false,
    showChevron: Boolean = false,
    divider: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    if (divider) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp)
                .height(1.dp)
                .background(Hb.Line)
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) leading()
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .alpha(if (iconDim) 0.4f else 1f)
                    .background(Hb.BlueLight, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) { icon() }
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f).alpha(if (iconDim) 0.5f else 1f)
        ) {
            Text(
                title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Hb.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    fontSize = 11.5.sp,
                    color = Hb.Sub,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (value != null) {
            Text(
                value,
                fontSize = 13.sp,
                color = valueColor ?: Hb.Sub,
                fontWeight = if (valueBold) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1
            )
        }
        if (trailing != null) trailing()
        if (showChevron) {
            ChevronMark(modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** 原型里的细箭头：两条 1.4dp 线画的 45° 折角，不是图标 */
@Composable
fun ChevronMark(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(7.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.4.dp.toPx()
        drawLine(
            color = Hb.Chevron,
            start = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
            end = androidx.compose.ui.geometry.Offset(w - stroke / 2, h / 2),
            strokeWidth = stroke
        )
        drawLine(
            color = Hb.Chevron,
            start = androidx.compose.ui.geometry.Offset(w - stroke / 2, h / 2),
            end = androidx.compose.ui.geometry.Offset(stroke / 2, h - stroke / 2),
            strokeWidth = stroke
        )
    }
}

/* ---------------- 开关 ---------------- */

@Composable
fun HbSwitch(
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val knob by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = tween(180),
        label = "knob"
    )
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 26.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(99.dp))
            .background(if (checked) Hb.Blue else Color(0xFFDDE3EE))
            .then(if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier)
    ) {
        Box(
            modifier = Modifier
                .offset(x = knob, y = 3.dp)
                .size(20.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/* ---------------- 按钮 ---------------- */

enum class HbButtonStyle { Primary, Ghost, Danger }

@Composable
fun HbButton(
    text: String,
    style: HbButtonStyle = HbButtonStyle.Primary,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    corner: Dp = 16.dp,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(corner)
    val base = when (style) {
        HbButtonStyle.Primary -> Modifier
            .shadow(10.dp, shape, spotColor = Hb.Blue.copy(alpha = 0.45f), ambientColor = Hb.Blue.copy(alpha = 0.3f))
            .background(Hb.Blue, shape)
        HbButtonStyle.Ghost -> Modifier
            .background(Color.White, shape)
            .border(1.5.dp, Color(0xFFD6E2FF), shape)
        HbButtonStyle.Danger -> Modifier.background(Color(0xFFFDEEEA), shape)
    }
    val textColor = when (style) {
        HbButtonStyle.Primary -> Color.White
        HbButtonStyle.Ghost -> Hb.Blue
        HbButtonStyle.Danger -> Hb.Red
    }
    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.5f)
            .then(base)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
    }
}

/* ---------------- 说明文字 ---------------- */

@Composable
fun HbTip(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text,
        fontSize = 11.5.sp,
        color = Hb.Sub,
        lineHeight = 19.sp,
        textAlign = align,
        modifier = modifier.padding(horizontal = 26.dp, vertical = 10.dp)
    )
}

/* ---------------- 输入框 ---------------- */

@Composable
fun HbField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text
) {
    var focused by remember { mutableStateOf(false) }
    val floated = focused || value.isNotEmpty()
    val labelSize by animateFloatAsState(if (floated) 10.5f else 13f, tween(140), label = "labelSize")
    val labelTop by animateDpAsState(if (floated) 7.dp else 19.dp, tween(140), label = "labelTop")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Hb.FieldBg)
            .border(
                width = 1.dp,
                color = if (focused) Hb.Blue.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(13.dp)
            )
            .onFocusChanged { focused = it.isFocused }
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = Hb.Text),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Hb.Blue),
            visualTransformation = if (isPassword) {
                androidx.compose.ui.text.input.PasswordVisualTransformation()
            } else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 7.dp)
        )
        Text(
            label,
            fontSize = labelSize.sp,
            color = if (focused) Hb.Blue else Hb.Sub,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp).offset(y = labelTop)
        )
    }
}

/* ---------------- 弹窗 ---------------- */

@Composable
fun HbDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.widthIn(min = 280.dp, max = 302.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), content = content)
        }
    }
}

@Composable
fun HbDialogTitle(title: String) {
    Text(
        title,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Bold,
        color = Hb.Text,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun HbDialogHint(text: String) {
    Text(
        text,
        fontSize = 11.5.sp,
        color = Hb.Sub,
        lineHeight = 18.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp)
    )
}

@Composable
fun HbDialogActions(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = { content() }
    )
}

/**
 * 单选底部弹层：标题 + 一句说明 + 一列 52dp 选项（左侧文字、右侧单选圆点），底部整宽「取消」。
 *
 * 取 Material 的 modal bottom sheet：四个以上选项、且需要一句解释时，它比居中弹窗更容易点到，
 * 也不会像「一行一块灰底」那样满屏四种底色。抽屉把手用 36x4 灰条，面板圆角 26。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbPickSheet(
    title: String,
    hint: String?,
    options: List<String>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        scrimColor = Color(0x610A101E),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(Color(0xFFDCE2EE), CircleShape)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp)) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Hb.Text,
                modifier = Modifier.padding(horizontal = 22.dp)
            )
            if (hint != null) {
                Text(
                    hint,
                    fontSize = 11.5.sp,
                    color = Hb.Sub,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 10.dp)
                )
            }

            options.forEachIndexed { index, label ->
                val isOn = index == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { onPick(index) }
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        fontSize = 14.5.sp,
                        fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Normal,
                        color = Hb.Text,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .border(2.dp, if (isOn) Hb.Blue else Color(0xFFCBD5E5), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isOn) {
                            Box(modifier = Modifier.size(10.dp).background(Hb.Blue, CircleShape))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Hb.FieldBg)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text("取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Hb.Text)
            }
        }
    }
}
