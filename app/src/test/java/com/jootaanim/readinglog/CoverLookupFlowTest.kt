package com.jootaanim.readinglog

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.provider.Settings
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
import org.junit.Assert.assertNotEquals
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
import java.io.File
import java.io.IOException

/**
 * v1.0.2 — 표지 사진 OCR 검색 · 후보 선택 · ISBN 바코드 자동 입력 · 결과 없음/네트워크 오류 안내 UI 흐름.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoverLookupFlowTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private class FakeApi : BookApiClient {
        var searchResults: List<BookInfo> = emptyList()
        var isbnResult: BookInfo? = null
        var searchError: IOException? = null
        var isbnError: IOException? = null
        val searchQueries = ArrayList<String>()
        val isbnQueries = ArrayList<String>()

        override fun search(query: String): List<BookInfo> {
            searchQueries.add(query)
            searchError?.let { throw it }
            return searchResults
        }

        override fun lookupByIsbn(isbn13: String): BookInfo? {
            isbnQueries.add(isbn13)
            isbnError?.let { throw it }
            return isbnResult
        }
    }

    private val fakeApi = FakeApi()

    private val sampleInfo = BookInfo(
        title = "아주 작은 습관의 힘",
        author = "제임스 클리어",
        publisher = "비즈니스북스",
        totalPages = 360,
        isbn = "9791162540640",
        description = "작은 습관이 만드는 큰 변화",
        coverUrl = "https://covers.example/atomichabits.jpg",
        source = BookApi.SOURCE_GOOGLE,
    )

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
        fakeApi.searchResults = emptyList()
        fakeApi.isbnResult = null
        fakeApi.searchError = null
        fakeApi.isbnError = null
        fakeApi.searchQueries.clear()
        fakeApi.isbnQueries.clear()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        CoverStore.deleteAll(ctx)
    }

    // ───────────── 도우미 ─────────────

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launch(): MainActivity {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        act.ioDispatcher = Dispatchers.Unconfined
        act.bookApiClient = fakeApi
        act.imageFetcher = HttpBytesFetcher { null }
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
        val d = latestDialog()
        idle()
        return d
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

    private fun ocrEngineReturning(vararg lines: OcrLine): () -> OcrEngine = {
        object : OcrEngine {
            override fun recognize(bitmap: Bitmap): List<OcrLine> = lines.toList()
        }
    }

    // ───────────── 책 추가/수정 화면의 표지·바코드 버튼 ─────────────

    @Test
    fun addBookDialog_showsCoverPreview_andCameraGalleryBarcodeButtons() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView

        assertNotNull("표지 미리보기", find(root, "add_cover_preview"))
        assertNotNull("표지 사진 찍기", find(root, "add_cover_camera"))
        assertNotNull("앨범에서 선택", find(root, "add_cover_gallery"))
        assertNotNull("바코드(ISBN) 스캔", find(root, "add_scan_barcode"))
        assertNotNull("제목", find(root, "add_title"))
        assertNotNull("출판사", find(root, "add_publisher"))
        assertNotNull("ISBN", find(root, "add_isbn"))
        assertEquals("표지 사진 찍기", (find(root, "add_cover_camera") as TextView).text.toString())
        assertEquals("앨범에서 선택", (find(root, "add_cover_gallery") as TextView).text.toString())
        assertEquals("바코드(ISBN) 스캔", (find(root, "add_scan_barcode") as TextView).text.toString())
        // 표지가 없을 때는 플레이스홀더, 검색·지우기 버튼은 숨김
        assertEquals(View.VISIBLE, find(root, "add_cover_placeholder")!!.visibility)
        assertEquals(View.GONE, find(root, "add_cover_image")!!.visibility)
        assertEquals(View.GONE, find(root, "add_cover_search")!!.visibility)
        assertEquals(View.GONE, find(root, "add_cover_remove")!!.visibility)
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun detailDialog_hasCoverEditorAndNewFields() {
        val act = launch()
        val id = act.db.insertBook(
            Book(
                title = "사피엔스", author = "유발 하라리", publisher = "김영사",
                isbn = "9788934972464", description = "인류의 역사", coverPath = "", totalPages = 636,
            )
        )
        act.render()
        idle()
        click(act.window.decorView, "book_card_$id")
        val dialog = latestDialog()
        val root = dialog.window!!.decorView
        assertNotNull(find(root, "detail_cover_preview"))
        assertNotNull(find(root, "detail_cover_camera"))
        assertNotNull(find(root, "detail_cover_gallery"))
        assertNotNull(find(root, "detail_scan_barcode"))
        assertEquals("김영사", (find(root, "detail_publisher") as EditText).text.toString())
        assertEquals("9788934972464", (find(root, "detail_isbn") as EditText).text.toString())
        assertEquals("인류의 역사", (find(root, "detail_description") as TextView).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun cameraPermissionDialog_offersSettingsAndAlbum() {
        val act = launch()
        act.showCameraPermissionDialog()
        val dialog = latestDialog()
        val texts = textsOf(dialog.window!!.decorView)
        assertTrue(texts.any { it.contains("카메라 권한이 필요해요") })
        assertTrue(texts.any { it.contains("ISBN 바코드 스캔에만") })
        assertTrue(dialog.getButton(AlertDialog.BUTTON_POSITIVE).text.toString() == "설정 열기")
        assertTrue(dialog.getButton(AlertDialog.BUTTON_NEUTRAL).text.toString() == "앨범에서 선택")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val settings = shadowOf(act).peekNextStartedActivity()
        assertNotNull(settings)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.action)
        assertTrue(settings.data.toString().startsWith("package:com.jootaanim.readinglog"))
        act.finish()
    }

    // ───────────── 표지 사진 → OCR → 후보 선택 → 자동 입력 ─────────────

    @Test
    fun coverPhotoOcrSearch_showsEditableQueryAndCandidates_thenFillsFormWithOfficialCover() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        val editor = act.activeCoverEditor!!
        val photoName = CoverStore.saveBitmap(ctx, bitmap())
        editor.setCover(photoName)
        idle()
        assertEquals(View.VISIBLE, find(root, "add_cover_image")!!.visibility)
        assertEquals(View.VISIBLE, find(root, "add_cover_search")!!.visibility)
        assertEquals(View.VISIBLE, find(root, "add_cover_remove")!!.visibility)

        fakeApi.searchResults = listOf(sampleInfo)
        act.ocrEngineFactory = ocrEngineReturning(
            OcrLine("아주 작은", 120f, top = 10),
            OcrLine("습관의 힘", 118f, top = 60),
            OcrLine("제임스 클리어", 42f, top = 200),
            OcrLine("정가 18,000원", 18f, top = 400),
        )
        val officialBytes = png(bitmap(100, 140, Color.rgb(255, 185, 0)))
        act.imageFetcher = HttpBytesFetcher { url -> if (url == sampleInfo.coverUrl) officialBytes else null }

        act.onCoverPhotoReady(editor)
        idle()
        assertEquals("OCR 로 만든 검색어", listOf("아주 작은 습관의 힘 제임스 클리어"), fakeApi.searchQueries)

        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals("아주 작은 습관의 힘 제임스 클리어", (find(candRoot, "candidate_query") as EditText).text.toString())
        assertNotNull("검색 버튼", find(candRoot, "candidate_search_btn"))
        val status = (find(candRoot, "candidate_status") as TextView).text.toString()
        assertTrue(status, status.contains("검색 결과 1권"))
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        val meta = (find(candRoot, "candidate_meta_0") as TextView).text.toString()
        assertTrue(meta, meta.contains("제임스 클리어") && meta.contains("비즈니스북스"))
        assertTrue((find(candRoot, "candidate_pages_0") as TextView).text.toString().contains("360"))
        assertEquals("썸네일 로드", View.VISIBLE, find(candRoot, "candidate_thumb_0")!!.visibility)

        // 후보 선택 → 공식 표지 vs 내 사진 선택
        click(candRoot, "candidate_row_0")
        assertFalse(cand.isShowing)
        val choice = latestDialog()
        assertEquals("공식 표지 사용", choice.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
        assertEquals("내 사진 유지", choice.getButton(AlertDialog.BUTTON_NEGATIVE).text.toString())
        choice.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        assertEquals("제임스 클리어", (find(root, "add_author") as EditText).text.toString())
        assertEquals("비즈니스북스", (find(root, "add_publisher") as EditText).text.toString())
        assertEquals("360", (find(root, "add_total_pages") as EditText).text.toString())
        assertEquals("9791162540640", (find(root, "add_isbn") as EditText).text.toString())
        assertEquals("책 정보를 불러왔어요", ShadowToast.getTextOfLatestToast())

        val officialName = editor.coverPath()
        assertNotEquals("공식 표지로 바뀐다", photoName, officialName)
        assertTrue(CoverStore.exists(ctx, officialName))
        assertFalse("임시 사진 파일은 정리된다", CoverStore.exists(ctx, photoName))

        // 저장 → DB 에 표지·출판사·ISBN·소개가 남고 서재 카드에 사진이 보인다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val saved = act.db.listBooks(null).single()
        assertEquals(officialName, saved.coverPath)
        assertEquals("9791162540640", saved.isbn)
        assertEquals("비즈니스북스", saved.publisher)
        assertEquals("작은 습관이 만드는 큰 변화", saved.description)
        assertEquals("책을 추가했어요", ShadowToast.getTextOfLatestToast())
        assertNotNull("서재 카드 표지 사진", find(act.window.decorView, "book_cover_${saved.id}_photo"))
        act.finish()
    }

    @Test
    fun candidateDialog_keepMyPhotoOptionKeepsOriginalCover() {
        val act = launch()
        val dialog = openAddDialog(act)
        val editor = act.activeCoverEditor!!
        val photoName = CoverStore.saveBitmap(ctx, bitmap())
        editor.setCover(photoName)
        fakeApi.searchResults = listOf(sampleInfo)
        act.ocrEngineFactory = ocrEngineReturning(OcrLine("아주 작은 습관의 힘", 120f))
        act.imageFetcher = HttpBytesFetcher { png(bitmap(100, 140, Color.RED)) }
        act.onCoverPhotoReady(editor)
        idle()
        click(latestDialog().window!!.decorView, "candidate_row_0")
        val choice = latestDialog()
        choice.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        idle()
        assertEquals("내 사진 유지", photoName, editor.coverPath())
        assertTrue(CoverStore.exists(ctx, photoName))
        assertEquals("아주 작은 습관의 힘", (find(dialog.window!!.decorView, "add_title") as EditText).text.toString())
        dialog.dismiss()
        idle()
        assertFalse("취소하면 임시 사진 삭제", CoverStore.exists(ctx, photoName))
        act.finish()
    }

    @Test
    fun coverSearch_withNoTextOrNoResults_showsClearGuidance_andAllowsManualQueryRetry() {
        val act = launch()
        val dialog = openAddDialog(act)
        val editor = act.activeCoverEditor!!
        editor.setCover(CoverStore.saveBitmap(ctx, bitmap()))

        // 1) OCR 글자 없음
        act.ocrEngineFactory = ocrEngineReturning()
        act.onCoverPhotoReady(editor)
        idle()
        assertEquals("표지에서 글자를 찾지 못했어요. 검색어를 직접 입력해 찾아보세요.", ShadowToast.getTextOfLatestToast())
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals("", (find(candRoot, "candidate_query") as EditText).text.toString())
        assertEquals(
            "검색 결과가 없어요. 검색어를 고쳐 다시 검색하거나 직접 입력해 주세요.",
            (find(candRoot, "candidate_status") as TextView).text.toString(),
        )
        assertEquals(0, (find(candRoot, "candidate_list") as ViewGroup).childCount)

        // 2) 검색어를 직접 고쳐 재검색
        fakeApi.searchResults = listOf(sampleInfo)
        (find(candRoot, "candidate_query") as EditText).setText("아주 작은 습관의 힘")
        click(candRoot, "candidate_search_btn")
        assertEquals("아주 작은 습관의 힘", fakeApi.searchQueries.last())
        assertEquals(1, (find(candRoot, "candidate_list") as ViewGroup).childCount)
        assertTrue((find(candRoot, "candidate_status") as TextView).text.toString().contains("검색 결과 1권"))

        // 3) 결과 없음
        fakeApi.searchResults = emptyList()
        (find(candRoot, "candidate_query") as EditText).setText("없는 책 제목")
        click(candRoot, "candidate_search_btn")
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
    fun coverSearch_networkError_showsMessageDoesNotCrash_andRetryWorks() {
        val act = launch()
        val dialog = openAddDialog(act)
        val editor = act.activeCoverEditor!!
        val photo = CoverStore.saveBitmap(ctx, bitmap())
        editor.setCover(photo)
        fakeApi.searchError = IOException("offline")
        act.ocrEngineFactory = ocrEngineReturning(OcrLine("사피엔스", 120f), OcrLine("유발 하라리", 60f))
        act.onCoverPhotoReady(editor)
        idle()

        val err = latestDialog()
        assertTrue(textsOf(err.window!!.decorView).any { it.contains("인터넷 연결을 확인하고 다시 시도해 주세요") })
        assertEquals("다시 시도", err.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
        assertEquals("직접 입력", err.getButton(AlertDialog.BUTTON_NEGATIVE).text.toString())
        // 오류 뒤에도 다이얼로그·입력칸이 살아 있다
        assertTrue(dialog.isShowing)
        assertTrue(CoverStore.exists(ctx, photo))

        // 재시도 → 성공하면 후보 목록이 뜬다
        fakeApi.searchError = null
        fakeApi.searchResults = listOf(sampleInfo.copy(coverUrl = ""))
        err.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val cand = latestDialog()
        val candRoot = cand.window!!.decorView
        assertEquals("아주 작은 습관의 힘", (find(candRoot, "candidate_title_0") as TextView).text.toString())
        click(candRoot, "candidate_row_0")
        // 표지 주소가 없으면 사진을 그대로 유지한다
        assertEquals(photo, editor.coverPath())
        assertEquals("아주 작은 습관의 힘", (find(dialog.window!!.decorView, "add_title") as EditText).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    // ───────────── ISBN 바코드 → 책 정보 자동 입력 ─────────────

    @Test
    fun isbnScan_fillsBookInfoAndOfficialCover_thenSavePersists() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        val editor = act.activeCoverEditor!!
        fakeApi.isbnResult = sampleInfo
        act.imageFetcher = HttpBytesFetcher { url -> if (url == sampleInfo.coverUrl) png(bitmap(100, 140)) else null }

        act.onIsbnScanned("979-11-6254-064-0")
        idle()
        assertEquals(listOf("9791162540640"), fakeApi.isbnQueries)
        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        assertEquals("제임스 클리어", (find(root, "add_author") as EditText).text.toString())
        assertEquals("비즈니스북스", (find(root, "add_publisher") as EditText).text.toString())
        assertEquals("360", (find(root, "add_total_pages") as EditText).text.toString())
        assertEquals("9791162540640", (find(root, "add_isbn") as EditText).text.toString())
        assertEquals("책 정보를 불러왔어요", ShadowToast.getTextOfLatestToast())
        assertTrue("공식 표지 자동 적용", editor.hasCover())
        assertEquals(View.VISIBLE, find(root, "add_cover_image")!!.visibility)

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        val saved = act.db.listBooks(null).single()
        assertEquals("9791162540640", saved.isbn)
        assertEquals("비즈니스북스", saved.publisher)
        assertEquals(editor.coverPath().ifEmpty { saved.coverPath }, saved.coverPath)
        assertTrue(CoverStore.exists(ctx, saved.coverPath))
        act.finish()
    }

    @Test
    fun isbnScan_notFound_showsExplicitGuidance() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.isbnResult = null
        act.onIsbnScanned("9788934972464")
        idle()
        val d = latestDialog()
        val texts = textsOf(d.window!!.decorView)
        assertTrue(
            "명확한 안내 문구: $texts",
            texts.any { it.contains("일치하는 책 정보를 찾지 못했어요. 표지 사진 검색이나 직접 입력을 이용해 주세요") }
        )
        assertEquals("확인", d.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
        // 입력한 ISBN 은 남아 직접 입력을 이어갈 수 있다
        assertEquals("9788934972464", (find(root, "add_isbn") as EditText).text.toString())
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertTrue(dialog.isShowing)
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun isbnScan_networkError_showsMessage_andRetrySucceeds() {
        val act = launch()
        val dialog = openAddDialog(act)
        val root = dialog.window!!.decorView
        fakeApi.isbnError = IOException("offline")
        act.onIsbnScanned("9791162540640")
        idle()
        val err = latestDialog()
        assertTrue(textsOf(err.window!!.decorView).any { it.contains("인터넷 연결을 확인하고 다시 시도해 주세요") })
        assertEquals("다시 시도", err.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
        assertEquals("직접 입력", err.getButton(AlertDialog.BUTTON_NEGATIVE).text.toString())

        fakeApi.isbnError = null
        fakeApi.isbnResult = sampleInfo.copy(coverUrl = "")
        err.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals(2, fakeApi.isbnQueries.size)
        assertEquals("아주 작은 습관의 힘", (find(root, "add_title") as EditText).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun isbnScan_invalidIsbn_isRejectedWithoutCallingApi() {
        val act = launch()
        val dialog = openAddDialog(act)
        act.onIsbnScanned("8801234567890")
        idle()
        assertEquals("ISBN 형식이 아니에요. 숫자를 다시 확인해 주세요.", ShadowToast.getTextOfLatestToast())
        assertTrue(fakeApi.isbnQueries.isEmpty())
        assertEquals("", (find(dialog.window!!.decorView, "add_isbn") as EditText).text.toString())
        dialog.dismiss()
        idle()
        act.finish()
    }

    @Test
    fun isbnScan_withNoDialogOpen_isIgnoredSafely() {
        val act = launch()
        act.onIsbnScanned("9791162540640")
        idle()
        assertTrue(fakeApi.isbnQueries.isEmpty())
        assertNull(ShadowDialog.getLatestDialog())
        act.finish()
    }

    // ───────────── 카메라 권한 · FileProvider · 개인정보처리방침 ─────────────

    @Test
    fun manifest_declaresCameraFileProviderAndBarcodeScanner_withoutBilling() {
        val root = projectRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue("CAMERA 권한", manifest.contains("android.permission.CAMERA"))
        assertTrue("카메라 없는 기기도 설치 가능", manifest.contains("android.hardware.camera\" android:required=\"false\""))
        assertTrue("FileProvider", manifest.contains("androidx.core.content.FileProvider"))
        assertTrue("file_paths", manifest.contains("@xml/file_paths"))
        assertTrue("BarcodeScanActivity", manifest.contains("BarcodeScanActivity"))
        assertFalse("BILLING 0건", manifest.contains("BILLING", ignoreCase = true))
        val paths = File(root, "app/src/main/res/xml/file_paths.xml")
        assertTrue("file_paths.xml 존재", paths.isFile)
        val pathsText = paths.readText(Charsets.UTF_8)
        assertTrue(pathsText.contains("files-path"))
        assertTrue(pathsText.contains("camera/"))

        val gradle = File(root, "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradle.contains("com.google.mlkit:text-recognition:16.0.1"))
        assertTrue(gradle.contains("com.google.mlkit:text-recognition-korean:16.0.1"))
        assertTrue(gradle.contains("com.google.mlkit:barcode-scanning:17.3.0"))
        assertTrue(gradle.contains("androidx.camera:camera-view:1.4.2"))
        assertTrue(gradle.contains("versionName = \"1.0.2\""))
        assertTrue(gradle.contains("versionCode = 3"))
    }

    @Test
    fun privacyPolicy_mentionsCameraOcrAndPublicBookApis_onlyWhenSearchRuns() {
        val privacy = File(projectRoot(), "docs/privacy-policy.html").readText(Charsets.UTF_8)
        assertTrue("카메라 권한 고지", privacy.contains("카메라"))
        assertTrue("CAMERA 권한", privacy.contains("CAMERA"))
        assertTrue("표지 촬영·바코드 스캔 용도", privacy.contains("ISBN"))
        assertTrue("Google Books", privacy.contains("Google Books"))
        assertTrue("Open Library", privacy.contains("Open Library"))
        assertTrue("온디바이스 처리", privacy.contains("기기") && privacy.contains("온디바이스") || privacy.contains("기기 안에서"))
        assertTrue("버전 1.0.2", privacy.contains("1.0.2"))
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }
}
