package com.jootaanim.readinglog

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val PERIOD_MONTH = "month"
const val PERIOD_YEAR = "year"

fun todayYearMonth(): Pair<Int, Int> {
    val now = LocalDate.now()
    return now.year to now.monthValue
}

/** 책 상태 — 읽는 중 / 완독 / 읽고 싶은 책. */
object BookStatus {
    const val READING = "reading"
    const val DONE = "done"
    const val WISH = "wish"

    val ALL = listOf(READING, DONE, WISH)
    fun isValid(value: String): Boolean = value == READING || value == DONE || value == WISH
}

/** 책 한 권. 모든 필드는 기기 내 SQLite(reading_log.db) books 테이블에 저장된다. */
data class Book(
    val id: Long = 0L,
    val title: String = "",
    val author: String = "",
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val status: String = BookStatus.READING,
    val rating: Int = 0,
    val coverColor: Int = 0,
    val memo: String = "",
    val startedAt: Long = 0L,
    val finishedAt: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val publisher: String = "",
    val isbn: String = "",
    val description: String = "",
    /** 앱 내부 저장소(filesDir/covers) 안의 표지 사진 파일 이름. 비어 있으면 색상 표지. */
    val coverPath: String = "",
) {
    /** 0~100 진행률. 총 페이지가 없으면 0. */
    val progressPercent: Int
        get() {
            if (totalPages <= 0) return 0
            return ((currentPage.toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }

    /** 통계용 페이지 수 — 완독이면 총 페이지(없으면 현재 페이지), 읽는 중이면 현재 페이지. */
    val pagesCounted: Int
        get() = when {
            totalPages > 0 -> totalPages
            else -> currentPage.coerceAtLeast(0)
        }
}

/** 책별 짧은 메모·인용구. */
data class BookNote(
    val id: Long = 0L,
    val bookId: Long,
    val text: String,
    val page: Int = 0,
    val createdAt: Long = 0L,
)

/** 독서 타이머 한 세션(초 단위). dateKey 는 로컬 날짜 "YYYY-MM-DD". */
data class ReadingSession(
    val id: Long = 0L,
    val bookId: Long,
    val startedAt: Long,
    val seconds: Int,
    val dateKey: String,
)

/** 표지 색상 팔레트 8종 — 표지 이미지 업로드 대신 가볍게 색으로 구분한다. */
object BookCovers {
    val COLORS: List<Int> = listOf(
        0xFF3182F6.toInt(), // blue
        0xFF12B886.toInt(), // mint
        0xFFF5A623.toInt(), // amber
        0xFFFF6B6B.toInt(), // coral
        0xFF7950F2.toInt(), // violet
        0xFF0CA678.toInt(), // teal
        0xFFE64980.toInt(), // rose
        0xFF495057.toInt(), // slate
    )

    fun color(index: Int): Int = COLORS[index.coerceIn(0, COLORS.lastIndex)]
}

object Readings {
    private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    fun dateKey(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val d = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
        return "%04d-%02d-%02d".format(d.year, d.monthValue, d.dayOfMonth)
    }

    fun formatDate(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (ts <= 0L) return ""
        return Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().format(DATE_FMT)
    }

    /** 타이머 표시용 "HH:MM:SS". */
    fun clock(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return "%02d:%02d:%02d".format(h, m, sec)
    }

    /** "1시간 5분" / "45분" / "1분 미만"(0초) 표시용 숫자 분해. */
    fun hoursMinutes(seconds: Int): Pair<Int, Int> {
        val s = seconds.coerceAtLeast(0)
        return (s / 3600) to ((s % 3600) / 60)
    }

    fun startOfDayMillis(ts: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun localDate(ts: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
}
