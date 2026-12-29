package com.jootaanim.readinglog

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** 월별·연별 독서 통계 계산(순수 함수 — Robolectric 없이도 단위 테스트 가능). */
object ReadingStats {

    const val METRIC_BOOKS = "books"
    const val METRIC_PAGES = "pages"
    const val METRIC_TIME = "time"

    data class Bucket(val label: String, val value: Long, val current: Boolean = false)

    data class Summary(val books: Int, val pages: Int, val seconds: Int)

    private fun zoneOf(ts: Long, zone: ZoneId): YearMonth =
        YearMonth.from(Instant.ofEpochMilli(ts).atZone(zone).toLocalDate())

    private fun finishedBook(b: Book): Boolean = b.status == BookStatus.DONE

    private fun finishedMillis(b: Book): Long = if (b.finishedAt > 0) b.finishedAt else b.updatedAt

    /** 완독 권수 — 기간(월) 안에 완독한 책. */
    fun booksInMonth(books: List<Book>, year: Int, month: Int, zone: ZoneId = ZoneId.systemDefault()): Int =
        books.count {
            finishedBook(it) && finishedMillis(it) > 0 && zoneOf(finishedMillis(it), zone) == YearMonth.of(year, month)
        }

    fun booksInYear(books: List<Book>, year: Int, zone: ZoneId = ZoneId.systemDefault()): Int =
        books.count { finishedBook(it) && finishedMillis(it) > 0 && zoneOf(finishedMillis(it), zone).year == year }

    /** 총 페이지 — 기간 안에 완독한 책의 페이지 합(+ 읽는 중인 책의 현재 페이지는 월 통계에 넣지 않는다). */
    fun pagesInMonth(books: List<Book>, year: Int, month: Int, zone: ZoneId = ZoneId.systemDefault()): Int =
        books.filter {
            finishedBook(it) && finishedMillis(it) > 0 && zoneOf(finishedMillis(it), zone) == YearMonth.of(year, month)
        }.sumOf { it.pagesCounted }

    fun pagesInYear(books: List<Book>, year: Int, zone: ZoneId = ZoneId.systemDefault()): Int =
        books.filter { finishedBook(it) && finishedMillis(it) > 0 && zoneOf(finishedMillis(it), zone).year == year }
            .sumOf { it.pagesCounted }

    /** 독서 시간(초) — 세션의 dateKey "YYYY-MM" / "YYYY" 기준 합산. */
    fun secondsInMonth(sessions: List<ReadingSession>, year: Int, month: Int): Int {
        val prefix = "%04d-%02d".format(year, month)
        return sessions.filter { it.dateKey.startsWith(prefix) }.sumOf { it.seconds.coerceAtLeast(0) }
    }

    fun secondsInYear(sessions: List<ReadingSession>, year: Int): Int {
        val prefix = "%04d-".format(year)
        return sessions.filter { it.dateKey.startsWith(prefix) }.sumOf { it.seconds.coerceAtLeast(0) }
    }

    fun summaryForMonth(books: List<Book>, sessions: List<ReadingSession>, year: Int, month: Int, zone: ZoneId = ZoneId.systemDefault()): Summary =
        Summary(
            books = booksInMonth(books, year, month, zone),
            pages = pagesInMonth(books, year, month, zone),
            seconds = secondsInMonth(sessions, year, month),
        )

    fun summaryForYear(books: List<Book>, sessions: List<ReadingSession>, year: Int, zone: ZoneId = ZoneId.systemDefault()): Summary =
        Summary(
            books = booksInYear(books, year, zone),
            pages = pagesInYear(books, year, zone),
            seconds = secondsInYear(sessions, year),
        )

    /** 최근 N개월(이번 달 포함, 오래된 순) 막대 버킷. */
    fun monthlyBuckets(
        books: List<Book>,
        sessions: List<ReadingSession>,
        metric: String,
        endYear: Int,
        endMonth: Int,
        count: Int = 6,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Bucket> {
        val end = YearMonth.of(endYear, endMonth)
        val out = ArrayList<Bucket>()
        for (i in count - 1 downTo 0) {
            val ym = end.minusMonths(i.toLong())
            val value: Long = when (metric) {
                METRIC_PAGES -> pagesInMonth(books, ym.year, ym.monthValue, zone).toLong()
                METRIC_TIME -> secondsInMonth(sessions, ym.year, ym.monthValue).toLong()
                else -> booksInMonth(books, ym.year, ym.monthValue, zone).toLong()
            }
            out.add(Bucket(label = ym.monthValue.toString(), value = value, current = i == 0))
        }
        return out
    }

    /** 최근 N년(올해 포함, 오래된 순) 막대 버킷. */
    fun yearlyBuckets(
        books: List<Book>,
        sessions: List<ReadingSession>,
        metric: String,
        endYear: Int,
        count: Int = 5,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Bucket> {
        val out = ArrayList<Bucket>()
        for (i in count - 1 downTo 0) {
            val y = endYear - i
            val value: Long = when (metric) {
                METRIC_PAGES -> pagesInYear(books, y, zone).toLong()
                METRIC_TIME -> secondsInYear(sessions, y).toLong()
                else -> booksInYear(books, y, zone).toLong()
            }
            out.add(Bucket(label = y.toString(), value = value, current = i == 0))
        }
        return out
    }

    /** 막대 위에 표시할 값 텍스트 — 시간은 분 단위. */
    fun bucketValueText(metric: String, value: Long): String = when (metric) {
        METRIC_TIME -> (value / 60).toString()
        else -> value.toString()
    }
}
