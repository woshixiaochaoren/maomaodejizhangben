package com.maomao.ledger.model

/**
 * 账目分类字典。
 *
 * 分类名称即数据库 category 字段的存储值，图标（emoji）与配色集中在此维护，
 * 避免在界面代码中散落魔法字符串与魔法色值；后续新增自定义分类只需扩展下面的列表。
 *
 * @param name 分类名称，落库值
 * @param emoji 圆形图标中展示的字符（使用系统彩色 emoji，无需额外图片资源）
 * @param colorArgb 分类主题色（ARGB），界面中以低透明度作为圆形底色
 */
data class LedgerCategory(
    val name: String,
    val emoji: String,
    val colorArgb: Long
)

object Categories {

    /** 支出分类（顺序与产品文档一致） */
    val expenses: List<LedgerCategory> = listOf(
        LedgerCategory("餐饮", "🍚", 0xFFF6B0A0),
        LedgerCategory("购物", "🛒", 0xFFF5C6A5),
        LedgerCategory("水果", "🍎", 0xFFF3D48A),
        LedgerCategory("交通", "🚌", 0xFFA9C9F7),
        LedgerCategory("服饰", "👕", 0xFFD9B8F0),
        LedgerCategory("通讯", "📱", 0xFF9FD8D2),
        LedgerCategory("住房", "🏠", 0xFFBFCCAA),
        LedgerCategory("娱乐", "🎮", 0xFFF0A9C8),
        LedgerCategory("医疗", "💊", 0xFFA8D8B0),
        LedgerCategory("其他", "📦", 0xFFC9C9C9)
    )

    /** 收入分类 */
    val incomes: List<LedgerCategory> = listOf(
        LedgerCategory("工资", "💰", 0xFF8FD1A9),
        LedgerCategory("奖金", "🎁", 0xFFF0C36D),
        LedgerCategory("兼职", "💼", 0xFFA9C9F7),
        LedgerCategory("理财收入", "📈", 0xFF9FD8D2),
        LedgerCategory("报销", "🧾", 0xFFC7B8E8),
        LedgerCategory("其他收入", "✨", 0xFFB8C9A8)
    )

    /** 未知分类的兜底样式，保证任何脏数据都能正常渲染 */
    private val fallback = LedgerCategory("其他", "📦", 0xFFC9C9C9)

    /** 取某一记账类型下的全部可选分类 */
    fun of(type: EntryType): List<LedgerCategory> = when (type) {
        EntryType.EXPENSE -> expenses
        EntryType.INCOME -> incomes
    }

    /** 按类型 + 名称查分类样式，查不到时返回兜底样式而不是抛异常 */
    fun find(type: EntryType, name: String): LedgerCategory =
        of(type).firstOrNull { it.name == name } ?: fallback

    /** 某类型的默认分类（新增账目时的初始选中项） */
    fun defaultOf(type: EntryType): LedgerCategory = of(type).first()
}
