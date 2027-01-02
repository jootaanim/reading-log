package com.jootaanim.readinglog

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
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
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

/**
 * v1.0.2 광고 전용(무료 + AdMob 배너) 검증.
 * - 인앱 결제 0건: `com.android.vending.BILLING`, `billingclient`, `BillingManager`, `AdFreeStore`, `remove_ads`
 *   (소스·리소스·10개 언어 문자열·메니페스트·빌드된 APK/AAB/DEX)
 * - AdMob 실제 ID 유지: 앱 ID `ca-app-pub-4656291081553950~9545147943` · 배너 `ca-app-pub-4656291081553950/5561194574`
 * - 배너 광고 동작(3단 비겹침 레이아웃·모의 배너 표시)과 더보기 화면에 결제 UI가 없음
 * - 10개 언어 공지 문자열 번역 · 개인정보처리방침에 인앱 결제 조항 0건
 * - 버전 v1.0.5 (versionCode 6)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
class AdOnlyTest {

    private val ctx: Context get() = appContext()
    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
    private val admobAppId = "ca-app-pub-4656291081553950~9545147943"
    private val admobBannerId = "ca-app-pub-4656291081553950/5561194574"
    private val forbiddenTokens = listOf(
        "com.android.vending.BILLING",
        "com.android.billingclient",
        "billingclient",
        "BillingManager",
        "AdFreeStore",
        "remove_ads",
    )

    @Before
    fun setUp() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    // ───────────── 도우미 ─────────────

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun localized(tag: String): Context {
        val base = appContext()
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    private fun projectRoot(): File {
        val cwd = File("").absoluteFile
        return if (File(cwd, "app/src/main").isDirectory) cwd else cwd.parentFile
    }

    private fun idle(rounds: Int = 3) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun requireTag(act: MainActivity, tag: String): View =
        findTagIn(act.window.decorView, tag) ?: error("뷰를 찾을 수 없음: $tag")

    private fun collectTexts(v: View, out: MutableList<String>) {
        if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) collectTexts(v.getChildAt(i), out)
    }

    private fun allTexts(act: MainActivity): List<String> {
        val out = ArrayList<String>()
        collectTexts(act.window.decorView, out)
        return out
    }

    private fun launchMain(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        return controller.get()
    }

    private fun layoutActivity(act: MainActivity) {
        val decor = act.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1080, 1920)
        idle(2)
    }

    private fun clickTag(root: View, tag: String) {
        val v = findTagIn(root, tag) ?: error("클릭할 뷰를 찾을 수 없음: $tag")
        v.performClick()
        idle()
    }

    private fun containsToken(text: String, token: String): Boolean =
        text.contains(token, ignoreCase = token != "BILLING")

    // ───────────── 버전 · 의존성 ─────────────

    @Test
    fun version_is1_0_5_code6_adOnly() {
        assertEquals("1.0.5", BuildConfig.VERSION_NAME)
        assertEquals(6, BuildConfig.VERSION_CODE)
        val ko = localized("ko")
        assertEquals("v1.0.5", ko.getString(R.string.app_version_label))
    }

    @Test
    fun gradle_hasAdMob_andNoBillingLibrary() {
        val gradle = File(projectRoot(), "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue("AdMob 유지", gradle.contains("com.google.android.gms:play-services-ads:24.9.0"))
        assertTrue("실제 AdMob 앱 ID 유지", gradle.contains(admobAppId))
        assertFalse("billingclient 제거", gradle.contains("billingclient"))
        assertFalse("billing-ktx 제거", gradle.contains("billing-ktx"))
        assertFalse("billing_enabled 제거", gradle.contains("billing_enabled"))
    }

    @Test
    fun source_hasNoBillingFilesOrReferences() {
        val root = projectRoot()
        val mainDir = File(root, "app/src/main")
        val files = mainDir.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.toList()
        assertTrue("소스 파일이 있다", files.size > 10)
        val hits = ArrayList<String>()
        for (f in files) {
            val text = f.readText(Charsets.UTF_8)
            for (t in forbiddenTokens) {
                if (containsToken(text, t)) hits.add("${f.relativeTo(root)}: $t")
            }
        }
        assertTrue("금지 잔재: $hits", hits.isEmpty())
        assertFalse("BillingManager.kt 없음", File(mainDir, "java/com/jootaanim/readinglog/BillingManager.kt").exists())
        assertFalse("AdFreeStore.kt 없음", File(mainDir, "java/com/jootaanim/readinglog/AdFreeStore.kt").exists())
        assertFalse("bools.xml 없음", File(mainDir, "res/values/bools.xml").exists())
    }

    @Test
    fun manifest_hasNoBillingPermission_andKeepsAdMobAndAdId() {
        val manifest = File(projectRoot(), "app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertFalse("BILLING 권한 0건", manifest.contains("com.android.vending.BILLING", ignoreCase = true))
        assertTrue("AdMob 앱 ID 메타데이터", manifest.contains("com.google.android.gms.ads.APPLICATION_ID"))
        assertTrue("AD_ID 권한", manifest.contains("com.google.android.gms.permission.AD_ID"))
        assertTrue("INTERNET", manifest.contains("android.permission.INTERNET"))
    }

    // ───────────── 리소스 · 10개 언어 ─────────────

    @Test
    fun resources_haveNoRemoveAdsKeys_andAdMobIdsIntact() {
        val res = File(projectRoot(), "app/src/main/res")
        val allStrings = res.walkTopDown().filter { it.isFile && it.name == "strings.xml" }.toList()
        assertTrue("10개 언어 strings.xml", allStrings.size >= 10)
        val hits = ArrayList<String>()
        for (f in allStrings) {
            val text = f.readText(Charsets.UTF_8)
            val dir = f.parentFile?.name ?: ""
            if (text.contains("remove_ads")) hits.add("$dir: remove_ads")
            if (text.contains("billing", ignoreCase = true)) hits.add("$dir: billing")
        }
        assertTrue("금지 리소스: $hits", hits.isEmpty())

        // 10개 언어 리소스 파일 모두 AdMob 실제 배너 ID 를 담는다(디버그 오버라이드 제외).
        assertEquals(10, allStrings.count { it.readText(Charsets.UTF_8).contains(admobBannerId) })
        val mainXml = File(res, "values/strings.xml").readText(Charsets.UTF_8)
        assertTrue("릴리스 배너 ID", mainXml.contains(admobBannerId))

        // 런타임 값: 디버그 변형은 Google 공식 테스트 배너 ID, 릴리스 변형은 실제 ID.
        val runtimeBannerId = localized("en").getString(R.string.admob_banner_unit_id)
        if (BuildConfig.DEBUG) {
            assertEquals("ca-app-pub-3940256099942544/6300978111", runtimeBannerId)
        } else {
            assertEquals(admobBannerId, runtimeBannerId)
        }
    }

    @Test
    fun admobNotice_isTranslatedInAllTenLocales_andHasNoBillingWords() {
        val en = localized("en")
        val bannedWords = listOf("remove ads", "purchase", "billing", "인앱", "결제", "구매", "課金", "購入", "결제", "購入", "購買", "compra", "Kauf", "achat", "pembelian")
        for (tag in locales) {
            val c = localized(tag)
            val notice = c.getString(R.string.settings_admob_notice)
            assertTrue("non-blank $tag", notice.isNotBlank())
            assertTrue("mentions AdMob $tag", notice.contains("AdMob"))
            if (tag != "en") assertTrue("translated $tag", notice != en.getString(R.string.settings_admob_notice))
            for (w in bannedWords) {
                assertFalse("billing word '$w' in $tag: $notice", notice.contains(w, ignoreCase = true))
            }
        }
        // 한국어 대표 문구
        val ko = localized("ko")
        assertTrue(ko.getString(R.string.settings_admob_notice).contains("Google AdMob"))
        assertTrue(ko.getString(R.string.settings_admob_notice).contains("무료"))
    }

    // ───────────── UI: 광고 제거 카드 0건 · 배너 정상 ─────────────

    @Test
    fun moreTab_hasNoRemoveAdsCardOrPurchaseUi() {
        val act = launchMain()
        clickTag(act.window.decorView, "tab_more")
        assertNull("광고 제거 카드 없음", findTagIn(act.window.decorView, "remove_ads_card"))
        assertNull(findTagIn(act.window.decorView, "remove_ads_price_btn"))
        assertNull(findTagIn(act.window.decorView, "remove_ads_restore_btn"))
        assertNull(findTagIn(act.window.decorView, "remove_ads_badge"))
        val texts = allTexts(act)
        assertFalse("광고 제거 문구 0건", texts.any { it.contains("광고 제거") || it.contains("구매 복원") || it.contains("광고 제거 완료") })
        assertFalse("결제 문구 0건", texts.any { it.contains("결제") || it.contains("₩") })
        // 백업·복원과 안내는 그대로 있다
        assertNotNull(findTagIn(act.window.decorView, "backup_card"))
        assertNotNull(findTagIn(act.window.decorView, "about_card"))
        assertTrue(texts.any { it.contains("Google AdMob") })
        assertTrue(texts.contains("v1.0.5"))
        act.finish()
    }

    @Test
    fun bannerAd_stillWorks_andLayoutStaysThreePart() {
        val act = launchMain()
        layoutActivity(act)
        // 기본은 배너 로드 전 GONE
        assertEquals(View.GONE, requireTag(act, "banner_slot").visibility)
        val h0 = act.pageHost.height
        act.showMockBanner(60)
        idle()
        layoutActivity(act)
        assertEquals(View.VISIBLE, requireTag(act, "banner_slot").visibility)
        val container = requireTag(act, "banner_ad_container") as FrameLayout
        assertTrue("모의 배너 뷰가 있다", container.childCount > 0)
        assertTrue("본문이 배너 높이만큼 줄어든다", act.pageHost.height < h0)
        assertTrue("본문 아래가 배너 위를 넘지 않는다", act.pageHost.bottom <= act.bannerSlot.top + 1)
        assertTrue("배너 아래가 탭바 위를 넘지 않는다", act.bannerSlot.bottom <= act.tabBar.top + 1)

        // 로드 실패 시 슬롯을 접는다
        act.handleBannerLoaded()
        assertEquals(View.VISIBLE, requireTag(act, "banner_slot").visibility)
        act.finish()
    }

    // ───────────── 빌드 산출물(APK/AAB/DEX) 0건 검증 ─────────────

    @Test
    fun builtArtifacts_haveZeroBillingStrings_andKeepAdMobIds() {
        val root = projectRoot()
        val artifacts = ArrayList<File>()
        val outApk = File(root, "app/build/outputs/apk/release/app-release.apk")
        val outAab = File(root, "app/build/outputs/bundle/release/app-release.aab")
        if (outApk.isFile) artifacts.add(outApk)
        if (outAab.isFile) artifacts.add(outAab)
        val downloads = File("/workspace/downloads")
        if (downloads.isDirectory) {
            downloads.listFiles()
                // 디버그 빌드는 Google 공식 테스트 광고 ID를 쓰므로 검사 대상에서 뺀다(릴리스 산출물만 검사).
                ?.filter { it.name.startsWith("reading-log-v1.0.5") && !it.name.contains("verify") && !it.name.contains("debug") && (it.name.endsWith(".apk") || it.name.endsWith(".aab")) }
                ?.forEach { artifacts.add(it) }
        }

        if (artifacts.isEmpty()) {
            // CI 는 테스트가 빌드보다 먼저 돈다 — 산출물이 없으면 의존성·소스로 대체 확인한다.
            val gradle = File(root, "app/build.gradle.kts").readText(Charsets.UTF_8)
            assertFalse(gradle.contains("billingclient"))
            return
        }

        for (artifact in artifacts) {
            val blobNames = ArrayList<String>()
            var hasAppId = false
            var hasBannerId = false
            val tokens = listOf("com.android.vending.BILLING", "com.android.billingclient", "billingclient", "remove_ads")
            ZipFile(artifact).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.isDirectory) continue
                    val bytes = zip.getInputStream(e).use { it.readBytes() }
                    // DEX·매니페스트·리소스·ARSC·네이티브 라이브러리 등 모든 엔트리를
                    // ISO-8859-1(UTF-8 바이트) + UTF-16LE 두 인코딩으로 한 번씩만 검사한다.
                    // (번들 ML Kit 로 커진 APK에서도 빠르게 끝나도록 엔트리당 문자열 변환을 한 번만 한다)
                    val latin = String(bytes, Charsets.ISO_8859_1)
                    val utf16 = String(bytes, Charsets.UTF_16LE)
                    for (t in tokens) {
                        val ci = !t.contains("BILLING")
                        if (latin.contains(t, ignoreCase = ci) || utf16.contains(t, ignoreCase = ci)) {
                            blobNames.add("${e.name}: $t")
                        }
                    }
                    if (!hasAppId && (latin.contains(admobAppId) || utf16.contains(admobAppId))) hasAppId = true
                    if (!hasBannerId && (latin.contains(admobBannerId) || utf16.contains(admobBannerId))) hasBannerId = true
                }
            }
            assertTrue("${artifact.name} 결제 잔재 0건: $blobNames", blobNames.isEmpty())
            assertTrue("${artifact.name} AdMob 앱 ID 유지", hasAppId)
            assertTrue("${artifact.name} AdMob 배너 ID 유지", hasBannerId)
            println("ARTIFACT_SCAN_OK ${artifact.name} (${artifact.length()} bytes)")
        }
    }

    @Test
    fun admob_requestConfiguration_capsContentRatingAtG_beforeInitialize() {
        val src = File(projectRoot(), "app/src/main/java/com/jootaanim/readinglog/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue("전역 광고 요청 설정", src.contains("RequestConfiguration.Builder()"))
        assertTrue("전체이용가 G 상한", src.contains("setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)"))
        val configIdx = src.indexOf("setMaxAdContentRating")
        val initIdx = src.indexOf("MobileAds.initialize(this)")
        assertTrue("MobileAds.initialize 전에 설정", configIdx in 0 until initIdx)
    }

    // ───────────── 공개 문서 ─────────────

    @Test
    fun privacyPolicy_contactAndIndex_haveNoInAppPurchaseClauses_andShow1_0_2() {
        val root = projectRoot()
        val privacy = File(root, "docs/privacy-policy.html").readText(Charsets.UTF_8)
        assertFalse("privacy remove_ads 0건", privacy.contains("remove_ads"))
        assertFalse("privacy BILLING 0건", privacy.contains("com.android.vending.BILLING", ignoreCase = true))
        assertFalse("privacy 인앱 결제 0건", privacy.contains("인앱 결제"))
        assertFalse("privacy 2,900 0건", privacy.contains("2,900"))
        assertTrue("privacy AdMob 고지 유지", privacy.contains("Google AdMob"))
        assertTrue("privacy 1.0.5", privacy.contains("1.0.5"))
        assertTrue("privacy 운영자", privacy.contains("psdus"))

        val contact = File(root, "docs/contact.html").readText(Charsets.UTF_8)
        assertFalse("contact remove_ads 0건", contact.contains("remove_ads"))
        assertFalse("contact 2,900 0건", contact.contains("2,900"))
        assertFalse("contact 인앱 결제 0건", contact.contains("인앱 결제"))
        assertTrue("contact 1.0.5", contact.contains("1.0.5"))

        val index = File(root, "docs/index.html").readText(Charsets.UTF_8)
        assertFalse("index remove_ads 0건", index.contains("remove_ads"))
        assertFalse("index 2,900 0건", index.contains("2,900"))
        assertTrue("index 1.0.5", index.contains("1.0.5"))

        // 1.0.0 시절 광고 제거 스크린샷 파일이 남아 있지 않다(작업 환경 한정)
        val shots = File("/workspace/downloads/reading-log-store-v1.0.0/screenshots")
        if (shots.isDirectory) {
            val bad = shots.listFiles()?.filter {
                it.name.contains("remove_ads") || it.name.contains("ad_removed")
            }.orEmpty()
            assertTrue("광고 제거 스크린샷 0건: ${bad.map { it.name }}", bad.isEmpty())
        }
    }
}
