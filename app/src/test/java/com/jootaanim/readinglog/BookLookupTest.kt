package com.jootaanim.readinglog

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/**
 * v1.0.2 — ISBN 검증/정규화, Google Books·Open Library JSON 파싱, OCR 검색어 추출, 표지 저장소, DB 마이그레이션.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BookLookupTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
    }

    @After
    fun tearDown() {
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    // ───────────── ISBN ─────────────

    @Test
    fun isbn_validateNormalize_andConvert10to13() {
        assertTrue(IsbnUtils.isValidIsbn13("9791162540640"))
        assertTrue(IsbnUtils.isValidIsbn13("978-89-349-7246-4"))
        assertFalse("체크섬 틀림", IsbnUtils.isValidIsbn13("9791162540641"))
        assertFalse("ISBN 이 아닌 EAN-13(880…)", IsbnUtils.isValidIsbn13("8801234567890"))
        assertFalse(IsbnUtils.isValidIsbn13("12345"))

        assertTrue(IsbnUtils.isValidIsbn10("0062316095"))
        assertTrue(IsbnUtils.isValidIsbn10("0-306-40615-2"))
        assertFalse(IsbnUtils.isValidIsbn10("0062316096"))
        assertEquals("9780062316097", IsbnUtils.toIsbn13("0062316095"))
        assertEquals("9788934972464", IsbnUtils.toIsbn13("978-89-349-7246-4"))
        assertNull(IsbnUtils.toIsbn13("not an isbn"))

        assertEquals("9788934972464", IsbnUtils.normalize("978-89-349-7246-4 "))
    }

    @Test
    fun isbn_extractFromBarcodeAndText() {
        assertEquals("9788934972464", IsbnUtils.extract("9788934972464"))
        assertEquals("9788934972464", IsbnUtils.extract("ISBN 978-89-349-7246-4"))
        assertEquals("9780062316097", IsbnUtils.extract("ISBN 0-06-231609-5 published"))
        assertEquals("9788934972464", IsbnUtils.extract("정가 18,000원 / ISBN:978-89-349-7246-4 / 김영사"))
        assertNull(IsbnUtils.extract("8801234567890"))
        assertNull(IsbnUtils.extract("1234567890123"))
        assertNull(IsbnUtils.extract(""))
    }

    // ───────────── Google Books / Open Library 파싱 ─────────────

    private val googleKorean = """
        {"kind":"books#volumes","totalItems":1,"items":[{"id":"abc","volumeInfo":{
          "title":"아주 작은 습관의 힘","authors":["제임스 클리어"],"publisher":"비즈니스북스",
          "pageCount":360,"description":"작은 습관이 만드는 큰 변화",
          "industryIdentifiers":[{"type":"ISBN_13","identifier":"9791162540640"},{"type":"ISBN_10","identifier":"1162540640"}],
          "imageLinks":{"thumbnail":"http://books.google.com/books/content?id=abc&printsec=frontcover&img=1&zoom=1"}
        }}]}
    """.trimIndent()

    private val googleEnglish = """
        {"items":[{"volumeInfo":{"title":"Sapiens","authors":["Yuval Noah Harari"],"publisher":"Harper",
          "pageCount":512,"industryIdentifiers":[{"type":"ISBN_10","identifier":"0062316095"}],
          "imageLinks":{"smallThumbnail":"http://example.com/s.jpg"}}}]}
    """.trimIndent()

    @Test
    fun parseGoogleVolumes_readsKoreanAndEnglishBooks() {
        val ko = BookApi.parseGoogleVolumes(googleKorean)
        assertEquals(1, ko.size)
        assertEquals("아주 작은 습관의 힘", ko[0].title)
        assertEquals("제임스 클리어", ko[0].author)
        assertEquals("비즈니스북스", ko[0].publisher)
        assertEquals(360, ko[0].totalPages)
        assertEquals("9791162540640", ko[0].isbn)
        assertEquals("작은 습관이 만드는 큰 변화", ko[0].description)
        assertTrue("http 표지 주소는 https 로 바뀐다", ko[0].coverUrl.startsWith("https://books.google.com/"))
        assertEquals(BookApi.SOURCE_GOOGLE, ko[0].source)

        val en = BookApi.parseGoogleVolumes(googleEnglish)
        assertEquals("Sapiens", en[0].title)
        assertEquals("Yuval Noah Harari", en[0].author)
        assertEquals(512, en[0].totalPages)
        assertEquals("ISBN-10 도 ISBN-13 으로", "9780062316097", en[0].isbn)
        assertTrue(en[0].coverUrl.startsWith("https://example.com/s.jpg"))
    }

    @Test
    fun parseGoogleVolumes_toleratesMissingFieldsAndBrokenJson() {
        val minimal = BookApi.parseGoogleVolumes("""{"items":[{"volumeInfo":{"title":"제목만"}},{"volumeInfo":{}},{}]}""")
        assertEquals(1, minimal.size)
        assertEquals("제목만", minimal[0].title)
        assertEquals("", minimal[0].author)
        assertEquals("", minimal[0].publisher)
        assertEquals(0, minimal[0].totalPages)
        assertEquals("", minimal[0].isbn)
        assertEquals("", minimal[0].coverUrl)
        assertEquals("", minimal[0].description)

        assertTrue(BookApi.parseGoogleVolumes("not json").isEmpty())
        assertTrue(BookApi.parseGoogleVolumes("""{"totalItems":0}""").isEmpty())
    }

    private val openLibrarySearch = """
        {"numFound":1,"docs":[{"title":"사피엔스","author_name":["유발 하라리"],"publisher":["김영사"],
          "number_of_pages_median":636,"isbn":["9788934972464","8934972467"],"cover_i":12345}]}
    """.trimIndent()

    @Test
    fun parseOpenLibrarySearch_readsDocs() {
        val list = BookApi.parseOpenLibrarySearch(openLibrarySearch)
        assertEquals(1, list.size)
        assertEquals("사피엔스", list[0].title)
        assertEquals("유발 하라리", list[0].author)
        assertEquals("김영사", list[0].publisher)
        assertEquals(636, list[0].totalPages)
        assertEquals("9788934972464", list[0].isbn)
        assertEquals("https://covers.openlibrary.org/b/id/12345-M.jpg", list[0].coverUrl)
        assertEquals(BookApi.SOURCE_OPENLIBRARY, list[0].source)

        // 표지 id 가 없으면 ISBN 표지 주소로 대체
        val noCover = BookApi.parseOpenLibrarySearch("""{"docs":[{"title":"제목","isbn":["9788934972464"]}]}""")
        assertEquals("https://covers.openlibrary.org/b/isbn/9788934972464-L.jpg", noCover[0].coverUrl)
        assertEquals("", noCover[0].author)
        assertEquals(0, noCover[0].totalPages)

        assertTrue(BookApi.parseOpenLibrarySearch("oops").isEmpty())
        assertTrue(BookApi.parseOpenLibrarySearch("""{"numFound":0,"docs":[]}""").isEmpty())
    }

    private val openLibraryIsbn = """
        {"ISBN:9788934972464":{"title":"사피엔스","authors":[{"name":"유발 하라리"}],
          "publishers":[{"name":"김영사"}],"number_of_pages":636,
          "cover":{"small":"https://covers.openlibrary.org/b/id/1-S.jpg","large":"https://covers.openlibrary.org/b/id/1-L.jpg"}}}
    """.trimIndent()

    @Test
    fun parseOpenLibraryIsbn_readsBookAndFallsBackToCoverUrl() {
        val info = BookApi.parseOpenLibraryIsbn(openLibraryIsbn, "9788934972464")
        assertNotNull(info)
        assertEquals("사피엔스", info!!.title)
        assertEquals("유발 하라리", info.author)
        assertEquals("김영사", info.publisher)
        assertEquals(636, info.totalPages)
        assertEquals("https://covers.openlibrary.org/b/id/1-L.jpg", info.coverUrl)
        assertEquals("9788934972464", info.isbn)

        val noCover = BookApi.parseOpenLibraryIsbn(
            """{"ISBN:9788934972464":{"title":"제목만"}}""", "9788934972464"
        )
        assertEquals("https://covers.openlibrary.org/b/isbn/9788934972464-L.jpg", noCover!!.coverUrl)
        assertEquals("", noCover.author)

        assertNull("다른 ISBN 키", BookApi.parseOpenLibraryIsbn(openLibraryIsbn, "9780000000002"))
        assertNull(BookApi.parseOpenLibraryIsbn("{}", "9788934972464"))
        assertNull(BookApi.parseOpenLibraryIsbn("broken", "9788934972464"))
    }

    // ───────────── 검색 순서(Google → Open Library 폴백) ─────────────

    @Test
    fun search_usesGoogleFirst_andFallsBackToOpenLibrary() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("googleapis.com") -> googleKorean
                    else -> openLibrarySearch
                }
            }
        )
        val res = api.search("아주 작은 습관의 힘")
        assertEquals(1, res.size)
        assertEquals("아주 작은 습관의 힘", res[0].title)
        // v1.0.4 — 한글 검색어는 공개 한국 도서 검색(알라딘) 1차 → Google Books(langRestrict=ko) 2차.
        assertEquals(2, calls.size)
        assertTrue("1차 알라딘 공개 검색", calls[0].contains("aladin.co.kr"))
        assertTrue(calls[1].contains("googleapis.com/books/v1/volumes"))
        assertTrue(calls[1].contains("maxResults=8"))
        assertTrue(calls[1].contains("langRestrict=ko"))

        val fallbackCalls = ArrayList<String>()
        val fallback = RemoteBookApi(
            HttpTextFetcher { url ->
                fallbackCalls.add(url)
                if (url.contains("googleapis.com")) """{"totalItems":0}""" else openLibrarySearch
            }
        )
        val fb = fallback.search("사피엔스")
        assertEquals("사피엔스", fb.single().title)
        // v1.0.4 — 알라딘 → Google langRestrict=ko → 제한 해제 → Open Library(마지막) 순으로 시도한다.
        assertEquals(4, fallbackCalls.size)
        assertTrue("1차 알라딘", fallbackCalls[0].contains("aladin.co.kr"))
        assertTrue("2차 langRestrict=ko", fallbackCalls[1].contains("langRestrict=ko"))
        assertFalse("3차 언어 제한 없음", fallbackCalls[2].contains("langRestrict"))
        assertTrue(fallbackCalls[3].contains("openlibrary.org/search.json"))
        assertTrue(fallbackCalls[3].contains("limit=5"))
    }

    @Test
    fun search_survivesGoogleError_andReportsNetworkFailureWhenBothFail() {
        val api = RemoteBookApi(
            HttpTextFetcher { url -> if (url.contains("googleapis.com")) throw IOException("offline") else openLibrarySearch }
        )
        assertEquals("사피엔스", api.search("사피엔스").single().title)

        val bothFail = RemoteBookApi(HttpTextFetcher { throw IOException("offline") })
        var threw = false
        try {
            bothFail.search("사피엔스")
        } catch (_: IOException) {
            threw = true
        }
        assertTrue("둘 다 실패하면 IOException", threw)

        val emptyBoth = RemoteBookApi(HttpTextFetcher { """{"totalItems":0}""" })
        assertEquals(emptyList<BookInfo>(), emptyBoth.search("없는 책"))
        assertEquals(emptyList<BookInfo>(), emptyBoth.search("   "))
    }

    @Test
    fun lookupByIsbn_googleThenOpenLibrary_andErrors() {
        val googleCalls = ArrayList<String>()
        val googleApi = RemoteBookApi(
            HttpTextFetcher { url ->
                googleCalls.add(url)
                googleKorean
            }
        )
        val g = googleApi.lookupByIsbn("979-11-6254-064-0")
        assertNotNull(g)
        assertEquals("아주 작은 습관의 힘", g!!.title)
        assertEquals("9791162540640", g.isbn)
        // v1.0.4 — 한국 ISBN 은 알라딘 공개 검색 1차 → Google langRestrict=ko 2차.
        assertEquals(2, googleCalls.size)
        assertTrue(googleCalls[0].contains("aladin.co.kr"))
        assertTrue(googleCalls[1].contains("q=isbn:9791162540640"))
        assertTrue(googleCalls[1].contains("langRestrict=ko"))

        val olCalls = ArrayList<String>()
        val olApi = RemoteBookApi(
            HttpTextFetcher { url ->
                olCalls.add(url)
                if (url.contains("googleapis.com")) """{"totalItems":0}""" else openLibraryIsbn
            }
        )
        val o = olApi.lookupByIsbn("9788934972464")
        assertEquals("사피엔스", o!!.title)
        assertEquals(636, o.totalPages)
        // v1.0.4 — 한국 ISBN(97889…)은 알라딘 → Google langRestrict=ko → 제한 없음 → Open Library 순.
        assertEquals(4, olCalls.size)
        assertTrue("1차 알라딘", olCalls[0].contains("aladin.co.kr"))
        assertTrue("2차 langRestrict=ko", olCalls[1].contains("langRestrict=ko"))
        assertFalse("3차 언어 제한 없음", olCalls[2].contains("langRestrict"))
        assertTrue(olCalls[3].contains("bibkeys=ISBN:9788934972464"))

        val none = RemoteBookApi(HttpTextFetcher { """{"totalItems":0}""" })
        assertNull(none.lookupByIsbn("9788934972464"))
        assertNull("ISBN 이 아니면 조회하지 않는다", none.lookupByIsbn("12345"))

        val offline = RemoteBookApi(HttpTextFetcher { throw IOException("offline") })
        var threw = false
        try {
            offline.lookupByIsbn("9788934972464")
        } catch (_: IOException) {
            threw = true
        }
        assertTrue("둘 다 네트워크 실패면 IOException", threw)
    }

    // ───────────── v1.0.3: 제목·저자 검색 · 한국어판 우선 ─────────────

    @Test
    fun isbn_koreanIsbnPrefixDetection() {
        assertTrue("978-89", IsbnUtils.isKoreanIsbn("9788934972464"))
        assertTrue("979-11", IsbnUtils.isKoreanIsbn("9791162540640"))
        assertTrue("하이픈 있어도", IsbnUtils.isKoreanIsbn("979-11-6254-064-0"))
        assertFalse("영문 ISBN", IsbnUtils.isKoreanIsbn("9780062316097"))
        assertFalse("ISBN 아님", IsbnUtils.isKoreanIsbn("not-isbn"))
        assertFalse("일본 ISBN", IsbnUtils.isKoreanIsbn("9784101010014"))
    }

    @Test
    fun bookApi_urls_supportScopeAndLangRestrict() {
        val all = BookApi.googleSearchUrl("아주 작은 습관의 힘")
        assertTrue(all.contains("maxResults=8"))
        assertFalse(all.contains("langRestrict"))
        assertFalse(all.contains("intitle"))

        val title = BookApi.googleSearchUrl("아주 작은 습관의 힘", SearchScope.TITLE, BookApi.LANG_KO)
        assertTrue("제목 연산자", title.contains("intitle%3A%22"))
        assertTrue("한국어 제한", title.contains("langRestrict=ko"))
        assertTrue(title.contains("printType=books"))

        val author = BookApi.googleSearchUrl("제임스 클리어", SearchScope.AUTHOR)
        assertTrue("저자 연산자", author.contains("inauthor%3A%22"))

        assertTrue(BookApi.googleIsbnUrl("9791162540640", "ko").contains("q=isbn:9791162540640&langRestrict=ko"))
        assertFalse(BookApi.googleIsbnUrl("9791162540640").contains("langRestrict"))

        assertTrue(BookApi.openLibrarySearchUrl("사피엔스", SearchScope.TITLE).contains("search.json?title="))
        assertTrue(BookApi.openLibrarySearchUrl("유발 하라리", SearchScope.AUTHOR).contains("search.json?author="))
        assertTrue(BookApi.openLibrarySearchUrl("사피엔스", SearchScope.ALL).contains("search.json?q="))
    }

    private fun googleVolume(title: String, author: String, lang: String, isbn: String? = null): String {
        val ids = if (isbn != null) ""","industryIdentifiers":[{"type":"ISBN_13","identifier":"$isbn"}]""" else ""
        return """{"volumeInfo":{"title":"$title","authors":["$author"],"language":"$lang"$ids}}"""
    }

    private fun googleVolumes(vararg volumes: String): String =
        """{"totalItems":${volumes.size},"items":[${volumes.joinToString(",")}]}"""

    @Test
    fun search_koreanQuery_requestsLangRestrictKoFirst_andStopsWhenKoreanFound() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("aladin.co.kr") -> "<html></html>"
                    url.contains("langRestrict=ko") -> googleKorean
                    else -> googleVolumes(googleVolume("Atomic Habits", "James Clear", "en"))
                }
            },
            koreanUi = { false },
        )
        val res = api.search("아주 작은 습관의 힘")
        assertEquals("아주 작은 습관의 힘", res.first().title)
        assertEquals("알라딘에 없으면 Google 한국어 제한 1차에서 끝난다", 2, calls.size)
        assertTrue(calls[0].contains("aladin.co.kr"))
        assertTrue(calls[1].contains("langRestrict=ko"))
    }

    @Test
    fun search_koreanFirst_fallsBackToUnrestrictedAndSortsKoreanFirst() {
        val calls = ArrayList<String>()
        val mixed = googleVolumes(
            googleVolume("Sapiens", "Yuval Noah Harari", "en"),
            googleVolume("사피엔스", "유발 하라리", "ko"),
            googleVolume("サピエンス全史", "ユヴァル・ノア・ハラリ", "ja"),
        )
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                if (url.contains("langRestrict=ko")) """{"totalItems":0}""" else mixed
            },
            koreanUi = { true },
        )
        val res = api.search("Sapiens")
        assertEquals(2, calls.size)
        assertTrue("1차는 한국어 제한", calls[0].contains("langRestrict=ko"))
        assertFalse("2차는 제한 해제 폴백", calls[1].contains("langRestrict"))
        assertEquals("한국어판이 맨 앞", "사피엔스", res.first().title)
        assertEquals("ko", res.first().language)
        assertEquals("외국어 판본도 뒤에 남는다", 3, res.size)
    }

    @Test
    fun bookApi_koreanFirst_sortsKoreanCandidatesAheadAndDedupes() {
        val en = BookInfo(title = "Atomic Habits", author = "James Clear", language = "en", isbn = "9780735211292")
        val ko = BookInfo(title = "아주 작은 습관의 힘", author = "제임스 클리어", publisher = "비즈니스북스", language = "ko", isbn = "9791162540640")
        val ja = BookInfo(title = "ジェームズ・クリアー式 複利で伸びる1つの習慣", author = "ジェームズ・クリアー", language = "ja")
        val hangulNoLang = BookInfo(title = "한글 제목만 있는 책", author = "저자", language = "")
        val sorted = BookApi.koreanFirst(listOf(en, ja, ko, hangulNoLang, ko.copy(title = "중복")))
        assertEquals(listOf("아주 작은 습관의 힘", "한글 제목만 있는 책", "Atomic Habits", "ジェームズ・クリアー式 複利で伸びる1つの習慣"), sorted.map { it.title })
        assertTrue(BookApi.isKoreanCandidate(ko))
        assertTrue("한글 제목이면 language 가 비어도 한국어 후보", BookApi.isKoreanCandidate(hangulNoLang))
        assertFalse(BookApi.isKoreanCandidate(en))
        assertTrue(BookApi.isForeignEdition(en))
        assertFalse(BookApi.isForeignEdition(ko))
        assertFalse("언어를 모르면 외국어 판본으로 단정하지 않는다", BookApi.isForeignEdition(BookInfo(title = "Book")))
    }

    @Test
    fun search_scopeTitle_usesIntitle_andFallsBackToPlainQueryWhenEmpty() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("aladin.co.kr") -> "<html></html>"
                    url.contains("intitle") -> """{"totalItems":0}"""
                    url.contains("langRestrict=ko") -> googleKorean
                    else -> """{"totalItems":0}"""
                }
            },
            koreanUi = { false },
        )
        val res = api.search("아주 작은 습관의 힘", SearchScope.TITLE)
        assertEquals("아주 작은 습관의 힘", res.single().title)
        assertEquals(4, calls.size)
        assertTrue("1차 알라딘", calls[0].contains("aladin.co.kr"))
        assertTrue(calls[1].contains("intitle") && calls[1].contains("langRestrict=ko"))
        assertTrue(calls[2].contains("intitle") && !calls[2].contains("langRestrict"))
        assertTrue("연산자로 결과가 없으면 일반 검색어로 재시도", calls[3].contains("langRestrict=ko") && !calls[3].contains("intitle"))
    }

    @Test
    fun parseOpenLibrarySearch_readsLanguage_andKoreanFirstRanksKoreanDocs() {
        val json = """{"docs":[
            {"title":"Atomic Habits","author_name":["James Clear"],"language":["eng"],"isbn":["9780735211292"]},
            {"title":"아주 작은 습관의 힘","author_name":["제임스 클리어"],"language":["kor"],"isbn":["9791162540640"]}
        ]}"""
        val list = BookApi.parseOpenLibrarySearch(json)
        assertEquals(2, list.size)
        assertEquals("en", list[0].language)
        assertEquals("ko", list[1].language)
        assertEquals("아주 작은 습관의 힘", BookApi.koreanFirst(list).first().title)
    }

    @Test
    fun lookupByIsbn_picksKoreanEditionAmongSameIsbnDuplicates() {
        val calls = ArrayList<String>()
        val dup = googleVolumes(
            googleVolume("Atomic Habits (English edition)", "James Clear", "en", "9791162540640"),
            googleVolume("아주 작은 습관의 힘", "제임스 클리어", "ko", "9791162540640"),
        )
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                if (url.contains("langRestrict=ko")) dup else """{"totalItems":0}"""
            },
            koreanUi = { false },
        )
        val info = api.lookupByIsbn("9791162540640")
        assertNotNull(info)
        assertEquals("아주 작은 습관의 힘", info!!.title)
        assertEquals("ko", info.language)
        assertEquals("알라딘(빈 결과) → Google 한국어 판본을 찾으면 더 조회하지 않는다", 2, calls.size)
        assertTrue(calls[0].contains("aladin.co.kr"))
        assertTrue(calls[1].contains("langRestrict=ko"))
    }

    @Test
    fun lookupByIsbn_prefersExactIsbnIdentifierOverOtherEditions() {
        val exact = BookInfo(
            title = "사피엔스", author = "유발 하라리", language = "en",
            isbn = "9788934972464", identifiers = listOf("9788934972464"),
        )
        val otherKorean = BookInfo(
            title = "다른 판본", author = "유발 하라리", language = "ko",
            isbn = "9780000000002", identifiers = listOf("9780000000002"),
        )
        val picked = BookApi.pickBestIsbnCandidate(listOf(otherKorean, exact), "9788934972464")
        assertEquals("요청 ISBN 과 정확히 일치하는 항목 우선", "사피엔스", picked!!.title)
        // 정확 일치 항목이 하나도 없으면 받은 후보 중 한국어 판본
        val otherEnglish = BookInfo(
            title = "Other English edition", author = "Yuval Noah Harari", language = "en",
            isbn = "9780000000005", identifiers = listOf("9780000000005"),
        )
        val byKorean = BookApi.pickBestIsbnCandidate(listOf(otherEnglish, otherKorean), "9788934972464")
        assertEquals("다른 판본", byKorean!!.title)
    }

    @Test
    fun lookupByIsbn_englishIsbn_inKoreanUi_triesLangRestrictKoThenFallsBack() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                if (url.contains("langRestrict=ko")) """{"totalItems":0}""" else googleEnglish
            },
            koreanUi = { true },
        )
        val info = api.lookupByIsbn("9780062316097")
        assertEquals("Sapiens", info!!.title)
        assertEquals(2, calls.size)
        assertTrue(calls[0].contains("langRestrict=ko"))
        assertTrue(calls[0].contains("q=isbn:9780062316097"))
        assertFalse(calls[1].contains("langRestrict"))
    }

    // ───────────── OCR 검색어 추출 ─────────────

    @Test
    fun ocrQueryExtractor_prefersLargerText_andDropsPriceAndIsbnLines() {
        val lines = listOf(
            OcrLine("정가 18,000원", 20f, top = 400),
            OcrLine("아주 작은", 120f, top = 10, left = 20),
            OcrLine("습관의 힘", 118f, top = 60, left = 20),
            OcrLine("ISBN 979-11-6254-064-0", 18f, top = 450),
            OcrLine("제임스 클리어", 42f, top = 200),
            OcrLine("www.businessbooks.co.kr", 14f, top = 500),
            OcrLine("9781162540640", 16f, top = 470),
            OcrLine("  ", 100f),
        )
        val q = OcrQueryExtractor.extract(lines)
        assertEquals("아주 작은 습관의 힘 제임스 클리어", q)
        assertFalse(q.contains("정가"))
        assertFalse(q.contains("ISBN"))
        assertFalse(q.contains("www."))

        assertEquals("", OcrQueryExtractor.extract(emptyList()))
        assertEquals("", OcrQueryExtractor.extract(listOf(OcrLine("15,000", 80f), OcrLine("₩", 90f))))
        assertEquals("첫줄만", OcrQueryExtractor.extract(listOf(OcrLine("첫줄만", 50f), OcrLine("둘째줄", 40f)), maxLines = 1))
    }

    @Test
    fun ocrQueryExtractor_dedupesAndLimitsLength() {
        val lines = listOf(
            OcrLine("해리 포터", 90f, top = 0),
            OcrLine("해리  포터", 88f, top = 5),
            OcrLine("마법사의 돌", 60f, top = 50),
        )
        val q = OcrQueryExtractor.extract(lines)
        assertEquals("해리 포터 마법사의 돌", q)
        val long = OcrQueryExtractor.extract(
            listOf(OcrLine("가".repeat(60), 90f), OcrLine("나".repeat(60), 80f)),
            maxLength = 80,
        )
        assertTrue(long.length <= 80)
        assertEquals("가".repeat(60), long)
    }

    // ───────────── 표지 저장소 ─────────────

    private fun sampleBitmap(w: Int = 90, h: Int = 120, color: Int = Color.rgb(49, 130, 246)): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(color)
        return bmp
    }

    private fun pngBytes(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    @Test
    fun coverStore_saveLoadDelete_andRejectsUnsafeNames() {
        val bmp = sampleBitmap()
        val name = CoverStore.saveBitmap(ctx, bmp, quality = 85)
        assertTrue(name.startsWith("cover_"))
        assertTrue(name.endsWith(".jpg"))
        assertTrue(CoverStore.exists(ctx, name))
        val file = CoverStore.file(ctx, name)!!
        assertEquals(CoverStore.DIR_NAME, file.parentFile!!.name)
        assertEquals(ctx.filesDir.canonicalPath, file.parentFile!!.parentFile!!.canonicalPath)
        assertTrue(file.length() > 0)

        val loaded = CoverStore.load(ctx, name)
        assertNotNull(loaded)
        assertTrue(loaded!!.width > 0 && loaded.height > 0)
        val thumb = CoverStore.load(ctx, name, 40, 40)
        assertNotNull(thumb)
        assertTrue(thumb!!.width <= loaded.width)

        assertTrue(CoverStore.delete(ctx, name))
        assertFalse(CoverStore.exists(ctx, name))
        assertNull(CoverStore.load(ctx, name))
        assertFalse(CoverStore.delete(ctx, name))

        assertNull("상위 경로 이동 거부", CoverStore.file(ctx, "../secret.jpg"))
        assertNull("디렉터리 구분자 거부", CoverStore.file(ctx, "a/b.jpg"))
        assertNull(CoverStore.file(ctx, ""))
        assertFalse(CoverStore.exists(ctx, ""))
    }

    @Test
    fun coverStore_saveFromBytes_decodesAndScalesDown() {
        val big = sampleBitmap(2400, 1600)
        val bytes = pngBytes(big)
        val name = CoverStore.saveFromBytes(ctx, bytes, maxDim = 1000)
        assertNotNull(name)
        val loaded = CoverStore.load(ctx, name!!)
        assertNotNull(loaded)
        assertTrue("긴 변이 1000px 이하로 줄어든다: ${loaded!!.width}x${loaded.height}", maxOf(loaded.width, loaded.height) <= 1000)
        assertEquals(1.5f, loaded.width.toFloat() / loaded.height.toFloat(), 0.05f)

        assertNull("빈 바이트", CoverStore.saveFromBytes(ctx, ByteArray(0)))
        assertNull("이미지가 아닌 바이트", CoverStore.saveFromBytes(ctx, "hello".toByteArray()))

        // 다른 이름의 새 표지로 저장 → 기존 표지와 별개 파일
        val name2 = CoverStore.saveFromBytes(ctx, pngBytes(sampleBitmap(60, 80, Color.RED)))
        assertNotNull(name2)
        assertTrue(name2 != name)
        assertTrue(CoverStore.exists(ctx, name))
        assertTrue(CoverStore.exists(ctx, name2!!))
        CoverStore.deleteAll(ctx)
        assertFalse(CoverStore.exists(ctx, name))
        assertFalse(CoverStore.exists(ctx, name2))
    }

    // ───────────── DB: 새 열 저장·검색·v1 → v2 마이그레이션 ─────────────

    @Test
    fun db_persistsPublisherIsbnDescriptionCoverPath_andSearchesThem() {
        val db = ReadingDatabase(ctx)
        try {
            val id = db.insertBook(
                Book(
                    title = "아주 작은 습관의 힘",
                    author = "제임스 클리어",
                    publisher = "비즈니스북스",
                    isbn = "9791162540640",
                    description = "작은 습관이 만드는 큰 변화",
                    coverPath = "cover_1.jpg",
                    totalPages = 360,
                )
            )
            val b = db.getBook(id)!!
            assertEquals("비즈니스북스", b.publisher)
            assertEquals("9791162540640", b.isbn)
            assertEquals("작은 습관이 만드는 큰 변화", b.description)
            assertEquals("cover_1.jpg", b.coverPath)

            assertEquals("ISBN 검색", listOf("아주 작은 습관의 힘"), db.listBooks(BookStatus.READING, "9791162").map { it.title })
            assertEquals("출판사 검색", listOf("아주 작은 습관의 힘"), db.listBooks(BookStatus.READING, "비즈니스북스").map { it.title })

            db.updateBook(b.copy(publisher = "다산북스", coverPath = ""))
            val u = db.getBook(id)!!
            assertEquals("다산북스", u.publisher)
            assertEquals("", u.coverPath)

            // JSON 백업에도 새 필드가 담긴다
            val json = BackupCodec.toJson(listOf(b), emptyList(), emptyList())
            val restored = BackupCodec.fromJson(json).books.single()
            assertEquals("9791162540640", restored.isbn)
            assertEquals("비즈니스북스", restored.publisher)
            assertEquals("cover_1.jpg", restored.coverPath)
            assertEquals("작은 습관이 만드는 큰 변화", restored.description)
        } finally {
            db.close()
        }
    }

    @Test
    fun db_upgradeFromV1_addsNewColumnsAndKeepsExistingBooks() {
        // v1 스키마의 DB 파일을 직접 만들어 둔다
        val file = ctx.getDatabasePath(ReadingDatabase.DB_NAME)
        file.parentFile?.mkdirs()
        val old = SQLiteDatabase.openOrCreateDatabase(file, null)
        old.execSQL(
            """CREATE TABLE books (
                id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, author TEXT NOT NULL DEFAULT '',
                total_pages INTEGER NOT NULL DEFAULT 0, current_page INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'reading', rating INTEGER NOT NULL DEFAULT 0,
                cover_color INTEGER NOT NULL DEFAULT 0, memo TEXT NOT NULL DEFAULT '',
                started_at INTEGER NOT NULL DEFAULT 0, finished_at INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)"""
        )
        old.execSQL(
            """CREATE TABLE notes (id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER NOT NULL,
                text TEXT NOT NULL, page INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)"""
        )
        old.execSQL(
            """CREATE TABLE sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER NOT NULL DEFAULT 0,
                started_at INTEGER NOT NULL, seconds INTEGER NOT NULL, date_key TEXT NOT NULL)"""
        )
        val values = ContentValues().apply {
            put("title", "v1 시절 책")
            put("author", "옛 저자")
            put("created_at", 1000L)
            put("updated_at", 1000L)
        }
        old.insert("books", null, values)
        old.version = 1
        old.close()

        val db = ReadingDatabase(ctx)
        try {
            val b = db.listBooks(null).single()
            assertEquals("v1 시절 책", b.title)
            assertEquals("옛 저자", b.author)
            assertEquals("", b.publisher)
            assertEquals("", b.isbn)
            assertEquals("", b.description)
            assertEquals("", b.coverPath)
            // 새 열에 저장도 된다
            db.updateBook(b.copy(publisher = "새 출판사", coverPath = "cover_x.jpg"))
            val u = db.getBook(b.id)!!
            assertEquals("새 출판사", u.publisher)
            assertEquals("cover_x.jpg", u.coverPath)
        } finally {
            db.close()
        }
    }
    private val aladinBlockOld = """
<div class="browse_list_box " style="background:#fff;" itemId="49481412">
    <table width="100%" border="0" cellspacing="0" cellpadding="0">
    <tr>
        
        <td width="110" align="left" class="hide" style='' valign="top"><div style="float:left;width:100px;position:relative;"><div class="cover_area"><a href="https://www.aladin.co.kr/m/mproduct.aspx?ItemId=49481412"><div class="flipcover_out" style="height:135px;"><div class="flipcover_in"><img src="https://image.aladin.co.kr/product/4948/14/SpineShelf/8994120963_d.jpg" alt="" class="left_cover" style="height: 135px; left: -7px; transform: rotateY(-90deg) translate3d(-5px, 0px, 0px);"><img src="https://image.aladin.co.kr/product/4948/14/cover200/8994120963_1.jpg" class="front_cover" style="height: 135px;"></div></div></a></div><div class="viewbtn bookview"><a href="/m/mletslooks.aspx?ISBN=8994120963">미리보기</a></div></div></td>
        <td align="left" valign="top">
            <ul class="b_list2" onclick="location.href='https://www.aladin.co.kr/m/mproduct.aspx?ItemId=49481412';"><li><span class="b_book_t" style="line-height:120%;">지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편 (반양장)</span><span class="nm_book_title_a"> - 역사,경제,정치,사회,윤리 편</span> - <a href="/m/mseriesitem.aspx?srid=86460" class="nm_book_title_a ">지적 대화를 위한 넓고 얕은 지식 1</a></li><li><a class="nm_book_title_a" href="/m/msearch.aspx?AuthorSearch=채사장@3725641&BranchType=1">채사장</a> (지은이)</li><li><a class="nm_book_title_a" href="/m/msearch.aspx?PublisherSearch=%ed%95%9c%eb%b9%9b%eb%b9%84%ec%a6%88@32437">한빛비즈</a><span class="show" style='display:none;'> | <span class="nm_book_title_a">2014년 11월</span></span><span class="hide" > | <span class="nm_book_title_a">2014년 11월</span></span></li><li><span class="b_price">14,400</span>원 (10% 할인 / 800원) <span class="star_score">8.5</span></li><li><span class="stock_f">구판절판</span></li><li></li></ul>
            
            
        </td>
    <td width="25" align="center" valign="middle"><img class='ItemFooterToggleButton' src='https://image.aladin.co.kr/img/shop/m/icon_arrow1_4.png' width='22' isbn='8994120963' /></td>
    </tr>
    
    
    </table>
    
    <div id="saveBasketInfo_8994120963" class="popup_box1"></div>
    
    <div class='ItemListFooterTool Listslidebtn ' isbn='8994120963' style='display: none;'><div class="btn_box"><a href="javascript:AddSaveBasket('8994120963');"><div class="bk_btn_keep">보관함</div></a></div></div>
</div>
    """.trimIndent()

    private val aladinBlockNew = """
<div class="browse_list_box " style="background:#fff;" itemId="228727924">
    <table width="100%" border="0" cellspacing="0" cellpadding="0">
    <tr>
        
        <td width="110" align="left" class="hide" style='' valign="top"><div style="float:left;width:100px;position:relative;"><div class="cover_area"><a href="https://www.aladin.co.kr/m/mproduct.aspx?ItemId=228727924"><div class="flipcover_out" style="height:138px;"><div class="flipcover_in lcover_none"><img src="https://image.aladin.co.kr/product/22872/79/cover200/k992636841_3.jpg" class="front_cover i_cover"></div></div></a></div><div class="viewbtn bookview"><a href="/m/mletslooks.aspx?ISBN=K992636841">미리보기</a></div></div></td>
        <td align="left" valign="top">
            <ul class="b_list2" onclick="location.href='https://www.aladin.co.kr/m/mproduct.aspx?ItemId=228727924';"><li class="title-porm"><a href="/events/wevent_redirect.aspx?eventid=282808">화제의 책 + 알라딘 굿즈 (이벤트 도서 포함, 국내도서 3만원 이상)</a></li><li><span class="b_book_t" style="line-height:120%;">지적 대화를 위한 넓고 얕은 지식 1</span><span class="nm_book_title_a"> - 현실 편 : 역사 / 경제 / 정치 / 사회 / 윤리</span> - <a href="/m/mseriesitem.aspx?srid=850698" class="nm_book_title_a ">지적 대화를 위한 넓고 얕은 지식 (개정판) 1</a></li><li><a class="nm_book_title_a" href="/m/msearch.aspx?AuthorSearch=채사장@3725641&BranchType=1">채사장</a> (지은이)</li><li><a class="nm_book_title_a" href="/m/msearch.aspx?PublisherSearch=%ec%9b%a8%ec%9d%bc%eb%b6%81@225695">웨일북</a><span class="show" style='display:none;'> | <span class="nm_book_title_a">2020년 02월</span></span><span class="hide" > | <span class="nm_book_title_a">2020년 02월</span></span></li><li><span class="b_price">17,100</span>원 (10% 할인 / 950원) <span class="star_score">9.6</span></li><li><a href="/events/wevent.aspx?EventId=211729"><div class="mb_ytz_delivery">양탄자배송</div></a> <span class="a_black">밤 11시 <strong>잠들기전 배송</strong></span> <a href="/m/mAddrSearch.aspx?returnUrl=%2fm%2fmsearch.aspx%3fsearchtarget%3dbook%26searchword%3d9791190313186" class="change_btn">변경</a></li></ul>
            
            
        </td>
    <td width="25" align="center" valign="middle"><img class='ItemFooterToggleButton' src='https://image.aladin.co.kr/img/shop/m/icon_arrow1_4.png' width='22' isbn='K992636841' /></td>
    </tr>
    
    
    </table>
    
    <div id="saveBasketInfo_K992636841" class="popup_box1"></div>
    
    <div class='ItemListFooterTool Listslidebtn ' isbn='K992636841' style='display: none;'><div class="btn_box"><a href="javascript:fn_addbasket_v1('K992636841');"><div class='bk_btn_basket'>장바구니</div></a><a href="https://www.aladin.co.kr/order/worder_chk_order.aspx?CartType=4&ISBN=K992636841" onclick="return QuickBuyCheck('K992636841');"><div class='bk_btn_buy'>바로구매</div></a><a href="javascript:AddSaveBasket('K992636841');"><div class="bk_btn_keep">보관함</div></a></div></div>
</div>
    """.trimIndent()


    private val nlJson = """
        {"PAGE_NO":"1","TOTAL_COUNT":"1","docs":[{
          "TITLE":"지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편",
          "AUTHOR":"채사장 지음","PUBLISHER":"한빛비즈","EA_ISBN":"9788994120966","PAGE":"376 p.",
          "TITLE_URL":"https://image.aladin.co.kr/product/4948/14/cover500/8994120963_1.jpg",
          "BOOK_INTRODUCTION":"<p>힘 있는 지식인이 되기 위한 필수 기초 교양!</p>","PUBLISH_PREDATE":"20141124"
        }]}
    """.trimIndent()

    private val nlErrorJson = """{"RESULT":"ERROR","ERR_CODE":"011","ERR_MESSAGE":"유효하지 않은 인증키 값입니다."}"""

    private val openLibraryRomanizedIsbn = """
        {"ISBN:9788994120966":{"title":"Chichŏk taehwa rŭl wihan nŏlko yat'ŭn chisik",
          "subtitle":"yŏksa, kyŏngje, chŏngch'i, sahoe, yulli p'yŏn",
          "authors":[{"name":"Sa-jang Ch'ae"}],"number_of_pages":375,
          "languages":[{"key":"/languages/kor"}],
          "identifiers":{"isbn_13":["9788994120997"]}}}
    """.trimIndent()

    private val openLibraryRomanizedSearch = """
        {"numFound":1,"docs":[{"title":"Chichŏk taehwa rŭl wihan nŏlko","author_name":["Sa-jang Ch'ae"],
          "language":["kor"],"isbn":["9788994120966"]}]}
    """.trimIndent()

    // ───────────── v1.0.4: 한글 우선 · 로마자 차단 · 알라딘/국립중앙도서관 파싱 ─────────────

    @Test
    fun v104_isRomanizedKoreanText_detectsMcCuneReischauerDiacritics() {
        assertTrue(BookApi.hasRomanizationDiacritics("Chichŏk taehwa rŭl wihan nŏlko"))
        assertTrue(BookApi.isRomanizedKoreanText("Chichŏk taehwa rŭl wihan nŏlko"))
        assertTrue(BookApi.isRomanizedKoreanText("Ch'ŏrhak kwahak yesul"))
        assertFalse("한글 제목은 로마자로 보지 않는다", BookApi.isRomanizedKoreanText("지적 대화를 위한 넓고 얕은 지식"))
        assertFalse("일반 영어", BookApi.isRomanizedKoreanText("Sapiens"))
        assertFalse("빈 문자열", BookApi.isRomanizedKoreanText(""))

        val olRecord = BookApi.parseOpenLibraryIsbn(openLibraryRomanizedIsbn, "9788994120966")
        assertNotNull(olRecord)
        assertTrue("language=ko 라도 한글이 없으면 로마자 한국 도서로 판별", BookApi.isRomanizedKorean(olRecord!!))
        assertFalse("로마자 레코드는 한국어 후보가 아니다", BookApi.isKoreanCandidate(olRecord))
    }

    @Test
    fun v104_koreanFirst_ranksHangulStrictlyAboveRomanizedOpenLibrary() {
        val hangul = BookInfo(
            title = "지적 대화를 위한 넓고 얕은 지식", author = "채사장", publisher = "한빛비즈",
            isbn = "9788994120966", language = "ko", source = BookApi.SOURCE_ALADIN,
        )
        val romanized = BookInfo(
            title = "Chichŏk taehwa rŭl wihan nŏlko yat'ŭn chisik", author = "Sa-jang Ch'ae",
            publisher = "Hanbit Bijŭ", isbn = "9788994120997", language = "ko", source = BookApi.SOURCE_OPENLIBRARY,
        )
        assertTrue(BookApi.candidateRank(hangul) > BookApi.candidateRank(romanized))
        assertEquals(
            listOf("지적 대화를 위한 넓고 얕은 지식", "Chichŏk taehwa rŭl wihan nŏlko yat'ŭn chisik"),
            BookApi.koreanFirst(listOf(romanized, hangul)).map { it.title },
        )
        // 같은 ISBN 에 한글·로마자 레코드가 섞이면 한글 레코드를 남긴다
        val sameIsbn = BookApi.koreanFirst(listOf(romanized.copy(isbn = "9788994120966", identifiers = listOf("9788994120966")), hangul))
        assertEquals("지적 대화를 위한 넓고 얕은 지식", sameIsbn.single().title)
        assertTrue("한국어 질의에서는 로마자 레코드를 결과에서 제외", BookApi.filterForQuery(listOf(romanized), koreanContext = true).isEmpty())
    }

    @Test
    fun v104_lookupByIsbn_koreanIsbn_neverReturnsRomanizedOpenLibrary() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("aladin.co.kr") -> "<html><body>no result</body></html>"
                    url.contains("googleapis.com") -> """{"totalItems":0}"""
                    url.contains("openlibrary.org/api/books") -> openLibraryRomanizedIsbn
                    else -> ""
                }
            },
            koreanUi = { false },
        )
        // 알라딘·Google 이 비어 있고 Open Library 가 로마자 레코드만 돌려주면 null (로마자로 덮어쓰지 않는다)
        assertNull(api.lookupByIsbn("9788994120966"))
        assertEquals(4, calls.size)
        assertTrue(calls[0].contains("aladin.co.kr"))
        assertTrue(calls[1].contains("langRestrict=ko"))
        assertTrue(calls[3].contains("openlibrary.org/api/books"))
    }

    @Test
    fun v104_parseAladinSearch_readsRealKoreanResultBlocks() {
        val old = BookApi.parseAladinSearch(aladinBlockOld)
        assertEquals(1, old.size)
        assertEquals("지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편 (반양장)", old[0].title)
        assertEquals("채사장", old[0].author)
        assertEquals("한빛비즈", old[0].publisher)
        assertEquals("9788994120966", old[0].isbn)
        assertEquals("https://image.aladin.co.kr/product/4948/14/cover500/8994120963_1.jpg", old[0].coverUrl)
        assertEquals(BookApi.SOURCE_ALADIN, old[0].source)
        assertEquals("ko", old[0].language)
        assertTrue(BookApi.isKoreanCandidate(old[0]))

        // 개정판: 알라딘 내부 K코드라 ISBN-13 이 없고 표지 주소도 cover500 으로 올린다
        val revised = BookApi.parseAladinSearch(aladinBlockNew)
        assertEquals(1, revised.size)
        assertEquals("지적 대화를 위한 넓고 얕은 지식 1", revised[0].title)
        assertEquals("채사장", revised[0].author)
        assertEquals("웨일북", revised[0].publisher)
        assertEquals("", revised[0].isbn)
        assertEquals("https://image.aladin.co.kr/product/22872/79/cover500/k992636841_3.jpg", revised[0].coverUrl)

        assertTrue(BookApi.parseAladinSearch("").isEmpty())
        assertTrue(BookApi.parseAladinSearch("""{"totalItems":0}""").isEmpty())
    }

    @Test
    fun v104_parseNlSearch_readsNationalLibraryJson_andHandlesAuthError() {
        val list = BookApi.parseNlSearch(nlJson)
        assertEquals(1, list.size)
        val b = list[0]
        assertEquals("지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편", b.title)
        assertEquals("채사장", b.author)
        assertEquals("한빛비즈", b.publisher)
        assertEquals(376, b.totalPages)
        assertEquals("9788994120966", b.isbn)
        assertEquals(listOf("9788994120966"), b.identifiers)
        assertEquals("힘 있는 지식인이 되기 위한 필수 기초 교양!", b.description)
        assertEquals("https://image.aladin.co.kr/product/4948/14/cover500/8994120963_1.jpg", b.coverUrl)
        assertEquals(BookApi.SOURCE_NL, b.source)
        assertEquals("ko", b.language)

        // 인증키 오류 응답·깨진 JSON 은 빈 목록
        assertTrue(BookApi.parseNlSearch(nlErrorJson).isEmpty())
        assertTrue(BookApi.parseNlSearch("not json").isEmpty())
        assertTrue(BookApi.parseNlSearch("""{"docs":[]}""").isEmpty())

        // 여러 저자 표기(역할 접두·접미) 정리
        val multi = BookApi.parseNlSearch(
            """{"docs":[{"TITLE":"나미야 잡화점의 기적","AUTHOR":"지은이: 히가시노 게이고 ;옮긴이: 양윤옥","PUBLISHER":"현대문학","EA_ISBN":"9788972756194","PAGE":"350 p."}]}"""
        )
        assertEquals("히가시노 게이고, 양윤옥", multi[0].author)
        assertEquals(350, multi[0].totalPages)
    }

    @Test
    fun v104_nlUrls_includeCertKeyAndQuery() {
        val isbnUrl = BookApi.nlIsbnUrl(" TEST_NL_KEY ", "9788994120966")
        assertTrue(isbnUrl.startsWith("https://www.nl.go.kr/seoji/SearchApi.do?"))
        assertTrue(isbnUrl.contains("cert_key=TEST_NL_KEY"))
        assertTrue(isbnUrl.contains("result_style=json"))
        assertTrue(isbnUrl.contains("page_no=1"))
        assertTrue(isbnUrl.contains("page_size=10"))
        assertTrue(isbnUrl.contains("isbn=9788994120966"))

        val titleUrl = BookApi.nlSearchUrl("TEST_NL_KEY", "지적 대화", SearchScope.TITLE)
        assertTrue(titleUrl.contains("cert_key=TEST_NL_KEY"))
        assertTrue(titleUrl.contains("title="))
        val authorUrl = BookApi.nlSearchUrl("TEST_NL_KEY", "채사장", SearchScope.AUTHOR)
        assertTrue(authorUrl.contains("author="))
    }

    @Test
    fun v104_lookupByIsbn_withNlKey_queriesNationalLibraryFirst() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("nl.go.kr/seoji/SearchApi.do") -> nlJson
                    url.contains("aladin.co.kr") -> aladinBlockOld
                    url.contains("openlibrary.org") -> openLibraryRomanizedIsbn
                    else -> """{"totalItems":0}"""
                }
            },
            koreanUi = { false },
            nlCertKey = { "TEST_NL_KEY" },
        )
        val info = api.lookupByIsbn("9788994120966")
        assertNotNull(info)
        assertEquals("지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편", info!!.title)
        assertEquals("채사장", info.author)
        assertEquals("한빛비즈", info.publisher)
        assertEquals(376, info.totalPages)
        assertEquals(BookApi.SOURCE_NL, info.source)
        assertEquals("9788994120966", info.isbn)
        assertEquals("인증키가 있으면 국립중앙도서관을 1순위로 한 번만 조회한다", 1, calls.size)
        assertTrue(calls[0].contains("cert_key=TEST_NL_KEY"))
        assertTrue(calls[0].contains("isbn=9788994120966"))
    }

    @Test
    fun v104_lookupByIsbn_withNlKeyError_fallsBackToAladinHangul() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("nl.go.kr/seoji/SearchApi.do") -> nlErrorJson
                    url.contains("aladin.co.kr") -> aladinBlockOld
                    url.contains("openlibrary.org") -> openLibraryRomanizedIsbn
                    else -> """{"totalItems":0}"""
                }
            },
            koreanUi = { false },
            nlCertKey = { "BAD_KEY" },
        )
        val info = api.lookupByIsbn("9788994120966")
        assertNotNull(info)
        assertTrue(info!!.title.startsWith("지적 대화를 위한 넓고 얕은 지식"))
        assertEquals("채사장", info.author)
        assertEquals(BookApi.SOURCE_ALADIN, info.source)
        assertEquals("오류/빈 결과면 다음 한국어 소스(알라딘)로 넘어간다", 2, calls.size)
        assertTrue(calls[0].contains("nl.go.kr"))
        assertTrue(calls[1].contains("aladin.co.kr"))
    }

    @Test
    fun v104_search_koreanQuery_filtersRomanizedOpenLibraryResults() {
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                when {
                    url.contains("aladin.co.kr") -> "<html></html>"
                    url.contains("googleapis.com") -> """{"totalItems":0}"""
                    url.contains("openlibrary.org/search.json") -> openLibraryRomanizedSearch
                    else -> ""
                }
            },
            koreanUi = { false },
        )
        // 한글 검색어에 대해 로마자 Open Library 결과만 있으면 사용자에게 보여 주지 않는다
        assertTrue(api.search("지적 대화를 위한 넓고 얕은 지식").isEmpty())
    }

    @Test
    fun v104_search_koreanQuery_prefersAladinHangulOverOpenLibrary() {
        val calls = ArrayList<String>()
        val api = RemoteBookApi(
            HttpTextFetcher { url ->
                calls.add(url)
                when {
                    url.contains("aladin.co.kr") -> aladinBlockOld
                    url.contains("openlibrary.org/search.json") -> openLibraryRomanizedSearch
                    else -> """{"totalItems":0}"""
                }
            },
            koreanUi = { false },
        )
        val res = api.search("지적 대화를 위한 넓고 얕은 지식")
        assertEquals(1, res.size)
        assertEquals("지적 대화를 위한 넓고 얕은 지식 : 현실 세계 편 (반양장)", res[0].title)
        assertEquals("채사장", res[0].author)
        assertEquals("알라딘 한글 결과가 나오면 Google·Open Library 를 부르지 않는다", 1, calls.size)
        assertTrue(calls[0].contains("aladin.co.kr"))
    }

}
