package com.jootaanim.readinglog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Robolectric API 35 · 360×640dp xxhdpi(1080×1920) 환경에서 핵심 화면 5장을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/reading-log-store-v1.0.0/screenshots/ (광고 없음 — 테스트에서는 배너 슬롯 GONE)
 *  01_bookshelf.png  책장(읽는 중/완독/읽고 싶은 + 진행률 카드 + 1탭 완독)
 *  02_timer.png      독서 타이머(오늘 읽은 시간 · 타이머 · 최근 기록)
 *  03_stats.png      월별/연별 독서 통계 막대 그래프
 *  04_settings_remove_ads.png  더보기 — 광고 제거 카드(₩2,900 · 구매 복원)
 *  05_ad_removed.png           광고 제거 완료 ✓ 배지
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotRenderTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/reading-log-store-v1.0.0/screenshots")
                    .takeIf { File("/workspace/downloads").isDirectory },
                File("build/screenshots"),
            )
            for (dir in candidates) {
                if (dir.isDirectory || dir.mkdirs()) return dir
            }
            return File("build/screenshots").apply { mkdirs() }
        }

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear()
            .putString(SettingsStore.KEY_LANGUAGE, "ko").commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun layoutFull(act: MainActivity) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
    }

    private fun captureBase(act: MainActivity): Bitmap {
        layoutFull(act)
        val decor = act.window.decorView
        val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(act.col(R.color.ground))
        decor.draw(canvas)
        return bmp
    }

    private fun save(bmp: Bitmap, name: String): File {
        val file = File(outDir, name)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertEquals(1080, bmp.width)
        assertEquals(1920, bmp.height)
        assertTrue(file.length() > 10_000)
        println("SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    private fun seed(act: MainActivity) {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val b1 = act.db.insertBook(Book(title = "아주 작은 습관의 힘", author = "제임스 클리어", totalPages = 320, currentPage = 148, status = BookStatus.READING, coverColor = 0, memo = "하루 1%의 변화가 쌓여 큰 차이를 만든다"), now = now - 5 * day)
        act.db.insertBook(Book(title = "사피엔스", author = "유발 하라리", totalPages = 500, currentPage = 212, status = BookStatus.READING, coverColor = 1), now = now - 3 * day)
        act.db.insertBook(Book(title = "해리 포터와 마법사의 돌", author = "J.K. 롤링", totalPages = 288, currentPage = 90, status = BookStatus.READING, coverColor = 4), now = now - day)
        act.db.insertBook(Book(title = "클린 코드", author = "로버트 마틴", totalPages = 464, status = BookStatus.DONE, rating = 5, coverColor = 2, finishedAt = now - 2 * day, memo = "좋은 코드의 기준"), now = now - 20 * day)
        act.db.insertBook(Book(title = "프로젝트 헤일메리", author = "앤디 위어", totalPages = 560, status = BookStatus.DONE, rating = 4, coverColor = 5, finishedAt = now - 12 * day), now = now - 40 * day)
        act.db.insertBook(Book(title = "코스모스", author = "칼 세이건", totalPages = 0, status = BookStatus.WISH, coverColor = 6), now = now - 6 * day)
        act.db.insertBook(Book(title = "총, 균, 쇠", author = "재레드 다이아몬드", status = BookStatus.WISH, coverColor = 3), now = now - 2 * day)
        act.db.addNote(b1, "큰 목표보다 작은 습관이 사람을 바꾼다", 24, now - day)
        act.db.addSession(b1, now - 3600_000L, 1560)
        act.db.addSession(b1, now - day - 3600_000L, 2100)
        act.db.addSession(b1, now - 12 * day - 3600_000L, 1260)
        act.db.addSession(b1, now - 42 * day, 900)
    }

    @Test
    fun renderShelfTimerStatsScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        seed(act)
        act.render()
        idle()

        // 01 책장 — 읽는 중 3권(진행률 + 1탭 완독)
        save(captureBase(act), "01_bookshelf.png")

        // 02 타이머 — 책 선택 + 12분 34초 진행 중
        findTagIn(act.window.decorView, "tab_timer")!!.performClick()
        idle()
        act.timerBookId = act.db.listBooks(BookStatus.READING).first().id
        act.startTimer()
        act.tickTimerForTest(754)
        idle()
        act.pauseTimer()
        act.updateTimerViews()
        idle()
        save(captureBase(act), "02_timer.png")

        // 03 통계 — 이번 달 완독 2권 · 월별 막대 그래프
        findTagIn(act.window.decorView, "tab_stats")!!.performClick()
        idle()
        save(captureBase(act), "03_stats.png")

        // 배너 슬롯은 테스트(광고 없음)에서 GONE → 스크린샷에 광고 없음
        assertEquals(View.GONE, act.bannerSlot.visibility)
        act.timerAccumulated = 0
        act.finish()
    }

    @Test
    fun renderRemoveAdsScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val act = controller.get()
        seed(act)
        findTagIn(act.window.decorView, "tab_more")!!.performClick()
        idle()
        layoutFull(act)
        // Play 연결 + 실시간 가격(₩2,900) 상태
        act.billing.simulateConnectedForTest("₩2,900")
        idle()
        save(captureBase(act), "04_settings_remove_ads.png")

        // 구매 완료 — '광고 제거 완료 ✓' 배지 + 가격 버튼 숨김
        val json = "{\"orderId\":\"GPA.0000-0000-0000-00000\",\"packageName\":\"com.jootaanim.readinglog\"," +
            "\"productId\":\"remove_ads\",\"purchaseTime\":1767000000000,\"purchaseState\":0," +
            "\"purchaseToken\":\"tok-screenshot\",\"acknowledged\":false,\"quantity\":1}"
        val purchase = Purchase(json, "test-signature")
        val result = BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.OK).build()
        act.billing.simulatePurchasesUpdatedForTest(result, listOf(purchase))
        idle()
        save(captureBase(act), "05_ad_removed.png")
        act.finish()
    }
}
