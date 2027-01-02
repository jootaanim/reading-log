package com.jootaanim.readinglog

import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import org.junit.After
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * v1.0.3 검수용 스크린샷(1080×1920) 실제 렌더.
 * - 04_add_book_search.png  : 책 추가 다이얼로그의 '제목·저자로 책 찾기' 검색 영역
 * - 05_search_candidates.png: 제목·저자 검색 후보 목록(한국어/영어/일본어 판본 배지 포함)
 * - 06_isbn_foreign.png     : ISBN 스캔이 외국어 판본만 찾았을 때 한국어판 검색 안내
 * - 07_more_share.png       : 더보기 탭 맨 위의 앱 공유하기 · 개발자의 다른 앱 보기
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchScreenshotTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")?.takeIf { it.isNotBlank() }?.let { File(it) }
            val candidates = listOfNotNull(
                env,
                File("/workspace/downloads/reading-log-v1.0.5-screenshots").takeIf { File("/workspace/downloads").isDirectory },
                File("build/screenshots"),
            )
            for (dir in candidates) if (dir.isDirectory || dir.mkdirs()) return dir
            return File("build/screenshots").apply { mkdirs() }
        }

    private class FakeApi : BookApiClient {
        var results: List<BookInfo> = emptyList()
        var isbnResult: BookInfo? = null
        override fun search(query: String): List<BookInfo> = search(query, SearchScope.ALL)
        override fun search(query: String, scope: SearchScope): List<BookInfo> = results
        override fun lookupByIsbn(isbn13: String): BookInfo? = isbnResult
    }

    private val fakeApi = FakeApi()

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear()
            .putString(SettingsStore.KEY_LANGUAGE, "ko").commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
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

    private fun bitmap(w: Int, h: Int, color: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(b).drawColor(color)
        return b
    }

    private fun png(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun save(bmp: Bitmap, name: String): File {
        val file = File(outDir, name)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertTrue("스크린샷 크기", file.length() > 5_000)
        println("SEARCH_SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    /** 다이얼로그를 1080 폭에 맞춰 재고 activity 배경 위에 그려 한 장으로 저장한다. */
    private fun captureDialog(act: MainActivity, dialog: Dialog, name: String) {
        val decor = dialog.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        idle(2)
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(act.col(R.color.ground))
        // 다이얼로그를 화면 가운데쯤에 놓는다.
        val top = ((h - decor.measuredHeight) / 2).coerceAtLeast(0)
        canvas.save()
        canvas.translate(0f, top.toFloat())
        decor.draw(canvas)
        canvas.restore()
        save(bmp, name)
    }

    private fun captureActivity(act: MainActivity, name: String, scrollToTag: String? = null) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
        if (scrollToTag != null) {
            val scroll = findTagIn(decor, "more_scroll") as? android.widget.ScrollView
            val target = findTagIn(decor, scrollToTag)
            if (scroll != null && target != null) {
                scroll.scrollTo(0, (target.top - act.dp(110f)).coerceAtLeast(0))
                idle(1)
            }
        }
        val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(act.col(R.color.ground))
        decor.draw(canvas)
        save(bmp, name)
    }

    private fun click(root: View, tag: String) {
        findTagIn(root, tag)!!.performClick()
        idle()
    }

    private val koreanBook = BookInfo(
        title = "아주 작은 습관의 힘",
        author = "제임스 클리어",
        publisher = "비즈니스북스",
        totalPages = 360,
        isbn = "9791162540640",
        description = "작은 습관이 만드는 큰 변화",
        coverUrl = "https://covers.example/ko.jpg",
        source = BookApi.SOURCE_GOOGLE,
        language = "ko",
        identifiers = listOf("9791162540640"),
    )

    private val englishBook = BookInfo(
        title = "Atomic Habits",
        author = "James Clear",
        publisher = "Avery",
        totalPages = 320,
        isbn = "9780735211292",
        description = "Tiny changes, remarkable results",
        coverUrl = "https://covers.example/en.jpg",
        source = BookApi.SOURCE_GOOGLE,
        language = "en",
        identifiers = listOf("9780735211292"),
    )

    private val japaneseBook = BookInfo(
        title = "ジェームズ・クリアー式 複利で伸びる1つの習慣",
        author = "ジェームズ・クリアー",
        publisher = "パンローリング",
        totalPages = 408,
        coverUrl = "https://covers.example/ja.jpg",
        source = BookApi.SOURCE_GOOGLE,
        language = "ja",
    )

    @Test
    fun renderSearchDialogsAndShareSection() {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        act.ioDispatcher = Dispatchers.Unconfined
        act.bookApiClient = fakeApi
        act.imageFetcher = HttpBytesFetcher { url ->
            when {
                url.endsWith("ko.jpg") -> png(bitmap(120, 170, Color.rgb(47, 111, 235)))
                url.endsWith("en.jpg") -> png(bitmap(120, 170, Color.rgb(240, 90, 60)))
                url.endsWith("ja.jpg") -> png(bitmap(120, 170, Color.rgb(60, 170, 110)))
                else -> null
            }
        }

        // 04 — 책 추가 다이얼로그: 제목·저자 검색 영역 + 입력 예시
        click(act.window.decorView, "add_book_btn")
        val addDialog = ShadowDialog.getLatestDialog() as AlertDialog
        (findTagIn(addDialog.window!!.decorView, "add_search_query") as EditText).setText("아주 작은 습관의 힘")
        idle()
        captureDialog(act, addDialog, "04_add_book_search.png")

        // 05 — 검색 후보 목록(한국어/영어/일본어 판본)
        fakeApi.results = listOf(koreanBook, englishBook, japaneseBook)
        click(addDialog.window!!.decorView, "add_search_btn")
        val candDialog = ShadowDialog.getLatestDialog() as AlertDialog
        idle()
        captureDialog(act, candDialog, "05_search_candidates.png")
        candDialog.dismiss()
        idle()
        addDialog.dismiss()
        idle()

        // 06 — ISBN 스캔이 외국어 판본만 찾았을 때 한국어판 검색 안내
        click(act.window.decorView, "add_book_btn")
        val addDialog2 = ShadowDialog.getLatestDialog() as AlertDialog
        fakeApi.isbnResult = englishBook
        act.onIsbnScanned("9780735211292")
        idle()
        val foreignDialog = ShadowDialog.getLatestDialog() as AlertDialog
        captureDialog(act, foreignDialog, "06_isbn_foreign.png")
        foreignDialog.dismiss()
        addDialog2.dismiss()
        idle()

        // 07 — 더보기 탭: 앱 공유하기 · 개발자의 다른 앱 보기
        click(act.window.decorView, "tab_more")
        captureActivity(act, "07_more_share.png", scrollToTag = "share_card")
        act.finish()
    }
}
