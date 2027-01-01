package com.jootaanim.readinglog

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.Locale

/**
 * 10개 언어 리소스 · 앱 이름 · 브랜드 표기 0건 · locales_config 검증.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrandingAndLocaleTest {

    private val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
    private val banned = listOf("토스", "toss", "피클", "pickle")

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle(rounds: Int = 2) {
        repeat(rounds) { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun localized(tag: String): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    private fun resDir(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.firstOrNull { it.isDirectory } ?: error("res dir not found")
    }

    private fun sourceRoot(): File {
        val cwd = File("").absoluteFile
        var dir: File? = cwd
        while (dir != null) {
            if (File(dir, "app/src/main").isDirectory && File(dir, "app/build.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        return cwd
    }

    private fun collectTexts(v: View, out: MutableList<String>) {
        if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) collectTexts(v.getChildAt(i), out)
    }

    private fun containsBanned(text: String): Boolean = banned.any { text.contains(it, ignoreCase = true) }

    // ───────────── 브랜드 표기 0건 ─────────────

    @Test
    fun noBannedBranding_inAnyLocaleStringResource() {
        val stringFields = R.string::class.java.declaredFields.filter { it.type == Int::class.javaPrimitiveType }.map { it.getInt(null) as Int }
        assertTrue("문자열 리소스가 충분히 많다", stringFields.size >= 171)
        val hits = ArrayList<String>()
        for (tag in locales) {
            val c = localized(tag)
            for (id in stringFields) {
                val value = runCatching { c.getString(id) }.getOrNull() ?: continue
                if (containsBanned(value)) hits.add("$tag: $value")
            }
        }
        assertTrue("브랜드명 흔적: $hits", hits.isEmpty())
    }

    @Test
    fun noBannedBranding_inAppSourceDocsAndStoreTexts() {
        val hits = ArrayList<String>()
        val res = resDir()
        res.walkTopDown().filter { it.isFile && it.extension == "xml" }.forEach { f ->
            if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        val srcRoot = sourceRoot()
        val mainSrc = File(srcRoot, "app/src/main").takeIf { it.isDirectory } ?: File(srcRoot, "src/main")
        mainSrc.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.forEach { f ->
            if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        val docsDir = File(srcRoot, "docs")
        if (docsDir.isDirectory) {
            docsDir.walkTopDown().filter { it.isFile && it.extension == "html" }.forEach { f ->
                if (containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
            }
        }
        val extras = listOf(
            File(srcRoot, "README.md"),
            File("/workspace/downloads/reading-log-store-v1.0.0/playstore_listings_10lang.json"),
            File("/workspace/downloads/reading-log-store-v1.0.0/playstore_listings_10lang.md"),
            File("/workspace/downloads/reading-log-store-v1.0.0/NOTES.md"),
        )
        for (f in extras) {
            if (f.isFile && containsBanned(f.readText(Charsets.UTF_8))) hits.add(f.path)
        }
        assertTrue("브랜드명 흔적: $hits", hits.isEmpty())
    }

    // ───────────── 10개 언어 ─────────────

    @Test
    fun allTenLocales_haveExactAppNameAndTranslatedUi() {
        val expectedNames = mapOf(
            "en" to "Simple Reading Log",
            "ko" to "초간단독서기록",
            "ja" to "シンプル読書記録",
            "zh-TW" to "簡易閱讀紀錄",
            "es" to "Registro de Lectura Simple",
            "pt-BR" to "Registro de Leitura Simples",
            "de" to "Einfaches Lesetagebuch",
            "fr" to "Journal de Lecture Simple",
            "id" to "Catatan Baca Sederhana",
            "vi" to "Sổ Đọc Sách Đơn Giản",
        )
        val en = localized("en")
        for (tag in locales) {
            val c = localized(tag)
            assertEquals("app_name $tag", expectedNames[tag], c.getString(R.string.app_name))
            assertTrue("tagline $tag", c.getString(R.string.header_tagline).isNotBlank())
            assertFalse(
                "v1.0.4 — 태그라인에 광고·구독 문구 없음 ($tag)",
                c.getString(R.string.header_tagline).contains("전면광고") ||
                    c.getString(R.string.header_tagline).contains("구독 없이") ||
                    c.getString(R.string.header_tagline).contains("광고·구독"),
            )
            if (tag != "en") {
                assertTrue("tagline translated $tag", c.getString(R.string.header_tagline) != en.getString(R.string.header_tagline))
            }
            for (id in listOf(R.string.tab_shelf, R.string.tab_timer, R.string.tab_stats, R.string.tab_more, R.string.filter_reading, R.string.filter_done)) {
                assertTrue("non-blank $tag", c.getString(id).isNotBlank())
            }
        }
        // 한국어 대표 문구
        val ko = localized("ko")
        assertEquals("책장", ko.getString(R.string.tab_shelf))
        assertEquals("읽는 중", ko.getString(R.string.filter_reading))
        assertEquals("완독", ko.getString(R.string.filter_done))
        assertEquals("읽고 싶은", ko.getString(R.string.filter_wish))
        assertEquals("완독 기록", ko.getString(R.string.btn_mark_done))
        assertEquals("+ 책 추가", ko.getString(R.string.btn_add_book))
        assertEquals("타이머", ko.getString(R.string.tab_timer))
        assertEquals("통계", ko.getString(R.string.tab_stats))
        assertEquals("더보기", ko.getString(R.string.tab_more))
        assertTrue("ASO 키워드(독서기록)", ko.getString(R.string.app_name).contains("독서기록"))
    }

    @Test
    fun translationsDifferFromEnglish_forKeyStringsInEveryNonEnglishLocale() {
        val en = localized("en")
        val checkIds = listOf(
            R.string.tab_shelf, R.string.filter_done, R.string.settings_language,
            R.string.backup_csv_export, R.string.btn_mark_done, R.string.stats_metric_time,
        )
        for (tag in locales) {
            if (tag == "en") continue
            val c = localized(tag)
            for (id in checkIds) {
                assertTrue(
                    "translated $tag ${c.resources.getResourceEntryName(id)}",
                    c.getString(id) != en.getString(id),
                )
            }
        }
    }

    @Test
    fun sameKeysExistInAllTenLocaleFiles() {
        val res = File(sourceRoot(), "app/src/main/res")
        fun keys(f: File): Set<String> = Regex("<string name=\"([^\"]+)\"").findAll(f.readText(Charsets.UTF_8))
            .map { it.groupValues[1] }.toSet()
        val baseKeys = keys(File(res, "values/strings.xml"))
        val untranslated = setOf("privacy_policy_url", "contact_url", "admob_banner_unit_id")
        val translatable = baseKeys - untranslated
        assertEquals(199, baseKeys.size)
        for (d in listOf("values-ko", "values-ja", "values-zh-rTW", "values-es", "values-pt-rBR", "values-de", "values-fr", "values-in", "values-vi")) {
            val k = keys(File(res, "$d/strings.xml"))
            assertEquals("$d same keys as default", translatable, k - untranslated)
            assertTrue("$d has non-translatable keys", k.containsAll(untranslated))
        }
    }

    @Test
    fun localesConfig_listsAllTenLanguages() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val parser = ctx.resources.getXml(R.xml.locales_config)
        val tags = ArrayList<String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "locale") {
                parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")?.let { tags.add(it) }
            }
            event = parser.next()
        }
        assertEquals(10, tags.size)
        assertEquals(locales.toSet(), tags.toSet())
    }

    @Test
    fun unsupportedLocale_fallsBackToEnglish() {
        val c = localized("hi-IN")
        assertEquals("Simple Reading Log", c.getString(R.string.app_name))
    }

    @Test
    fun appLanguageSetting_localizesFullUiInAllTenLocales() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        for (tag in locales) {
            ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(SettingsStore.KEY_LANGUAGE, tag).commit()
            val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
            idle()
            val texts = ArrayList<String>()
            collectTexts(act.window.decorView, texts)
            val expectedName = localized(tag).getString(R.string.app_name)
            assertTrue("$tag header shows app name", texts.contains(expectedName))
            val expectedTab = localized(tag).getString(R.string.tab_shelf)
            assertTrue("$tag shelf tab label", texts.contains(expectedTab))
            val wrapped = MainActivity.wrapLanguage(ctx)
            assertEquals(expectedName, wrapped.getString(R.string.app_name))
            act.finish()
        }
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun allTabsRenderInJapanese_andVietnamese_withoutMissingStrings() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        for (tag in listOf("ja", "vi")) {
            ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(SettingsStore.KEY_LANGUAGE, tag).commit()
            val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
            idle()
            for (tabTag in listOf("tab_timer", "tab_stats", "tab_more")) {
                val v = findTagIn(act.window.decorView, tabTag)
                assertTrue("$tag $tabTag exists", v != null)
                v!!.performClick()
                idle()
                val texts = ArrayList<String>()
                collectTexts(act.window.decorView, texts)
                assertTrue("$tag $tabTag has text", texts.isNotEmpty())
                for (t in texts) assertFalse("$tag no blank placeholder", t.contains("R.string."))
            }
            act.finish()
        }
        ctx.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
