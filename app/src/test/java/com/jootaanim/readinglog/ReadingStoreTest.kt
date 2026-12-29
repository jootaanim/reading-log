package com.jootaanim.readinglog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 기기 내 SQLite 저장소(ReadingDatabase) — 책·메모·세션 CRUD·검색·1탭 완독·백업 교체. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingStoreTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var db: ReadingDatabase

    @Before
    fun setUp() {
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        db = ReadingDatabase(ctx)
    }

    @After
    fun tearDown() {
        db.close()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    @Test
    fun insertBook_assignsId_andReadsBackEveryField() {
        val now = 1_780_000_000_000L
        val id = db.insertBook(
            Book(
                title = "클린 코드",
                author = "로버트 마틴",
                totalPages = 320,
                currentPage = 120,
                status = BookStatus.READING,
                rating = 4,
                coverColor = 2,
                memo = "좋은 코드의 기준",
            ),
            now = now,
        )
        assertTrue(id > 0)
        val b = db.getBook(id)
        assertNotNull(b)
        b!!
        assertEquals("클린 코드", b.title)
        assertEquals("로버트 마틴", b.author)
        assertEquals(320, b.totalPages)
        assertEquals(120, b.currentPage)
        assertEquals(BookStatus.READING, b.status)
        assertEquals(4, b.rating)
        assertEquals(2, b.coverColor)
        assertEquals("좋은 코드의 기준", b.memo)
        assertEquals(now, b.startedAt)
        assertEquals(0L, b.finishedAt)
        assertEquals(37, b.progressPercent)
    }

    @Test
    fun markDone_isOneTapFinish_setsDateAndFillsPages() {
        val created = 1_780_000_100_000L
        val id = db.insertBook(Book(title = "사피엔스", totalPages = 500, currentPage = 200), now = created)
        val doneAt = created + 3_600_000L
        val done = db.markDone(id, now = doneAt)
        assertNotNull(done)
        assertEquals(BookStatus.DONE, done!!.status)
        assertEquals(doneAt, done.finishedAt)
        assertEquals(500, done.currentPage)
        assertEquals(100, done.progressPercent)
        assertEquals(1, db.countByStatus(BookStatus.DONE))
        assertEquals(0, db.countByStatus(BookStatus.READING))
    }

    @Test
    fun markDone_withoutTotalPages_keepsCurrentPage() {
        val id = db.insertBook(Book(title = "페이지 없는 책", currentPage = 40))
        val done = db.markDone(id)!!
        assertEquals(BookStatus.DONE, done.status)
        assertEquals(40, done.currentPage)
        assertTrue(done.finishedAt > 0)
    }

    @Test
    fun updateBook_changesStatusAndRating_andClearsFinishedWhenBackToReading() {
        val id = db.insertBook(Book(title = "책", totalPages = 100, currentPage = 10))
        val done = db.markDone(id)!!
        assertTrue(done.finishedAt > 0)
        db.updateBook(done.copy(status = BookStatus.READING, rating = 5, currentPage = 30))
        val back = db.getBook(id)!!
        assertEquals(BookStatus.READING, back.status)
        assertEquals(0L, back.finishedAt)
        assertEquals(5, back.rating)
        assertEquals(30, back.currentPage)
    }

    @Test
    fun updateBook_doneAgainAfterReading_setsNewFinishedAt() {
        val id = db.insertBook(Book(title = "재독", totalPages = 100))
        db.markDone(id, now = 1000L)
        db.updateBook(db.getBook(id)!!.copy(status = BookStatus.READING))
        db.markDone(id, now = 5000L)
        assertEquals(5000L, db.getBook(id)!!.finishedAt)
    }

    @Test
    fun listBooks_filtersByStatus_andSortsByRecent() {
        db.insertBook(Book(title = "읽는책1"), now = 1000L)
        db.insertBook(Book(title = "읽는책2"), now = 2000L)
        db.insertBook(Book(title = "완독책1", totalPages = 100), now = 3000L).also { db.markDone(it, 4000L) }
        db.insertBook(Book(title = "완독책2", totalPages = 200), now = 3000L).also { db.markDone(it, 6000L) }
        db.insertBook(Book(title = "위시책", status = BookStatus.WISH), now = 5000L)

        val reading = db.listBooks(BookStatus.READING)
        assertEquals(listOf("읽는책2", "읽는책1"), reading.map { it.title })
        val done = db.listBooks(BookStatus.DONE)
        assertEquals(listOf("완독책2", "완독책1"), done.map { it.title })
        val wish = db.listBooks(BookStatus.WISH)
        assertEquals(listOf("위시책"), wish.map { it.title })
        assertEquals(5, db.listBooks(null).size)
        assertEquals(2, db.countByStatus(BookStatus.READING))
    }

    @Test
    fun listBooks_search_matchesTitleAuthorMemo_onlyWithinStatus() {
        db.insertBook(Book(title = "해리 포터", author = "J.K. 롤링"))
        db.insertBook(Book(title = "프로젝트 헤일메리", author = "앤디 위어", memo = "우주 공학"))
        db.insertBook(Book(title = "포터블 보안", author = "홍길동"))
        db.insertBook(Book(title = "읽고 싶은 포터", status = BookStatus.WISH))

        assertEquals(setOf("해리 포터", "포터블 보안"), db.listBooks(BookStatus.READING, "포터").map { it.title }.toSet())
        assertEquals(listOf("프로젝트 헤일메리"), db.listBooks(BookStatus.READING, "위어").map { it.title })
        assertEquals(listOf("프로젝트 헤일메리"), db.listBooks(BookStatus.READING, "공학").map { it.title })
        assertEquals(emptyList<Book>(), db.listBooks(BookStatus.DONE, "포터"))
        assertEquals(3, db.listBooks(BookStatus.READING, "").size)
        assertEquals(1, db.listBooks(BookStatus.WISH, "포터").size)
    }

    @Test
    fun statusCounts_andInvalidStatusFallsBackToReading() {
        db.insertBook(Book(title = "이상한 상태", status = "unknown"))
        assertEquals(BookStatus.READING, db.listBooks(BookStatus.READING).single().status)
        assertEquals(1, db.countByStatus(BookStatus.READING))
        assertEquals(0, db.countByStatus(BookStatus.DONE))
        assertEquals(0, db.countByStatus(BookStatus.WISH))
    }

    @Test
    fun notes_addListDelete_cascadeWhenBookDeleted() {
        val id = db.insertBook(Book(title = "노트 책"))
        db.addNote(id, "첫 번째 인용구", page = 12, now = 1000L)
        db.addNote(id, "두 번째 메모", page = 0, now = 2000L)
        val notes = db.listNotes(id)
        assertEquals(2, notes.size)
        assertEquals("두 번째 메모", notes[0].text) // 최신순
        assertEquals(12, notes[1].page)
        assertEquals(2, db.listAllNotes().size)

        assertTrue(db.deleteNote(notes[0].id))
        assertEquals(1, db.listNotes(id).size)

        db.deleteBook(id)
        assertNull(db.getBook(id))
        assertEquals(0, db.listNotes(id).size)
        assertEquals(0, db.listAllNotes().size)
    }

    @Test
    fun sessions_sumSecondsByDate_andIgnoreNonPositive() {
        val day = 1_780_000_000_000L
        val key = Readings.dateKey(day)
        db.addSession(1L, day, 600)
        db.addSession(2L, day + 10_000L, 300)
        db.addSession(0L, day, 0) // 저장 안 됨
        assertEquals(900, db.secondsForDate(key))
        assertEquals(0, db.secondsForDate("2000-01-01"))
        val list = db.listSessions()
        assertEquals(2, list.size)
        assertTrue(list[0].startedAt >= list[1].startedAt)
        assertEquals(day, list.last().startedAt)
    }

    @Test
    fun replaceAll_swapsDataAndKeepsBackupIdsForNotesAndSessions() {
        db.insertBook(Book(title = "기존 책"))
        db.addNote(1L, "기존 메모")

        val book = Book(id = 42L, title = "복원 책", totalPages = 300, status = BookStatus.DONE, finishedAt = 5000L)
        val note = BookNote(id = 7L, bookId = 42L, text = "복원 메모", page = 5, createdAt = 6000L)
        val session = ReadingSession(id = 9L, bookId = 42L, startedAt = 7000L, seconds = 60, dateKey = "2026-12-01")
        val count = db.replaceAll(listOf(book), listOf(note), listOf(session))

        assertEquals(1, count)
        val all = db.listBooks(null)
        assertEquals(1, all.size)
        assertEquals("복원 책", all[0].title)
        assertEquals(42L, all[0].id)
        val notes = db.listNotes(42L)
        assertEquals(1, notes.size)
        assertEquals("복원 메모", notes[0].text)
        val sessions = db.listAllSessions()
        assertEquals(1, sessions.size)
        assertEquals(42L, sessions[0].bookId)
        assertEquals(60, db.secondsForDate("2026-12-01"))
    }

    @Test
    fun settings_languageAndTheme_roundTrip() {
        val s = SettingsStore(ctx)
        s.language = ""
        assertEquals("", s.language)
        s.language = "ja"
        assertEquals("ja", s.language)
        s.theme = SettingsStore.THEME_DARK
        assertEquals(SettingsStore.THEME_DARK, SettingsStore(ctx).theme)
        s.language = ""
        assertEquals("", s.language)
    }

    @Test
    fun bookProgressPercent_handlesEdges() {
        assertEquals(0, Book(title = "a").progressPercent)
        assertEquals(0, Book(title = "a", totalPages = 100, currentPage = 0).progressPercent)
        assertEquals(50, Book(title = "a", totalPages = 100, currentPage = 50).progressPercent)
        assertEquals(100, Book(title = "a", totalPages = 100, currentPage = 150).progressPercent)
        assertFalse(BookStatus.isValid("nope"))
        assertTrue(BookStatus.isValid(BookStatus.WISH))
    }
}
