package com.jootaanim.readinglog

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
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
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.io.File

/**
 * 초간단독서기록 메인 화면 — 3단 비겹침 레이아웃·4탭·책장(추가/1탭 완독/검색/상세·메모)·타이머·통계·백업·문의하기.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
class MainActivityTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        resetPrefs()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    @After
    fun tearDown() {
        try {
            ShadowDialog.getLatestDialog()?.dismiss()
        } catch (_: Throwable) {
        }
        resetPrefs()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    private fun resetPrefs() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear()
            .putString(SettingsStore.KEY_LANGUAGE, "ko").commit()
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launch(): ActivityController<MainActivity> {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return c
    }

    private fun layoutFull(act: MainActivity, w: Int = 1080, h: Int = 1920) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, w, h)
        idle(2)
    }

    private fun find(root: View, tag: String): View? = findTagIn(root, tag)

    private fun require(act: MainActivity, tag: String): View =
        find(act.window.decorView, tag) ?: error("뷰를 찾을 수 없음: $tag")

    private fun clickTag(root: View, tag: String) {
        val v = find(root, tag) ?: error("클릭할 뷰를 찾을 수 없음: $tag")
        v.performClick()
        idle()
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

    private fun clipText(act: MainActivity): String? {
        val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return cm.primaryClip?.getItemAt(0)?.text?.toString()
    }

    private fun latestDialog(): AlertDialog {
        val d = ShadowDialog.getLatestDialog() as AlertDialog
        assertNotNull("다이얼로그", d)
        assertTrue(d.isShowing)
        return d
    }

    private fun seedBook(act: MainActivity, title: String, author: String = "", total: Int = 300, current: Int = 100, status: String = BookStatus.READING): Long =
        act.db.insertBook(Book(title = title, author = author, totalPages = total, currentPage = current, status = status))

    // ───────────── 레이아웃 ─────────────

    @Test
    fun root_isThreePartColumn_bannerSlotGoneByDefault() {
        val act = launch().get()
        val root = require(act, "root_column") as LinearLayout
        assertEquals(LinearLayout.VERTICAL, root.orientation)
        assertEquals(3, root.childCount)
        assertEquals(View.GONE, require(act, "banner_slot").visibility)
        assertEquals(View.VISIBLE, require(act, "tab_bar").visibility)
        layoutFull(act)
        assertTrue(act.pageHost.height > 0)
        assertTrue(act.tabBar.height > 0)
    }

    @Test
    fun bannerVisible_shrinksContentInsteadOfCovering() {
        val act = launch().get()
        layoutFull(act)
        val h0 = act.pageHost.height
        act.showMockBanner(60)
        idle()
        layoutFull(act)
        assertTrue("본문이 배너 높이만큼 줄어든다", act.pageHost.height < h0)
        assertEquals(View.VISIBLE, act.bannerSlot.visibility)
        assertTrue("본문 아래가 배너 위를 넘지 않는다", act.pageHost.bottom <= act.bannerSlot.top + 1)
        assertTrue("배너 아래가 탭바 위를 넘지 않는다", act.bannerSlot.bottom <= act.tabBar.top + 1)
    }

    @Test
    fun fourTabs_switchScreens() {
        val act = launch().get()
        assertNotNull(find(act.window.decorView, "shelf_screen"))
        clickTag(act.window.decorView, "tab_timer")
        assertNotNull(find(act.window.decorView, "timer_screen"))
        clickTag(act.window.decorView, "tab_stats")
        assertNotNull(find(act.window.decorView, "stats_screen"))
        clickTag(act.window.decorView, "tab_more")
        assertNotNull(find(act.window.decorView, "more_screen"))
        clickTag(act.window.decorView, "tab_shelf")
        assertNotNull(find(act.window.decorView, "shelf_screen"))
    }

    // ───────────── 책장 ─────────────

    @Test
    fun shelf_emptyState_whenNoBooks() {
        val act = launch().get()
        assertEquals("아직 책이 없어요", (require(act, "shelf_empty_title") as TextView).text.toString())
        assertNotNull(find(act.window.decorView, "add_book_btn"))
        assertEquals("읽는 중 0", (require(act, "filter_reading") as TextView).text.toString())
    }

    @Test
    fun addBookDialog_savesBook_andShowsProgressCard() {
        val act = launch().get()
        clickTag(act.window.decorView, "add_book_btn")
        val dialog = latestDialog()
        val root = dialog.window!!.decorView
        assertNotNull(find(root, "add_content"))
        (find(root, "add_title") as EditText).setText("클린 코드")
        (find(root, "add_author") as EditText).setText("로버트 마틴")
        (find(root, "add_total_pages") as EditText).setText("320")
        (find(root, "add_current_page") as EditText).setText("120")
        clickTag(root, "add_color_2")
        clickTag(root, "add_star_4")
        (find(root, "add_memo") as EditText).setText("좋은 코드의 기준")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val books = act.db.listBooks(BookStatus.READING)
        assertEquals(1, books.size)
        assertEquals("클린 코드", books[0].title)
        assertEquals("로버트 마틴", books[0].author)
        assertEquals(320, books[0].totalPages)
        assertEquals(120, books[0].currentPage)
        assertEquals(4, books[0].rating)
        assertEquals(2, books[0].coverColor)
        assertEquals("좋은 코드의 기준", books[0].memo)
        assertEquals("책을 추가했어요", ShadowToast.getTextOfLatestToast())

        val id = books[0].id
        assertNotNull(find(act.window.decorView, "book_card_$id"))
        val meta = (require(act, "book_meta_$id") as TextView).text.toString()
        assertTrue(meta, meta.contains("120 / 320쪽 · 37%"))
        assertEquals("읽는 중 1", (require(act, "filter_reading") as TextView).text.toString())
    }

    @Test
    fun addBookDialog_requiresTitle_keepsDialogOpen() {
        val act = launch().get()
        clickTag(act.window.decorView, "add_book_btn")
        val dialog = latestDialog()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("제목을 입력해 주세요", ShadowToast.getTextOfLatestToast())
        assertTrue(dialog.isShowing)
        assertEquals(0, act.db.listBooks(null).size)
        dialog.dismiss()
    }

    @Test
    fun addBookDialog_clampsCurrentPageToTotal_andTrims() {
        val act = launch().get()
        clickTag(act.window.decorView, "add_book_btn")
        val dialog = latestDialog()
        val root = dialog.window!!.decorView
        (find(root, "add_title") as EditText).setText("  넘치는 책  ")
        (find(root, "add_total_pages") as EditText).setText("100")
        (find(root, "add_current_page") as EditText).setText("250")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val b = act.db.listBooks(null).single()
        assertEquals("넘치는 책", b.title)
        assertEquals(100, b.currentPage)
    }

    @Test
    fun oneTapDone_movesBookToDone_andRecordsDate() {
        val act = launch().get()
        val id = seedBook(act, "사피엔스", "유발 하라리", 500, 200)
        act.render()
        clickTag(act.window.decorView, "book_done_$id")
        assertEquals("완독으로 기록했어요!", ShadowToast.getTextOfLatestToast())
        val done = act.db.getBook(id)!!
        assertEquals(BookStatus.DONE, done.status)
        assertTrue(done.finishedAt > 0)
        assertEquals(500, done.currentPage)
        // 읽는 중 탭에서는 사라지고 빈 상태
        assertNotNull(find(act.window.decorView, "shelf_empty"))
        assertEquals("읽는 중 0", (require(act, "filter_reading") as TextView).text.toString())
        assertEquals("완독 1", (require(act, "filter_done") as TextView).text.toString())
        // 완독 탭에 카드와 완독 날짜
        clickTag(act.window.decorView, "filter_done")
        assertNotNull(find(act.window.decorView, "book_card_$id"))
        val meta = (require(act, "book_meta_$id") as TextView).text.toString()
        assertTrue(meta, meta.contains("완독"))
        assertTrue(meta, meta.contains("500쪽"))
    }

    @Test
    fun search_filtersCards_andShowsEmptySearchState() {
        val act = launch().get()
        seedBook(act, "해리 포터", "J.K. 롤링")
        seedBook(act, "프로젝트 헤일메리", "앤디 위어")
        act.render()
        val search = require(act, "shelf_search") as EditText
        search.setText("포터")
        idle()
        assertNotNull(find(act.window.decorView, "book_list"))
        assertTrue(textsOf(act.window.decorView).contains("해리 포터"))
        assertFalse(textsOf(act.window.decorView).contains("프로젝트 헤일메리"))
        search.setText("없는 책 제목")
        idle()
        assertEquals("검색 결과가 없어요", (require(act, "shelf_empty_title") as TextView).text.toString())
        search.setText("")
        idle()
        assertTrue(textsOf(act.window.decorView).contains("프로젝트 헤일메리"))
    }

    @Test
    fun filterChips_switchBetweenStatusLists() {
        val act = launch().get()
        seedBook(act, "읽는 책", status = BookStatus.READING)
        seedBook(act, "읽고 싶은 책", status = BookStatus.WISH)
        seedBook(act, "완독한 책", status = BookStatus.DONE)
        act.render()
        assertTrue(textsOf(act.window.decorView).contains("읽는 책"))
        clickTag(act.window.decorView, "filter_wish")
        assertTrue(textsOf(act.window.decorView).contains("읽고 싶은 책"))
        assertFalse(textsOf(act.window.decorView).contains("읽는 책"))
        clickTag(act.window.decorView, "filter_done")
        assertTrue(textsOf(act.window.decorView).contains("완독한 책"))
    }

    // ───────────── 책 상세 · 메모 ─────────────

    @Test
    fun detailDialog_editAndSave_updatesBook() {
        val act = launch().get()
        val id = seedBook(act, "원래 제목", "원래 저자", 300, 100)
        act.render()
        clickTag(act.window.decorView, "book_card_$id")
        val dialog = latestDialog()
        val root = dialog.window!!.decorView
        assertNotNull(find(root, "detail_content"))
        (find(root, "detail_title") as EditText).setText("바뀐 제목")
        (find(root, "detail_author") as EditText).setText("바뀐 저자")
        (find(root, "detail_total_pages") as EditText).setText("400")
        (find(root, "detail_current_page") as EditText).setText("200")
        (find(root, "detail_memo") as EditText).setText("새 한줄평")
        clickTag(root, "detail_status_done")
        clickTag(root, "detail_star_5")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val b = act.db.getBook(id)!!
        assertEquals("바뀐 제목", b.title)
        assertEquals("바뀐 저자", b.author)
        assertEquals(400, b.totalPages)
        assertEquals(200, b.currentPage)
        assertEquals("새 한줄평", b.memo)
        assertEquals(BookStatus.DONE, b.status)
        assertEquals(5, b.rating)
        assertTrue(b.finishedAt > 0)
        assertEquals("저장했어요", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun detailDialog_addAndDeleteNote() {
        val act = launch().get()
        val id = seedBook(act, "노트 책")
        act.render()
        clickTag(act.window.decorView, "book_card_$id")
        val dialog = latestDialog()
        val root = dialog.window!!.decorView
        assertNotNull(find(root, "detail_notes_empty"))

        // 빈 메모는 추가되지 않는다
        clickTag(root, "detail_add_note")
        assertEquals("메모를 입력해 주세요", ShadowToast.getTextOfLatestToast())

        (find(root, "detail_note_input") as EditText).setText("좋은 문장이었다")
        (find(root, "detail_note_page") as EditText).setText("12")
        clickTag(root, "detail_add_note")
        assertEquals("메모를 추가했어요", ShadowToast.getTextOfLatestToast())
        val notes = act.db.listNotes(id)
        assertEquals(1, notes.size)
        assertEquals("좋은 문장이었다", notes[0].text)
        assertEquals(12, notes[0].page)
        assertNotNull(find(root, "note_row_${notes[0].id}"))
        val rowTexts = textsOf(find(root, "note_row_${notes[0].id}")!!)
        assertTrue(rowTexts.any { it.contains("좋은 문장이었다") && it.contains("p.12") })

        clickTag(root, "note_del_${notes[0].id}")
        assertEquals("메모를 삭제했어요", ShadowToast.getTextOfLatestToast())
        assertEquals(0, act.db.listNotes(id).size)
        assertNotNull(find(root, "detail_notes_empty"))
    }

    @Test
    fun detailDialog_deleteBook_asksForConfirmation() {
        val act = launch().get()
        val id = seedBook(act, "지울 책")
        act.render()
        clickTag(act.window.decorView, "book_card_$id")
        val dialog = latestDialog()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
        idle()
        val confirm = latestDialog()
        assertTrue(confirm !== dialog)
        confirm.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertNull(act.db.getBook(id))
        assertEquals("삭제했어요", ShadowToast.getTextOfLatestToast())
        assertNotNull(find(act.window.decorView, "shelf_empty"))
    }

    // ───────────── 타이머 ─────────────

    @Test
    fun timer_startTickPauseAndStop_savesSessionAndTodayTotal() {
        val act = launch().get()
        val id = seedBook(act, "타이머 책", total = 200, current = 50)
        clickTag(act.window.decorView, "tab_timer")
        assertNotNull(find(act.window.decorView, "timer_screen"))
        assertEquals("00:00:00", (require(act, "timer_clock") as TextView).text.toString())
        assertNotNull(find(act.window.decorView, "timer_no_sessions"))

        act.timerBookId = id
        act.updateTimerViews()
        assertEquals("타이머 책", (require(act, "timer_book_name") as TextView).text.toString())

        // 시작 → 틱 누적 → 일시정지
        clickTag(act.window.decorView, "timer_toggle")
        assertTrue(act.timerRunning)
        act.tickTimerForTest(125)
        idle()
        assertEquals("00:02:05", (require(act, "timer_clock") as TextView).text.toString())
        clickTag(act.window.decorView, "timer_toggle")
        assertFalse(act.timerRunning)
        assertEquals("일시정지됨 — 이어 읽거나 저장하세요", (require(act, "timer_status") as TextView).text.toString())
        assertEquals(0, act.db.listSessions().size) // 일시정지 단계에서는 아직 저장 전

        // 정지·저장
        clickTag(act.window.decorView, "timer_stop")
        val sessions = act.db.listSessions()
        assertEquals(1, sessions.size)
        assertEquals(125, sessions[0].seconds)
        assertEquals(id, sessions[0].bookId)
        assertEquals("2분 독서 시간을 저장했어요", ShadowToast.getTextOfLatestToast())
        assertEquals("00:00:00", (require(act, "timer_clock") as TextView).text.toString())
        val todayText = (require(act, "timer_today") as TextView).text.toString()
        assertEquals("2분", todayText)
        assertNotNull(find(act.window.decorView, "session_row_0"))
    }

    @Test
    fun timer_pauseCancelsCoroutine_withoutErrorToast() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_timer")
        ShadowToast.reset()
        clickTag(act.window.decorView, "timer_toggle")
        assertTrue(act.timerRunning)
        assertNotNull(act.timerJob)
        // 일시정지가 코루틴을 취소한다 — CancellationException 이 오류 토스트로 새지 않는다.
        clickTag(act.window.decorView, "timer_toggle")
        idle(6)
        assertFalse(act.timerRunning)
        val toast = ShadowToast.getTextOfLatestToast() ?: ""
        assertFalse("취소가 오류 토스트가 되면 안 된다: $toast", toast.contains("문제"))
        assertFalse(toast.contains("JobCancellationException"))
        assertFalse(toast.contains("CancellationException"))
    }

    @Test
    fun timerCancellationException_isRethrownInSource() {
        val main = File(projectRoot(), "app/src/main/java/com/jootaanim/readinglog/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(main.contains("catch (e: CancellationException)"))
        assertTrue(main.contains("throw e"))
        val idxCancel = main.indexOf("catch (e: CancellationException)")
        val idxThrow = main.indexOf("throw e", idxCancel)
        val idxOther = main.indexOf("catch (_: Throwable)", idxCancel)
        assertTrue("CancellationException 가드가 일반 catch 보다 먼저다", idxThrow in (idxCancel + 1) until idxOther)
    }

    @Test
    fun timer_withoutBook_savesSessionWithZeroBookId() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_timer")
        clickTag(act.window.decorView, "timer_toggle")
        act.tickTimerForTest(60)
        clickTag(act.window.decorView, "timer_stop")
        val s = act.db.listSessions().single()
        assertEquals(0L, s.bookId)
        assertEquals(60, s.seconds)
    }

    @Test
    fun timer_onPause_savesAccumulatedTimeSoNothingIsLost() {
        val controller = launch()
        val act = controller.get()
        val id = seedBook(act, "백그라운드 책")
        clickTag(act.window.decorView, "tab_timer")
        act.timerBookId = id
        clickTag(act.window.decorView, "timer_toggle")
        act.tickTimerForTest(30)
        controller.pause()
        idle()
        assertFalse(act.timerRunning)
        assertEquals(30, act.db.listSessions().single().seconds)
        assertEquals(0, act.timerAccumulated)
    }

    @Test
    fun timer_bookPicker_listsBooksAndSelects() {
        val act = launch().get()
        val id = seedBook(act, "고를 책")
        clickTag(act.window.decorView, "tab_timer")
        clickTag(act.window.decorView, "timer_book_row")
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        val lv = dialog.listView
        assertNotNull(lv)
        assertEquals(2, lv.adapter.count) // "선택 없음" + 책 1권
        lv.performItemClick(lv.getChildAt(1), 1, 1L)
        idle()
        assertEquals(id, act.timerBookId)
        assertEquals("고를 책", (require(act, "timer_book_name") as TextView).text.toString())
    }

    // ───────────── 통계 ─────────────

    @Test
    fun statsScreen_summaryAndChartToggles() {
        val act = launch().get()
        val now = System.currentTimeMillis()
        act.db.insertBook(Book(title = "완독1", totalPages = 100, status = BookStatus.DONE, finishedAt = now, currentPage = 100))
        act.db.insertBook(Book(title = "완독2", totalPages = 200, status = BookStatus.DONE, finishedAt = now, currentPage = 200))
        act.db.insertBook(Book(title = "읽는 중", totalPages = 300, currentPage = 50))
        act.db.addSession(0L, now, 1800)

        clickTag(act.window.decorView, "tab_stats")
        assertEquals("이번 달", (require(act, "stats_period_label") as TextView).text.toString())
        assertEquals("2권", (require(act, "stats_books") as TextView).text.toString())
        assertEquals("300페이지", (require(act, "stats_pages") as TextView).text.toString())
        assertEquals("30분", (require(act, "stats_time") as TextView).text.toString())
        val chart = require(act, "stats_chart") as BarChartView
        assertEquals(6, chart.bucketValues().size)
        assertEquals(2L, chart.bucketValues().last())

        // 연별
        clickTag(act.window.decorView, "stats_period_year")
        assertEquals("올해", (require(act, "stats_period_label") as TextView).text.toString())
        val yearChart = require(act, "stats_chart") as BarChartView
        assertEquals(5, yearChart.bucketValues().size)
        assertEquals(2L, yearChart.bucketValues().last())
        assertTrue((require(act, "stats_chart_title") as TextView).text.toString().contains("최근 5년"))

        // 지표 전환: 독서 시간 → 총 페이지
        clickTag(act.window.decorView, "stats_metric_time")
        assertEquals(1800L, (require(act, "stats_chart") as BarChartView).bucketValues().last())
        clickTag(act.window.decorView, "stats_metric_pages")
        assertEquals(300L, (require(act, "stats_chart") as BarChartView).bucketValues().last())
        assertNull(find(act.window.decorView, "stats_empty_hint"))
    }

    @Test
    fun statsScreen_emptyData_showsZeroAndHint() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_stats")
        assertEquals("0권", (require(act, "stats_books") as TextView).text.toString())
        assertEquals("0페이지", (require(act, "stats_pages") as TextView).text.toString())
        assertEquals("0분", (require(act, "stats_time") as TextView).text.toString())
        assertNotNull(find(act.window.decorView, "stats_empty_hint"))
        assertTrue((require(act, "stats_chart") as BarChartView).bucketValues().all { it == 0L })
    }

    // ───────────── 백업 · 복원 ─────────────

    @Test
    fun moreTab_hasBackupRows_andCsvImportTextAddsBooks() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_more")
        assertNotNull(find(act.window.decorView, "row_csv_export"))
        assertNotNull(find(act.window.decorView, "row_json_export"))
        assertNotNull(find(act.window.decorView, "row_csv_import"))
        assertNotNull(find(act.window.decorView, "row_json_import"))

        val csv = BackupCodec.booksToCsv(
            listOf(
                Book(title = "가져온 책 1", author = "저자1", totalPages = 120, status = BookStatus.READING),
                Book(title = "가져온 책 2", author = "저자2", totalPages = 80, status = BookStatus.DONE, rating = 5, finishedAt = 1000L),
            )
        )
        assertEquals(2, act.importCsvText(csv))
        assertEquals("2권을 가져왔어요", ShadowToast.getTextOfLatestToast())
        assertEquals(2, act.db.listBooks(null).size)
        assertEquals(1, act.db.countByStatus(BookStatus.DONE))

        assertEquals(0, act.importCsvText("   "))
        assertEquals("가져올 책이 없어요", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun jsonRestore_replacesEverything_andRejectsInvalid() {
        val act = launch().get()
        val id = seedBook(act, "원본 책")
        act.db.addNote(id, "원본 메모", 3)
        act.db.addSession(id, System.currentTimeMillis(), 120)
        val backup = BackupCodec.toJson(act.db.listBooks(null), act.db.listAllNotes(), act.db.listAllSessions())

        act.db.clearAll()
        act.render()
        assertEquals(0, act.db.listBooks(null).size)

        assertEquals(1, act.restoreJsonText(backup))
        assertEquals("1권을 복원했어요", ShadowToast.getTextOfLatestToast())
        val books = act.db.listBooks(null)
        assertEquals(1, books.size)
        assertEquals("원본 책", books[0].title)
        assertEquals(1, act.db.listNotes(books[0].id).size)
        assertEquals(120, act.db.listAllSessions().sumOf { it.seconds })

        assertEquals(-1, act.restoreJsonText("broken json"))
        assertEquals("파일을 읽을 수 없어요", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun exportCsvAndJsonToUri_writesReadableFiles() {
        val act = launch().get()
        val id = seedBook(act, "내보낼 책", "저자", 150, 75)
        act.db.addNote(id, "메모", 10)
        val dir = File(ctx.cacheDir, "export-test").apply { mkdirs() }
        val csvFile = File(dir, "out.csv").apply { delete() }
        val jsonFile = File(dir, "out.json").apply { delete() }

        assertEquals(1, act.exportCsvToUri(android.net.Uri.fromFile(csvFile)))
        assertEquals("1권을 CSV로 내보냈어요", ShadowToast.getTextOfLatestToast())
        val csvText = csvFile.readText(Charsets.UTF_8)
        assertTrue(csvText.contains("내보낼 책"))
        assertTrue(BackupCodec.csvToBooks(csvText).single().title == "내보낼 책")

        assertEquals(1, act.exportJsonToUri(android.net.Uri.fromFile(jsonFile)))
        assertEquals("백업했어요 (1권)", ShadowToast.getTextOfLatestToast())
        val restored = BackupCodec.fromJson(jsonFile.readText(Charsets.UTF_8))
        assertEquals(1, restored.books.size)
        assertEquals(1, restored.notes.size)
    }

    // ───────────── 더보기 · 언어 · 테마 · 문의 ─────────────

    @Test
    fun moreTab_switchesLanguageAndThemeDialogs_andPersists() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_more")
        clickTag(act.window.decorView, "row_language")
        val langDialog = ShadowDialog.getLatestDialog()
        assertNotNull(langDialog)
        assertTrue(langDialog.isShowing)
        langDialog.dismiss(); idle()
        clickTag(act.window.decorView, "row_theme")
        val themeDialog = ShadowDialog.getLatestDialog()
        assertNotNull(themeDialog)
        assertTrue(themeDialog.isShowing)
        themeDialog.dismiss(); idle()

        act.applyLanguage("ja")
        assertEquals("ja", act.settings.language)
        act.applyTheme(SettingsStore.THEME_DARK)
        assertEquals(SettingsStore.THEME_DARK, act.settings.theme)
        act.applyLanguage("ko")
        act.applyTheme(SettingsStore.THEME_SYSTEM)
    }

    @Test
    fun settingsContactRow_opensContactDialog_withOperatorAndEmail_andHeaderHasNoInfoButton() {
        val act = launch().get()
        // v1.0.3 — 상단 헤더의 ⓘ 버튼은 없고, 더보기(설정) 탭의 '문의하기 · 앱 정보' 행에서만 연다.
        assertNull("헤더 ⓘ 버튼 제거", find(act.window.decorView, "header_info"))
        clickTag(act.window.decorView, "tab_more")
        assertNull("더보기에서도 헤더 ⓘ 없음", find(act.window.decorView, "header_info"))
        clickTag(act.window.decorView, "row_contact")
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull(dialog)
        assertTrue(dialog.isShowing)
        val root = dialog.window!!.decorView
        val content = find(root, "contact_content")
        assertNotNull("문의하기 내용", content)
        val texts = textsOf(content!!)
        assertTrue(texts.contains("psdus"))
        assertTrue(texts.contains("psdus0331@gmail.com"))
        assertTrue(texts.contains("문의하기 · 앱 정보"))
        assertTrue(texts.any { it.contains("초간단독서기록") })
        assertNotNull(find(content, "contact_mail"))
        assertNotNull(find(content, "contact_page"))
        assertNotNull(find(content, "contact_privacy"))

        find(content, "contact_copy")!!.performClick(); idle()
        assertEquals("psdus0331@gmail.com", clipText(act))
        assertEquals("이메일을 복사했어요", ShadowToast.getTextOfLatestToast())

        find(content, "contact_mail")!!.performClick(); idle()
        val mail = shadowOf(act).peekNextStartedActivity()
        assertNotNull(mail)
        assertEquals(Intent.ACTION_SENDTO, mail.action)
        assertTrue(mail.data.toString().startsWith("mailto:psdus0331@gmail.com"))
        dialog.dismiss()
    }

    @Test
    fun contactLinks_openWebPages() {
        val act = launch().get()
        act.openPrivacyPolicy()
        val privacy = shadowOf(act).peekNextStartedActivity()
        assertNotNull(privacy)
        val urls = listOfNotNull(privacy.data?.toString(), privacy.dataString)
        if (urls.isNotEmpty()) assertTrue(urls.any { it.contains("privacy-policy.html") })

        act.openContactPage()
        val contact = shadowOf(act).peekNextStartedActivity()
        assertNotNull(contact)
        assertTrue((contact.dataString ?: "").contains("contact.html"))
    }

    @Test
    fun moreTab_showsVersionAndLocalOnlyNotices() {
        val act = launch().get()
        clickTag(act.window.decorView, "tab_more")
        val texts = textsOf(act.window.decorView)
        assertTrue(texts.contains("v1.0.5"))
        assertTrue(texts.any { it.contains("이 기기에만 저장") })
        assertTrue(texts.any { it.contains("Google AdMob") })
        assertTrue(texts.contains("psdus"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-night-xxhdpi")
    fun nightMode_usesDarkPalette() {
        val act = launch().get()
        assertTrue(act.isNight())
        assertEquals(android.graphics.Color.parseColor("#101012"), act.col(R.color.ground))
        assertEquals(android.graphics.Color.parseColor("#1C1C21"), act.col(R.color.card))
        layoutFull(act)
        assertTrue(act.tabBar.height > 0)
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }
}
