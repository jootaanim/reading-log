package com.jootaanim.readinglog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** 월별·연별 독서 통계 계산(순수 함수). */
class ReadingStatsTest {

    private val zone: ZoneId = ZoneId.of("Asia/Seoul")

    private fun ts(y: Int, m: Int, d: Int, h: Int = 12): Long =
        LocalDateTime.of(y, m, d, h, 0).atZone(zone).toInstant().toEpochMilli()

    private fun doneBook(id: Long, finished: Long, pages: Int, pagesCurrent: Int = 0) = Book(
        id = id, title = "책$id", status = BookStatus.DONE, totalPages = pages,
        currentPage = pagesCurrent, finishedAt = finished, updatedAt = finished,
    )

    private fun readingBook(id: Long, current: Int) =
        Book(id = id, title = "읽는책$id", status = BookStatus.READING, currentPage = current, totalPages = 100)

    private fun session(dateKey: String, seconds: Int) =
        ReadingSession(bookId = 1L, startedAt = 0L, seconds = seconds, dateKey = dateKey)

    @Test
    fun booksAndPagesInMonth_countOnlyFinishedBooksInThatMonth() {
        val books = listOf(
            doneBook(1, ts(2026, 12, 3), 300),
            doneBook(2, ts(2026, 12, 20), 120),
            doneBook(3, ts(2026, 11, 30), 500),
            doneBook(4, ts(2025, 12, 1), 200),
            readingBook(5, 80),
            Book(id = 6, title = "위시", status = BookStatus.WISH),
        )
        assertEquals(2, ReadingStats.booksInMonth(books, 2026, 12, zone))
        assertEquals(420, ReadingStats.pagesInMonth(books, 2026, 12, zone))
        assertEquals(1, ReadingStats.booksInMonth(books, 2026, 11, zone))
        assertEquals(500, ReadingStats.pagesInMonth(books, 2026, 11, zone))
        assertEquals(0, ReadingStats.booksInMonth(books, 2026, 1, zone))
        assertEquals(3, ReadingStats.booksInYear(books, 2026, zone))
        assertEquals(920, ReadingStats.pagesInYear(books, 2026, zone))
    }

    @Test
    fun pagesInMonth_usesCurrentPageWhenTotalPagesMissing() {
        val b = Book(id = 1, title = "쪽수 미입력", status = BookStatus.DONE, totalPages = 0, currentPage = 88, finishedAt = ts(2026, 12, 5))
        assertEquals(88, ReadingStats.pagesInMonth(listOf(b), 2026, 12, zone))
    }

    @Test
    fun secondsInMonthAndYear_sumSessionsByDateKey() {
        val sessions = listOf(
            session("2026-12-01", 600),
            session("2026-12-29", 300),
            session("2026-11-15", 1200),
            session("2025-12-31", 999),
        )
        assertEquals(900, ReadingStats.secondsInMonth(sessions, 2026, 12))
        assertEquals(1200, ReadingStats.secondsInMonth(sessions, 2026, 11))
        assertEquals(0, ReadingStats.secondsInMonth(sessions, 2026, 1))
        assertEquals(2100, ReadingStats.secondsInYear(sessions, 2026))
        assertEquals(999, ReadingStats.secondsInYear(sessions, 2025))
    }

    @Test
    fun summaryForMonthAndYear_combineAllThreeMetrics() {
        val books = listOf(doneBook(1, ts(2026, 12, 3), 300), doneBook(2, ts(2026, 2, 3), 200))
        val sessions = listOf(session("2026-12-01", 600), session("2026-02-01", 900))
        val m = ReadingStats.summaryForMonth(books, sessions, 2026, 12, zone)
        assertEquals(1, m.books)
        assertEquals(300, m.pages)
        assertEquals(600, m.seconds)
        val y = ReadingStats.summaryForYear(books, sessions, 2026, zone)
        assertEquals(2, y.books)
        assertEquals(500, y.pages)
        assertEquals(1500, y.seconds)
    }

    @Test
    fun monthlyBuckets_returnsOldestToNewest_withCurrentFlag_andCrossesYearBoundary() {
        val books = listOf(
            doneBook(1, ts(2026, 7, 10), 100),
            doneBook(2, ts(2026, 8, 10), 100),
            doneBook(3, ts(2026, 12, 10), 100),
            doneBook(4, ts(2025, 12, 10), 100),
        )
        val buckets = ReadingStats.monthlyBuckets(books, emptyList(), ReadingStats.METRIC_BOOKS, 2026, 2, count = 6, zone = zone)
        assertEquals(listOf("9", "10", "11", "12", "1", "2"), buckets.map { it.label })
        assertEquals(listOf(0L, 0L, 0L, 1L, 0L, 0L), buckets.map { it.value })
        assertTrue(buckets.last().current)
        assertEquals(1, buckets.count { it.current })

        val dec = ReadingStats.monthlyBuckets(books, emptyList(), ReadingStats.METRIC_BOOKS, 2026, 12, count = 6, zone = zone)
        assertEquals(listOf("7", "8", "9", "10", "11", "12"), dec.map { it.label })
        assertEquals(listOf(1L, 1L, 0L, 0L, 0L, 1L), dec.map { it.value })
    }

    @Test
    fun monthlyBuckets_supportPagesAndTimeMetrics() {
        val books = listOf(doneBook(1, ts(2026, 12, 10), 300))
        val sessions = listOf(session("2026-12-01", 1800), session("2026-11-01", 600))
        val pages = ReadingStats.monthlyBuckets(books, sessions, ReadingStats.METRIC_PAGES, 2026, 12, count = 3, zone = zone)
        assertEquals(listOf(0L, 0L, 300L), pages.map { it.value })
        val time = ReadingStats.monthlyBuckets(books, sessions, ReadingStats.METRIC_TIME, 2026, 12, count = 3, zone = zone)
        assertEquals(listOf(0L, 600L, 1800L), time.map { it.value })
    }

    @Test
    fun yearlyBuckets_returnsFiveYearsEndingThisYear() {
        val books = listOf(
            doneBook(1, ts(2024, 5, 1), 100),
            doneBook(2, ts(2026, 1, 1), 200),
            doneBook(3, ts(2026, 6, 1), 300),
        )
        val sessions = listOf(session("2026-03-01", 3600))
        val b = ReadingStats.yearlyBuckets(books, sessions, ReadingStats.METRIC_BOOKS, 2026, 5, zone)
        assertEquals(listOf("2022", "2023", "2024", "2025", "2026"), b.map { it.label })
        assertEquals(listOf(0L, 0L, 1L, 0L, 2L), b.map { it.value })
        assertTrue(b.last().current)

        val p = ReadingStats.yearlyBuckets(books, sessions, ReadingStats.METRIC_PAGES, 2026, 5, zone)
        assertEquals(listOf(0L, 0L, 100L, 0L, 500L), p.map { it.value })
        val t = ReadingStats.yearlyBuckets(books, sessions, ReadingStats.METRIC_TIME, 2026, 5, zone)
        assertEquals(listOf(0L, 0L, 0L, 0L, 3600L), t.map { it.value })
    }

    @Test
    fun bucketValueText_timeShowsMinutes_othersRawCounts() {
        assertEquals("2", ReadingStats.bucketValueText(ReadingStats.METRIC_BOOKS, 2))
        assertEquals("300", ReadingStats.bucketValueText(ReadingStats.METRIC_PAGES, 300))
        assertEquals("30", ReadingStats.bucketValueText(ReadingStats.METRIC_TIME, 1800))
        assertEquals("0", ReadingStats.bucketValueText(ReadingStats.METRIC_TIME, 59))
    }
}
