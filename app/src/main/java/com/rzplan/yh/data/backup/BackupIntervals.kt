package com.rzplan.yh.data.backup

/**
 * 自动备份的间隔选项。
 *
 * 单点定义：设置页、调度器、闹钟接收器都从这里取，避免出现「UI 给 48、调度器只认 24」这种错位
 * （老版本确实存过 48，读到不认识的値一律回落默认）。
 */
object BackupIntervals {

    val CHOICES = intArrayOf(6, 12, 24, 168)

    const val DEFAULT_HOURS = 12

    fun sanitize(raw: Int?): Int = if (raw != null && CHOICES.contains(raw)) raw else DEFAULT_HOURS

    /** 6 → 每 6 小时；24 → 每天；168 → 每 7 天 */
    fun label(hours: Int): String = when {
        hours == 24 -> "每天"
        hours % 24 == 0 -> "每 ${hours / 24} 天"
        else -> "每 $hours 小时"
    }

    fun millis(hours: Int): Long = sanitize(hours) * 60L * 60L * 1000L
}