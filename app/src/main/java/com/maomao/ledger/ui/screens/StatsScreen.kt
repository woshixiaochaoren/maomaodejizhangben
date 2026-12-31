package com.maomao.ledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maomao.ledger.model.Categories
import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.stats.CategorySlice
import com.maomao.ledger.stats.DailyBucket
import com.maomao.ledger.stats.PeriodStats
import com.maomao.ledger.stats.StatsCalculator
import com.maomao.ledger.stats.StatsRange
import com.maomao.ledger.ui.components.CategoryBadge
import com.maomao.ledger.ui.components.EmptyHint
import com.maomao.ledger.ui.components.EntryRow
import com.maomao.ledger.ui.components.MetricRow
import com.maomao.ledger.ui.components.SectionCard
import com.maomao.ledger.ui.theme.CardPinkDeep
import com.maomao.ledger.ui.theme.ExpenseGray
import com.maomao.ledger.ui.theme.IncomeGreen
import com.maomao.ledger.ui.theme.TextDark
import com.maomao.ledger.ui.theme.TextGray
import com.maomao.ledger.util.DateUtils
import com.maomao.ledger.util.MoneyFormat
import java.time.LocalDate
import kotlin.math.max

/** 趋势图柱状区域高度 */
private val ChartBarAreaHeight = 96.dp

/**
 * 统计页：支持按天、按周、按月切换，并支持上一/下一周期跳转。
 *
 * 说明：
 * - 统计结果全部由 [StatsCalculator] 基于账目列表实时计算，不读取任何缓存值
 * - 按天只展示当日汇总与当日账目；按周/按月额外展示趋势图与支出分类占比
 */
@Composable
fun StatsScreen(
    entries: List<LedgerEntry>,
    onEntryClick: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    // 统计维度与锚点日期都需要在旋转屏幕后保留
    var rangeName by rememberSaveable { mutableStateOf(StatsRange.WEEK.name) }
    var anchorEpochDay by rememberSaveable { mutableStateOf(DateUtils.today().toEpochDay()) }

    val range = StatsRange.valueOf(rangeName)
    val anchor = LocalDate.ofEpochDay(anchorEpochDay)
    val stats = remember(entries, range, anchor) { StatsCalculator.periodStats(entries, range, anchor) }
    val dayEntries = remember(entries, range, anchor) {
        if (range == StatsRange.DAY) StatsCalculator.entriesOfDate(entries, anchor) else emptyList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Text(
                text = "账目统计",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }
        item(key = "range") {
            RangeSelector(selected = range, onSelect = { rangeName = it.name })
        }
        item(key = "period") {
            PeriodSelector(
                label = periodLabel(range, anchor),
                onShift = { delta ->
                    anchorEpochDay = when (range) {
                        StatsRange.DAY -> anchor.plusDays(delta)
                        StatsRange.WEEK -> anchor.plusWeeks(delta)
                        StatsRange.MONTH -> anchor.plusMonths(delta)
                    }.toEpochDay()
                }
            )
        }
        item(key = "summary") {
            SummaryCard(stats)
        }

        if (range == StatsRange.DAY) {
            item(key = "day-title") {
                Text(
                    text = "当日账目",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            if (dayEntries.isEmpty()) {
                item(key = "day-empty") { EmptyHint("这一天还没有账目") }
            } else {
                items(dayEntries, key = { "stat-entry-${it.id}" }) { entry ->
                    EntryRow(entry = entry, onClick = { onEntryClick(entry) })
                }
            }
        } else {
            item(key = "trend") {
                SectionCard(title = "收支趋势") {
                    ChartLegend()
                    Spacer(Modifier.height(10.dp))
                    val hasData = stats.income > 0.0 || stats.expense > 0.0
                    if (hasData) {
                        TrendChart(
                            buckets = stats.daily,
                            labelOf = { date -> trendLabel(range, date) }
                        )
                    } else {
                        EmptyHint("当前周期还没有账目")
                    }
                }
            }
            item(key = "category") {
                SectionCard(title = "支出分类") {
                    if (stats.categorySlices.isEmpty()) {
                        EmptyHint("当前周期还没有支出")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            stats.categorySlices.forEach { slice ->
                                CategorySliceRow(slice)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 按天/按周/按月 切换控件 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeSelector(selected: StatsRange, onSelect: (StatsRange) -> Unit) {
    val options = StatsRange.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = CardPinkDeep,
                    activeContentColor = TextDark,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = TextGray
                )
            ) {
                Text(text = option.label, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** 周期切换：左右箭头 + 周期标题 */
@Composable
private fun PeriodSelector(label: String, onShift: (Long) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onShift(-1L) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "上一周期",
                tint = TextDark
            )
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )
        IconButton(onClick = { onShift(1L) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "下一周期",
                tint = TextDark
            )
        }
    }
}

/** 周期汇总卡片：总收入、总支出、净结余 */
@Composable
private fun SummaryCard(stats: PeriodStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardPinkDeep)
            .padding(16.dp)
    ) {
        Text(
            text = "净结余",
            style = MaterialTheme.typography.labelMedium,
            color = TextGray
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "¥${MoneyFormat.format(stats.balance)}",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(Modifier.height(14.dp))
        MetricRow(
            metrics = listOf(
                Triple("总收入", "¥${MoneyFormat.format(stats.income)}", IncomeGreen),
                Triple("总支出", "¥${MoneyFormat.format(stats.expense)}", ExpenseGray),
                Triple("结余", "¥${MoneyFormat.format(stats.balance)}", TextDark)
            )
        )
    }
}

/** 趋势图图例 */
@Composable
private fun ChartLegend() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendDot(IncomeGreen)
        Spacer(Modifier.width(4.dp))
        Text("收入", style = MaterialTheme.typography.labelSmall, color = TextGray)
        Spacer(Modifier.width(12.dp))
        LegendDot(ExpenseGray)
        Spacer(Modifier.width(4.dp))
        Text("支出", style = MaterialTheme.typography.labelSmall, color = TextGray)
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * 轻量趋势图：用 Compose 布局直接画双色柱状图，不引入第三方图表库。
 *
 * @param buckets 周期内每天的小计（日期升序，无账目的日期为 0）
 * @param labelOf 生成横轴标签，空字符串表示该天不显示标签（避免 31 天时文字重叠）
 */
@Composable
private fun TrendChart(
    buckets: List<DailyBucket>,
    labelOf: (LocalDate) -> String
) {
    // 所有柱子的高度按同一基准缩放；全为 0 时用 1.0 兜底避免除零
    val maxValue = max(buckets.maxOfOrNull { max(it.income, it.expense) } ?: 0.0, 1.0)

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartBarAreaHeight + 18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { bucket ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        modifier = Modifier
                            .height(ChartBarAreaHeight)
                            .fillMaxWidth(0.72f),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Bar(
                            modifier = Modifier.weight(1f),
                            height = barHeight(bucket.income, maxValue),
                            color = IncomeGreen
                        )
                        Bar(
                            modifier = Modifier.weight(1f),
                            height = barHeight(bucket.expense, maxValue),
                            color = ExpenseGray.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = labelOf(bucket.date),
                        fontSize = 10.sp,
                        color = TextGray,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 单根柱子。宽度由父 Row 的 weight 决定，高度由金额占比决定，
 * 这样按周展示时柱子更饱满，按月展示时也能自适应屏幕宽度。
 */
@Composable
private fun Bar(modifier: Modifier = Modifier, height: Dp, color: Color) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

/**
 * 单根柱子的高度。
 * 边界：金额为 0 时高度为 0（不绘制）；金额大于 0 时至少 2dp，保证肉眼可见。
 */
private fun barHeight(value: Double, maxValue: Double): Dp {
    if (value <= 0.0) return 0.dp
    return (ChartBarAreaHeight * (value / maxValue).toFloat()).coerceAtLeast(2.dp)
}

/** 周期标题文案 */
private fun periodLabel(range: StatsRange, anchor: LocalDate): String = when (range) {
    StatsRange.DAY -> "${anchor.year}年${anchor.monthValue}月${anchor.dayOfMonth}日 ${DateUtils.weekdayName(anchor)}"
    StatsRange.WEEK -> {
        val start = DateUtils.startOfWeek(anchor)
        val end = start.plusDays(6)
        "${start.monthValue}月${start.dayOfMonth}日 - ${end.monthValue}月${end.dayOfMonth}日"
    }
    StatsRange.MONTH -> "${anchor.year}年${anchor.monthValue}月"
}

/**
 * 趋势图横轴标签：
 * - 按周：周一 ~ 周日
 * - 按月：只标注 1 号与每隔 5 天的日期，避免文字重叠
 */
private fun trendLabel(range: StatsRange, date: LocalDate): String = when (range) {
    StatsRange.WEEK -> listOf("一", "二", "三", "四", "五", "六", "日")[date.dayOfWeek.value - 1]
    StatsRange.MONTH -> if (date.dayOfMonth == 1 || date.dayOfMonth % 5 == 0) "${date.dayOfMonth}" else ""
    StatsRange.DAY -> DateUtils.displayDate(date)
}

/** 支出分类占比行：图标 + 名称 + 金额 + 百分比进度条 */
@Composable
private fun CategorySliceRow(slice: CategorySlice) {
    val category = Categories.find(EntryType.EXPENSE, slice.category)
    Row(verticalAlignment = Alignment.CenterVertically) {
        CategoryBadge(category = category, size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = slice.category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDark,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "¥${MoneyFormat.format(slice.amount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextDark
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(slice.ratio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextGray,
                    modifier = Modifier.width(34.dp),
                    textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.8f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(slice.ratio.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(category.colorArgb))
                )
            }
        }
    }
}
