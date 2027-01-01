package com.jootaanim.readinglog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
 * v1.0.2 검수 스크린샷 4장을 실제로 렌더해 PNG 로 저장한다(1080×1920).
 *  - 01_add_book_cover_buttons.png   책 추가 화면 — 표지 미리보기 + 표지 사진 찍기 / 앨범 / 바코드 스캔 버튼
 *  - 02_cover_search_candidates.png  표지 사진 OCR 검색 — 수정 가능한 검색어 + 후보 목록(썸네일·제목·저자·출판사·쪽수)
 *  - 03_isbn_book_filled.png         ISBN 바코드로 책 정보·공식 표지 자동 입력된 추가 화면
 *  - 04_shelf_with_covers.png        표지가 적용된 서재(책 목록)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoverScreenshotTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val outDir: File
        get() {
            val env = System.getenv("COVER_SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/reading-log-v1.0.2-screenshots")
                    .takeIf { File("/workspace/downloads").isDirectory },
                File("build/cover-screenshots"),
            )
            for (dir in candidates) {
                if (dir.isDirectory || dir.mkdirs()) return dir
            }
            return File("build/cover-screenshots").apply { mkdirs() }
        }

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

    private fun launch(): MainActivity {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        act.ioDispatcher = Dispatchers.Unconfined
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
        assertNotNull(d)
        assertTrue(d.isShowing)
        return d
    }

    /** 표지처럼 보이는 샘플 이미지(제목·저자 글자 포함). */
    private fun drawCover(title: String, author: String, bg: Int, w: Int = 600, h: Int = 900): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(bg)
        val band = Paint().apply { color = Color.argb(40, 255, 255, 255) }
        c.drawRect(0f, h * 0.06f, w.toFloat(), h * 0.075f, band)
        val tp = Paint().apply {
            color = Color.WHITE
            textSize = w * 0.115f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        var y = h * 0.24f
        for (line in title.chunked(6).take(3)) {
            c.drawText(line, w * 0.09f, y, tp)
            y += w * 0.15f
        }
        val ap = Paint().apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = w * 0.07f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        c.drawText(author, w * 0.09f, y + h * 0.04f, ap)
        val line = Paint().apply { color = Color.argb(90, 255, 255, 255) }
        c.drawRect(w * 0.09f, h * 0.88f, w * 0.5f, h * 0.888f, line)
        return bmp
    }

    private fun png(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun save(bmp: Bitmap, name: String): File {
        val file = File(outDir, name)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertTrue(file.length() > 5_000)
        println("COVER_SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    private fun renderDialog(dialog: AlertDialog, name: String) {
        val decor = dialog.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
        )
        val h = decor.measuredHeight.coerceIn(1, 1920)
        decor.layout(0, 0, 1080, h)
        idle(2)
        val bmp = Bitmap.createBitmap(1080, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(ctx.col(R.color.ground))
        decor.draw(canvas)
        save(bmp, name)
    }

    private fun captureActivity(act: MainActivity, name: String) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
        val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(act.col(R.color.ground))
        decor.draw(canvas)
        save(bmp, name)
    }

    private val sampleInfo = BookInfo(
        title = "아주 작은 습관의 힘",
        author = "제임스 클리어",
        publisher = "비즈니스북스",
        totalPages = 360,
        isbn = "9791162540640",
        description = "작은 습관이 만드는 큰 변화",
        coverUrl = "https://covers.example/atomic.jpg",
        source = BookApi.SOURCE_GOOGLE,
    )

    @Test
    fun renderCoverFeatureScreens() {
        val act = launch()

        // ── 01 책 추가 화면: 표지 미리보기 + 표지 사진 찍기 / 앨범에서 선택 / 바코드(ISBN) 스캔
        click(act.window.decorView, "add_book_btn")
        val addDialog = latestDialog()
        idle()
        val editor = act.activeCoverEditor!!
        val myPhoto = CoverStore.saveBitmap(ctx, drawCover("아주 작은 습관의 힘", "제임스 클리어", Color.rgb(49, 130, 246)))
        editor.setCover(myPhoto)
        idle()
        (find(addDialog.window!!.decorView, "add_title") as EditText).setText("아주 작은 습관의 힘")
        renderDialog(addDialog, "01_add_book_cover_buttons.png")

        // ── 02 표지 사진 OCR 검색 → 수정 가능한 검색어 + 후보 목록
        val candidates = listOf(
            sampleInfo,
            BookInfo(
                title = "아주 작은 습관의 힘 (개정판)", author = "제임스 클리어", publisher = "비즈니스북스",
                totalPages = 384, isbn = "9791162540640", coverUrl = "https://covers.example/atomic2.jpg",
                source = BookApi.SOURCE_GOOGLE,
            ),
            BookInfo(
                title = "습관의 힘", author = "찰스 두히그", publisher = "갤리온", totalPages = 400,
                isbn = "9788901142477", coverUrl = "https://covers.example/habit.jpg",
                source = BookApi.SOURCE_OPENLIBRARY,
            ),
            BookInfo(
                title = "원자적 습관", author = "제임스 클리어", publisher = "비즈니스북스", totalPages = 360,
                isbn = "", coverUrl = "", source = BookApi.SOURCE_OPENLIBRARY,
            ),
        )
        val colors = listOf(Color.rgb(49, 130, 246), Color.rgb(18, 184, 134), Color.rgb(245, 166, 35), Color.rgb(121, 80, 242))
        val coversByUrl = candidates.mapIndexed { i, info ->
            info.coverUrl to png(drawCover(info.title, info.author, colors[i % colors.size], 300, 450))
        }.toMap()
        act.bookApiClient = object : BookApiClient {
            override fun search(query: String): List<BookInfo> = candidates
            override fun lookupByIsbn(isbn13: String): BookInfo? = sampleInfo
        }
        act.ocrEngineFactory = {
            object : OcrEngine {
                override fun recognize(bitmap: Bitmap): List<OcrLine> = listOf(
                    OcrLine("아주 작은", 150f, top = 40),
                    OcrLine("습관의 힘", 148f, top = 140),
                    OcrLine("제임스 클리어", 56f, top = 420),
                    OcrLine("정가 18,000원", 24f, top = 820),
                )
            }
        }
        act.imageFetcher = HttpBytesFetcher { url -> coversByUrl[url] }
        act.onCoverPhotoReady(editor)
        idle()
        val candDialog = latestDialog()
        val candRoot = candDialog.window!!.decorView
        assertEquals("아주 작은 습관의 힘 제임스 클리어", (find(candRoot, "candidate_query") as EditText).text.toString())
        assertEquals(4, (find(candRoot, "candidate_list") as ViewGroup).childCount)
        renderDialog(candDialog, "02_cover_search_candidates.png")
        candDialog.dismiss()
        idle()
        addDialog.dismiss()
        idle()

        // ── 03 ISBN 바코드 → 책 정보·공식 표지 자동 입력
        click(act.window.decorView, "add_book_btn")
        val isbnDialog = latestDialog()
        idle()
        val isbnEditor = act.activeCoverEditor!!
        act.imageFetcher = HttpBytesFetcher { url ->
            if (url == sampleInfo.coverUrl) png(drawCover("아주 작은 습관의 힘", "제임스 클리어", Color.rgb(12, 166, 120))) else null
        }
        act.onIsbnScanned("9791162540640")
        idle()
        assertTrue(isbnEditor.hasCover())
        renderDialog(isbnDialog, "03_isbn_book_filled.png")
        isbnDialog.dismiss()
        idle()

        // ── 04 표지가 적용된 서재(책 목록)
        val c1 = CoverStore.saveBitmap(ctx, drawCover("아주 작은 습관의 힘", "제임스 클리어", Color.rgb(49, 130, 246)))
        val c2 = CoverStore.saveBitmap(ctx, drawCover("사피엔스", "유발 하라리", Color.rgb(18, 184, 134)))
        val c3 = CoverStore.saveBitmap(ctx, drawCover("클린 코드", "로버트 마틴", Color.rgb(245, 166, 35)))
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        act.db.insertBook(
            Book(
                title = "아주 작은 습관의 힘", author = "제임스 클리어", publisher = "비즈니스북스", isbn = "9791162540640",
                totalPages = 360, currentPage = 148, status = BookStatus.READING, coverColor = 0,
                memo = "하루 1%의 변화가 쌓여 큰 차이를 만든다", coverPath = c1,
            ),
            now = now - 2 * day,
        )
        act.db.insertBook(
            Book(
                title = "사피엔스", author = "유발 하라리", publisher = "김영사", isbn = "9788934972464",
                totalPages = 636, currentPage = 212, status = BookStatus.READING, coverColor = 1, coverPath = c2,
            ),
            now = now - day,
        )
        act.db.insertBook(
            Book(
                title = "해리 포터와 마법사의 돌", author = "J.K. 롤링", totalPages = 288, currentPage = 90,
                status = BookStatus.READING, coverColor = 4,
            ),
            now = now - day,
        )
        act.db.insertBook(
            Book(
                title = "클린 코드", author = "로버트 마틴", publisher = "인사이트", totalPages = 464,
                status = BookStatus.DONE, rating = 5, coverColor = 2, finishedAt = now - 2 * day,
                memo = "좋은 코드의 기준", coverPath = c3,
            ),
            now = now - 20 * day,
        )
        act.render()
        idle()
        captureActivity(act, "04_shelf_with_covers.png")
        act.finish()
    }
}
