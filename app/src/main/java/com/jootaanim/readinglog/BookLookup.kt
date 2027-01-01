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
import java.util.Locale
import java.util.concurrent.TimeUnit

/** 검색 범위 — 전체(제목·저자 자연 검색) / 제목 / 저자. */
enum class SearchScope { ALL, TITLE, AUTHOR }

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
    /** Google Books `volumeInfo.language` / Open Library language (보통 "ko", "en" ….). 모르면 빈 문자열. */
    val language: String = "",
    /** 응답의 모든 industryIdentifiers 를 ISBN-13 으로 정규화한 목록(정확 ISBN 일치 판별용). */
    val identifiers: List<String> = emptyList(),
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
        conn.setRequestProperty("Accept", "application/json, text/html;q=0.9, image/*")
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

    /** 검색 범위(전체/제목/저자)를 지정한 검색. 기본 구현은 범위 없이 검색한다. */
    @Throws(IOException::class)
    fun search(query: String, scope: SearchScope): List<BookInfo> = search(query)

    @Throws(IOException::class)
    fun lookupByIsbn(isbn13: String): BookInfo?
}

class RemoteBookApi(
    private val textFetcher: HttpTextFetcher = HttpTextFetcher { url -> Http.fetchText(url) },
    /** 앱 UI 언어가 한국어인지 — 한국어 ISBN·한글 검색어가 아니어도 한국어판을 먼저 찾는다. */
    private val koreanUi: () -> Boolean = { Locale.getDefault().language == "ko" },
    /** 국립중앙도서관 ISBN 서지정보 OpenAPI 인증키(런타임 설정값 또는 빌드타임 값). 비어 있으면 건너뛴다. */
    private val nlCertKey: () -> String = { "" },
) : BookApiClient {

    private fun wantsKorean(text: String): Boolean =
        koreanUi() || BookApi.containsHangul(text) || IsbnUtils.isKoreanIsbn(text)

    override fun search(query: String): List<BookInfo> = search(query, SearchScope.ALL)

    override fun search(query: String, scope: SearchScope): List<BookInfo> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val preferKorean = wantsKorean(q)
        val koreanContext = BookApi.containsHangul(q) || IsbnUtils.isKoreanIsbn(q)
        val collected = ArrayList<BookInfo>()
        var anyAnswered = false
        var firstError: IOException? = null

        fun fetch(url: String, parse: (String) -> List<BookInfo>): List<BookInfo> {
            return try {
                val body = textFetcher.get(url)
                anyAnswered = true
                if (body != null) parse(body) else emptyList()
            } catch (e: IOException) {
                if (firstError == null) firstError = e
                emptyList()
            }
        }

        // 1순위: 국립중앙도서관 ISBN 서지정보 OpenAPI (인증키가 설정된 경우 · 한국어 질의)
        val nlKey = nlCertKey().trim()
        if (koreanContext && nlKey.isNotEmpty()) {
            val nl = fetch(BookApi.nlSearchUrl(nlKey, q, scope)) { BookApi.parseNlSearch(it) }
            if (nl.isNotEmpty()) {
                val ranked = BookApi.koreanFirst(collected + nl)
                if (ranked.any { BookApi.isKoreanCandidate(it) }) {
                    return BookApi.filterForQuery(ranked, koreanContext = true)
                }
                collected.addAll(nl)
            }
        }

        // 2순위: 한국어 질의(한글 검색어·한국 ISBN) — 공개 한국 도서 검색(알라딘, 키 불필요)
        if (koreanContext) {
            val aladin = fetch(BookApi.aladinSearchUrl(q)) { BookApi.parseAladinSearch(it) }
            if (aladin.isNotEmpty()) {
                val ranked = BookApi.koreanFirst(collected + aladin)
                if (ranked.any { BookApi.isKoreanCandidate(it) }) {
                    return BookApi.filterForQuery(ranked, koreanContext = true)
                }
                collected.addAll(aladin)
            }
        }

        // 3순위: Google Books — 한국어 우선이면 1차 langRestrict=ko → 결과가 없으면 언어 제한 해제.
        // 범위(제목/저자) 연산자로 결과가 없으면 일반 검색어로 한 번 더 시도.
        val attempts = ArrayList<Pair<SearchScope, String?>>()
        if (preferKorean) attempts.add(scope to BookApi.LANG_KO)
        attempts.add(scope to null)
        if (scope != SearchScope.ALL) {
            if (preferKorean) attempts.add(SearchScope.ALL to BookApi.LANG_KO)
            attempts.add(SearchScope.ALL to null)
        }
        val googleResults = ArrayList<BookInfo>()
        for ((sc, lang) in attempts) {
            val list = fetch(BookApi.googleSearchUrl(q, sc, lang)) { BookApi.parseGoogleVolumes(it) }
            googleResults.addAll(list)
            if (list.isEmpty()) continue
            if (preferKorean) {
                if (list.any { BookApi.isKoreanCandidate(it) }) break
            } else {
                break
            }
        }
        var merged = BookApi.koreanFirst(collected + googleResults)
        if (merged.isNotEmpty() && (!preferKorean || merged.any { BookApi.isKoreanCandidate(it) })) {
            return BookApi.filterForQuery(merged, koreanContext)
        }

        // 4순위(마지막): Open Library — 한국어 질의에서는 로마자 레코드를 걸러 한글만 인정한다.
        val openLibrary = fetch(BookApi.openLibrarySearchUrl(q, scope)) { BookApi.parseOpenLibrarySearch(it) }
        merged = BookApi.filterForQuery(BookApi.koreanFirst(collected + googleResults + openLibrary), koreanContext)
        if (merged.isNotEmpty()) return merged
        // 모든 시도가 네트워크 오류일 때만 오류로 올린다 — 한 쪽이라도 응답했으면 "결과 없음".
        if (!anyAnswered && firstError != null) throw firstError
        return emptyList()
    }

    private fun finishIsbn(info: BookInfo, isbn: String): BookInfo =
        info.copy(
            isbn = isbn,
            identifiers = (info.identifiers + isbn).distinct(),
            coverUrl = info.coverUrl.ifBlank { BookApi.openLibraryCoverUrl(isbn) },
        )

    override fun lookupByIsbn(isbn13: String): BookInfo? {
        val isbn = IsbnUtils.toIsbn13(isbn13) ?: return null
        val preferKorean = wantsKorean(isbn)
        val koreanIsbn = IsbnUtils.isKoreanIsbn(isbn)
        val collected = ArrayList<BookInfo>()
        var anyAnswered = false
        var firstError: IOException? = null

        fun fetch(url: String, parse: (String) -> List<BookInfo>): List<BookInfo> {
            return try {
                val body = textFetcher.get(url)
                anyAnswered = true
                if (body != null) parse(body) else emptyList()
            } catch (e: IOException) {
                if (firstError == null) firstError = e
                emptyList()
            }
        }

        // 1순위: 국립중앙도서관 ISBN 서지정보 OpenAPI (인증키가 설정된 경우 · 한국 ISBN)
        val nlKey = nlCertKey().trim()
        if (koreanIsbn && nlKey.isNotEmpty()) {
            collected.addAll(fetch(BookApi.nlIsbnUrl(nlKey, isbn)) { BookApi.parseNlSearch(it) })
            val fromNl = BookApi.pickBestIsbnCandidate(collected, isbn)
            if (fromNl != null && BookApi.isKoreanCandidate(fromNl)) return finishIsbn(fromNl, isbn)
        }

        // 2순위: 한국 ISBN 이면 공개 한국 도서 검색(알라딘)에서 한글 정보를 먼저 찾는다.
        if (koreanIsbn) {
            collected.addAll(fetch(BookApi.aladinIsbnUrl(isbn)) { BookApi.parseAladinSearch(it) })
            val fromAladin = BookApi.pickBestIsbnCandidate(collected, isbn)
            if (fromAladin != null && BookApi.isKoreanCandidate(fromAladin)) return finishIsbn(fromAladin, isbn)
        }

        // 3순위: Google Books — 한국어 우선이면 langRestrict=ko → 언어 제한 없음(폴백)
        if (preferKorean) {
            collected.addAll(fetch(BookApi.googleIsbnUrl(isbn, BookApi.LANG_KO)) { BookApi.parseGoogleVolumes(it) })
            val korean = BookApi.pickBestIsbnCandidate(collected, isbn)
            if (korean != null && BookApi.isKoreanCandidate(korean)) return finishIsbn(korean, isbn)
        }
        collected.addAll(fetch(BookApi.googleIsbnUrl(isbn, null)) { BookApi.parseGoogleVolumes(it) })
        val best = BookApi.pickBestIsbnCandidate(collected, isbn)
        if (best != null && (!koreanIsbn || BookApi.isKoreanCandidate(best))) return finishIsbn(best, isbn)

        // 4순위(마지막): Open Library — 한국 ISBN 은 한글 정보가 있을 때만 인정한다(로마자 레코드 거부).
        collected.addAll(
            fetch(BookApi.openLibraryIsbnUrl(isbn)) { BookApi.parseOpenLibraryIsbn(it, isbn)?.let { b -> listOf(b) } ?: emptyList() }
        )
        val bestAll = BookApi.pickBestIsbnCandidate(collected, isbn)
        if (bestAll != null && (!koreanIsbn || BookApi.isKoreanCandidate(bestAll))) return finishIsbn(bestAll, isbn)
        // 모든 시도가 네트워크 오류일 때만 오류로 올린다 — 한 쪽이라도 응답했으면 "결과 없음".
        if (!anyAnswered && firstError != null) throw firstError
        return null
    }
}

/** Google Books · Open Library JSON 파싱과 요청 URL 만들기(순수 함수). */
object BookApi {
    const val SOURCE_GOOGLE = "google"
    const val SOURCE_OPENLIBRARY = "openlibrary"
    const val SOURCE_ALADIN = "aladin"
    const val SOURCE_NL = "nlkorea"
    const val LANG_KO = "ko"

    private val HANGUL = Regex("[\\uAC00-\\uD7A3\\u1100-\\u11FF\\u3130-\\u318F]")
    /** 매쿤·라이샤워 로마자 표기의 구분 기호(ŏ·ŭ·Ŏ·Ŭ). */
    private val MCCUNE_REISCHAUER = Regex("[\\u014F\\u016D\\u014E\\u016C]")
    private val LATIN_LETTER = Regex("[A-Za-z]")

    /** 한글(가-힣·자모)이 하나라도 들어 있는지. */
    fun containsHangul(text: String): Boolean = HANGUL.containsMatchIn(text)

    /** 매쿤·라이샤워식 로마자 표기 구분 기호가 들어 있는지. */
    fun hasRomanizationDiacritics(text: String): Boolean = MCCUNE_REISCHAUER.containsMatchIn(text)

    /** 한글이 전혀 없이 매쿤·라이샤워 로마자로만 적힌 문자열인지. 예: "Chichŏk taehwa rŭl wihan nŏlko". */
    fun isRomanizedKoreanText(text: String): Boolean =
        text.isNotBlank() && !containsHangul(text) && hasRomanizationDiacritics(text)

    /** 제목·저자·출판사 중 한글이 있는 실제 한글 판본 후보인지. */
    fun isHangulCandidate(info: BookInfo): Boolean =
        containsHangul(info.title) || containsHangul(info.author) || containsHangul(info.publisher)

    /**
     * 한글이 전혀 없는 로마자 표기 한국 도서 레코드인지.
     * Open Library 가 한국 ISBN 에 대해 매쿤·라이샤워 로마자 제목·저자(language=ko)를 돌려주는 경우를 잡는다.
     */
    fun isRomanizedKorean(info: BookInfo): Boolean {
        if (isHangulCandidate(info)) return false
        val text = "${info.title} ${info.author} ${info.publisher}"
        if (hasRomanizationDiacritics(text)) return true
        return info.language.equals(LANG_KO, ignoreCase = true) && LATIN_LETTER.containsMatchIn(text)
    }

    /** Google Books·Open Library 언어 코드를 소문자 ISO 코드(ko, en …)로 맞춘다. */
    fun normalizeLanguage(raw: String): String {
        val value = raw.trim().lowercase(Locale.ROOT)
        if (value.isEmpty()) return ""
        val core = value.substringAfterLast('/').substringAfterLast(':').trim()
        return when (core) {
            "kor", "ko", "korean" -> "ko"
            "eng", "en", "english" -> "en"
            "jpn", "ja", "japanese" -> "ja"
            "chi", "zho", "zh", "chinese" -> "zh"
            "spa", "es" -> "es"
            "por", "pt" -> "pt"
            "ger", "deu", "de" -> "de"
            "fre", "fra", "fr" -> "fr"
            "ind", "id" -> "id"
            "vie", "vi" -> "vi"
            else -> core
        }
    }

    /**
     * 한국어 판본 후보인지 — 제목·저자·출판사에 실제 한글이 포함된 경우만.
     * 언어 코드가 ko 여도 로마자 표기뿐인 Open Library 레코드는 한국어 후보로 치지 않는다.
     */
    fun isKoreanCandidate(info: BookInfo): Boolean = isHangulCandidate(info)

    /** 외국어 판본으로 보이는지 — 언어가 한국어가 아닌 것으로 확인되고 한글 표기가 전혀 없음. */
    fun isForeignEdition(info: BookInfo): Boolean =
        info.language.isNotBlank() && !info.language.equals(LANG_KO, ignoreCase = true) &&
            !containsHangul(info.title) && !containsHangul(info.author) && !containsHangul(info.publisher)

    /**
     * ISBN 이 같은 책의 중복 후보를 정리한다(ISBN 이 있으면 ISBN, 없으면 제목+저자).
     * 같은 ISBN 에 다른 언어 판본이 섞여 있으면 한국어 판본을 남긴다.
     */
    fun dedupeBooks(list: List<BookInfo>): List<BookInfo> {
        val index = HashMap<String, Int>()
        val out = ArrayList<BookInfo>()
        for (b in list) {
            val key = if (b.isbn.isNotBlank()) "isbn:${b.isbn}"
            else "t:${b.title.trim().lowercase(Locale.ROOT)}|${b.author.trim().lowercase(Locale.ROOT)}"
            val at = index[key]
            if (at == null) {
                index[key] = out.size
                out.add(b)
            } else if (!isKoreanCandidate(out[at]) && isKoreanCandidate(b)) {
                out[at] = b
            }
        }
        return out
    }

    /**
     * 후보 순위 — 실제 한글(3) > 언어만 ko(2) > 기타 외국어(1) > 로마자 표기 한국 도서(0).
     * 한글이 하나라도 있으면 로마자 레코드보다 항상 위에 온다.
     */
    fun candidateRank(info: BookInfo): Int = when {
        isRomanizedKorean(info) -> 0
        isHangulCandidate(info) -> 3
        info.language.equals(LANG_KO, ignoreCase = true) -> 2
        else -> 1
    }

    /** 한국어 후보(실제 한글 포함)를 최우선으로 정렬한다. 같은 순위는 원래 순서를 유지. */
    fun koreanFirst(list: List<BookInfo>): List<BookInfo> =
        dedupeBooks(list).sortedByDescending { candidateRank(it) }

    /** 한국어 질의(한글 검색어·한국 ISBN)에서는 로마자 표기 레코드를 결과에서 제외한다. */
    fun filterForQuery(list: List<BookInfo>, koreanContext: Boolean): List<BookInfo> =
        koreanFirst(if (koreanContext) list.filterNot { isRomanizedKorean(it) } else list)

    /**
     * ISBN 조회 결과 여러 판본이 섞였을 때 가장 적합한 하나를 고른다.
     * 1) 요청 ISBN 과 정확히 일치하는 industryIdentifiers 를 가진 항목 우선(없으면 전체)
     * 2) 그중 한국어 판본 우선
     */
    fun pickBestIsbnCandidate(candidates: List<BookInfo>, isbn: String): BookInfo? {
        if (candidates.isEmpty()) return null
        val exact = candidates.filter {
            it.isbn == isbn || it.identifiers.contains(isbn) ||
                (it.isbn.isEmpty() && it.identifiers.isEmpty())
        }
        val pool = if (exact.isNotEmpty()) exact else candidates
        return koreanFirst(pool).firstOrNull()
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun quotePhrase(q: String): String = "\"" + q.replace("\"", "") + "\""

    fun googleSearchUrl(
        query: String,
        scope: SearchScope = SearchScope.ALL,
        langRestrict: String? = null,
    ): String {
        val q = when (scope) {
            SearchScope.ALL -> query.trim()
            SearchScope.TITLE -> "intitle:" + quotePhrase(query.trim())
            SearchScope.AUTHOR -> "inauthor:" + quotePhrase(query.trim())
        }
        val sb = StringBuilder("https://www.googleapis.com/books/v1/volumes?q=").append(enc(q))
        if (!langRestrict.isNullOrBlank()) sb.append("&langRestrict=").append(enc(langRestrict))
        sb.append("&maxResults=8&printType=books")
        return sb.toString()
    }

    fun googleIsbnUrl(isbn13: String, langRestrict: String? = null): String {
        val sb = StringBuilder("https://www.googleapis.com/books/v1/volumes?q=isbn:").append(enc(isbn13))
        if (!langRestrict.isNullOrBlank()) sb.append("&langRestrict=").append(enc(langRestrict))
        sb.append("&maxResults=5")
        return sb.toString()
    }

    /** 알라딘 공개 도서 검색(HTML) — API 키 없이 한글 제목·저자·출판사·표지를 돌려준다. */
    fun aladinSearchUrl(query: String): String =
        "https://www.aladin.co.kr/search/wsearchresult.aspx?SearchTarget=Book&SearchWord=${enc(query.trim())}"

    fun aladinIsbnUrl(isbn13: String): String = aladinSearchUrl(isbn13)

    /** 국립중앙도서관 ISBN 서지정보 OpenAPI — ISBN 조회(인증키 필요). */
    fun nlIsbnUrl(certKey: String, isbn13: String): String =
        "https://www.nl.go.kr/seoji/SearchApi.do?cert_key=${enc(certKey.trim())}" +
            "&result_style=json&page_no=1&page_size=10&isbn=${enc(isbn13.trim())}"

    /** 국립중앙도서관 ISBN 서지정보 OpenAPI — 표제/저자 검색(인증키 필요). */
    fun nlSearchUrl(certKey: String, query: String, scope: SearchScope = SearchScope.ALL): String {
        val field = if (scope == SearchScope.AUTHOR) "author" else "title"
        return "https://www.nl.go.kr/seoji/SearchApi.do?cert_key=${enc(certKey.trim())}" +
            "&result_style=json&page_no=1&page_size=10&$field=${enc(query.trim())}"
    }

    fun openLibrarySearchUrl(query: String, scope: SearchScope = SearchScope.ALL): String {
        val field = when (scope) {
            SearchScope.TITLE -> "title"
            SearchScope.AUTHOR -> "author"
            SearchScope.ALL -> "q"
        }
        return "https://openlibrary.org/search.json?${field}=${enc(query.trim())}&limit=5"
    }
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
            val identifiers = ArrayList<String>()
            val ids = vi.optJSONArray("industryIdentifiers")
            if (ids != null) {
                for (j in 0 until ids.length()) {
                    val idObj = ids.optJSONObject(j) ?: continue
                    val type = idObj.optString("type", "")
                    val value = idObj.optString("identifier", "")
                    IsbnUtils.toIsbn13(value)?.let { id13 ->
                        if (!identifiers.contains(id13)) identifiers.add(id13)
                        if (type == "ISBN_13" && isbn13.isEmpty()) isbn13 = id13
                    }
                }
                if (isbn13.isEmpty() && identifiers.isNotEmpty()) isbn13 = identifiers[0]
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
                    language = normalizeLanguage(vi.optString("language", "")),
                    identifiers = identifiers,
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
            val identifiers = ArrayList<String>()
            val isbns = doc.optJSONArray("isbn")
            if (isbns != null) {
                for (j in 0 until isbns.length()) {
                    val v = isbns.optString(j, "")
                    IsbnUtils.toIsbn13(v)?.let { id13 ->
                        if (!identifiers.contains(id13)) identifiers.add(id13)
                        if (isbn13.isEmpty()) isbn13 = id13
                    }
                }
            }
            val languages = doc.optJSONArray("language")
            var language = ""
            if (languages != null) {
                for (j in 0 until languages.length()) {
                    val lang = normalizeLanguage(languages.optString(j, ""))
                    if (lang.isNotEmpty()) {
                        language = lang
                        if (lang == LANG_KO) break
                    }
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
                    language = language,
                    identifiers = identifiers,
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
        val languagesArr = obj.optJSONArray("languages")
        var language = ""
        if (languagesArr != null) {
            for (i in 0 until languagesArr.length()) {
                val raw = languagesArr.optJSONObject(i)?.optString("key", "").orEmpty()
                val lang = normalizeLanguage(raw)
                if (lang.isNotEmpty()) {
                    language = lang
                    if (lang == LANG_KO) break
                }
            }
        }
        return BookInfo(
            title = title,
            author = authors.joinToString(", "),
            publisher = publisher,
            totalPages = pages,
            isbn = isbn,
            description = "",
            coverUrl = cover,
            source = SOURCE_OPENLIBRARY,
            language = language,
            identifiers = listOf(isbn),
        )
    }

    // ───────────── 알라딘 공개 검색 HTML 파싱 ─────────────

    private val ALADIN_BLOCK = Regex("class\\s*=\\s*[\"']browse_list_box")
    private val ALADIN_TITLE = Regex("<span\\s+class=\"b_book_t\"[^>]*>(.*?)</span>", RegexOption.DOT_MATCHES_ALL)
    private val ALADIN_AUTHOR = Regex("AuthorSearch=[^\"]*\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)
    private val ALADIN_PUBLISHER = Regex("PublisherSearch=[^\"]*\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)
    private val ALADIN_IMG = Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val HTML_SRC = Regex("(?:^|\\s)src\\s*=\\s*[\"']([^\"']+)[\"']")
    private val ALADIN_ISBN_ATTR = Regex("isbn\\s*=\\s*['\"]([0-9Xx]{10,13})['\"]")
    private val ALADIN_COVER_ISBN = Regex("/([0-9]{9}[0-9Xx])_\\d+\\.jpg")
    private val ALADIN_CATEGORY_PREFIX = Regex("^\\[[^\\]]+\\]\\s*")
    private val HTML_ENTITY = Regex("&(#x?[0-9A-Fa-f]+|[a-zA-Z]+);")
    private val TAGS = Regex("<[^>]+>")
    private val SPACES = Regex("\\s+")

    private fun decodeHtmlEntities(text: String): String {
        if (!text.contains('&')) return text
        return HTML_ENTITY.replace(text) { m ->
            val e = m.groupValues[1]
            when {
                e == "amp" -> "&"
                e == "lt" -> "<"
                e == "gt" -> ">"
                e == "quot" -> "\""
                e == "apos" || e == "#39" -> "'"
                e == "nbsp" -> " "
                e.startsWith("#x") || e.startsWith("#X") ->
                    e.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
                e.startsWith("#") ->
                    e.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
                else -> m.value
            }
        }
    }

    private fun cleanAladinText(raw: String): String =
        decodeHtmlEntities(TAGS.replace(raw, " ")).replace(SPACES, " ").trim()

    /**
     * 알라딘 공개 검색 결과 HTML → 후보 목록.
     * 결과 블록(`div.browse_list_box`)마다 제목·저자·출판사·표지·ISBN(있으면)을 뽑는다.
     * 로그인·API 키 없이 받은 실제 한글 HTML만 파싱하며, 형식이 다르면 빈 목록으로 안전하게 돌아간다.
     */
    fun parseAladinSearch(html: String): List<BookInfo> {
        if (html.isBlank() || !html.contains("browse_list_box")) return emptyList()
        val blocks = ALADIN_BLOCK.split(html).drop(1)
        val out = ArrayList<BookInfo>()
        for (block in blocks) {
            val rawTitle = ALADIN_TITLE.find(block)?.groupValues?.get(1) ?: continue
            val title = cleanAladinText(rawTitle).replace(ALADIN_CATEGORY_PREFIX, "").trim()
            if (title.isEmpty()) continue
            val authors = ALADIN_AUTHOR.findAll(block)
                .map { cleanAladinText(it.groupValues[1]) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(3)
                .joinToString(", ")
            val publisher = ALADIN_PUBLISHER.find(block)?.let { cleanAladinText(it.groupValues[1]) }.orEmpty()
            val coverTag = ALADIN_IMG.findAll(block).map { it.value }.firstOrNull { it.contains("front_cover") }
            val rawCover = coverTag?.let { HTML_SRC.find(it)?.groupValues?.get(1) }.orEmpty()
            val cover = httpsUrl(decodeHtmlEntities(rawCover)).let {
                if (it.contains("/cover200/")) it.replace("/cover200/", "/cover500/") else it
            }
            val isbnRaw = ALADIN_ISBN_ATTR.find(block)?.groupValues?.get(1)
                ?: ALADIN_COVER_ISBN.find(rawCover)?.groupValues?.get(1)
            val isbn13 = isbnRaw?.let { IsbnUtils.toIsbn13(it) }.orEmpty()
            out.add(
                BookInfo(
                    title = title,
                    author = authors,
                    publisher = publisher,
                    totalPages = 0,
                    isbn = isbn13,
                    description = "",
                    coverUrl = cover,
                    source = SOURCE_ALADIN,
                    language = LANG_KO,
                    identifiers = if (isbn13.isNotEmpty()) listOf(isbn13) else emptyList(),
                )
            )
        }
        return out
    }

    // ───────────── 국립중앙도서관 ISBN 서지정보 JSON 파싱 ─────────────

    private val NL_ROLE_PREFIX = Regex("^(지은이|글쓴이|저자|옮긴이|역자|엮은이|감수자?)\\s*[:：]\\s*")
    private val NL_ROLE_SUFFIX = Regex("\\s*(지음|옮김|엮음|감수|글|저)\\s*$")
    private val NL_DIGITS = Regex("\\d+")

    private fun cleanNlAuthor(raw: String): String {
        val text = cleanAladinText(raw)
        if (text.isEmpty()) return ""
        val names = ArrayList<String>()
        for (part in text.split(';')) {
            val name = part.trim()
                .replace(NL_ROLE_PREFIX, "")
                .replace(NL_ROLE_SUFFIX, "")
                .trim()
            if (name.isNotEmpty() && !names.contains(name)) names.add(name)
        }
        return names.take(3).joinToString(", ")
    }

    /**
     * 국립중앙도서관 ISBN 서지정보 OpenAPI(`result_style=json`) 응답 → 후보 목록.
     * - docs 배열의 TITLE·AUTHOR·PUBLISHER·EA_ISBN·PAGE·TITLE_URL·BOOK_INTRODUCTION 을 읽는다.
     * - 인증키 오류({"RESULT":"ERROR",...})이거나 형식이 다르면 빈 목록으로 안전하게 돌아간다.
     */
    fun parseNlSearch(json: String): List<BookInfo> {
        val root = try {
            JSONObject(json)
        } catch (_: Throwable) {
            return emptyList()
        }
        val docs = root.optJSONArray("docs") ?: return emptyList()
        val out = ArrayList<BookInfo>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val title = cleanAladinText(doc.optString("TITLE", ""))
            if (title.isEmpty()) continue
            val author = cleanNlAuthor(doc.optString("AUTHOR", ""))
            val publisher = cleanAladinText(doc.optString("PUBLISHER", ""))
            val pageText = doc.optString("PAGE", "").trim()
            val pages = NL_DIGITS.find(pageText)?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val cover = httpsUrl(decodeHtmlEntities(doc.optString("TITLE_URL", "").trim()))
            val description = cleanAladinText(doc.optString("BOOK_INTRODUCTION", ""))
            val isbn13 = IsbnUtils.toIsbn13(doc.optString("EA_ISBN", "").trim()).orEmpty()
            out.add(
                BookInfo(
                    title = title,
                    author = author,
                    publisher = publisher,
                    totalPages = pages,
                    isbn = isbn13,
                    description = description,
                    coverUrl = cover,
                    source = SOURCE_NL,
                    language = LANG_KO,
                    identifiers = if (isbn13.isNotEmpty()) listOf(isbn13) else emptyList(),
                )
            )
        }
        return out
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
