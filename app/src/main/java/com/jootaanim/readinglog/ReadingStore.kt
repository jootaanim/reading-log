package com.jootaanim.readinglog

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 초간단독서기록의 기기 내 SQLite 저장소.
 *
 * - 로그인·서버 없이 모든 책·메모·독서 시간을 이 기기의 `reading_log.db` 에만 영구 보관한다.
 * - 구독 만료로 데이터가 사라지는 구조가 아니다. 검색·정렬은 로컬 SQL 과 Kotlin 정렬로 처리한다.
 */
class ReadingDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE books (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                author TEXT NOT NULL DEFAULT '',
                total_pages INTEGER NOT NULL DEFAULT 0,
                current_page INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'reading',
                rating INTEGER NOT NULL DEFAULT 0,
                cover_color INTEGER NOT NULL DEFAULT 0,
                memo TEXT NOT NULL DEFAULT '',
                started_at INTEGER NOT NULL DEFAULT 0,
                finished_at INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                publisher TEXT NOT NULL DEFAULT '',
                isbn TEXT NOT NULL DEFAULT '',
                description TEXT NOT NULL DEFAULT '',
                cover_path TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id INTEGER NOT NULL,
                text TEXT NOT NULL,
                page INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id INTEGER NOT NULL DEFAULT 0,
                started_at INTEGER NOT NULL,
                seconds INTEGER NOT NULL,
                date_key TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_books_status ON books(status)")
        db.execSQL("CREATE INDEX idx_notes_book ON notes(book_id)")
        db.execSQL("CREATE INDEX idx_sessions_date ON sessions(date_key)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 → v2: 표지 사진·출판사·ISBN·책 소개 열 추가(v1.0.2)
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE books ADD COLUMN publisher TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE books ADD COLUMN isbn TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE books ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE books ADD COLUMN cover_path TEXT NOT NULL DEFAULT ''")
        }
    }

    // ───────────── books ─────────────

    @Synchronized
    fun insertBook(book: Book, now: Long = System.currentTimeMillis()): Long {
        val status = if (BookStatus.isValid(book.status)) book.status else BookStatus.READING
        val values = ContentValues().apply {
            put("title", book.title.trim())
            put("author", book.author.trim())
            put("total_pages", book.totalPages.coerceAtLeast(0))
            put("current_page", book.currentPage.coerceAtLeast(0))
            put("status", status)
            put("rating", book.rating.coerceIn(0, 5))
            put("cover_color", book.coverColor.coerceIn(0, BookCovers.COLORS.lastIndex))
            put("memo", book.memo.trim())
            put("started_at", if (book.startedAt > 0) book.startedAt else if (status != BookStatus.WISH) now else 0L)
            put("finished_at", if (status == BookStatus.DONE) (book.finishedAt.takeIf { it > 0 } ?: now) else 0L)
            put("created_at", if (book.createdAt > 0) book.createdAt else now)
            put("updated_at", now)
            put("publisher", book.publisher.trim())
            put("isbn", book.isbn.trim())
            put("description", book.description.trim())
            put("cover_path", book.coverPath.trim())
        }
        return writableDatabase.insert("books", null, values)
    }

    @Synchronized
    fun updateBook(book: Book, now: Long = System.currentTimeMillis()): Boolean {
        val status = if (BookStatus.isValid(book.status)) book.status else BookStatus.READING
        val existing = getBook(book.id)
        val finished = when {
            status != BookStatus.DONE -> 0L
            existing?.finishedAt?.let { it > 0 } == true && existing.status == BookStatus.DONE -> existing.finishedAt
            book.finishedAt > 0 -> book.finishedAt
            else -> now
        }
        val values = ContentValues().apply {
            put("title", book.title.trim())
            put("author", book.author.trim())
            put("total_pages", book.totalPages.coerceAtLeast(0))
            put("current_page", book.currentPage.coerceAtLeast(0))
            put("status", status)
            put("rating", book.rating.coerceIn(0, 5))
            put("cover_color", book.coverColor.coerceIn(0, BookCovers.COLORS.lastIndex))
            put("memo", book.memo.trim())
            put("started_at", book.startedAt)
            put("finished_at", finished)
            put("updated_at", now)
            put("publisher", book.publisher.trim())
            put("isbn", book.isbn.trim())
            put("description", book.description.trim())
            put("cover_path", book.coverPath.trim())
        }
        return writableDatabase.update("books", values, "id = ?", arrayOf(book.id.toString())) > 0
    }

    @Synchronized
    fun deleteBook(id: Long): Boolean {
        writableDatabase.delete("notes", "book_id = ?", arrayOf(id.toString()))
        return writableDatabase.delete("books", "id = ?", arrayOf(id.toString())) > 0
    }

    @Synchronized
    fun getBook(id: Long): Book? {
        readableDatabase.query("books", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toBook() else null
        }
    }

    /** 상태 필터(널=전체)와 검색어(제목·저자·메모)로 책 목록을 반환한다. */
    @Synchronized
    fun listBooks(status: String? = null, query: String = ""): List<Book> {
        val out = ArrayList<Book>()
        val where = StringBuilder()
        val args = ArrayList<String>()
        if (status != null) {
            where.append("status = ?")
            args.add(status)
        }
        val q = query.trim()
        if (q.isNotEmpty()) {
            if (where.isNotEmpty()) where.append(" AND ")
            where.append("(title LIKE ? OR author LIKE ? OR memo LIKE ? OR publisher LIKE ? OR isbn LIKE ?)")
            val like = "%$q%"
            args.add(like)
            args.add(like)
            args.add(like)
            args.add(like)
            args.add(like)
        }
        val whereClause = if (where.isEmpty()) null else where.toString()
        readableDatabase.query("books", null, whereClause, args.toTypedArray(), null, null, null).use { c ->
            while (c.moveToNext()) out.add(c.toBook())
        }
        return when (status) {
            BookStatus.DONE -> out.sortedWith(compareByDescending<Book> { it.finishedAt }.thenByDescending { it.updatedAt })
            BookStatus.WISH -> out.sortedByDescending { it.createdAt }
            else -> out.sortedByDescending { it.updatedAt }
        }
    }

    @Synchronized
    fun countByStatus(status: String): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM books WHERE status = ?", arrayOf(status)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    /** 1탭 완독 기록 — 상태를 완독으로 바꾸고 완독 시각을 남기며, 총 페이지가 있으면 현재 페이지를 끝까지 채운다. */
    @Synchronized
    fun markDone(id: Long, now: Long = System.currentTimeMillis()): Book? {
        val b = getBook(id) ?: return null
        val done = b.copy(
            status = BookStatus.DONE,
            finishedAt = now,
            currentPage = if (b.totalPages > 0) b.totalPages else b.currentPage,
        )
        updateBook(done, now)
        return getBook(id)
    }

    // ───────────── notes ─────────────

    @Synchronized
    fun addNote(bookId: Long, text: String, page: Int = 0, now: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put("book_id", bookId)
            put("text", text.trim())
            put("page", page.coerceAtLeast(0))
            put("created_at", now)
        }
        return writableDatabase.insert("notes", null, values)
    }

    @Synchronized
    fun listNotes(bookId: Long): List<BookNote> {
        val out = ArrayList<BookNote>()
        readableDatabase.query(
            "notes", null, "book_id = ?", arrayOf(bookId.toString()), null, null, "created_at DESC"
        ).use { c ->
            while (c.moveToNext()) out.add(c.toNote())
        }
        return out
    }

    @Synchronized
    fun listAllNotes(): List<BookNote> {
        val out = ArrayList<BookNote>()
        readableDatabase.query("notes", null, null, null, null, null, "book_id, created_at").use { c ->
            while (c.moveToNext()) out.add(c.toNote())
        }
        return out
    }

    @Synchronized
    fun deleteNote(id: Long): Boolean =
        writableDatabase.delete("notes", "id = ?", arrayOf(id.toString())) > 0

    // ───────────── sessions ─────────────

    @Synchronized
    fun addSession(bookId: Long, startedAt: Long, seconds: Int): Long {
        if (seconds <= 0) return -1L
        val values = ContentValues().apply {
            put("book_id", bookId)
            put("started_at", startedAt)
            put("seconds", seconds)
            put("date_key", Readings.dateKey(startedAt))
        }
        return writableDatabase.insert("sessions", null, values)
    }

    @Synchronized
    fun listSessions(limit: Int = 50): List<ReadingSession> {
        val out = ArrayList<ReadingSession>()
        readableDatabase.query(
            "sessions", null, null, null, null, null, "started_at DESC", limit.toString()
        ).use { c ->
            while (c.moveToNext()) out.add(c.toSession())
        }
        return out
    }

    @Synchronized
    fun listAllSessions(): List<ReadingSession> {
        val out = ArrayList<ReadingSession>()
        readableDatabase.query("sessions", null, null, null, null, null, "started_at").use { c ->
            while (c.moveToNext()) out.add(c.toSession())
        }
        return out
    }

    @Synchronized
    fun secondsForDate(dateKey: String): Int {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(seconds), 0) FROM sessions WHERE date_key = ?", arrayOf(dateKey)
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    /** JSON 백업 복원 — 기존 기록을 모두 지우고 백업 내용으로 교체한다. */
    @Synchronized
    fun replaceAll(books: List<Book>, notes: List<BookNote>, sessions: List<ReadingSession>): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("notes", null, null)
            db.delete("sessions", null, null)
            db.delete("books", null, null)
            var inserted = 0
            for (b in books) {
                val id = insertBook(b)
                if (id > 0) inserted++
                // 백업의 원래 id 를 유지해 notes/sessions 의 book_id 연결을 보존한다.
                if (id > 0 && id != b.id) {
                    val cv = ContentValues().apply { put("id", b.id) }
                    db.update("books", cv, "id = ?", arrayOf(id.toString()))
                }
            }
            for (n in notes) {
                val cv = ContentValues().apply {
                    put("book_id", n.bookId)
                    put("text", n.text)
                    put("page", n.page)
                    put("created_at", n.createdAt)
                }
                db.insert("notes", null, cv)
            }
            for (s in sessions) {
                val cv = ContentValues().apply {
                    put("book_id", s.bookId)
                    put("started_at", s.startedAt)
                    put("seconds", s.seconds)
                    put("date_key", s.dateKey)
                }
                db.insert("sessions", null, cv)
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun clearAll() {
        val db = writableDatabase
        db.delete("notes", null, null)
        db.delete("sessions", null, null)
        db.delete("books", null, null)
    }

    private fun Cursor.toBook(): Book = Book(
        id = getLong(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")) ?: "",
        author = getString(getColumnIndexOrThrow("author")) ?: "",
        totalPages = getInt(getColumnIndexOrThrow("total_pages")),
        currentPage = getInt(getColumnIndexOrThrow("current_page")),
        status = getString(getColumnIndexOrThrow("status")) ?: BookStatus.READING,
        rating = getInt(getColumnIndexOrThrow("rating")),
        coverColor = getInt(getColumnIndexOrThrow("cover_color")),
        memo = getString(getColumnIndexOrThrow("memo")) ?: "",
        startedAt = getLong(getColumnIndexOrThrow("started_at")),
        finishedAt = getLong(getColumnIndexOrThrow("finished_at")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at")),
        publisher = getString(getColumnIndexOrThrow("publisher")) ?: "",
        isbn = getString(getColumnIndexOrThrow("isbn")) ?: "",
        description = getString(getColumnIndexOrThrow("description")) ?: "",
        coverPath = getString(getColumnIndexOrThrow("cover_path")) ?: "",
    )

    private fun Cursor.toNote(): BookNote = BookNote(
        id = getLong(getColumnIndexOrThrow("id")),
        bookId = getLong(getColumnIndexOrThrow("book_id")),
        text = getString(getColumnIndexOrThrow("text")) ?: "",
        page = getInt(getColumnIndexOrThrow("page")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
    )

    private fun Cursor.toSession(): ReadingSession = ReadingSession(
        id = getLong(getColumnIndexOrThrow("id")),
        bookId = getLong(getColumnIndexOrThrow("book_id")),
        startedAt = getLong(getColumnIndexOrThrow("started_at")),
        seconds = getInt(getColumnIndexOrThrow("seconds")),
        dateKey = getString(getColumnIndexOrThrow("date_key")) ?: "",
    )

    companion object {
        const val DB_NAME = "reading_log.db"
        const val DB_VERSION = 2
    }
}

/** 언어·테마 설정 — SharedPreferences(reading_prefs). */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "") ?: ""
        set(value) {
            if (value.isEmpty()) prefs.edit().remove(KEY_LANGUAGE).commit()
            else prefs.edit().putString(KEY_LANGUAGE, value).commit()
        }

    var theme: String
        get() = prefs.getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) {
            prefs.edit().putString(KEY_THEME, value).commit()
        }

    /** 사용자가 더보기 화면에서 직접 입력해 기기에만 저장한 국립중앙도서관 API 인증키(없으면 빈 문자열). */
    var nlCertKeySaved: String
        get() = prefs.getString(KEY_NL_CERT_KEY, "")?.trim().orEmpty()
        set(value) {
            val clean = value.trim()
            if (clean.isEmpty()) prefs.edit().remove(KEY_NL_CERT_KEY).commit()
            else prefs.edit().putString(KEY_NL_CERT_KEY, clean).commit()
        }

    /** 실제로 쓸 국립중앙도서관 인증키 — 기기에 저장한 값, 없으면 빌드타임 값(local.properties → BuildConfig). */
    val nlCertKey: String
        get() = nlCertKeySaved.ifBlank { BuildConfig.NL_CERT_KEY.trim() }

    companion object {
        const val PREFS_NAME = "reading_prefs"
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME = "theme"
        const val KEY_NL_CERT_KEY = "nl_cert_key"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
