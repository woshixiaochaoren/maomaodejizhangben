package com.maomao.ledger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------- 设计色板
/** 页面背景：奶油白 */
val CreamBackground = Color(0xFFFDF7F2)

/** 底部导航等悬浮表面：略亮的奶白 */
val CreamSurface = Color(0xFFFFFBF7)

/** 卡片背景：浅粉色 */
val CardPink = Color(0xFFFDECEF)

/** 强调卡片背景：稍深的浅粉（顶部余额卡片渐变、进度条底槽等） */
val CardPinkDeep = Color(0xFFF9DDE4)

/** 主色调：柔和粉 */
val PinkPrimary = Color(0xFFE8899F)

/** 主色加深：选中态文字与图标 */
val PinkPrimaryDark = Color(0xFFD46C86)

/** 收入：绿色 */
val IncomeGreen = Color(0xFF3FA96F)

/** 支出：深灰色 */
val ExpenseGray = Color(0xFF565150)

/** 主要文字：深灰 */
val TextDark = Color(0xFF3D3A38)

/** 次要文字：中灰 */
val TextGray = Color(0xFF8C8580)

/** 分割线/描边：淡粉灰 */
val DividerPink = Color(0xFFF1DCE0)

/**
 * 全局浅色主题。
 *
 * 设计稿是温暖清新风格，固定使用浅色方案（不跟随系统深色模式），
 * 以保证粉色与奶油白在系统深色模式下依旧可读。
 */
private val WarmLightColors = lightColorScheme(
    primary = PinkPrimary,
    onPrimary = Color.White,
    primaryContainer = CardPinkDeep,
    onPrimaryContainer = TextDark,
    secondary = IncomeGreen,
    onSecondary = Color.White,
    secondaryContainer = CardPink,
    onSecondaryContainer = TextDark,
    background = CreamBackground,
    onBackground = TextDark,
    surface = CreamSurface,
    onSurface = TextDark,
    surfaceVariant = CardPink,
    onSurfaceVariant = TextGray,
    outline = DividerPink,
    outlineVariant = DividerPink,
    error = Color(0xFFD05C5C),
    onError = Color.White
)

/** 统一圆角：卡片偏圆润，按钮与输入框中圆角 */
private val WarmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaomaoLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WarmLightColors,
        typography = Typography(),
        shapes = WarmShapes,
        content = content
    )
}
