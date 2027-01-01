package com.jootaanim.readinglog

import org.json.JSONArray
import org.json.JSONObject

/**
 * 무료 백업·복원용 CSV / JSON 변환기.
 *
 * - CSV: 책 목록(제목·저자·상태·페이지·별점·표지색·날짜·메모)을 스프레드시트에서 열 수 있는 형식으로 내보낸다.
 *   UTF-8 BOM 을 붙여 엑셀에서도 한글이 깨지지 않는다.
 * - JSON: 책·메모(인용구)·독서 세션(시간)까지 한 파일에 통째로 담는 전체 백업.
 * - 서버 없이 기기 안에서만 변환한다.
 */
object BackupCodec {

    const val CSV_HEADER = "id,title,author,status,total_pages,current_page,rating,cover_color,started_at,finished_at,memo"
    const val JSON_APP = "reading-log"
    const val JSON_VERSION = 1

    data class BackupData(
        val books: List<Book>,
        val notes: List<BookNote>,
        val sessions: List<ReadingSession>,
    )

    // ───────────── CSV ─────────────

    fun booksToCsv(books: List<Book>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(CSV_HEADER).append("\r\n")
        for (b in books) {
            val row = listOf(
                b.id.toString(),
                b.title,
                b.author,
                b.status,
                b.totalPages.toString(),
                b.currentPage.toString(),
                b.rating.toString(),
                b.coverColor.toString(),
                b.startedAt.toString(),
                b.finishedAt.toString(),
                b.memo,
            )
            sb.append(row.joinToString(",") { csvEscape(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun csvEscape(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
            value.startsWith(" ") || value.endsWith(" ")
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    /** RFC 4180 스타일 CSV 파서 — 따옴표 안의 쉼표·줄바꿈·이중 따옴표를 처리한다. */
    fun parseCsv(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val s = text.removePrefix("\uFEFF")
        while (i < s.length) {
            val ch = s[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < s.length && s[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        row.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        // \r\n 은 \n 처리에서 한 번만 행을 닫는다.
                        if (i + 1 < s.length && s[i + 1] == '\n') i++
                        row.add(field.toString())
                        field.setLength(0)
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = ArrayList()
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = ArrayList()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }

    /** CSV 를 Book 목록으로 복원한다. 헤더가 있으면 열 이름으로 매핑하고, 없으면 기본 순서로 읽는다. */
    fun csvToBooks(text: String): List<Book> {
        val rows = parseCsv(text)
        if (rows.isEmpty()) return emptyList()
        val headerCandidate = rows.first().map { it.trim().lowercase() }
        val hasHeader = headerCandidate.contains("title")
        val columns = if (hasHeader) headerCandidate else CSV_HEADER.split(",")
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val index = columns.withIndex().associate { it.value to it.index }
        fun col(row: List<String>, name: String): String =
            index[name]?.let { row.getOrNull(it) }?.trim() ?: ""

        val out = ArrayList<Book>()
        for (row in dataRows) {
            val title = col(row, "title")
            if (title.isEmpty()) continue
            val statusRaw = col(row, "status")
            val status = if (BookStatus.isValid(statusRaw)) statusRaw else BookStatus.READING
            out.add(
                Book(
                    id = 0L,
                    title = title,
                    author = col(row, "author"),
                    totalPages = col(row, "total_pages").toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    currentPage = col(row, "current_page").toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    status = status,
                    rating = (col(row, "rating").toIntOrNull() ?: 0).coerceIn(0, 5),
                    coverColor = (col(row, "cover_color").toIntOrNull() ?: 0).coerceIn(0, BookCovers.COLORS.lastIndex),
                    memo = col(row, "memo"),
                    startedAt = col(row, "started_at").toLongOrNull() ?: 0L,
                    finishedAt = col(row, "finished_at").toLongOrNull() ?: 0L,
                )
            )
        }
        return out
    }

    // ───────────── JSON ─────────────

    fun toJson(
        books: List<Book>,
        notes: List<BookNote>,
        sessions: List<ReadingSession>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String {
        val root = JSONObject()
        root.put("app", JSON_APP)
        root.put("version", JSON_VERSION)
        root.put("exportedAt", exportedAt)
        val bArr = JSONArray()
        for (b in books) {
            bArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("totalPages", b.totalPages)
                    put("currentPage", b.currentPage)
                    put("status", b.status)
                    put("rating", b.rating)
                    put("coverColor", b.coverColor)
                    put("memo", b.memo)
                    put("startedAt", b.startedAt)
                    put("finishedAt", b.finishedAt)
                    put("createdAt", b.createdAt)
                    put("updatedAt", b.updatedAt)
                    put("publisher", b.publisher)
                    put("isbn", b.isbn)
                    put("description", b.description)
                    put("coverPath", b.coverPath)
                }
            )
        }
        root.put("books", bArr)
        val nArr = JSONArray()
        for (n in notes) {
            nArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("bookId", n.bookId)
                    put("text", n.text)
                    put("page", n.page)
                    put("createdAt", n.createdAt)
                }
            )
        }
        root.put("notes", nArr)
        val sArr = JSONArray()
        for (s in sessions) {
            sArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("bookId", s.bookId)
                    put("startedAt", s.startedAt)
                    put("seconds", s.seconds)
                    put("dateKey", s.dateKey)
                }
            )
        }
        root.put("sessions", sArr)
        return root.toString(2)
    }

    /** JSON 백업을 읽는다. 형식이 잘못되면 IllegalArgumentException 을 던진다. */
    fun fromJson(json: String): BackupData {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("invalid json", e)
        }
        val app = root.optString("app", "")
        if (app.isNotEmpty() && app != JSON_APP) throw IllegalArgumentException("not a reading-log backup")
        val books = ArrayList<Book>()
        val bArr = root.optJSONArray("books") ?: JSONArray()
        for (i in 0 until bArr.length()) {
            val o = bArr.optJSONObject(i) ?: continue
            val title = o.optString("title", "").trim()
            if (title.isEmpty()) continue
            val statusRaw = o.optString("status", BookStatus.READING)
            books.add(
                Book(
                    id = o.optLong("id", 0L),
                    title = title,
                    author = o.optString("author", ""),
                    totalPages = o.optInt("totalPages", 0).coerceAtLeast(0),
                    currentPage = o.optInt("currentPage", 0).coerceAtLeast(0),
                    status = if (BookStatus.isValid(statusRaw)) statusRaw else BookStatus.READING,
                    rating = o.optInt("rating", 0).coerceIn(0, 5),
                    coverColor = o.optInt("coverColor", 0).coerceIn(0, BookCovers.COLORS.lastIndex),
                    memo = o.optString("memo", ""),
                    startedAt = o.optLong("startedAt", 0L),
                    finishedAt = o.optLong("finishedAt", 0L),
                    createdAt = o.optLong("createdAt", 0L),
                    updatedAt = o.optLong("updatedAt", 0L),
                    publisher = o.optString("publisher", ""),
                    isbn = o.optString("isbn", ""),
                    description = o.optString("description", ""),
                    coverPath = o.optString("coverPath", ""),
                )
            )
        }
        val notes = ArrayList<BookNote>()
        val nArr = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until nArr.length()) {
            val o = nArr.optJSONObject(i) ?: continue
            val text = o.optString("text", "").trim()
            if (text.isEmpty()) continue
            notes.add(
                BookNote(
                    id = o.optLong("id", 0L),
                    bookId = o.optLong("bookId", 0L),
                    text = text,
                    page = o.optInt("page", 0).coerceAtLeast(0),
                    createdAt = o.optLong("createdAt", 0L),
                )
            )
        }
        val sessions = ArrayList<ReadingSession>()
        val sArr = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.optJSONObject(i) ?: continue
            val seconds = o.optInt("seconds", 0)
            if (seconds <= 0) continue
            val startedAt = o.optLong("startedAt", 0L)
            sessions.add(
                ReadingSession(
                    id = o.optLong("id", 0L),
                    bookId = o.optLong("bookId", 0L),
                    startedAt = startedAt,
                    seconds = seconds,
                    dateKey = o.optString("dateKey", Readings.dateKey(startedAt)),
                )
            )
        }
        return BackupData(books, notes, sessions)
    }
}
