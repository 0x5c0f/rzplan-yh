package com.rzplan.yh.ui.util

import java.util.Locale
import kotlin.math.abs

/**
 * 金额格式化唯一入口。
 *
 * 之前三处各写一套 String.format：有的带千分位、有的不带、有的传 Double 有的传分，
 * 数字一旦对不上很难判断是数据错了还是格式错了。这里统一按「分」出入：
 * - plain   1,234.56 这种不带千分位，用于输入框回显
 * - grouped 1,234.56 带千分位，用于列表与汇总
 * - yuan    带 ¥ 前缀，用于备份校验这类需要明确币种的展示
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

    /** 明细行用的带符号金额 */
    fun signed(fen: Long): String = (if (fen >= 0) "+" else "-") + plain(abs(fen))
}
