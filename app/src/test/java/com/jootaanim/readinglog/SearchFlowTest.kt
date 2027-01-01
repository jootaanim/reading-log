package com.jootaanim.readinglog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * v1.0.3 — 책 추가 다이얼로그의 '제목·저자로 책 찾기' 검색 흐름.
 * 검색 범위(전체/제목/저자), 빈 검색어 안내, 후보 선택 자동 입력·공식 표지,
 * 후보 화면 검색어 수정·재검색, 결과 없음·네트워크 오류, ISBN 외국어 판본 → 한국어판 검색.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchFlowTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private class FakeApi : BookApiClient {
        var results: List<BookInfo> = emptyList()
        var isbnResult: BookInfo? = null
        var searchError: IOException? = null
        var isbnError: IOException? = null
        val searchCalls = ArrayList<Pair<String, SearchScope>>()
        val isbnCalls = ArrayList<String>()

        override fun search(query: String): List<BookInfo> = search(query, SearchScope.ALL)

        override fun search(query: String, scope: SearchScope): List<BookInfo> {
            searchCalls.add(query to scope)
            searchError?.let { throw it }
            return results
        }

        override fun lookupByIsbn(isbn13: String): BookInfo? {
            isbnCalls.add(isbn13)
            isbnError?.let { throw it }
            return isbnResult
        }
    }

    private val fakeApi = FakeApi()

    private val sampleKorean = BookInfo(
        title = "아주 작은 습관의 힘",
        author = "제임스 클리어",
        publisher = "비즈니스북스",
        totalPages = 360,
        isbn = "9791162540640",
        description = "작은 습관이 만드는 큰 변화",
        coverUrl = "https://covers.example/atomichabits.jpg",
        source = BookApi.SOURCE_GOOGLE,
        language = "ko",
        identifiers = listOf("9791162540640"),
    )

    private val sampleForeign = BookInfo(
        title = "Sapiens",
        author = "Yuval Noah Harari",
        publisher = "Harper",
        totalPages = 512,
        isbn = "9780062316097",
        description = "A brief history of humankind",
        coverUrl = "",
        source = BookApi.SOURCE_GOOGLE,
        language = "en",
        identifiers = listOf("9780062316097"),
    )

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
        fakeApi.results = emptyList()
        fakeApi.isbnResult = null
        fakeApi.searchError = null
        fakeApi.isbnError = null
        fakeApi.searchCalls.clear()
        fakeApi.isbnCalls.clear()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launch(): MainActivity {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        act.ioDispatcher = Dispatchers.Unconfined
        act.bookApiClient = fakeApi
        act.imageFetcher = HttpBytesFetcher { url -> if (url == sampleKorean.coverUrl) png(bitmap(100, 140, Color.rgb(255, 185, 0))) else null }
        return act
    }

    private fun find(root: View, tag: String): View? = findTagIn(root, tag)

    private fun click(root: View, tag: String) {
        val v = find(root, tag) ?: error("뷰 없음: $tag")
        v.performClick()
        idle()
    }

    private fun latestDialog(): AlertDialog {
        val d = ShadowDialog.getLatestDialog() as AlertDialog
        assertNotNull("다이얼로그", d)
        assertTrue("다이얼로그가 떠 있다", d.isShowing)
        return d
    }

    private fun textsOf(root: View): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun openAddDialog(act: MainActivity): AlertDialog {
        click(act.window.decorView, "add_book_btn")
        return latestDialog()
    }

    private fun bitmap(w: Int = 90, h: Int = 120, color: Int = Color.rgb(49, 130, 246)): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        return bmp
    }

    private fun png(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    // ───────────── 검색 진입점 ─────────────

    @Test
    fun addBookDialog_hasSearchByTitleOrAuthorSection_withScopeChips() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView

        assertNotNull("검색 영역", find(root, "add_search_section"))
        assertNotNull("검색어 입력", find(root, "add_search_query"))
        assertNotNull("검색 버튼", find(root, "add_search_btn"))
        assertNotNull(find(root, "add_search_scope_all"))
        assertNotNull(find(root, "add_search_scope_title"))
        assertNotNull(find(root, "add_search_scope_author"))
        val texts = textsOf(root)
        assertTrue(texts.contains("제목·저자로 책 찾기"))
        assertTrue(texts.contains("전체"))
        assertTrue(texts.contains("제목"))
        assertTrue(texts.contains("저자"))
        assertTrue(texts.contains("검색"))
        assertEquals("검색 버튼 문구", "검색", (find(root, "add_search_btn") as TextView).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun emptyQuery_showsGuidance_andNeverCallsApi() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView

        // 검색어도 제목도 비어 있음 → 안내 문구만 보여 주고 검색하지 않는다
        click(root, "add_search_btn")
        val status = find(root, "add_search_status") as TextView
        assertEquals(View.VISIBLE, status.visibility)
        assertEquals("검색할 제목이나 저자를 입력해 주세요", status.text.toString())
        assertTrue("API 호출 0건", fakeApi.searchCalls.isEmpty())
        assertTrue("책 추가 다이얼로그가 그대로", dialog.isShowing)

        // 제목칸에 이미 입력한 제목이 있으면 그 제목을 검색어로 쓴다
        (find(root, "add_title") as EditText).setText("사피엔스")
        click(root, "add_search_btn")
        assertEquals(listOf("사피엔스" to SearchScope.ALL), fakeApi.searchCalls)
        val cand = latestDialog()
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    // ───────────── 검색 → 후보 선택 → 자동 입력 → 저장 ─────────────

    @Test
    fun searchByTitle_showsCandidates_fillsFormWithOfficialCover_andSaves() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        val editor = act.activeCoverEditor!!
        fakeApi.results = listOf(sampleKorean)

        (find(root, "add_search_query") as EditText).setText("아주 작은 습관의 힘")
        click(root, "add_search_scope_title")
        click(root, "add_search_btn")
        assertEquals(listOf("아주 작은 습관의 힘" to SearchScope.TITLE), fakeApi.searchCalls)

        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_query") as EditText).text.toString())
        assertTrue((find(candRoot, "candidate_status") as TextView).text.toString().contains("검색 결과 1권"))
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        val meta = (find(candRoot, "candidate_meta_0") as TextView).text.toString()
        assertTrue(meta, meta.contains("제임스 클리어") && meta.contains("비즈니스북스"))
        assertTrue((find(candRoot, "candidate_pages_0") as TextView).text.toString().contains("360"))
        assertEquals("한국어 판본 표시", "KO", (find(candRoot, "candidate_lang_0") as TextView).text.toString())
        assertEquals("썸네일 로드", View.VISIBLE, find(candRoot, "candidate_thumb_0")!!.visibility)
        assertNotNull(find(candRoot, "candidate_scope_all"))
        assertNotNull(find(candRoot, "candidate_scope_title"))
        assertNotNull(find(candRoot, "candidate_scope_author"))

        // 후보 선택 → 표지가 없으므로 공식 표지 바로 적용 + 입력칸 자동 채움
        click(candRoot, "candidate_row_0")
        assertFalse(cand.isShowing)
        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        assertEquals("제임스 클리어", (find(root, "add_author") as EditText).text.toString())
        assertEquals("비즈니스북스", (find(root, "add_publisher") as EditText).text.toString())
        assertEquals("360", (find(root, "add_total_pages") as EditText).text.toString())
        assertEquals("9791162540640", (find(root, "add_isbn") as EditText).text.toString())
        assertEquals("책 정보를 불러왔어요", ShadowToast.getTextOfLatestToast())
        val cover = editor.coverPath()
        assertTrue("공식 표지 적용", cover.isNotEmpty() && CoverStore.exists(ctx, cover))

        // 저장 → 제목·저자·출판사·ISBN·총 페이지·소개·공식 표지가 DB에 남는다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val saved = act.db.listBooks(null).single()
        assertEquals("아주 작은 습관의 힘", saved.title)
        assertEquals("제임스 클리어", saved.author)
        assertEquals("비즈니스북스", saved.publisher)
        assertEquals("9791162540640", saved.isbn)
        assertEquals(360, saved.totalPages)
        assertEquals("작은 습관이 만드는 큰 변화", saved.description)
        assertEquals(cover, saved.coverPath)
        assertTrue(CoverStore.exists(ctx, saved.coverPath))
        act.finish()
    }

    @Test
    fun candidateDialog_allowsEditingQueryAndSwitchingScopeToAuthor() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.results = listOf(sampleKorean)
        (find(root, "add_search_query") as EditText).setText("아주 작은 습관")
        click(root, "add_search_btn")
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView

        // 검색어를 저자 이름으로 고치고 범위를 '저자'로 바꾸면 바로 재검색된다
        fakeApi.results = listOf(sampleForeign.copy(title = "사피엔스", author = "유발 하라리", publisher = "김영사", isbn = "9788934972464", language = "ko", identifiers = listOf("9788934972464")))
        (find(candRoot, "candidate_query") as EditText).setText("유발 하라리")
        click(candRoot, "candidate_scope_author")
        assertEquals("유발 하라리" to SearchScope.AUTHOR, fakeApi.searchCalls.last())
        assertEquals("사피엔스", (find(candRoot, "candidate_title_0") as TextView).text.toString())

        // 검색 버튼으로도 재검색
        click(candRoot, "candidate_scope_all")
        assertEquals("유발 하라리" to SearchScope.ALL, fakeApi.searchCalls.last())
        val before = fakeApi.searchCalls.size
        (find(candRoot, "candidate_query") as EditText).setText("유발 하라리")
        click(candRoot, "candidate_search_btn")
        assertEquals(before + 1, fakeApi.searchCalls.size)

        // 검색어를 비우고 검색하면 안내만 하고 API를 부르지 않는다
        val callsBeforeEmpty = fakeApi.searchCalls.size
        (find(candRoot, "candidate_query") as EditText).setText("   ")
        click(candRoot, "candidate_search_btn")
        assertEquals(callsBeforeEmpty, fakeApi.searchCalls.size)
        assertEquals("검색할 제목이나 저자를 입력해 주세요", (find(candRoot, "candidate_status") as TextView).text.toString())
        assertEquals(0, (find(candRoot, "candidate_list") as ViewGroup).childCount)
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun search_noResults_showsFriendlyGuidance() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.results = emptyList()
        (find(root, "add_search_query") as EditText).setText("존재하지 않는 책 제목")
        click(root, "add_search_btn")
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals(
            "검색 결과가 없어요. 검색어를 고쳐 다시 검색하거나 직접 입력해 주세요.",
            (find(candRoot, "candidate_status") as TextView).text.toString(),
        )
        assertEquals(0, (find(candRoot, "candidate_list") as ViewGroup).childCount)
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun search_networkError_showsFailureMessage_andRetryWorks() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.searchError = IOException("offline")
        (find(root, "add_search_query") as EditText).setText("아주 작은 습관의 힘")
        click(root, "add_search_btn")
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals(
            "책 정보를 불러오지 못했어요. 인터넷 연결을 확인하고 다시 시도해 주세요.",
            (find(candRoot, "candidate_status") as TextView).text.toString(),
        )
        assertTrue("책 추가 다이얼로그는 살아 있다", dialog.isShowing)

        // 같은 화면에서 검색 버튼을 다시 누르면 재시도
        fakeApi.searchError = null
        fakeApi.results = listOf(sampleKorean)
        click(candRoot, "candidate_search_btn")
        assertTrue((find(candRoot, "candidate_status") as TextView).text.toString().contains("검색 결과 1권"))
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    // ───────────── ISBN 스캔 → 외국어 판본일 때 한국어판 검색 연결 ─────────────

    @Test
    fun isbnScan_foreignEdition_offersKoreanEditionSearchWithTitle() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.isbnResult = sampleForeign
        fakeApi.results = listOf(sampleKorean)

        act.onIsbnScanned("9780062316097")
        idle()
        assertEquals(listOf("9780062316097"), fakeApi.isbnCalls)
        assertEquals("Sapiens", (find(root, "add_title") as EditText).text.toString())
        assertEquals("Yuval Noah Harari", (find(root, "add_author") as EditText).text.toString())

        // 외국어 판본 안내 → '한국어판 검색'을 누르면 제목으로 제목 검색이 이어진다
        val notice = latestDialog()
        val noticeTexts = textsOf(notice.window!!.decorView)
        assertTrue(noticeTexts.any { it.contains("다른 언어 판본을 찾았어요") })
        assertTrue(noticeTexts.any { it.contains("EN") && it.contains("한국어판") })
        assertEquals("한국어판 검색", notice.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
        assertEquals("이 정보 사용", notice.getButton(AlertDialog.BUTTON_NEGATIVE).text.toString())
        notice.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("Sapiens" to SearchScope.TITLE, fakeApi.searchCalls.last())

        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals("Sapiens", (find(candRoot, "candidate_query") as EditText).text.toString())
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        // 후보를 고르면 한국어판 정보로 덮어쓴다
        click(candRoot, "candidate_row_0")
        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        assertEquals("9791162540640", (find(root, "add_isbn") as EditText).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun isbnScan_koreanEditionFound_appliesDirectlyWithoutForeignNotice() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.isbnResult = sampleKorean
        act.onIsbnScanned("9791162540640")
        idle()
        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        assertEquals("제임스 클리어", (find(root, "add_author") as EditText).text.toString())
        // 외국어 안내 다이얼로그가 뜨지 않는다
        val foreignShowing = ShadowDialog.getShownDialogs().filterIsInstance<AlertDialog>().any { d ->
            d.isShowing && textsOf(d.window!!.decorView).any { it.contains("다른 언어 판본을 찾았어요") }
        }
        assertFalse("외국어 판본 안내가 없다", foreignShowing)
        assertTrue("책 추가 다이얼로그는 그대로", dialog.isShowing)
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun isbnScan_notFound_offersSearchByTitleOrAuthorEntry() {
        val act = launch()
        val dialog = openAddDialog(act)
        fakeApi.isbnResult = null
        act.onIsbnScanned("9788934972464")
        idle()
        val notFound = latestDialog()
        assertEquals("제목·저자로 검색", notFound.getButton(AlertDialog.BUTTON_NEUTRAL).text.toString())
        notFound.getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
        idle()
        val cand = latestDialog()
        assertTrue(cand !== notFound)
        val candRoot = cand.window!!.decorView
        assertNotNull(find(candRoot, "candidate_query"))
        assertEquals("검색할 제목이나 저자를 입력해 주세요", (find(candRoot, "candidate_status") as TextView).text.toString())
        assertTrue("빈 검색어로는 API를 부르지 않는다", fakeApi.searchCalls.isEmpty())
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    // ───────────── v1.0.4 — 로마자 한국 도서 후보 차단 ─────────────

    @Test
    fun v104_koreanQuery_hidesRomanizedOpenLibraryCandidate_andKeepsHangulFirst() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        val romanized = BookInfo(
            title = "Chichŏk taehwa rŭl wihan nŏlko",
            author = "Sa-jang Ch'ae",
            publisher = "Hanbit Bijŭ",
            isbn = "9788994120966",
            source = BookApi.SOURCE_OPENLIBRARY,
            language = "ko",
        )
        val hangul = BookInfo(
            title = "지적 대화를 위한 넓고 얕은 지식",
            author = "채사장",
            publisher = "한빛비즈",
            isbn = "9788994120966",
            source = BookApi.SOURCE_ALADIN,
            language = "ko",
        )
        fakeApi.results = listOf(romanized, hangul)

        (find(root, "add_search_query") as EditText).setText("지적 대화를 위한 넓고 얕은 지식")
        click(root, "add_search_btn")
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertTrue((find(candRoot, "candidate_status") as TextView).text.toString().contains("검색 결과 1권"))
        assertEquals("지적 대화를 위한 넓고 얕은 지식", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        assertNull("로마자 후보 행은 표시하지 않는다", find(candRoot, "candidate_row_1"))
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun v104_koreanQuery_onlyRomanizedResults_showsNoResultsWithoutApplying() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.results = listOf(
            BookInfo(
                title = "Chichŏk taehwa rŭl wihan nŏlko",
                author = "Sa-jang Ch'ae",
                publisher = "Hanbit Bijŭ",
                source = BookApi.SOURCE_OPENLIBRARY,
                language = "ko",
            )
        )
        (find(root, "add_search_query") as EditText).setText("지적 대화를 위한 넓고 얕은 지식")
        click(root, "add_search_btn")
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertTrue(
            (find(candRoot, "candidate_status") as TextView).text.toString().contains("검색 결과가 없어요")
        )
        assertNull("로마자 후보가 없다", find(candRoot, "candidate_row_0"))
        assertEquals("제목칸은 덮어쓰지 않는다", "", (find(root, "add_title") as EditText).text.toString())
        cand.dismiss()
        dialog.dismiss()
        idle()
        act.finish()
    }

}
