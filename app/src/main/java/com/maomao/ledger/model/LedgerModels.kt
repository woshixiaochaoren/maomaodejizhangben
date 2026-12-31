package com.maomao.ledger.model

/**
 * 记账类型。
 *
 * 数据库中 type 列直接存储中文取值（[dbValue]），与产品/数据库设计文档保持一致；
 * 界面展示文案使用 [label]，两者当前相同，分开定义便于后续做多语言或改名而不影响历史数据。
 */
enum class EntryType(val dbValue: String, val label: String) {
    EXPENSE("支出", "支出"),
    INCOME("收入", "收入");

    companion object {
        /**
         * 由数据库取值还原类型。
         * 边界情况：历史脏数据或空值统一按「支出」处理，避免列表因解析失败而无法展示。
         */
        fun fromDbValue(value: String?): EntryType =
            entries.firstOrNull { value != null && it.dbValue == value } ?: EXPENSE
    }
}

/**
 * 一条账目记录，对应 ledger_entries 表。
 *
 * @param id 自增主键，0 表示尚未入库（新增场景）
 * @param recordDate 记账日期，格式 yyyy-MM-dd（ISO 格式可直接按字符串比较先后）
 * @param amount 金额，始终为正数，收支方向由 [type] 决定
 * @param createdAt 创建时间，格式 yyyy-MM-dd HH:mm:ss，修改时保持不变
 * @param updatedAt 更新时间，格式 yyyy-MM-dd HH:mm:ss
 */
data class LedgerEntry(
    val id: Long = 0L,
    val type: EntryType,
    val recordDate: String,
    val category: String,
    val amount: Double,
    val memo: String = "",
    val createdAt: String,
    val updatedAt: String
)

/**
 * 一条笔记，对应 notes 表。
 *
 * 标题与正文都允许为空，但业务上要求二者不能同时为空（见笔记编辑页校验）。
 */
data class Note(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val createdAt: String,
    val updatedAt: String
)

/**
 * 全量汇总结果（明细页顶部展示）。
 * 余额不落库，任何时刻都由收入合计减支出合计实时计算得出。
 */
data class LedgerSummary(
    val income: Double,
    val expense: Double
) {
    val balance: Double get() = income - expense
}
