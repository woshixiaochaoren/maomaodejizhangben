package com.maomao.ledger.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * 金额格式化工具。
 *
 * 说明：DecimalFormat 非线程安全，这里只允许在主线程（Compose 渲染）调用。
 */
object MoneyFormat {

    private val grouped: DecimalFormat =
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.CHINA))

    /** 展示用金额，带千分位，例如 1234.5 -> "1,234.50" */
    fun format(value: Double): String = grouped.format(value)

    /**
     * 输入框回填用金额：不带千分位、去掉无意义的尾随 0。
     * 例如 12.00 -> "12"，12.50 -> "12.5"，12.55 -> "12.55"。
     */
    fun formatPlain(value: Double): String =
        BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
}
