package com.maomao.ledger.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.maomao.ledger.LedgerDb
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.model.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 全局唯一的界面状态持有者。
 *
 * 职责：
 * - 把【全部账目】与【全部笔记】一次性读入内存（个人记账数据量很小，便于实时聚合）
 * - 所有统计、余额均由界面层基于 [entries] 实时计算，不做缓存与落库
 * - 数据库读写统一放在 IO 线程，写操作完成后立即重新读取，保证界面与数据库一致
 */
class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val db = LedgerDb(application)

    private val _entries = MutableStateFlow<List<LedgerEntry>>(emptyList())
    val entries: StateFlow<List<LedgerEntry>> = _entries.asStateFlow()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    init {
        reload()
    }

    /** 重新读取全部账目与笔记（首次进入、增删改之后调用） */
    fun reload() {
        viewModelScope.launch {
            refreshAll()
        }
    }

    /**
     * 新增或更新账目：id 为 0 视为新增，否则按主键更新。
     * 保存后重新加载列表，余额与统计随之刷新。
     */
    fun saveEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (entry.id == 0L) db.insertEntry(entry) else db.updateEntry(entry)
            }
            refreshAll()
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteEntry(id) }
            refreshAll()
        }
    }

    /** 新增或更新笔记，规则同 [saveEntry] */
    fun saveNote(note: Note) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (note.id == 0L) db.insertNote(note) else db.updateNote(note)
            }
            refreshAll()
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteNote(id) }
            refreshAll()
        }
    }

    private suspend fun refreshAll() {
        val entries = withContext(Dispatchers.IO) { db.queryEntries() }
        val notes = withContext(Dispatchers.IO) { db.queryNotes() }
        _entries.value = entries
        _notes.value = notes
    }
}
