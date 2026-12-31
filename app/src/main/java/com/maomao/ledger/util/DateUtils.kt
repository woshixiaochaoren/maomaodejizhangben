package com.maomao.ledger.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * 日期与时间格式化工具。
 *
 * 统一约定：
 * - 日期落库格式 `yyyy-MM-dd`（ISO 格式，可直接做字符串先后比较）
 * - 时间戳落库格式 `yyyy-MM-dd HH:mm:ss`
 * - 展示格式单独处理，不参与存储，避免展示文案变化影响历史数据
 */
object DateUtils {

    const val DATE_PATTERN = "yyyy-MM-dd"
    const val DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss"

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(DATE_PATTERN, Locale.CHINA)
    private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN, Locale.CHINA)
    private val displayDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日 HH:mm", Locale.CHINA)

    private val weekdayNames = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun today(): LocalDate = LocalDate.now()

    fun format(date: LocalDate): String = date.format(dateFormatter)

    /** 解析 ISO 日期，解析失败返回 null（用于兼容非预期的手工改动数据） */
    fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text, dateFormatter) }.getOrNull()

    fun nowTimestamp(): String = LocalDateTime.now().format(dateTimeFormatter)

    fun weekdayName(date: LocalDate): String = weekdayNames[date.dayOfWeek.value - 1]

    /** 展示用「12月31日」 */
    fun displayDate(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    /** 展示用「12月31日 09:30」，入参为落库时间戳；解析失败时原样返回 */
    fun displayDateTime(timestamp: String): String =
        runCatching { LocalDateTime.parse(timestamp, dateTimeFormatter).format(displayDateTimeFormatter) }
            .getOrDefault(timestamp)

    /** 本周起始日（周一），符合产品「以周一作为每周起始日期」的约定 */
    fun startOfWeek(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun startOfMonth(date: LocalDate): LocalDate = date.withDayOfMonth(1)

    /** 从周一起的 7 天 */
    fun daysOfWeek(weekStart: LocalDate): List<LocalDate> = (0L..6L).map(weekStart::plusDays)

    /** 从月初起的当月所有天 */
    fun daysOfMonth(monthStart: LocalDate): List<LocalDate> =
        (0L until monthStart.lengthOfMonth()).map(monthStart::plusDays)
}
