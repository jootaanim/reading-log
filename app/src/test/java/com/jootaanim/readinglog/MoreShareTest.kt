package com.jootaanim.readinglog

import android.content.Context
import android.content.Intent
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * 더보기(설정) 탭의 '앱 공유하기' · '개발자의 다른 앱 보기' — v1.0.5: 탭 제일 위 첫 카드, 부제 없음.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
class MoreShareTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launchMore(): MainActivity {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        act.ioDispatcher = Dispatchers.Unconfined
        findTagIn(act.window.decorView, "tab_more")!!.performClick()
        idle()
        return act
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

    @Test
    fun moreTab_showsShareAppAndDeveloperAppsRows() {
        val act = launchMore()
        val root = act.window.decorView
        assertNotNull("공유 카드", findTagIn(root, "share_card"))
        assertNotNull(findTagIn(root, "row_share_app"))
        assertNotNull(findTagIn(root, "row_developer_apps"))
        val texts = textsOf(root)
        assertTrue(texts.contains("앱 공유하기"))
        assertTrue(texts.contains("개발자의 다른 앱 보기"))
        // v1.0.5 — 규칙 14: 더보기(설정) 탭 제일 위 첫 카드, 규칙 16: 회색 부제 없음
        val col = findTagIn(root, "more_screen") as ViewGroup
        assertEquals("첫 카드가 공유 카드", "share_card", col.getChildAt(1).tag)
        assertFalse(texts.any { it.contains("친구에게 초간단독서기록을 알려 주세요") })
        assertFalse(texts.any { it.contains("개발자가 만든 다른 앱을 둘러보세요") })
        // 기존 백업·화면·안내 카드는 그대로
        assertNotNull(findTagIn(root, "backup_card"))
        assertNotNull(findTagIn(root, "about_card"))
        act.finish()
    }

    @Test
    fun shareAppRow_opensSystemShareSheet_withNameAndPlayLink() {
        val act = launchMore()
        findTagIn(act.window.decorView, "row_share_app")!!.performClick()
        idle()
        val chooser = shadowOf(act).nextStartedActivity
        assertNotNull("공유 시트가 열린다", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("ACTION_SEND 인텐트", send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("text/plain", send.type)
        assertEquals("초간단독서기록", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue("앱 이름 포함: $text", text.contains("초간단독서기록"))
        assertTrue("Play 스토어 링크 포함: $text", text.contains("https://play.google.com/store/apps/details?id=com.jootaanim.readinglog"))
        assertTrue("짧은 소개 포함: $text", text.contains("독서기록"))
        act.finish()
    }

    @Test
    fun developerAppsRow_opensDeveloperPageWithActionView() {
        val act = launchMore()
        findTagIn(act.window.decorView, "row_developer_apps")!!.performClick()
        idle()
        val view = shadowOf(act).nextStartedActivity
        assertNotNull("외부 링크 인텐트", view)
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals(DEVELOPER_APPS_URL, view.data.toString())
        assertEquals("https://jootaanim.github.io/", view.data.toString())
        act.finish()
    }

    @Test
    fun shareText_isTranslatedInEveryLocale() {
        val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
        for (tag in locales) {
            val config = android.content.res.Configuration(ctx.resources.configuration)
            config.setLocale(java.util.Locale.forLanguageTag(tag))
            val c = ctx.createConfigurationContext(config)
            val text = c.getString(R.string.share_app_text, c.getString(R.string.app_name), PLAY_STORE_URL)
            assertTrue("$tag 앱 이름", text.contains(c.getString(R.string.app_name)))
            assertTrue("$tag Play 링크", text.contains(PLAY_STORE_URL))
            assertTrue("$tag 줄바꿈", text.contains("\n"))
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_share_app).isBlank())
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_more_apps).isBlank())
        }
    }

    @Test
    fun v104_bookSearchKeyRow_savesAndClearsNlCertKeyOnlyOnDevice() {
        val act = launchMore()
        val root = act.window.decorView
        assertNotNull("도서 검색 키 카드", findTagIn(root, "search_key_card"))
        assertEquals("설정 안 됨", (findTagIn(root, "row_nl_key_value") as TextView).text.toString())

        findTagIn(root, "row_nl_key")!!.performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val input = findTagIn(dialog.window!!.decorView, "nl_key_input") as EditText
        input.setText("  TEST_NL_KEY_123  ")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertEquals("앞뒤 공백을 정리해 기기에만 저장", "TEST_NL_KEY_123", act.settings.nlCertKeySaved)
        assertEquals("TEST_NL_KEY_123", act.settings.nlCertKey)
        assertEquals("설정됨", (findTagIn(root, "row_nl_key_value") as TextView).text.toString())
        val prefs = ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
        assertEquals("TEST_NL_KEY_123", prefs.getString(SettingsStore.KEY_NL_CERT_KEY, ""))

        findTagIn(root, "row_nl_key")!!.performClick()
        idle()
        val dialog2 = ShadowDialog.getLatestDialog() as AlertDialog
        dialog2.getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
        idle()
        assertEquals("", act.settings.nlCertKeySaved)
        assertEquals("설정 안 됨", (findTagIn(root, "row_nl_key_value") as TextView).text.toString())
        act.finish()
    }

}
