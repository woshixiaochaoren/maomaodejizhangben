package com.maomao.ledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.model.Note
import com.maomao.ledger.stats.StatsCalculator
import com.maomao.ledger.ui.LedgerViewModel
import com.maomao.ledger.ui.screens.DetailScreen
import com.maomao.ledger.ui.screens.EntryEditScreen
import com.maomao.ledger.ui.screens.NoteEditScreen
import com.maomao.ledger.ui.screens.NotesScreen
import com.maomao.ledger.ui.screens.StatsScreen
import com.maomao.ledger.ui.theme.CreamBackground
import com.maomao.ledger.ui.theme.CreamSurface
import com.maomao.ledger.ui.theme.MaomaoLedgerTheme
import com.maomao.ledger.ui.theme.PinkPrimary
import com.maomao.ledger.ui.theme.PinkPrimaryDark
import com.maomao.ledger.ui.theme.TextGray

/**
 * 应用唯一 Activity。
 *
 * 界面全部由 Compose 绘制，三个主页面（明细 / 统计 / 记事本）通过底部导航切换，
 * 记账页与笔记编辑页以整屏方式覆盖在主页面之上。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 沉浸式布局：内容自行处理状态栏/导航栏间距，避免顶部余额卡片被状态栏遮挡
        enableEdgeToEdge()
        setContent {
            MaomaoLedgerTheme {
                LedgerApp()
            }
        }
    }
}

/** 底部导航的三个页面；中央新增按钮不属于任何 Tab，单独处理 */
private enum class HomeTab(val label: String, val icon: ImageVector) {
    DETAIL("明细", Icons.AutoMirrored.Filled.List),
    STATS("统计", Icons.Filled.DateRange),
    NOTES("记事本", Icons.Filled.Create)
}

/** 未选中任何账目/笔记时的哨兵 ID，Long 可直接被 rememberSaveable 保存 */
private const val NO_ID = -1L

/**
 * 应用根组合：维护当前页面、编辑中的账目/笔记以及对应的跳转逻辑。
 */
@Composable
fun LedgerApp(viewModel: LedgerViewModel = viewModel()) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    var tabName by rememberSaveable { mutableStateOf(HomeTab.DETAIL.name) }
    var entryEditorVisible by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf(NO_ID) }
    var noteEditorVisible by rememberSaveable { mutableStateOf(false) }
    var editingNoteId by rememberSaveable { mutableStateOf(NO_ID) }

    val currentTab = HomeTab.valueOf(tabName)

    when {
        entryEditorVisible -> EntryEditScreen(
            entry = entries.firstOrNull { it.id == editingEntryId },
            onDismiss = { entryEditorVisible = false },
            onSave = { entry ->
                viewModel.saveEntry(entry)
                entryEditorVisible = false
            },
            onDelete = { id ->
                viewModel.deleteEntry(id)
                entryEditorVisible = false
            }
        )

        noteEditorVisible -> NoteEditScreen(
            note = notes.firstOrNull { it.id == editingNoteId },
            onDismiss = { noteEditorVisible = false },
            onSave = { note ->
                viewModel.saveNote(note)
                noteEditorVisible = false
            },
            onDelete = { id ->
                viewModel.deleteNote(id)
                noteEditorVisible = false
            }
        )

        else -> HomeScaffold(
            currentTab = currentTab,
            entries = entries,
            notes = notes,
            onTabSelect = { tabName = it.name },
            onAddEntry = {
                editingEntryId = NO_ID
                entryEditorVisible = true
            },
            onEntryClick = { entry ->
                editingEntryId = entry.id
                entryEditorVisible = true
            },
            onAddNote = {
                editingNoteId = NO_ID
                noteEditorVisible = true
            },
            onNoteClick = { note ->
                editingNoteId = note.id
                noteEditorVisible = true
            }
        )
    }
}

/**
 * 主页面骨架：底部导航 + 中央新增按钮 + 当前 Tab 内容。
 */
@Composable
private fun HomeScaffold(
    currentTab: HomeTab,
    entries: List<LedgerEntry>,
    notes: List<Note>,
    onTabSelect: (HomeTab) -> Unit,
    onAddEntry: () -> Unit,
    onEntryClick: (LedgerEntry) -> Unit,
    onAddNote: () -> Unit,
    onNoteClick: (Note) -> Unit
) {
    Scaffold(
        containerColor = CreamBackground,
        bottomBar = {
            LedgerBottomBar(
                selected = currentTab,
                onSelect = onTabSelect,
                onAddClick = onAddEntry
            )
        }
    ) { innerPadding ->
        // 仅使用底部内边距避开导航栏与底部栏，顶部由各页面自行 statusBarsPadding
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                HomeTab.DETAIL -> DetailScreen(
                    entries = entries,
                    summary = remember(entries) { StatsCalculator.summary(entries) },
                    onEntryClick = onEntryClick
                )

                HomeTab.STATS -> StatsScreen(
                    entries = entries,
                    onEntryClick = onEntryClick
                )

                HomeTab.NOTES -> NotesScreen(
                    notes = notes,
                    onAddNote = onAddNote,
                    onNoteClick = onNoteClick
                )
            }
        }
    }
}

/**
 * 底部栏：明细 / 统计 / 中央新增 / 记事本 四等分布局。
 * 中央按钮做成主色调圆形按钮，与导航按钮区分开。
 */
@Composable
private fun LedgerBottomBar(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    onAddClick: () -> Unit
) {
    Surface(color = CreamSurface, shadowElevation = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                tab = HomeTab.DETAIL,
                selected = selected == HomeTab.DETAIL,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(HomeTab.DETAIL) }
            )
            BottomTabItem(
                tab = HomeTab.STATS,
                selected = selected == HomeTab.STATS,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(HomeTab.STATS) }
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AddEntryButton(onClick = onAddClick)
            }
            BottomTabItem(
                tab = HomeTab.NOTES,
                selected = selected == HomeTab.NOTES,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(HomeTab.NOTES) }
            )
        }
    }
}

/** 单个底部导航项：图标 + 文案，选中态使用加深主色 */
@Composable
private fun BottomTabItem(
    tab: HomeTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val color = if (selected) PinkPrimaryDark else TextGray
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            fontSize = 11.sp,
            color = color,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

/** 中央新增账目按钮 */
@Composable
private fun AddEntryButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(PinkPrimary, PinkPrimaryDark)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "新增账目",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}
