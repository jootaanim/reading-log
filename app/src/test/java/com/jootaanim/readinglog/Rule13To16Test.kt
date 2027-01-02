package com.jootaanim.readinglog

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.RequestConfiguration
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
import java.io.File
import java.util.Locale

/**
 * v1.0.5 — 가이드 13번 · 14번 · 15번 · 16번 일괄 적용 검증.
 *  · 13번: `MobileAds.initialize(...)` 직전에 `MobileAds.setRequestConfiguration(adRequestConfiguration())` —
 *          `MAX_AD_CONTENT_RATING_G` (18세 이상 성인 광고 제외)
 *  · 14번: 더보기(설정) 탭 제일 위(헤더 바로 아래 첫 카드)에 ‘앱 공유하기’(ACTION_SEND) · ‘개발자의 다른 앱 보기’(ACTION_VIEW)
 *  · 15번: 헤더의 i(정보) · 문의 버튼 제거 — 문의하기는 더보기 탭의 ‘문의하기 · 앱 정보’ 행에서만 연다
 *  · 16번: 더보기의 불필요한 회색 부제(공유·백업 행 설명) 제거, 꼭 필요한 설명만 유지
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Rule13To16Test {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
    private val storeUrl = "https://play.google.com/store/apps/details?id=com.jootaanim.readinglog"
    private val devPageUrl = "https://jootaanim.github.io/"

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.deleteDatabase(ReadingDatabase.DB_NAME)
        try {
            ShadowDialog.getLatestDialog()?.dismiss()
        } catch (_: Throwable) {
        }
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun launchMain(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    private fun decor(act: MainActivity): View = act.window.decorView

    private fun requireTag(act: MainActivity, tag: String): View =
        findTagIn(decor(act), tag) ?: error("뷰를 찾을 수 없음: $tag")

    private fun click(act: MainActivity, tag: String) {
        val v = requireTag(act, tag)
        assertTrue("clickable: $tag", v.isClickable)
        v.performClick()
        idle()
    }

    private fun collectTexts(v: View, out: MutableList<String>) {
        if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) collectTexts(v.getChildAt(i), out)
    }

    private fun textsIn(v: View): List<String> {
        val out = ArrayList<String>()
        collectTexts(v, out)
        return out
    }

    private fun allTexts(act: MainActivity): List<String> = textsIn(decor(act))

    private fun layoutFull(act: MainActivity, w: Int = 1080, h: Int = 1920) {
        val d = act.window.decorView
        d.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        d.layout(0, 0, w, h)
        idle(2)
    }

    private fun localized(tag: String): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }

    // ───────────── 가이드 13번: 18세 이상 성인 광고 제외 (G 등급 상한) ─────────────

    @Test
    fun rule13_adRequestConfiguration_isGOnly_andAppliedRightBeforeInitialize() {
        val act = launchMain()
        val config = act.adRequestConfiguration()
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, config.maxAdContentRating)
        assertEquals("G", config.maxAdContentRating)

        // MainActivity 소스 — setRequestConfiguration 이 MobileAds.initialize 보다 먼저(바로 직전) 호출된다.
        val src = File(projectRoot(), "app/src/main/java/com/jootaanim/readinglog/MainActivity.kt")
            .readText(Charsets.UTF_8)
        val setIdx = src.indexOf("MobileAds.setRequestConfiguration(")
        val initIdx = src.indexOf("MobileAds.initialize(this)")
        assertTrue("setRequestConfiguration 호출이 있다", setIdx >= 0)
        assertTrue("MobileAds.initialize 호출이 있다", initIdx >= 0)
        assertTrue("setRequestConfiguration 이 initialize 직전에 호출된다", setIdx < initIdx)
        val between = src.substring(setIdx + "MobileAds.setRequestConfiguration(".length, initIdx)
        // 인자는 곧바로 adRequestConfiguration() 이고, 그 사이에 다른 호출·설정은 없다(주석만 허용).
        assertTrue("setRequestConfiguration 인자는 adRequestConfiguration()", between.contains("adRequestConfiguration())"))
        val codeBetween = between.lines().filter { !it.trim().startsWith("//") && !it.trim().startsWith("*") && !it.trim().startsWith("/*") }.joinToString("\n").trim()
        assertEquals("setRequestConfiguration → initialize 사이 다른 코드 없음", "adRequestConfiguration())", codeBetween)
        // adRequestConfiguration() 안에 G 등급 상한이 있다
        val fnStart = src.indexOf("internal fun adRequestConfiguration()")
        assertTrue(fnStart >= 0)
        val fnEnd = src.indexOf("private fun setupBanner()", fnStart)
        assertTrue(fnEnd > fnStart)
        val fnBody = src.substring(fnStart, fnEnd)
        assertTrue(fnBody.contains("MAX_AD_CONTENT_RATING_G"))
        assertTrue(fnBody.contains("setMaxAdContentRating"))
        assertFalse("PG 등 완화 등급 없음", fnBody.contains("MAX_AD_CONTENT_RATING_PG"))
    }

    // ───────────── 가이드 14번: 더보기 제일 위 ‘앱 공유하기’ · ‘개발자의 다른 앱 보기’ ─────────────

    @Test
    fun rule14_shareAndMoreCard_isFirstCardRightUnderMoreHeader() {
        val act = launchMain()
        click(act, "tab_more")

        val col = requireTag(act, "more_screen") as ViewGroup
        // 맨 위: ‘공유 · 더 알아보기’ 제목 → 바로 아래 첫 카드가 공유 카드
        assertEquals("공유 · 더 알아보기", (col.getChildAt(0) as TextView).text.toString())
        assertEquals("share_card", col.getChildAt(1).tag)
        val cardTags = (0 until col.childCount)
            .mapNotNull { col.getChildAt(it).tag as? String }
            .filter { it.endsWith("_card") }
        assertEquals("맨 위 카드", "share_card", cardTags.first())
        assertTrue(cardTags.indexOf("share_card") < cardTags.indexOf("backup_card"))
        assertTrue(cardTags.indexOf("share_card") < cardTags.indexOf("display_card"))
        assertTrue(cardTags.indexOf("share_card") < cardTags.indexOf("search_key_card"))
        assertTrue(cardTags.indexOf("share_card") < cardTags.indexOf("about_card"))

        val share = requireTag(act, "row_share_app")
        val more = requireTag(act, "row_developer_apps")
        assertEquals(listOf("앱 공유하기", "›"), textsIn(share))
        assertEquals(listOf("개발자의 다른 앱 보기", "›"), textsIn(more))
        assertTrue(share.isClickable)
        assertTrue(more.isClickable)

        layoutFull(act)
        assertTrue("공유 행 높이=${share.height}", share.height in act.dp(40f)..act.dp(64f))
        assertTrue("다른 앱 행 높이=${more.height}", more.height in act.dp(40f)..act.dp(64f))
    }

    @Test
    fun rule14_shareAppButton_opensSystemShareSheetWithNameAndPlayLink() {
        val act = launchMain()
        click(act, "tab_more")
        assertNull("아직 아무 것도 열지 않았다", shadowOf(act).nextStartedActivity)

        click(act, "row_share_app")
        val chooser = shadowOf(act).nextStartedActivity
        assertNotNull("공유 시트가 열려야 한다", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("앱 공유하기", chooser.getStringExtra(Intent.EXTRA_TITLE))

        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("공유 시트 안에 ACTION_SEND 가 들어 있다", send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("text/plain", send.type)
        assertEquals("초간단독서기록", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT)
        assertEquals(act.getString(R.string.share_app_text, "초간단독서기록", PLAY_STORE_URL), text)
        assertTrue(text!!.contains(storeUrl))
        assertTrue(text.contains("초간단독서기록"))
        assertTrue(text.contains("독서기록"))
    }

    @Test
    fun rule14_devAppsButton_opensDeveloperPageWithActionView() {
        val act = launchMain()
        click(act, "tab_more")
        click(act, "row_developer_apps")

        val view = shadowOf(act).nextStartedActivity
        assertNotNull("개발자 페이지가 열려야 한다", view)
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals(devPageUrl, view.dataString)
    }

    @Test
    fun rule14_activityNotFound_isCaughtAndShownAsToast() {
        val act = launchMain()
        click(act, "tab_more")
        // 공유 시트/브라우저를 받을 앱이 하나도 없게 만든다 → startActivity 가 ActivityNotFoundException
        shadowOf(act.application).checkActivities(true)

        click(act, "row_share_app")
        assertEquals("열 수 있는 앱이 없어요", ShadowToast.getTextOfLatestToast())

        click(act, "row_developer_apps")
        assertEquals("브라우저를 열 수 없어요", ShadowToast.getTextOfLatestToast())
        assertEquals("화면은 그대로 살아 있다", MainActivity.TAB_MORE, act.tab)
    }

    @Test
    fun rule14_strings_allTenLocales_translatedAndFormatted() {
        val ko = localized("ko")
        assertEquals("앱 공유하기", ko.getString(R.string.settings_share_app))
        assertEquals("개발자의 다른 앱 보기", ko.getString(R.string.settings_more_apps))
        assertEquals("공유 · 더 알아보기", ko.getString(R.string.settings_section_share))
        val en = localized("en")
        assertEquals("Share this app", en.getString(R.string.settings_share_app))
        assertEquals("More apps by the developer", en.getString(R.string.settings_more_apps))

        for (tag in locales) {
            val c = localized(tag)
            for (id in listOf(
                R.string.settings_section_share, R.string.settings_share_app,
                R.string.settings_more_apps, R.string.share_app_text,
            )) {
                assertTrue("non-blank $tag $id", c.getString(id).isNotBlank())
            }
            val name = c.getString(R.string.app_name)
            val msg = c.getString(R.string.share_app_text, name, storeUrl)
            assertTrue("app name in message $tag", msg.contains(name))
            assertTrue("store url in message $tag", msg.contains(storeUrl))
            assertTrue("line break $tag", msg.contains("\n"))
            if (tag != "en") {
                assertFalse("settings_share_app translated $tag", c.getString(R.string.settings_share_app) == "Share this app")
                assertFalse("settings_more_apps translated $tag", c.getString(R.string.settings_more_apps) == "More apps by the developer")
            }
            if (tag != "ko") {
                assertFalse("settings_share_app not Korean $tag", c.getString(R.string.settings_share_app) == "앱 공유하기")
                assertFalse("settings_more_apps not Korean $tag", c.getString(R.string.settings_more_apps) == "개발자의 다른 앱 보기")
            }
        }
    }

    // ───────────── 가이드 15번: 헤더 i(정보) · 문의 버튼 없음 ─────────────

    @Test
    fun rule15_noHeaderInfoOrContactButton_onAnyTab() {
        val act = launchMain()

        // 헤더는 제목 묶음(앱 이름 + 태그라인) 하나 — 오른쪽 위 i 버튼이 없다.
        val header = requireTag(act, "header_row") as ViewGroup
        assertEquals("헤더 자식은 제목 묶음 하나", 1, header.childCount)
        assertNull(findTagIn(decor(act), "header_info"))
        val headerTexts = textsIn(header)
        assertTrue(headerTexts.contains("초간단독서기록"))
        assertTrue("헤더에 i·문의 버튼 없음: $headerTexts", headerTexts.none { it == "i" || it == "ⓘ" || it == "문의" || it == "문의하기" })

        // 모든 탭에서 헤더 i 버튼이 없다.
        for (tab in listOf("tab_shelf", "tab_timer", "tab_stats", "tab_more")) {
            click(act, tab)
            assertNull("$tab 헤더 i 없음", findTagIn(decor(act), "header_info"))
            val texts = allTexts(act)
            assertFalse("$tab 헤더에 i 버튼 없음", texts.contains("i") || texts.contains("ⓘ"))
            assertFalse("$tab 헤더에 문의 버튼 없음", texts.any { it == "문의" || it == "문의하기" })
            val tabHeader = requireTag(act, "header_row") as ViewGroup
            assertEquals("$tab 헤더 자식은 제목 묶음 하나", 1, tabHeader.childCount)
        }

        // 문의하기 · 앱 정보는 더보기 탭의 행으로만 연다.
        val moreTexts = textsIn(requireTag(act, "more_screen"))
        assertTrue("문의하기 · 앱 정보 행 유지", moreTexts.contains("문의하기 · 앱 정보"))
        click(act, "row_contact")
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertNotNull("더보기 행으로 문의 다이얼로그가 열린다", dialog)
        assertNotNull(findTagIn(dialog.window!!.decorView, "contact_content"))

        // 소스에도 헤더 i 관련 코드가 남아 있지 않다.
        val src = File(projectRoot(), "app/src/main/java/com/jootaanim/readinglog/MainActivity.kt").readText(Charsets.UTF_8)
        assertFalse("header_info 태그 제거", src.contains("header_info"))
        assertFalse("헤더 i contentDescription 제거", src.contains("header_info_desc"))
    }

    // ───────────── 가이드 16번: 더보기의 불필요한 회색 부제 제거 ─────────────

    @Test
    fun rule16_settingsTab_hidesRedundantSubtitles_andKeepsEssentialDescriptions() {
        val act = launchMain()
        click(act, "tab_more")
        val texts = allTexts(act)

        // ① 앱 공유하기 · 개발자의 다른 앱 보기 행은 제목 한 줄뿐 — 회색 부제 없음.
        assertEquals(listOf("앱 공유하기", "›"), textsIn(requireTag(act, "row_share_app")))
        assertEquals(listOf("개발자의 다른 앱 보기", "›"), textsIn(requireTag(act, "row_developer_apps")))
        assertFalse("공유 행 부제 숨김", texts.contains(act.getString(R.string.settings_share_app_desc)))
        assertFalse("다른 앱 행 부제 숨김", texts.contains(act.getString(R.string.settings_more_apps_desc)))

        // ② CSV/JSON 백업·복원처럼 제목만으로 기능을 아는 행의 회색 부제도 표시하지 않는다.
        assertEquals(listOf("CSV 내보내기", "›"), textsIn(requireTag(act, "row_csv_export")))
        assertEquals(listOf("JSON 백업", "›"), textsIn(requireTag(act, "row_json_export")))
        assertEquals(listOf("CSV 가져오기", "›"), textsIn(requireTag(act, "row_csv_import")))
        assertEquals(listOf("JSON 복원", "›"), textsIn(requireTag(act, "row_json_import")))
        for (id in listOf(
            R.string.backup_csv_export_desc, R.string.backup_json_export_desc,
            R.string.backup_csv_import_desc, R.string.backup_json_import_desc,
        )) {
            assertFalse("백업 행 부제 숨김: ${act.getString(id)}", texts.contains(act.getString(id)))
        }
        // ③ 개인정보처리방침 같은 단순 링크 행은 제목 하나뿐 — URL 회색 부제 없음.
        assertEquals(listOf("개인정보처리방침", "›"), textsIn(requireTag(act, "row_privacy")))
        assertFalse("URL 부제 없음", texts.contains(act.getString(R.string.privacy_policy_url)))

        // ④ 꼭 필요한 설명은 남긴다 — 기기 저장/광고 안내 · 문의·개인정보처리방침·버전 · 헤더 태그라인 · 구역 제목.
        for (id in listOf(
            R.string.settings_local_only, R.string.settings_admob_notice,
            R.string.settings_contact, R.string.settings_privacy,
            R.string.settings_section_share, R.string.settings_section_backup,
            R.string.settings_section_display, R.string.settings_section_about,
            R.string.header_tagline,
        )) {
            assertTrue("유지 설명: ${act.getString(id)}", texts.contains(act.getString(id)))
        }
        assertTrue("버전 유지", texts.contains("v1.0.5"))
        assertTrue("기기 보관 요약 유지", texts.any { it.contains("이 기기에만 저장") })
    }

    // ───────────── 버전 · 광고 전용 · 브랜드 위생 ─────────────

    @Test
    fun version_is1_0_5_code6_andNoBillingRemains() {
        assertEquals("1.0.5", BuildConfig.VERSION_NAME)
        assertEquals(6, BuildConfig.VERSION_CODE)
        assertEquals("v1.0.5", ctx.getString(R.string.app_version_label))

        // 무료 + AdMob 광고 전용 — 인앱 결제·광고 제거 흔적 0건
        val root = projectRoot()
        val forbidden = listOf("billing", "remove_ads", "in-app purchase", "인앱 결제")
        val hits = ArrayList<String>()
        File(root, "app/src/main").walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "java", "xml") }
            .forEach { f ->
                val t = f.readText(Charsets.UTF_8).lowercase()
                forbidden.forEach { if (t.contains(it)) hits.add("${f.name}: $it") }
            }
        assertTrue("인앱 결제 흔적: $hits", hits.isEmpty())

        // 금지 브랜드명 0건 (공유·설정 관련 리소스 포함)
        val banned = listOf("토스", "toss", "피클", "pickle")
        for (tag in locales) {
            val c = localized(tag)
            for (name in listOf(
                "settings_section_share", "settings_share_app", "settings_share_app_desc",
                "settings_more_apps", "settings_more_apps_desc", "share_app_text",
                "backup_csv_export_desc", "backup_json_export_desc",
                "backup_csv_import_desc", "backup_json_import_desc",
            )) {
                val id = c.resources.getIdentifier(name, "string", c.packageName)
                assertTrue("$tag $name id", id != 0)
                val v = c.getString(id)
                assertTrue("$tag $name 금지어: $v", banned.none { v.contains(it, ignoreCase = true) })
            }
        }
    }
}
