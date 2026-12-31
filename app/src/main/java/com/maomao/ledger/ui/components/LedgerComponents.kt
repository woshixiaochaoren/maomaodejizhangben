package com.maomao.ledger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maomao.ledger.model.Categories
import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerCategory
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.ui.theme.CardPink
import com.maomao.ledger.ui.theme.ExpenseGray
import com.maomao.ledger.ui.theme.IncomeGreen
import com.maomao.ledger.ui.theme.TextDark
import com.maomao.ledger.ui.theme.TextGray
import com.maomao.ledger.util.MoneyFormat

/**
 * 分类圆形图标：彩色圆底 + emoji。
 *
 * @param alpha 圆底透明度，选中态可传更高值以突出显示
 */
@Composable
fun CategoryBadge(
    category: LedgerCategory,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    alpha: Float = 0.35f
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(category.colorArgb).copy(alpha = alpha)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = category.emoji, fontSize = (size.value * 0.46f).sp)
    }
}

/** 账目金额文案：收入带 +，支出带 - */
fun entryAmountLabel(entry: LedgerEntry): String {
    val sign = if (entry.type == EntryType.INCOME) "+" else "-"
    return "$sign¥${MoneyFormat.format(entry.amount)}"
}

/**
 * 单条账目行：左侧分类圆形图标，中间用途与备注，右侧金额。
 * 整行可点击，点击进入编辑页（编辑页内可删除）。
 */
@Composable
fun EntryRow(
    entry: LedgerEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = Categories.find(entry.type, entry.category)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardPink
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(category = category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.category,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = TextDark
                )
                if (entry.memo.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.memo,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = entryAmountLabel(entry),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (entry.type == EntryType.INCOME) IncomeGreen else ExpenseGray
            )
        }
    }
}

/** 空状态提示文案 */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = TextGray,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/** 统一的浅粉色内容卡片，带标题 */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CardPink)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** 横向的三个数字指标（收入/支出/结余），统计页与明细页共用 */
@Composable
fun MetricRow(
    metrics: List<Triple<String, String, Color>>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        metrics.forEach { (label, value, color) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.68f))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextGray)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}
