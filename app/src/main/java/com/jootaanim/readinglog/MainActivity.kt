package com.jootaanim.readinglog

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class MainActivity : AppCompatActivity() {

    internal lateinit var db: ReadingDatabase
    internal lateinit var settings: SettingsStore
    internal var tab: Int = TAB_SHELF

    internal lateinit var root: LinearLayout
    internal lateinit var pageHost: FrameLayout
    internal lateinit var bannerSlot: FrameLayout
    internal lateinit var bannerAdContainer: FrameLayout
    internal lateinit var tabBar: LinearLayout
    internal val tabViews = ArrayList<TextView>()
    internal var bannerAdView: AdView? = null
    internal var bannerLoaded: Boolean = false

    // ── 책장 탭 상태
    internal var shelfFilter: String = BookStatus.READING
    internal var shelfQuery: String = ""

    // ── 통계 탭 상태
    internal var statsPeriod: String = PERIOD_MONTH
    internal var statsMetric: String = ReadingStats.METRIC_BOOKS

    // ── 독서 타이머 상태
    internal var timerBookId: Long = 0L
    internal var timerAccumulated: Int = 0
    internal var timerRunning: Boolean = false
    internal var timerStartedAt: Long = 0L
    internal var timerJob: Job? = null
    private val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    internal var timerClockView: TextView? = null
    internal var timerStatusView: TextView? = null
    internal var timerToggleBtn: TextView? = null
    internal var timerStopBtn: TextView? = null
    internal var timerTodayView: TextView? = null
    internal var timerBookNameView: TextView? = null

    // ── 표지 사진 · OCR/ISBN 책 정보 검색 (v1.0.2)
    internal var activeForm: BookFormFields? = null
    internal var activeCoverEditor: CoverEditor? = null
    /** 공개 도서 API 클라이언트 — 테스트에서는 가짜 구현을 끼워 넣는다. 앱 언어가 한국어면 한국어판을 먼저 찾는다. */
    internal var bookApiClient: BookApiClient = RemoteBookApi(
        koreanUi = { isKoreanUi() },
        nlCertKey = { if (this::settings.isInitialized) settings.nlCertKey else "" },
    )
    /** 온디바이스 OCR 엔진 — 기본은 ML Kit(한국어+라틴). */
    internal var ocrEngineFactory: () -> OcrEngine = { MlKitOcrEngine() }
    /** 표지 이미지(후보 썸네일·공식 표지) 다운로드 */
    internal var imageFetcher: HttpBytesFetcher = HttpBytesFetcher { url -> Http.fetchBytes(url) }
    /** 네트워크·이미지 작업을 돌리는 디스패처 — 테스트에서는 Unconfined 로 바꿔 즉시 실행한다. */
    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    internal val lookupScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    internal var pendingCameraFile: File? = null

    // ── 표지 촬영 · 앨범 선택 · 카메라 권한 · ISBN 바코드 스캔 런처
    internal val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            onCameraPictureResult(ok)
        }
    internal val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) onGalleryImagePicked(uri)
        }
    internal val requestCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCameraCapture() else showCameraPermissionDialog()
        }
    internal val scanBarcodeLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                onIsbnScanned(result.data?.getStringExtra(BarcodeScanActivity.EXTRA_ISBN).orEmpty())
            }
        }

    // ── 백업·복원 (SAF — 저장소 권한 불필요)
    private val createCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) exportCsvToUri(uri)
        }
    private val createJsonLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) exportJsonToUri(uri)
        }
    private val openCsvLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) importCsvFromUri(uri)
        }
    private val openJsonLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) confirmRestoreJson(uri)
        }

    override fun attachBaseContext(newBase: Context) {
        val wrapped = wrapLanguage(newBase)
        AppCompatDelegate.setDefaultNightMode(themeMode(SettingsStore(newBase).theme))
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = ReadingDatabase(this)
        settings = SettingsStore(this)
        savedInstanceState?.let { st ->
            tab = st.getInt("tab", TAB_SHELF).coerceIn(0, TAB_MORE)
            shelfFilter = st.getString("shelfFilter") ?: BookStatus.READING
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(buildRoot())
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight()
            isAppearanceLightNavigationBars = !isNight()
        }
        render()
        setupBanner()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
        outState.putString("shelfFilter", shelfFilter)
    }

    override fun onResume() {
        super.onResume()
        if (bannerLoaded) bannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        // 타이머가 돌고 있으면 앱을 벗어날 때 읽은 시간을 잃지 않도록 일시정지 후 세션으로 저장한다.
        if (timerRunning) pauseTimer()
        if (timerAccumulated > 0) saveTimerSession(silent = true)
        super.onPause()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        timerJob = null
        timerScope.cancel()
        lookupScope.cancel()
        pendingCameraFile?.let { try { it.delete() } catch (_: Throwable) {} }
        pendingCameraFile = null
        bannerAdView?.destroy()
        bannerAdView = null
        if (::db.isInitialized) db.close()
        super.onDestroy()
    }

    // ───────────────────────── 탭 · 공통 화면 ─────────────────────────

    internal fun selectTab(index: Int) {
        if (tab == index) return
        tab = index
        render()
    }

    internal fun render() {
        if (!::pageHost.isInitialized) return
        pageHost.removeAllViews()
        timerClockView = null
        timerStatusView = null
        timerToggleBtn = null
        timerStopBtn = null
        timerTodayView = null
        timerBookNameView = null
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = "page_column"
        }
        page.addView(buildHeader(), LinearLayout.LayoutParams(MATCH, WRAP))
        val body: View = when (tab) {
            TAB_SHELF -> buildShelfScreen()
            TAB_TIMER -> buildTimerScreen()
            TAB_STATS -> buildStatsScreen()
            else -> buildMoreScreen()
        }
        page.addView(body, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })
        pageHost.addView(page, FrameLayout.LayoutParams(MATCH, MATCH))
        updateTabBar()
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22f), dp(14f), dp(22f), dp(8f))
            tag = "header_row"
        }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(
            styledText(getString(R.string.app_name), 22f, col(R.color.text_primary), bold = true).apply {
                tag = "header_title"
            }
        )
        titles.addView(
            styledText(getString(R.string.header_tagline), 13f, col(R.color.text_secondary)).apply {
                tag = "header_tagline"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
        )
        row.addView(titles, LinearLayout.LayoutParams(0, WRAP, 1f))
        // v1.0.3 — 헤더의 ⓘ(문의하기·앱 정보) 버튼을 없애고 더보기(설정) 탭의 '문의하기 · 앱 정보'로 일원화했다.
        return row
    }

    private fun updateTabBar() {
        for ((i, v) in tabViews.withIndex()) {
            val selected = i == tab
            v.setTextColor(col(if (selected) R.color.brand else R.color.text_secondary))
            v.background = rounded(col(if (selected) R.color.brand_soft else R.color.card), 15f)
        }
    }

    // ───────────────────────── 독서 타이머 ─────────────────────────

    internal fun startTimer() {
        if (timerRunning) return
        if (timerAccumulated == 0) timerStartedAt = System.currentTimeMillis()
        timerRunning = true
        launchTimerTicker()
        updateTimerViews()
        toast(getString(R.string.timer_running_hint))
    }

    private fun launchTimerTicker() {
        timerJob?.cancel()
        timerJob = timerScope.launch {
            try {
                while (isActive) {
                    delay(1000L)
                    if (!timerRunning) break
                    timerAccumulated += 1
                    updateTimerClockOnly()
                }
            } catch (e: CancellationException) {
                // 일시정지·정지로 작업이 취소된 것은 정상 흐름이다 — 오류 안내·로그를 남기지 않는다.
                throw e
            } catch (_: Throwable) {
                // 타이머 표시 갱신 실패가 앱을 막지 않는다.
            }
        }
    }

    internal fun pauseTimer() {
        timerRunning = false
        timerJob?.cancel()
        timerJob = null
        updateTimerViews()
    }

    /** 정지·저장 — 쌓인 시간을 세션으로 DB에 저장하고 초기화한다. */
    internal fun stopAndSaveTimer() {
        timerRunning = false
        timerJob?.cancel()
        timerJob = null
        val saved = saveTimerSession(silent = false)
        if (saved > 0 && tab == TAB_TIMER) render()
    }

    internal fun saveTimerSession(silent: Boolean): Int {
        val seconds = timerAccumulated
        if (seconds <= 0) {
            timerAccumulated = 0
            timerStartedAt = 0L
            return 0
        }
        val started = if (timerStartedAt > 0) timerStartedAt else System.currentTimeMillis()
        try {
            db.addSession(timerBookId, started, seconds)
        } catch (_: Throwable) {
            if (!silent) toast(getString(R.string.backup_failed))
            return 0
        }
        timerAccumulated = 0
        timerStartedAt = 0L
        if (!silent) toast(getString(R.string.timer_saved_toast, durationLabel(seconds)))
        return seconds
    }

    /** 테스트용 — 1초 틱을 바로 반복한다(실제로는 1초마다 코루틴 ticker 가 호출). */
    internal fun tickTimerForTest(seconds: Int) {
        if (!timerRunning) return
        timerAccumulated += seconds.coerceAtLeast(0)
        updateTimerClockOnly()
    }

    internal fun updateTimerClockOnly() {
        timerClockView?.text = Readings.clock(timerAccumulated)
        timerTodayView?.text = durationLabel(todaySecondsIncludingTimer())
    }

    internal fun updateTimerViews() {
        timerClockView?.text = Readings.clock(timerAccumulated)
        timerTodayView?.text = durationLabel(todaySecondsIncludingTimer())
        timerStatusView?.text = when {
            timerRunning -> getString(R.string.timer_running_hint)
            timerAccumulated > 0 -> getString(R.string.timer_paused_hint)
            else -> getString(R.string.timer_idle_hint)
        }
        timerToggleBtn?.apply {
            text = getString(if (timerRunning) R.string.timer_pause else R.string.timer_start)
            background = rippleBg(
                if (timerRunning) col(R.color.amber) else col(R.color.brand),
                16f,
            )
        }
        timerStopBtn?.apply {
            val enabled = timerAccumulated > 0
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.45f
        }
        timerBookNameView?.text = currentTimerBookLabel()
    }

    internal fun todaySecondsIncludingTimer(): Int {
        val stored = try {
            db.secondsForDate(Readings.dateKey(System.currentTimeMillis()))
        } catch (_: Throwable) {
            0
        }
        val extra = if (timerAccumulated > 0 && Readings.dateKey(
                if (timerStartedAt > 0) timerStartedAt else System.currentTimeMillis()
            ) == Readings.dateKey(System.currentTimeMillis())
        ) timerAccumulated else 0
        return stored + extra
    }

    internal fun currentTimerBookLabel(): String {
        if (timerBookId <= 0L) return getString(R.string.timer_no_book)
        val b = try {
            db.getBook(timerBookId)
        } catch (_: Throwable) {
            null
        }
        return b?.title ?: getString(R.string.timer_no_book)
    }

    internal fun durationLabel(seconds: Int): String {
        val (h, m) = Readings.hoursMinutes(seconds)
        return if (h > 0) getString(R.string.stats_hours_minutes, h, m) else getString(R.string.stats_minutes, m)
    }

    // ───────────────────────── 백업 · 복원 ─────────────────────────

    internal fun openCsvExport() {
        try {
            createCsvLauncher.launch("reading-log-" + Readings.dateKey(System.currentTimeMillis()).replace("-", "") + ".csv")
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
        }
    }

    internal fun openJsonExport() {
        try {
            createJsonLauncher.launch("reading-log-backup-" + Readings.dateKey(System.currentTimeMillis()).replace("-", "") + ".json")
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
        }
    }

    internal fun openCsvImport() {
        try {
            openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv"))
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
        }
    }

    internal fun openJsonImport() {
        try {
            openJsonLauncher.launch(arrayOf("application/json", "text/plain"))
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
        }
    }

    internal fun exportCsvToUri(uri: Uri): Int {
        return try {
            val books = db.listBooks(null, "")
            val text = BackupCodec.booksToCsv(books)
            contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("no stream")
            toast(getString(R.string.backup_done_csv, books.size))
            books.size
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
            -1
        }
    }

    internal fun exportJsonToUri(uri: Uri): Int {
        return try {
            val books = db.listBooks(null, "")
            val text = BackupCodec.toJson(books, db.listAllNotes(), db.listAllSessions())
            contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("no stream")
            toast(getString(R.string.backup_done_json, books.size))
            books.size
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
            -1
        }
    }

    internal fun importCsvFromUri(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Throwable) {
            null
        }
        if (text == null) {
            toast(getString(R.string.backup_invalid))
            return
        }
        importCsvText(text)
    }

    /** CSV 텍스트의 책을 현재 책장에 추가한다. 추가된 권수를 반환한다. */
    internal fun importCsvText(text: String): Int {
        val books = try {
            BackupCodec.csvToBooks(text)
        } catch (_: Throwable) {
            emptyList()
        }
        if (books.isEmpty()) {
            toast(getString(R.string.backup_empty_csv))
            return 0
        }
        val now = System.currentTimeMillis()
        for (b in books) db.insertBook(b, now)
        toast(getString(R.string.backup_imported_csv, books.size))
        if (::pageHost.isInitialized) render()
        return books.size
    }

    internal fun confirmRestoreJson(uri: Uri) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_restore_title)
            .setMessage(R.string.dialog_restore_msg)
            .setPositiveButton(R.string.btn_restore) { _, _ -> restoreJsonFromUri(uri) }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    internal fun restoreJsonFromUri(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Throwable) {
            null
        }
        if (text == null) {
            toast(getString(R.string.backup_invalid))
            return
        }
        restoreJsonText(text)
    }

    /** JSON 백업으로 현재 기록을 통째로 교체한다. 복원된 책 권수를 반환(실패 시 -1). */
    internal fun restoreJsonText(text: String): Int {
        val data = try {
            BackupCodec.fromJson(text)
        } catch (_: Throwable) {
            toast(getString(R.string.backup_invalid))
            return -1
        }
        return try {
            val count = db.replaceAll(data.books, data.notes, data.sessions)
            toast(getString(R.string.backup_done_restore, count))
            if (::pageHost.isInitialized) render()
            count
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
            -1
        }
    }

    // ───────────────────────── 언어 · 테마 ─────────────────────────

    internal fun showLanguageDialog() {
        val tags = LANGUAGE_TAGS
        val labels = arrayOf(
            getString(R.string.settings_language_system),
            "한국어", "English", "日本語", "繁體中文", "Español",
            "Português (Brasil)", "Deutsch", "Français", "Bahasa Indonesia", "Tiếng Việt",
        )
        val current = settings.language
        val checked = tags.indexOf(current).let { if (it < 0) 0 else it }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_language_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                if (tags[which] != current) applyLanguage(tags[which])
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    internal fun applyLanguage(tag: String) {
        settings.language = tag
        try {
            recreate()
        } catch (_: Throwable) {
            // 테스트 환경 등에서 recreate 가 지원되지 않아도 저장은 끝났다.
        }
    }

    internal fun showThemeDialog() {
        val values = arrayOf(
            SettingsStore.THEME_SYSTEM,
            SettingsStore.THEME_LIGHT,
            SettingsStore.THEME_DARK,
        )
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
        )
        val checked = values.indexOf(settings.theme).let { if (it < 0) 0 else it }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_theme_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                applyTheme(values[which])
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    internal fun applyTheme(value: String) {
        settings.theme = value
        try {
            AppCompatDelegate.setDefaultNightMode(themeMode(value))
            recreate()
        } catch (_: Throwable) {
        }
    }

    internal fun currentLanguageLabel(): String {
        val tag = settings.language
        if (tag.isEmpty()) return getString(R.string.settings_language_system)
        return LANGUAGE_LABELS[tag] ?: tag
    }

    // ───────────────────────── 문의하기 · 링크 ─────────────────────────

    internal fun openUrl(url: String) {
        val uri = Uri.parse(url)
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, uri)
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                toast(getString(R.string.toast_cant_open_browser))
            }
        }
    }

    internal fun openPrivacyPolicy() = openUrl(getString(R.string.privacy_policy_url))

    internal fun openContactPage() = openUrl(getString(R.string.contact_url))

    internal fun showContactDialog() {
        val content = buildContactDialogView()
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(content)
            .setNegativeButton(R.string.btn_close, null)
            .create()
        dialog.show()
    }

    internal fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    internal fun copyToClipboard(text: String, toastRes: Int = R.string.contact_email_copied) {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("reading-log", text))
        } catch (_: Throwable) {
        }
        toast(getString(toastRes))
    }

    // ───────────────────────── 하단 광고 (Google AdMob) ─────────────────────────

    /**
     * 가이드 13번 — 18세 이상 성인 광고 제외.
     * 모든 광고 요청의 최대 광고 콘텐츠 등급을 전체이용가(`MAX_AD_CONTENT_RATING_G`)로 잠근다.
     * 반드시 `MobileAds.initialize(...)` 호출 ‘직전’에 전역으로 설정한다.
     */
    internal fun adRequestConfiguration(): RequestConfiguration =
        RequestConfiguration.Builder()
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .build()

    private fun setupBanner() {
        if (isTestEnvironment()) return
        try {
            // 가이드 13번 — initialize 직전에 전역 RequestConfiguration(G 등급 상한)을 적용한다.
            MobileAds.setRequestConfiguration(adRequestConfiguration())
            MobileAds.initialize(this) {}
            val widthDp = resources.configuration.screenWidthDp
            val adView = AdView(this).apply {
                adUnitId = getString(R.string.admob_banner_unit_id)
                setAdSize(
                    if (widthDp > 0) AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this@MainActivity, widthDp)
                    else AdSize.BANNER
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        handleBannerLoaded()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        // 로드 실패·광고 없음 상태에서는 슬롯을 접어(높이 0) 빈 공간을 남기지 않는다.
                        bannerLoaded = false
                        bannerSlot.visibility = View.GONE
                    }
                }
            }
            bannerAdContainer.addView(
                adView,
                FrameLayout.LayoutParams(WRAP, WRAP).apply { gravity = Gravity.CENTER }
            )
            bannerAdView = adView
            adView.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            bannerSlot.visibility = View.GONE
        }
    }

    /** 테스트용 — 실제 AdView 없이 배너 슬롯을 모의 높이로 펼쳐 비겹침 레이아웃을 검증한다. */
    internal fun showMockBanner(heightDp: Int) {
        bannerLoaded = true
        bannerAdContainer.removeAllViews()
        val mock = View(this).apply {
            setBackgroundColor(col(R.color.fill))
            tag = "mock_banner"
        }
        bannerAdContainer.addView(
            mock,
            FrameLayout.LayoutParams(MATCH, dp(heightDp.toFloat())).apply { gravity = Gravity.CENTER }
        )
        bannerSlot.visibility = View.VISIBLE
    }

    internal fun handleBannerLoaded() {
        bannerLoaded = true
        bannerSlot.visibility = View.VISIBLE
    }

    /** 현재 앱 UI 언어가 한국어인지 — 도서 검색 시 한국어판을 우선 조회하는 기준. */
    internal fun isKoreanUi(): Boolean {
        val locales = resources.configuration.locales
        val lang = if (locales.size() > 0) locales[0].language else Locale.getDefault().language
        return lang.equals("ko", ignoreCase = true)
    }

    /** Robolectric 같은 테스트 환경인지 — 테스트에서는 광고 SDK 를 초기화하지 않는다. */
    internal fun isTestEnvironment(): Boolean =
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)

    // ───────────────────────── 기본 레이아웃 ─────────────────────────

    private fun buildRoot(): View {
        // 세로 3단 구조 — [본문(weight 1)] / [배너 슬롯] / [하단 탭바]
        // 각자 전용 줄을 차지하므로 배너가 떠 있거나 닫혀도(GONE) 본문·버튼을 가리지 않는다.
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(col(R.color.ground))
            tag = "root_column"
        }

        pageHost = FrameLayout(this).apply { tag = "page_host" }
        root.addView(pageHost, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

        bannerSlot = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(col(R.color.card))
            tag = "banner_slot"
        }
        root.addView(bannerSlot, LinearLayout.LayoutParams(MATCH, WRAP))

        val topLine = View(this).apply {
            setBackgroundColor(col(R.color.divider))
            tag = "banner_top_line"
        }
        bannerSlot.addView(topLine, FrameLayout.LayoutParams(MATCH, dp(1f)).apply { gravity = Gravity.TOP })

        bannerAdContainer = FrameLayout(this).apply {
            setPadding(0, dp(4f), 0, dp(2f))
            tag = "banner_ad_container"
        }
        bannerSlot.addView(
            bannerAdContainer,
            FrameLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(1f) }
        )

        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(col(R.color.card), 21f)
            elevation = dp(10f).toFloat()
            clipToOutline = true
            setPadding(dp(6f), 0, dp(6f), 0)
            tag = "tab_bar"
        }
        root.addView(
            tabBar,
            LinearLayout.LayoutParams(MATCH, dp(56f)).apply {
                setMargins(dp(16f), dp(6f), dp(16f), dp(10f))
            }
        )

        val entries = listOf(
            R.string.tab_shelf to "tab_shelf",
            R.string.tab_timer to "tab_timer",
            R.string.tab_stats to "tab_stats",
            R.string.tab_more to "tab_more",
        )
        for ((i, entry) in entries.withIndex()) {
            val tv = TextView(this).apply {
                text = getString(entry.first)
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = boldTypeface()
                includeFontPadding = false
                isClickable = true
                isFocusable = true
                maxLines = 1
                tag = entry.second
                layoutParams = LinearLayout.LayoutParams(0, dp(44f), 1f).apply {
                    topMargin = dp(6f)
                    bottomMargin = dp(6f)
                }
                setOnClickListener { selectTab(i) }
            }
            tabViews.add(tv)
            tabBar.addView(tv)
        }
        return root
    }

    companion object {
        const val TAB_SHELF = 0
        const val TAB_TIMER = 1
        const val TAB_STATS = 2
        const val TAB_MORE = 3

        /** 언어 선택지 — "" 은 시스템 기본. */
        val LANGUAGE_TAGS = listOf("", "ko", "en", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
        val LANGUAGE_LABELS = mapOf(
            "ko" to "한국어", "en" to "English", "ja" to "日本語", "zh-TW" to "繁體中文", "es" to "Español",
            "pt-BR" to "Português (Brasil)", "de" to "Deutsch", "fr" to "Français", "id" to "Bahasa Indonesia", "vi" to "Tiếng Việt",
        )

        fun themeMode(value: String): Int = when (value) {
            SettingsStore.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            SettingsStore.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }

        /** 저장된 앱 언어 설정이 있으면 그 로케일로 리소스를 감싼다. */
        fun wrapLanguage(base: Context): Context {
            val tag = base.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(SettingsStore.KEY_LANGUAGE, "") ?: ""
            if (tag.isEmpty()) return base
            val locale = Locale.forLanguageTag(tag)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return base.createConfigurationContext(config)
        }

    }
}
