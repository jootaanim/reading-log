package com.jootaanim.readinglog

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.android.gms.tasks.Tasks
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** 인터넷 도서 정보에서 찾은 책 한 권의 정보. */
data class BookInfo(
    val title: String,
    val author: String = "",
    val publisher: String = "",
    val totalPages: Int = 0,
    val isbn: String = "",
    val description: String = "",
    val coverUrl: String = "",
    val source: String = "",
)

/** OCR 이 읽은 글자 줄 하나 — boundingBox 높이(heightPx)로 글자 크기를 가늠한다. */
data class OcrLine(
    val text: String,
    val heightPx: Float,
    val top: Int = 0,
    val left: Int = 0,
)

/** 네트워크 오류(연결 실패·시간 초과)는 IOException 으로 던진다. HTTP 오류 응답은 null. */
fun interface HttpTextFetcher {
    @Throws(IOException::class)
    fun get(url: String): String?
}

fun interface HttpBytesFetcher {
    @Throws(IOException::class)
    fun get(url: String): ByteArray?
}

/** 키 없이 쓸 수 있는 공개 도서 API 호출 도우미. */
object Http {
    private const val USER_AGENT = "SimpleReadingLog/1.0 (Android)"

    @Throws(IOException::class)
    fun fetchText(url: String, connectTimeoutMs: Int = 8000, readTimeoutMs: Int = 9000): String? {
        val conn = open(url, connectTimeoutMs, readTimeoutMs)
        try {
            val code = conn.responseCode
            if (code !in 200..299) return null
            return conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            conn.disconnect()
        }
    }

    @Throws(IOException::class)
    fun fetchBytes(url: String, connectTimeoutMs: Int = 8000, readTimeoutMs: Int = 9000): ByteArray? {
        val conn = open(url, connectTimeoutMs, readTimeoutMs)
        try {
            val code = conn.responseCode
            if (code !in 200..299) return null
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String, connectTimeoutMs: Int, readTimeoutMs: Int): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
        conn.setRequestProperty("Accept", "application/json, image/*")
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.instanceFollowRedirects = true
        return conn
    }
}

/**
 * 공개 도서 API 클라이언트.
 * - 1차 Google Books API, 2차(보조/폴백) Open Library API.
 * - 검색 결과가 없으면 빈 목록/null, 네트워크 자체가 안 되면 IOException 을 던진다.
 */
interface BookApiClient {
    @Throws(IOException::class)
    fun search(query: String): List<BookInfo>

    @Throws(IOException::class)
    fun lookupByIsbn(isbn13: String): BookInfo?
}

class RemoteBookApi(
    private val textFetcher: HttpTextFetcher = HttpTextFetcher { url -> Http.fetchText(url) },
) : BookApiClient {

    override fun search(query: String): List<BookInfo> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        var networkError: IOException? = null
        // 1차: Google Books
        try {
            val json = textFetcher.get(BookApi.googleSearchUrl(q))
            if (json != null) {
                val list = BookApi.parseGoogleVolumes(json)
                if (list.isNotEmpty()) return list
            }
        } catch (e: IOException) {
            networkError = e
        }
        // 2차: Open Library
        try {
            val json = textFetcher.get(BookApi.openLibrarySearchUrl(q))
            if (json != null) {
                val list = BookApi.parseOpenLibrarySearch(json)
                if (list.isNotEmpty()) return list
            }
            networkError = null
        } catch (e: IOException) {
            if (networkError == null) networkError = e
        }
        if (networkError != null) throw networkError
        return emptyList()
    }

    override fun lookupByIsbn(isbn13: String): BookInfo? {
        val isbn = IsbnUtils.toIsbn13(isbn13) ?: return null
        var googleThrew: IOException? = null
        // 1차: Google Books (isbn:{isbn})
        try {
            val json = textFetcher.get(BookApi.googleIsbnUrl(isbn))
            if (json != null) {
                val list = BookApi.parseGoogleVolumes(json)
                val exact = list.firstOrNull { it.isbn.isEmpty() || it.isbn == isbn }
                if (exact != null) {
                    return exact.copy(
                        isbn = isbn,
                        coverUrl = exact.coverUrl.ifBlank { BookApi.openLibraryCoverUrl(isbn) },
                    )
                }
            }
        } catch (e: IOException) {
            googleThrew = e
        }
        // 2차: Open Library api/books
        var olThrew: IOException? = null
        try {
            val json = textFetcher.get(BookApi.openLibraryIsbnUrl(isbn))
            if (json != null) {
                val info = BookApi.parseOpenLibraryIsbn(json, isbn)
                if (info != null) {
                    return info.copy(coverUrl = info.coverUrl.ifBlank { BookApi.openLibraryCoverUrl(isbn) })
                }
            }
        } catch (e: IOException) {
            olThrew = e
        }
        // 두 API 모두 네트워크 오류일 때만 오류로 올린다 — 한쪽이라도 응답했으면 "결과 없음".
        if (googleThrew != null && olThrew != null) throw googleThrew
        return null
    }
}

/** Google Books · Open Library JSON 파싱과 요청 URL 만들기(순수 함수). */
object BookApi {
    const val SOURCE_GOOGLE = "google"
    const val SOURCE_OPENLIBRARY = "openlibrary"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    fun googleSearchUrl(query: String): String =
        "https://www.googleapis.com/books/v1/volumes?q=${enc(query)}&maxResults=8&printType=books"

    fun googleIsbnUrl(isbn13: String): String =
        "https://www.googleapis.com/books/v1/volumes?q=isbn:${enc(isbn13)}&maxResults=5"

    fun openLibrarySearchUrl(query: String): String =
        "https://openlibrary.org/search.json?q=${enc(query)}&limit=5"

    fun openLibraryIsbnUrl(isbn13: String): String =
        "https://openlibrary.org/api/books?bibkeys=ISBN:${enc(isbn13)}&jscmd=data&format=json"

    fun openLibraryCoverUrl(isbn13: String): String =
        "https://covers.openlibrary.org/b/isbn/${enc(isbn13)}-L.jpg"

    private fun httpsUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            else -> ""
        }
    }

    private fun joinArray(arr: JSONArray?, maxItems: Int = 3): String {
        if (arr == null) return ""
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            if (out.size >= maxItems) break
            val v = arr.optString(i, "").trim()
            if (v.isNotEmpty()) out.add(v)
        }
        return out.joinToString(", ")
    }

    /** Google Books `volumes` 응답 → 후보 목록. 누락 필드는 기본값으로 방어한다. */
    fun parseGoogleVolumes(json: String): List<BookInfo> {
        val root = try {
            JSONObject(json)
        } catch (_: Throwable) {
            return emptyList()
        }
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<BookInfo>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val vi = item.optJSONObject("volumeInfo") ?: continue
            val title = vi.optString("title", "").trim()
            if (title.isEmpty()) continue
            val authors = joinArray(vi.optJSONArray("authors"))
            val publisher = vi.optString("publisher", "").trim()
            val pages = vi.optInt("pageCount", 0).coerceAtLeast(0)
            val desc = vi.optString("description", "").trim()
            val imageLinks = vi.optJSONObject("imageLinks")
            val cover = httpsUrl(imageLinks?.optString("thumbnail", "") ?: "")
                .ifBlank { httpsUrl(imageLinks?.optString("smallThumbnail", "") ?: "") }
            var isbn13 = ""
            val ids = vi.optJSONArray("industryIdentifiers")
            if (ids != null) {
                for (j in 0 until ids.length()) {
                    val idObj = ids.optJSONObject(j) ?: continue
                    val type = idObj.optString("type", "")
                    val value = idObj.optString("identifier", "")
                    if (type == "ISBN_13") {
                        IsbnUtils.toIsbn13(value)?.let { isbn13 = it }
                        if (isbn13.isNotEmpty()) break
                    }
                }
                if (isbn13.isEmpty()) {
                    for (j in 0 until ids.length()) {
                        val idObj = ids.optJSONObject(j) ?: continue
                        val value = idObj.optString("identifier", "")
                        IsbnUtils.toIsbn13(value)?.let { isbn13 = it }
                        if (isbn13.isNotEmpty()) break
                    }
                }
            }
            out.add(
                BookInfo(
                    title = title,
                    author = authors,
                    publisher = publisher,
                    totalPages = pages,
                    isbn = isbn13,
                    description = desc,
                    coverUrl = cover,
                    source = SOURCE_GOOGLE,
                )
            )
        }
        return out
    }

    /** Open Library `search.json` 응답 → 후보 목록. */
    fun parseOpenLibrarySearch(json: String): List<BookInfo> {
        val root = try {
            JSONObject(json)
        } catch (_: Throwable) {
            return emptyList()
        }
        val docs = root.optJSONArray("docs") ?: return emptyList()
        val out = ArrayList<BookInfo>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val title = doc.optString("title", "").trim()
            if (title.isEmpty()) continue
            val author = joinArray(doc.optJSONArray("author_name"))
            val publisherArr = doc.optJSONArray("publisher")
            val publisher = if (publisherArr != null && publisherArr.length() > 0) {
                publisherArr.optString(0, "").trim()
            } else ""
            val pages = doc.optInt("number_of_pages_median", 0).coerceAtLeast(0)
            var isbn13 = ""
            val isbns = doc.optJSONArray("isbn")
            if (isbns != null) {
                for (j in 0 until isbns.length()) {
                    val v = isbns.optString(j, "")
                    IsbnUtils.toIsbn13(v)?.let { isbn13 = it }
                    if (isbn13.isNotEmpty()) break
                }
            }
            val coverId = doc.optInt("cover_i", -1)
            val cover = when {
                coverId > 0 -> "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
                isbn13.isNotEmpty() -> openLibraryCoverUrl(isbn13)
                else -> ""
            }
            out.add(
                BookInfo(
                    title = title,
                    author = author,
                    publisher = publisher,
                    totalPages = pages,
                    isbn = isbn13,
                    description = "",
                    coverUrl = cover,
                    source = SOURCE_OPENLIBRARY,
                )
            )
        }
        return out
    }

    /** Open Library `api/books?bibkeys=ISBN:...&jscmd=data` 응답 → 책 한 권. */
    fun parseOpenLibraryIsbn(json: String, isbn: String): BookInfo? {
        val root = try {
            JSONObject(json)
        } catch (_: Throwable) {
            return null
        }
        val key = "ISBN:$isbn"
        val obj = root.optJSONObject(key) ?: return null
        val title = obj.optString("title", "").trim()
        if (title.isEmpty()) return null
        val authorsArr = obj.optJSONArray("authors")
        val authors = ArrayList<String>()
        if (authorsArr != null) {
            for (i in 0 until authorsArr.length()) {
                if (authors.size >= 3) break
                val name = authorsArr.optJSONObject(i)?.optString("name", "")?.trim().orEmpty()
                if (name.isNotEmpty()) authors.add(name)
            }
        }
        val publishersArr = obj.optJSONArray("publishers")
        val publisher = publishersArr?.optJSONObject(0)?.optString("name", "")?.trim().orEmpty()
        val pages = obj.optInt("number_of_pages", 0).coerceAtLeast(0)
        val coverObj = obj.optJSONObject("cover")
        val cover = httpsUrl(coverObj?.optString("large", "") ?: "")
            .ifBlank { httpsUrl(coverObj?.optString("medium", "") ?: "") }
            .ifBlank { httpsUrl(coverObj?.optString("small", "") ?: "") }
            .ifBlank { openLibraryCoverUrl(isbn) }
        return BookInfo(
            title = title,
            author = authors.joinToString(", "),
            publisher = publisher,
            totalPages = pages,
            isbn = isbn,
            description = "",
            coverUrl = cover,
            source = SOURCE_OPENLIBRARY,
        )
    }
}

/**
 * 표지 OCR 결과에서 검색어를 만든다.
 * - 글자 높이(boundingBox 높이)가 큰 줄을 제목으로 보고 우선 선택한다.
 * - 가격·ISBN 숫자·URL 처럼 제목이 아닌 줄은 걸러낸다.
 */
object OcrQueryExtractor {
    private val NUMERIC_ONLY = Regex("^[0-9\\s\\-.,:%₩$€]+$")
    private val NOISE_WORDS = listOf("isbn", "http", "www.", ".com", "정가", "price", "가격", "euro", "₩", "€")

    fun cleanText(raw: String): String = raw.replace(Regex("\\s+"), " ").trim()

    private fun looksLikeNoise(text: String): Boolean {
        if (text.length < 2) return true
        if (NUMERIC_ONLY.matches(text)) return true
        val digits = text.count { it in '0'..'9' }
        if (text.length >= 4 && digits.toFloat() / text.length >= 0.7f) return true
        val lower = text.lowercase()
        for (w in NOISE_WORDS) {
            if (lower.contains(w)) return true
        }
        if (text.startsWith("₩") || text.startsWith("$") || text.startsWith("€")) return true
        return false
    }

    /** 글자 크기가 큰 순서로 최대 maxLines 줄을 이어 붙여 검색어 하나를 만든다. */
    fun extract(lines: List<OcrLine>, maxLines: Int = 3, maxLength: Int = 80): String {
        val candidates = ArrayList<OcrLine>()
        val seen = HashSet<String>()
        for (line in lines) {
            val text = cleanText(line.text)
            if (looksLikeNoise(text)) continue
            val key = text.lowercase()
            if (!seen.add(key)) continue
            candidates.add(line.copy(text = text))
        }
        if (candidates.isEmpty()) return ""
        val sorted = candidates.sortedWith(
            compareByDescending<OcrLine> { it.heightPx }
                .thenBy { it.top }
                .thenBy { it.left }
        )
        val parts = ArrayList<String>()
        var total = 0
        for (line in sorted) {
            if (parts.size >= maxLines) break
            val add = if (parts.isEmpty()) line.text.length else line.text.length + 1
            if (parts.isNotEmpty() && total + add > maxLength) continue
            parts.add(line.text)
            total += add
        }
        return parts.joinToString(" ").take(maxLength).trim()
    }
}

/** 온디바이스 OCR 엔진 — 실제 구현은 ML Kit, 테스트에서는 가짜 엔진을 끼워 넣는다. */
interface OcrEngine {
    @Throws(Exception::class)
    fun recognize(bitmap: Bitmap): List<OcrLine>
}

/**
 * Google ML Kit Text Recognition (한국어 + 라틴 문자) 번들 모델.
 * 두 인식기를 같은 이미지에 돌려 줄을 합치고, 글자 상자는 boundingBox 높이를 그대로 쓴다.
 */
class MlKitOcrEngine : OcrEngine {
    override fun recognize(bitmap: Bitmap): List<OcrLine> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val korean = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val out = ArrayList<OcrLine>()
        val seen = HashSet<String>()
        try {
            val kResult = try {
                Tasks.await(korean.process(image), 25, TimeUnit.SECONDS)
            } catch (_: Throwable) {
                null
            }
            collectLines(kResult, out, seen)
            val lResult = try {
                Tasks.await(latin.process(image), 25, TimeUnit.SECONDS)
            } catch (_: Throwable) {
                null
            }
            collectLines(lResult, out, seen)
        } finally {
            try {
                korean.close()
            } catch (_: Throwable) {
            }
            try {
                latin.close()
            } catch (_: Throwable) {
            }
        }
        return out
    }

    private fun collectLines(result: Text?, out: MutableList<OcrLine>, seen: MutableSet<String>) {
        if (result == null) return
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val text = OcrQueryExtractor.cleanText(line.text)
                if (text.isEmpty()) continue
                if (!seen.add(text.lowercase())) continue
                val box = line.boundingBox
                val height = box?.height()?.toFloat()
                    ?: line.cornerPoints?.let { pts ->
                        if (pts.size >= 4) (pts.maxOf { it.y } - pts.minOf { it.y }).toFloat() else 0f
                    } ?: 0f
                out.add(OcrLine(text = text, heightPx = height, top = box?.top ?: 0, left = box?.left ?: 0))
            }
        }
    }
}
