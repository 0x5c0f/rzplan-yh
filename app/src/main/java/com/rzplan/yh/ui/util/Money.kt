package com.rzplan.yh.ui.util

import java.util.Locale
import kotlin.math.abs

/**
 * 金额格式化唯一入口。
 *
 * 之前三处各写一套 String.format：有的带千分位、有的不带、有的传 Double 有的传分，
 * 数字一旦对不上很难判断是数据错了还是格式错了。这里统一按「分」出入：
 * - plain    1234.56 不带千分位，用于汇总与单行文本
 * - grouped  1,234.56 带千分位，用于列表与报表
 * - yuan     -¥1,234.56 带币种，用于备份校验这类需要明确单位的展示
 * - editable 整元不带小数（12），有零头才补两位（12.34），只给输入框回显用
 */
object Money {

    fun plain(fen: Long): String = String.format(Locale.CHINA, "%.2f", fen / 100.0)

    fun plain(value: Double): String = String.format(Locale.CHINA, "%.2f", value)

    fun grouped(fen: Long): String = String.format(Locale.CHINA, "%,.2f", fen / 100.0)

    fun grouped(value: Double): String = String.format(Locale.CHINA, "%,.2f", value)

    fun yuan(fen: Long): String {
        val sign = if (fen < 0) "-" else ""
        return sign + "¥" + String.format(Locale.CHINA, "%,.2f", abs(fen) / 100.0)
    }

    /**
     * 输入框回显：整元不写 ".00"，避免用户点进编辑框看到「12.00」以为格式被改过。
     * 只用于可编辑文本框，展示场景一律走 grouped / yuan。
     */
    fun editable(fen: Long): String =
        if (fen % 100 == 0L) (fen / 100).toString() else plain(fen)
}
