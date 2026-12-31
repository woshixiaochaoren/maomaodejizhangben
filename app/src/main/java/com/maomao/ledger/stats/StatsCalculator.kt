package com.maomao.ledger.stats

import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.model.LedgerSummary
import com.maomao.ledger.util.DateUtils
import java.time.LocalDate

/** 统计维度 */
enum class StatsRange(val label: String) {
    DAY("按天"),
    WEEK("按周"),
    MONTH("按月")
}

/** 单日收支小计，用于趋势图 */
data class DailyBucket(
    val date: LocalDate,
    val income: Double,
    val expense: Double
) {
    val net: Double get() = income - expense
}

/** 支出分类占比：ratio 为占当期总支出的比例，取值 0f..1f */
data class CategorySlice(
    val category: String,
    val amount: Double,
    val ratio: Float
)

/**
 * 一个统计周期的完整结果。
 *
 * @param start 周期起始日（含）
 * @param endInclusive 周期结束日（含）
 * @param daily 周期内每天的小计，按日期升序，无账目的日期也占位（用于趋势图对齐）
 * @param categorySlices 支出分类占比，已按金额倒序
 */
data class PeriodStats(
    val range: StatsRange,
    val start: LocalDate,
    val endInclusive: LocalDate,
    val income: Double,
    val expense: Double,
    val daily: List<DailyBucket>,
    val categorySlices: List<CategorySlice>
) {
    val balance: Double get() = income - expense
}

/**
 * 统计计算器：全部基于账目表实时计算，不保存任何统计结果。
 *
 * 关键规则：
 * - 周以周一为起点
 * - 月按自然月
 * - 结余 = 收入 - 支出（可能为负）
 * - 金额按两位小数展示，计算过程保留原始 double 精度，避免逐笔四舍五入造成累计误差
 */
object StatsCalculator {

    /** 全量汇总（明细页顶部余额卡片） */
    fun summary(entries: List<LedgerEntry>): LedgerSummary {
        var income = 0.0
        var expense = 0.0
        for (entry in entries) {
            if (entry.type == EntryType.INCOME) income += entry.amount else expense += entry.amount
        }
        return LedgerSummary(income = income, expense = expense)
    }

    /** 指定日期的账目（按天统计下方展示） */
    fun entriesOfDate(entries: List<LedgerEntry>, date: LocalDate): List<LedgerEntry> {
        val key = DateUtils.format(date)
        return entries.filter { it.recordDate == key }
    }

    /**
     * 计算锚点日期所在周期的统计结果。
     *
     * @param anchor 锚点日期：按天即当天；按周取该日期所在周；按月取该日期所在月
     */
    fun periodStats(entries: List<LedgerEntry>, range: StatsRange, anchor: LocalDate): PeriodStats {
        val start: LocalDate = when (range) {
            StatsRange.DAY -> anchor
            StatsRange.WEEK -> DateUtils.startOfWeek(anchor)
            StatsRange.MONTH -> DateUtils.startOfMonth(anchor)
        }
        val days: List<LocalDate> = when (range) {
            StatsRange.DAY -> listOf(anchor)
            StatsRange.WEEK -> DateUtils.daysOfWeek(start)
            StatsRange.MONTH -> DateUtils.daysOfMonth(start)
        }
        val end = days.last()
        val startKey = DateUtils.format(start)
        val endKey = DateUtils.format(end)

        // record_date 为 ISO 格式，字符串比较等价于日期比较，可直接用范围过滤
        val inRange = entries.filter { it.recordDate in startKey..endKey }

        val incomeByDate = HashMap<String, Double>()
        val expenseByDate = HashMap<String, Double>()
        val expenseByCategory = LinkedHashMap<String, Double>()
        var incomeTotal = 0.0
        var expenseTotal = 0.0

        for (entry in inRange) {
            if (entry.type == EntryType.INCOME) {
                incomeByDate[entry.recordDate] = (incomeByDate[entry.recordDate] ?: 0.0) + entry.amount
                incomeTotal += entry.amount
            } else {
                expenseByDate[entry.recordDate] = (expenseByDate[entry.recordDate] ?: 0.0) + entry.amount
                expenseByCategory[entry.category] = (expenseByCategory[entry.category] ?: 0.0) + entry.amount
                expenseTotal += entry.amount
            }
        }

        val daily = days.map { date ->
            val key = DateUtils.format(date)
            DailyBucket(
                date = date,
                income = incomeByDate[key] ?: 0.0,
                expense = expenseByDate[key] ?: 0.0
            )
        }

        val slices = expenseByCategory.entries
            .sortedByDescending { it.value }
            .map { (category, amount) ->
                CategorySlice(
                    category = category,
                    amount = amount,
                    // 总支出为 0 时占比无意义，统一记 0f，避免除零
                    ratio = if (expenseTotal > 0.0) (amount / expenseTotal).toFloat() else 0f
                )
            }

        return PeriodStats(
            range = range,
            start = start,
            endInclusive = end,
            income = incomeTotal,
            expense = expenseTotal,
            daily = daily,
            categorySlices = slices
        )
    }
}
