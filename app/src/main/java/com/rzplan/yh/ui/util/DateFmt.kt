package com.rzplan.yh.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全应用统一的日期格式，避免各处 new SimpleDateFormat（既啰嗦又浪费）。
 * Compose UI 是单线程调用，这里做同步保护即可。
 */
object DateFmt {
    private val dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    private val day = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val monthDay = SimpleDateFormat("M月d日", Locale.CHINA)
    private val time = SimpleDateFormat("HH:mm", Locale.CHINA)
    private val yearMonth = SimpleDateFormat("yyyy年M月", Locale.CHINA)

    @Synchronized
    fun dateTime(ms: Long): String = dateTime.format(Date(ms))

    @Synchronized
    fun day(ms: Long): String = day.format(Date(ms))

    @Synchronized
    fun monthDay(ms: Long): String = monthDay.format(Date(ms))

    @Synchronized
    fun time(ms: Long): String = time.format(Date(ms))

    @Synchronized
    fun yearMonth(ms: Long): String = yearMonth.format(Date(ms))
}
