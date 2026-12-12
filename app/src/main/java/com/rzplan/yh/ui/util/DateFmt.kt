package com.rzplan.yh.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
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

/**
 * 区间边界的唯一算法。
 *
 * 「当天 00:00」「本月 1 号 00:00」原来在 ViewModel、日历弹窗、报表里各写一遍 Calendar，
 * 每处都差一点（有的忘了清毫秒），跨夏令时或毫秒没清时会出现「当天多算 1 秒」。
 */
object DateRange {

    fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** 当天 00:00 ~ 次日 00:00 */
    fun today(now: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = startOfDay(now)
        return start to plusDays(start, 1)
    }

    /** 本月 1 号 00:00 ~ 下月 1 号 00:00 */
    fun thisMonth(now: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to cal.timeInMillis
    }

    fun plusDays(ms: Long, days: Int): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        add(Calendar.DAY_OF_MONTH, days)
    }.timeInMillis
}
