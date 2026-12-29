package com.jootaanim.readinglog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 무료 백업·복원 CSV / JSON 변환기 — 왕복·따옴표·줄바꿈·잘못된 파일 처리. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupCodecTest {

    private fun sampleBooks(): List<Book> = listOf(
        Book(
            id = 1, title = "쉼표, 따옴표 \"포함\" 책", author = "저자, 이름", totalPages = 320, currentPage = 120,
            status = BookStatus.READING, rating = 4, coverColor = 2, memo = "첫 줄\n둘째 줄",
            startedAt = 1000, finishedAt = 0, createdAt = 900, updatedAt = 1000,
        ),
        Book(
            id = 2, title = "완독한 책", author = "", totalPages = 200, currentPage = 200,
            status = BookStatus.DONE, rating = 5, coverColor = 5, memo = "최고",
            startedAt = 2000, finishedAt = 3000, createdAt = 1900, updatedAt = 3000,
        ),
        Book(
            id = 3, title = "읽고 싶은 책", status = BookStatus.WISH, coverColor = 7, createdAt = 4000, updatedAt = 4000,
        ),
    )

    @Test
    fun booksToCsv_startsWithBomAndHeader_andRoundTripsThroughCsvToBooks() {
        val csv = BackupCodec.booksToCsv(sampleBooks())
        assertTrue(csv.startsWith("\uFEFF" + BackupCodec.CSV_HEADER))
        val back = BackupCodec.csvToBooks(csv)
        assertEquals(3, back.size)
        assertEquals("쉼표, 따옴표 \"포함\" 책", back[0].title)
        assertEquals("저자, 이름", back[0].author)
        assertEquals(320, back[0].totalPages)
        assertEquals(120, back[0].currentPage)
        assertEquals(BookStatus.READING, back[0].status)
        assertEquals(4, back[0].rating)
        assertEquals(2, back[0].coverColor)
        assertEquals("첫 줄\n둘째 줄", back[0].memo)
        assertEquals(1000L, back[0].startedAt)
        assertEquals(BookStatus.DONE, back[1].status)
        assertEquals(3000L, back[1].finishedAt)
        assertEquals(5, back[1].rating)
        assertEquals(BookStatus.WISH, back[2].status)
        assertEquals(0, back[2].totalPages)
    }

    @Test
    fun csvEscape_quotesOnlyWhenNeeded() {
        assertEquals("plain", BackupCodec.csvEscape("plain"))
        assertEquals("\"a,b\"", BackupCodec.csvEscape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", BackupCodec.csvEscape("say \"hi\""))
        assertEquals("\"line1\nline2\"", BackupCodec.csvEscape("line1\nline2"))
    }

    @Test
    fun parseCsv_handlesCrlfQuotedNewlinesAndBlankTrailingLines() {
        val text = "a,b,c\r\n\"1,2\",\"say \"\"x\"\"\",\"multi\nline\"\r\n,,\r\n"
        val rows = BackupCodec.parseCsv(text)
        assertEquals(2, rows.size)
        assertEquals(listOf("a", "b", "c"), rows[0])
        assertEquals(listOf("1,2", "say \"x\"", "multi\nline"), rows[1])
    }

    @Test
    fun csvToBooks_withoutHeader_usesDefaultColumnOrder_andSkipsRowsWithoutTitle() {
        val csv = "1,제목,저자,done,100,100,5,1,10,20,메모\n2,,저자,reading,0,0,0,0,0,0,\n"
        val books = BackupCodec.csvToBooks(csv)
        assertEquals(1, books.size)
        assertEquals("제목", books[0].title)
        assertEquals(BookStatus.DONE, books[0].status)
        assertEquals(5, books[0].rating)
        assertEquals(20L, books[0].finishedAt)
    }

    @Test
    fun csvToBooks_clampsInvalidStatusRatingAndColor() {
        val csv = "id,title,author,status,total_pages,current_page,rating,cover_color,started_at,finished_at,memo\n" +
            "1,이상한 값,,weird,abc,-5,99,42,0,0,\n"
        val b = BackupCodec.csvToBooks(csv).single()
        assertEquals(BookStatus.READING, b.status)
        assertEquals(0, b.totalPages)
        assertEquals(0, b.currentPage)
        assertEquals(5, b.rating)
        assertEquals(BookCovers.COLORS.lastIndex, b.coverColor)
    }

    @Test
    fun json_roundTrip_preservesBooksNotesAndSessions() {
        val books = sampleBooks()
        val notes = listOf(
            BookNote(id = 10, bookId = 1, text = "인용구 \"하나\"", page = 12, createdAt = 1000),
            BookNote(id = 11, bookId = 2, text = "메모 둘", page = 0, createdAt = 2000),
        )
        val sessions = listOf(
            ReadingSession(id = 20, bookId = 1, startedAt = 5000, seconds = 900, dateKey = "2026-12-29"),
            ReadingSession(id = 21, bookId = 0, startedAt = 6000, seconds = 60, dateKey = "2026-12-28"),
        )
        val json = BackupCodec.toJson(books, notes, sessions, exportedAt = 7777)
        assertTrue(json.contains("\"app\": \"reading-log\""))
        assertTrue(json.contains("\"version\": 1"))

        val data = BackupCodec.fromJson(json)
        assertEquals(3, data.books.size)
        assertEquals("쉼표, 따옴표 \"포함\" 책", data.books[0].title)
        assertEquals(320, data.books[0].totalPages)
        assertEquals(BookStatus.DONE, data.books[1].status)
        assertEquals(3000L, data.books[1].finishedAt)
        assertEquals(2, data.notes.size)
        assertEquals("인용구 \"하나\"", data.notes[0].text)
        assertEquals(12, data.notes[0].page)
        assertEquals(2, data.sessions.size)
        assertEquals(900, data.sessions[0].seconds)
        assertEquals("2026-12-29", data.sessions[0].dateKey)
        assertEquals(60, data.sessions[1].seconds)
    }

    @Test
    fun fromJson_toleratesMissingArrays_andRejectsForeignOrBrokenJson() {
        val minimal = BackupCodec.fromJson("{\"app\":\"reading-log\",\"version\":1,\"books\":[{\"title\":\"한 권\"}]}")
        assertEquals(1, minimal.books.size)
        assertEquals("한 권", minimal.books[0].title)
        assertEquals(0, minimal.notes.size)
        assertEquals(0, minimal.sessions.size)

        var threw = false
        try {
            BackupCodec.fromJson("not json at all")
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue("깨진 JSON 은 예외", threw)

        threw = false
        try {
            BackupCodec.fromJson("{\"app\":\"other-app\",\"books\":[]}")
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue("다른 앱 백업은 거부", threw)
    }

    @Test
    fun fromJson_skipsBlankTitlesAndNonPositiveSessions() {
        val json = "{\"app\":\"reading-log\",\"books\":[{\"title\":\"  \"},{\"title\":\"ok\"}]," +
            "\"notes\":[{\"bookId\":1,\"text\":\"\"},{\"bookId\":1,\"text\":\"n\"}]," +
            "\"sessions\":[{\"seconds\":0},{\"seconds\":5,\"startedAt\":1000}]}"
        val data = BackupCodec.fromJson(json)
        assertEquals(1, data.books.size)
        assertEquals(1, data.notes.size)
        assertEquals(1, data.sessions.size)
        assertEquals("2026-12-29".length, data.sessions[0].dateKey.length)
        assertFalse(data.sessions[0].dateKey.isBlank())
    }
}
