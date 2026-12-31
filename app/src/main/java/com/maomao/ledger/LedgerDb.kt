package com.maomao.ledger

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.maomao.ledger.model.EntryType
import com.maomao.ledger.model.LedgerEntry
import com.maomao.ledger.model.Note

/**
 * 本地 SQLite 数据访问层。
 *
 * 表结构严格对应设计文档：
 * - ledger_entries：账目表，record_date 建索引以优化按日期范围查询
 * - notes：记事本表
 *
 * 约定：
 * - 所有方法都是同步阻塞调用，必须由调用方放到 IO 线程（见 LedgerViewModel）
 * - 统计结果不落库，任何汇总都由上层根据账目表实时计算
 */
class LedgerDb(context: Context) : SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CREATE_ENTRIES)
        db.execSQL(SQL_CREATE_ENTRIES_INDEX)
        db.execSQL(SQL_CREATE_NOTES)
        db.execSQL(SQL_CREATE_NOTES_INDEX)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // V1.0 是首个正式版本，不存在需要迁移的历史库。
        // 后续升级请在此按版本号逐级 ALTER TABLE 迁移，禁止直接 DROP 表，避免账目数据丢失。
    }

    // ---------------------------------------------------------------- 账目

    /** 新增账目，返回自增主键；调用方需自行保证 type/record_date/category/amount 非空 */
    fun insertEntry(entry: LedgerEntry): Long =
        writableDatabase.insert(TABLE_ENTRIES, null, entry.toValues())

    /** 按主键更新账目，返回受影响行数（0 表示记录已不存在） */
    fun updateEntry(entry: LedgerEntry): Int =
        writableDatabase.update(
            TABLE_ENTRIES,
            entry.toValues(),
            "$COL_ID = ?",
            arrayOf(entry.id.toString())
        )

    /** 按主键删除账目，返回受影响行数 */
    fun deleteEntry(id: Long): Int =
        writableDatabase.delete(TABLE_ENTRIES, "$COL_ID = ?", arrayOf(id.toString()))

    /** 查询全部账目：记账日期倒序，同一天内后录入的排在前面 */
    fun queryEntries(): List<LedgerEntry> {
        val result = ArrayList<LedgerEntry>()
        readableDatabase.query(
            TABLE_ENTRIES,
            null,
            null,
            null,
            null,
            null,
            "$COL_RECORD_DATE DESC, $COL_ID DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toEntry())
            }
        }
        return result
    }

    // ---------------------------------------------------------------- 笔记

    fun insertNote(note: Note): Long =
        writableDatabase.insert(TABLE_NOTES, null, note.toValues())

    fun updateNote(note: Note): Int =
        writableDatabase.update(
            TABLE_NOTES,
            note.toValues(),
            "$COL_ID = ?",
            arrayOf(note.id.toString())
        )

    fun deleteNote(id: Long): Int =
        writableDatabase.delete(TABLE_NOTES, "$COL_ID = ?", arrayOf(id.toString()))

    /** 查询全部笔记：按修改时间倒序，最近编辑的排在最前 */
    fun queryNotes(): List<Note> {
        val result = ArrayList<Note>()
        readableDatabase.query(
            TABLE_NOTES,
            null,
            null,
            null,
            null,
            null,
            "$COL_UPDATED_AT DESC, $COL_ID DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toNote())
            }
        }
        return result
    }

    // ---------------------------------------------------------------- 映射

    private fun Cursor.toEntry(): LedgerEntry = LedgerEntry(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        type = EntryType.fromDbValue(getString(getColumnIndexOrThrow(COL_TYPE))),
        recordDate = getString(getColumnIndexOrThrow(COL_RECORD_DATE)) ?: "",
        category = getString(getColumnIndexOrThrow(COL_CATEGORY)) ?: "",
        amount = getDouble(getColumnIndexOrThrow(COL_AMOUNT)),
        memo = getString(getColumnIndexOrThrow(COL_MEMO)) ?: "",
        createdAt = getString(getColumnIndexOrThrow(COL_CREATED_AT)) ?: "",
        updatedAt = getString(getColumnIndexOrThrow(COL_UPDATED_AT)) ?: ""
    )

    private fun Cursor.toNote(): Note = Note(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        title = getString(getColumnIndexOrThrow(COL_TITLE)) ?: "",
        content = getString(getColumnIndexOrThrow(COL_CONTENT)) ?: "",
        createdAt = getString(getColumnIndexOrThrow(COL_CREATED_AT)) ?: "",
        updatedAt = getString(getColumnIndexOrThrow(COL_UPDATED_AT)) ?: ""
    )

    private fun LedgerEntry.toValues(): ContentValues = ContentValues().apply {
        put(COL_TYPE, type.dbValue)
        put(COL_RECORD_DATE, recordDate)
        put(COL_CATEGORY, category)
        put(COL_AMOUNT, amount)
        put(COL_MEMO, memo)
        put(COL_CREATED_AT, createdAt)
        put(COL_UPDATED_AT, updatedAt)
    }

    private fun Note.toValues(): ContentValues = ContentValues().apply {
        put(COL_TITLE, title)
        put(COL_CONTENT, content)
        put(COL_CREATED_AT, createdAt)
        put(COL_UPDATED_AT, updatedAt)
    }

    companion object {
        /** 数据库文件名（位于 /data/data/com.maomao.ledger/databases/ 下） */
        const val DATABASE_NAME = "maomao_ledger.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_ENTRIES = "ledger_entries"
        private const val TABLE_NOTES = "notes"

        private const val COL_ID = "id"
        private const val COL_TYPE = "type"
        private const val COL_RECORD_DATE = "record_date"
        private const val COL_CATEGORY = "category"
        private const val COL_AMOUNT = "amount"
        private const val COL_MEMO = "memo"
        private const val COL_TITLE = "title"
        private const val COL_CONTENT = "content"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"

        private val SQL_CREATE_ENTRIES = """
            CREATE TABLE $TABLE_ENTRIES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TYPE TEXT NOT NULL,
                $COL_RECORD_DATE TEXT NOT NULL,
                $COL_CATEGORY TEXT NOT NULL,
                $COL_AMOUNT REAL NOT NULL,
                $COL_MEMO TEXT DEFAULT '',
                $COL_CREATED_AT TEXT NOT NULL,
                $COL_UPDATED_AT TEXT NOT NULL
            )
        """

        /** 日期范围查询（按天/周/月统计）都走该索引 */
        private val SQL_CREATE_ENTRIES_INDEX =
            "CREATE INDEX idx_entries_record_date ON $TABLE_ENTRIES ($COL_RECORD_DATE)"

        private val SQL_CREATE_NOTES = """
            CREATE TABLE $TABLE_NOTES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT DEFAULT '',
                $COL_CONTENT TEXT DEFAULT '',
                $COL_CREATED_AT TEXT NOT NULL,
                $COL_UPDATED_AT TEXT NOT NULL
            )
        """

        /** 笔记列表按修改时间倒序展示 */
        private val SQL_CREATE_NOTES_INDEX =
            "CREATE INDEX idx_notes_updated_at ON $TABLE_NOTES ($COL_UPDATED_AT)"
    }
}
