package com.maomao.ledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.model.LedgerSummary
import com.maomao.ledger.ui.components.EmptyHint
import com.maomao.ledger.ui.components.EntryRow
import com.maomao.ledger.ui.theme.CardPink
import com.maomao.ledger.ui.theme.CardPinkDeep
import com.maomao.ledger.ui.theme.ExpenseGray
import com.maomao.ledger.ui.theme.IncomeGreen
import com.maomao.ledger.ui.theme.TextDark
import com.maomao.ledger.ui.theme.TextGray
import com.maomao.ledger.util.DateUtils
import com.maomao.ledger.util.MoneyFormat

/**
 * 明细页：应用名称 + 总余额 + 累计收入/支出，并按记账日期分组展示账目。
 *
 * @param entries 已按 record_date DESC 排好序的账目列表（由数据库查询保证顺序）
 * @param summary 全量汇总，用于顶部余额卡片
 * @param onEntryClick 点击某条账目，进入编辑页
 */
@Composable
fun DetailScreen(
    entries: List<LedgerEntry>,
    summary: LedgerSummary,
    onEntryClick: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    // 依赖 entries 的顺序做分组，LinkedHashMap 保证分组顺序与列表一致（日期倒序）
    val grouped = remember(entries) { entries.groupBy { it.recordDate } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "summary") {
            BalanceHeader(summary)
        }

        if (entries.isEmpty()) {
            item(key = "empty") {
                EmptyHint("还没有账目记录\n点击底部 ＋ 记录第一笔收支吧")
            }
        }

        grouped.forEach { (dateText, dayEntries) ->
            item(key = "date-$dateText") {
                DateGroupHeader(dateText = dateText, dayEntries = dayEntries)
            }
            items(dayEntries, key = { entry -> "entry-${entry.id}" }) { entry ->
                EntryRow(entry = entry, onClick = { onEntryClick(entry) })
            }
        }
    }
}

/** 顶部余额卡片：应用名称、当前总余额、累计收入与累计支出 */
@Composable
private fun BalanceHeader(summary: LedgerSummary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(CardPinkDeep, CardPink)))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            text = "冒冒的记账本",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(Modifier.height(16.dp))
        Text("当前总余额", style = MaterialTheme.typography.bodySmall, color = TextGray)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "¥${MoneyFormat.format(summary.balance)}",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AmountTile(
                label = "累计收入",
                amount = summary.income,
                color = IncomeGreen,
                modifier = Modifier.weight(1f)
            )
            AmountTile(
                label = "累计支出",
                amount = summary.expense,
                color = ExpenseGray,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AmountTile(
    label: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextGray)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "¥${MoneyFormat.format(amount)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

/**
 * 日期分组头：今天/昨天优先显示中文提示，右侧展示当天收入与支出小计。
 */
@Composable
private fun DateGroupHeader(dateText: String, dayEntries: List<LedgerEntry>) {
    val label = remember(dateText) {
        val date = DateUtils.parseDate(dateText)
        if (date == null) {
            dateText
        } else {
            val today = DateUtils.today()
            val prefix = when (date) {
                today -> "今天 · "
                today.minusDays(1) -> "昨天 · "
                else -> ""
            }
            "$prefix${date.monthValue}月${date.dayOfMonth}日 ${DateUtils.weekdayName(date)}"
        }
    }
    val dayIncome = dayEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amount }
    val dayExpense = dayEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amount }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = TextGray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "收 ¥${MoneyFormat.format(dayIncome)}   支 ¥${MoneyFormat.format(dayExpense)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextGray
        )
    }
}
