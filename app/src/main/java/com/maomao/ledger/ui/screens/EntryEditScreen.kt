package com.maomao.ledger.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maomao.ledger.model.Categories
import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerCategory
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.ui.theme.CardPinkDeep
import com.maomao.ledger.ui.theme.CreamBackground
import com.maomao.ledger.ui.theme.DividerPink
import com.maomao.ledger.ui.theme.PinkPrimary
import com.maomao.ledger.ui.theme.PinkPrimaryDark
import com.maomao.ledger.ui.theme.TextDark
import com.maomao.ledger.ui.theme.TextGray
import com.maomao.ledger.util.DateUtils
import com.maomao.ledger.util.MoneyFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.round

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * 记账 / 编辑账目页。
 *
 * @param entry 传入已存在账目表示编辑，传入 null 表示新增
 * @param onDismiss 返回上一页（不保存）
 * @param onSave 保存（新增与修改共用，靠 entry.id 是否为 0 区分）
 * @param onDelete 删除该账目（仅编辑态可用）
 *
 * 校验规则：金额必须是大于 0 的数字，日期与分类始终有值（默认当天 + 首个小分类）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryEditScreen(
    entry: LedgerEntry?,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    val isEditing = entry != null

    // 编辑态用原值初始化；新增态给出一套可直接保存的默认值
    var type by remember(entry) { mutableStateOf(entry?.type ?: EntryType.EXPENSE) }
    var amountText by remember(entry) {
        mutableStateOf(entry?.let { MoneyFormat.formatPlain(it.amount) } ?: "")
    }
    var recordDate by remember(entry) { mutableStateOf(entry?.recordDate ?: DateUtils.format(DateUtils.today())) }
    var category by remember(entry) {
        mutableStateOf(entry?.category ?: Categories.defaultOf(EntryType.EXPENSE).name)
    }
    var memo by remember(entry) { mutableStateOf(entry?.memo ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }

    // 显式声明为空安全的可组合 lambda，避免 if 分支中 lambda 的类型推断歧义
    val amountErrorContent: (@Composable () -> Unit)? = if (showAmountError) {
        { Text("请输入大于 0 的金额") }
    } else {
        null
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "编辑账目" else "新增账目",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextDark)
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除账目", tint = TextGray)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CreamBackground,
                    titleContentColor = TextDark
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            FieldLabel("记账类型")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EntryType.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == type,
                        onClick = {
                            type = option
                            // 切换类型后，若当前分类不属于新类型则重置为该类型首个分类，避免出现非法组合
                            if (Categories.of(option).none { it.name == category }) {
                                category = Categories.defaultOf(option).name
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = EntryType.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = CardPinkDeep,
                            activeContentColor = TextDark,
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = TextGray
                        )
                    ) {
                        Text(option.label, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            FieldLabel("金额")
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = filterAmountInput(input)
                    if (showAmountError) showAmountError = false
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0.00", color = TextGray) },
                prefix = { Text("¥ ", color = TextDark) },
                singleLine = true,
                isError = showAmountError,
                supportingText = amountErrorContent,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PinkPrimary,
                    unfocusedBorderColor = DividerPink,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(Modifier.height(18.dp))
            FieldLabel("记账日期")
            Surface(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayRecordDate(recordDate),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextDark,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.DateRange, contentDescription = "选择日期", tint = TextGray)
                }
            }

            Spacer(Modifier.height(18.dp))
            FieldLabel("花销用途")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 5
            ) {
                Categories.of(type).forEach { item ->
                    CategoryItem(
                        category = item,
                        selected = item.name == category,
                        onClick = { category = item.name }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            FieldLabel("备注（选填）")
            OutlinedTextField(
                value = memo,
                onValueChange = { memo = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("补充说明，例如和谁一起、买了什么", color = TextGray) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PinkPrimary,
                    unfocusedBorderColor = DividerPink,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val amount = amountText.trim().toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        showAmountError = true
                        return@Button
                    }
                    val now = DateUtils.nowTimestamp()
                    onSave(
                        LedgerEntry(
                            id = entry?.id ?: 0L,
                            type = type,
                            recordDate = recordDate,
                            category = category,
                            // 金额保留两位小数，避免输入过多小数位造成数据库精度噪音
                            amount = round(amount * 100) / 100,
                            memo = memo.trim(),
                            // 编辑时保留原始创建时间，仅刷新更新时间
                            createdAt = entry?.createdAt ?: now,
                            updatedAt = now
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
            ) {
                Text("保存", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val initialMillis = (DateUtils.parseDate(recordDate) ?: DateUtils.today()).toEpochDay() * MILLIS_PER_DAY
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        // DatePicker 返回的是 UTC 零点毫秒值，必须按 UTC 解析，否则会出现 ±1 天偏差
                        pickerState.selectedDateMillis?.let { millis ->
                            recordDate = DateUtils.format(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteDialog && entry != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除账目") },
            text = {
                Text(
                    "确定删除这笔${entry.type.label}「${entry.category}」¥${MoneyFormat.format(entry.amount)} 吗？删除后不可恢复。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(entry.id)
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            }
        )
    }
}

/** 表单分组标题 */
@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = TextGray,
        modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
    )
}

/** 分类选项：圆形彩色图标 + 名称，选中时加深底色并加描边 */
@Composable
private fun CategoryItem(category: LedgerCategory, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(category.colorArgb).copy(alpha = if (selected) 0.9f else 0.35f))
                .then(if (selected) Modifier.border(2.dp, PinkPrimaryDark, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(text = category.emoji, fontSize = 20.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.name,
            fontSize = 11.sp,
            color = if (selected) TextDark else TextGray,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * 金额输入过滤：只允许数字与一个小数点，整数位最多 10 位、小数位最多 2 位。
 * 说明：输入为空的中间状态（例如只输入了 "0."）予以保留，最终合法性由保存时校验。
 */
private fun filterAmountInput(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val firstDot = cleaned.indexOf('.')
    if (firstDot < 0) return cleaned.take(10)
    val intPart = cleaned.substring(0, firstDot).take(10)
    val decimalPart = cleaned.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    return "$intPart.$decimalPart"
}

/** 记账日期的展示文案：今天直接提示「今天」，其余展示完整日期与星期 */
private fun displayRecordDate(dateText: String): String {
    val date: LocalDate = DateUtils.parseDate(dateText) ?: return dateText
    val prefix = if (date == DateUtils.today()) "今天 · " else ""
    return "$prefix${date.year}年${date.monthValue}月${date.dayOfMonth}日 ${DateUtils.weekdayName(date)}"
}
