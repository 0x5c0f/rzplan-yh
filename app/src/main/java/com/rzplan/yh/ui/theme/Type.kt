package com.rzplan.yh.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp, color = TextSecondary),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp)
)

/** 关爱版：按系数全局放大字体。scale<=1 原样返回；后续新增界面沿用同一 Typography，自动跟随。 */
fun scaledTypography(scale: Float): Typography {
    if (scale <= 1f) return Typography
    fun s(ts: TextStyle) = ts.copy(fontSize = ts.fontSize * scale)
    return Typography(
        displayLarge = s(Typography.displayLarge),
        displayMedium = s(Typography.displayMedium),
        displaySmall = s(Typography.displaySmall),
        headlineLarge = s(Typography.headlineLarge),
        headlineMedium = s(Typography.headlineMedium),
        headlineSmall = s(Typography.headlineSmall),
        titleLarge = s(Typography.titleLarge),
        titleMedium = s(Typography.titleMedium),
        titleSmall = s(Typography.titleSmall),
        bodyLarge = s(Typography.bodyLarge),
        bodyMedium = s(Typography.bodyMedium),
        bodySmall = s(Typography.bodySmall),
        labelLarge = s(Typography.labelLarge),
        labelMedium = s(Typography.labelMedium),
        labelSmall = s(Typography.labelSmall)
    )
}
