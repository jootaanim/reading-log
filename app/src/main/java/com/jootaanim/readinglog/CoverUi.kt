package com.jootaanim.readinglog

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

/** 책 추가·수정 다이얼로그의 입력칸 묶음 — 온라인 책 정보를 한 번에 채워 넣는다. */
internal class BookFormFields(
    val titleEt: EditText,
    val authorEt: EditText,
    val publisherEt: EditText,
    val totalEt: EditText,
    val currentEt: EditText,
    val isbnEt: EditText,
    var description: String = "",
) {
    fun applyInfo(info: BookInfo) {
        if (info.title.isNotBlank()) titleEt.setText(info.title)
        if (info.author.isNotBlank()) authorEt.setText(info.author)
        publisherEt.setText(info.publisher)
        if (info.totalPages > 0) totalEt.setText(info.totalPages.toString())
        isbnEt.setText(info.isbn)
        if (info.description.isNotBlank()) description = info.description
    }
}

/** 검색 범위 선택 칩 — 전체 · 제목 · 저자. */
internal class ScopeChipRow(
    private val activity: MainActivity,
    private val tagPrefix: String,
    initial: SearchScope,
    private val onChanged: (SearchScope) -> Unit = {},
) {
    val view: LinearLayout
    var scope: SearchScope = initial
        private set
    private val chips = LinkedHashMap<SearchScope, TextView>()

    init {
        val ctx = activity
        view = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val entries = listOf(
            SearchScope.ALL to R.string.search_scope_all,
            SearchScope.TITLE to R.string.search_scope_title,
            SearchScope.AUTHOR to R.string.search_scope_author,
        )
        for ((i, entry) in entries.withIndex()) {
            val tv = ctx.pillButton(
                text = ctx.getString(entry.second),
                textColor = ctx.col(R.color.text_secondary),
                bg = ctx.col(R.color.fill),
                tag = tagPrefix + "_" + entry.first.name.lowercase(Locale.ROOT),
                heightDp = 36f,
                radiusDp = 12f,
                sizeSp = 12.5f,
                hPadDp = 8f,
            )
            tv.setOnClickListener { select(entry.first) }
            chips[entry.first] = tv
            view.addView(
                tv,
                LinearLayout.LayoutParams(0, ctx.dp(36f), 1f).apply {
                    if (i > 0) marginStart = ctx.dp(6f)
                }
            )
        }
        refresh()
    }

    fun select(sc: SearchScope) {
        scope = sc
        refresh()
        onChanged(sc)
    }

    private fun refresh() {
        for ((sc, tv) in chips) {
            val selected = sc == scope
            tv.setTextColor(activity.col(if (selected) R.color.white else R.color.text_secondary))
            tv.background = activity.rippleBg(activity.col(if (selected) R.color.brand else R.color.fill), 12f)
        }
    }
}

/**
 * 책 추가 다이얼로그의 '제목·저자로 책 찾기' 검색 영역.
 * - 검색어 입력창 + 검색 버튼 + 범위 칩(전체·제목·저자).
 * - 입력이 비어 있으면 안내만 보여 주고 검색을 보내지 않는다.
 * - 책 제목을 이미 입력했으면 검색어가 비어 있을 때 그 제목을 검색어로 쓴다.
 */
internal fun MainActivity.buildOnlineSearchSection(
    editor: CoverEditor,
    form: BookFormFields,
): View {
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(col(R.color.fill), 18f)
        setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
        tag = "add_search_section"
    }
    box.addView(
        styledText(getString(R.string.book_search_section), 12.5f, col(R.color.text_secondary), medium = true).apply {
            tag = "add_search_label"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8f) }
    )

    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val queryEt = EditText(this).apply {
        hint = getString(R.string.book_search_query_hint)
        setSingleLine(true)
        inputType = InputType.TYPE_CLASS_TEXT
        imeOptions = EditorInfo.IME_ACTION_SEARCH
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
        setTextColor(col(R.color.text_primary))
        setHintTextColor(col(R.color.text_muted))
        background = rounded(col(R.color.card), 12f, 1f, col(R.color.card_stroke))
        setPadding(dp(12f), 0, dp(12f), 0)
        includeFontPadding = false
        tag = "add_search_query"
    }
    val searchBtn = pillButton(
        text = getString(R.string.btn_search),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "add_search_btn",
        heightDp = 46f,
        radiusDp = 12f,
        sizeSp = 13.5f,
        hPadDp = 14f,
    )
    row.addView(queryEt, LinearLayout.LayoutParams(0, dp(46f), 1f))
    row.addView(searchBtn, LinearLayout.LayoutParams(WRAP, dp(46f)).apply { marginStart = dp(6f) })
    box.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))

    val scopeChips = ScopeChipRow(this, "add_search_scope", SearchScope.ALL)
    box.addView(
        scopeChips.view,
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f) }
    )

    val status = styledText("", 12f, col(R.color.text_secondary)).apply {
        tag = "add_search_status"
        visibility = View.GONE
    }
    box.addView(
        status,
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f) }
    )

    fun startSearch() {
        val typed = queryEt.text?.toString()?.trim().orEmpty()
        val q = typed.ifEmpty { form.titleEt.text?.toString()?.trim().orEmpty() }
        if (q.isEmpty()) {
            status.text = getString(R.string.search_empty_query)
            status.visibility = View.VISIBLE
            return
        }
        status.text = ""
        status.visibility = View.GONE
        showBookCandidatesDialog(editor, form, q, null, scopeChips.scope)
    }

    searchBtn.setOnClickListener { startSearch() }
    queryEt.setOnEditorActionListener { _, actionId, _ ->
        if (actionId == EditorInfo.IME_ACTION_SEARCH) {
            startSearch()
            true
        } else false
    }
    return box
}

/**
 * 책 추가·수정 다이얼로그 안의 표지 편집 영역.
 * - 표지 미리보기, `표지 사진 찍기`, `앨범에서 선택`, `바코드(ISBN) 스캔`, `표지 사진으로 책 정보 찾기`, `표지 지우기`.
 * - 이 다이얼로그에서 새로 만든 표지 파일은 저장(commit) 전까지 취소(discard)하면 지운다.
 */
internal class CoverEditor(
    private val activity: MainActivity,
    private val prefix: String,
    initialCover: String,
) {
    val root: LinearLayout
    private val previewFrame: FrameLayout
    private val imageView: ImageView
    private val placeholder: TextView
    private val removeBtn: TextView
    private val searchBtn: TextView
    private val statusView: TextView

    private val initialPath: String = initialCover.trim()
    private var current: String = initialCover.trim()
    private val newFiles = ArrayList<String>()

    private fun dp(v: Float): Int = activity.dp(v)

    init {
        val ctx = activity
        root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            tag = "${prefix}_cover_section"
        }
        root.addView(
            ctx.styledText(ctx.getString(R.string.field_cover), 12.5f, ctx.col(R.color.text_secondary), medium = true),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) }
        )
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        previewFrame = FrameLayout(ctx).apply {
            background = ctx.rounded(ctx.col(R.color.fill), 10f, 1f, ctx.col(R.color.card_stroke))
            clipToOutline = true
            tag = "${prefix}_cover_preview"
        }
        placeholder = TextView(ctx).apply {
            text = "📖"
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(ctx.col(R.color.text_muted))
            includeFontPadding = false
            tag = "${prefix}_cover_placeholder"
        }
        previewFrame.addView(placeholder, FrameLayout.LayoutParams(MATCH, MATCH))
        imageView = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            contentDescription = ctx.getString(R.string.cover_photo_desc)
            tag = "${prefix}_cover_image"
        }
        previewFrame.addView(imageView, FrameLayout.LayoutParams(MATCH, MATCH))
        row.addView(previewFrame, LinearLayout.LayoutParams(dp(78f), dp(118f)))

        val btns = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        val cameraBtn = ctx.pillButton(
            text = ctx.getString(R.string.btn_cover_camera),
            textColor = ctx.col(R.color.brand_deep),
            bg = ctx.col(R.color.brand_soft),
            tag = "${prefix}_cover_camera",
            heightDp = 36f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 8f,
        )
        cameraBtn.setOnClickListener { ctx.startCoverCamera() }
        btns.addView(cameraBtn, LinearLayout.LayoutParams(MATCH, dp(36f)))

        val galleryBtn = ctx.pillButton(
            text = ctx.getString(R.string.btn_cover_gallery),
            textColor = ctx.col(R.color.text_primary),
            bg = ctx.col(R.color.fill),
            tag = "${prefix}_cover_gallery",
            heightDp = 36f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 8f,
        )
        galleryBtn.setOnClickListener { ctx.pickCoverFromGallery() }
        btns.addView(
            galleryBtn,
            LinearLayout.LayoutParams(MATCH, dp(36f)).apply { topMargin = dp(5f) }
        )

        val scanBtn = ctx.pillButton(
            text = ctx.getString(R.string.btn_scan_barcode),
            textColor = ctx.col(R.color.text_primary),
            bg = ctx.col(R.color.fill),
            tag = "${prefix}_scan_barcode",
            heightDp = 36f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 8f,
        )
        scanBtn.setOnClickListener { ctx.startBarcodeScan() }
        btns.addView(
            scanBtn,
            LinearLayout.LayoutParams(MATCH, dp(36f)).apply { topMargin = dp(5f) }
        )

        row.addView(
            btns,
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(10f) }
        )
        root.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))

        searchBtn = ctx.pillButton(
            text = ctx.getString(R.string.btn_cover_search),
            textColor = ctx.col(R.color.brand_deep),
            bg = ctx.col(R.color.brand_soft),
            tag = "${prefix}_cover_search",
            heightDp = 38f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 8f,
        )
        searchBtn.setOnClickListener { ctx.onCoverSearchButton(this) }
        root.addView(
            searchBtn,
            LinearLayout.LayoutParams(MATCH, dp(38f)).apply { topMargin = dp(8f) }
        )

        removeBtn = TextView(ctx).apply {
            text = ctx.getString(R.string.btn_cover_remove)
            gravity = Gravity.CENTER_VERTICAL
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(ctx.col(R.color.text_muted))
            includeFontPadding = false
            isClickable = true
            isFocusable = true
            tag = "${prefix}_cover_remove"
            setOnClickListener { setCover("") }
        }
        root.addView(
            removeBtn,
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(6f); leftMargin = dp(2f) }
        )

        statusView = ctx.styledText("", 12f, ctx.col(R.color.text_secondary)).apply {
            tag = "${prefix}_cover_status"
        }
        root.addView(
            statusView,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
        )
        refreshUi()
    }

    fun hasCover(): Boolean = current.isNotEmpty() && CoverStore.exists(activity, current)

    fun coverPath(): String = current

    /** 새 표지 파일 이름을 적용한다(빈 문자열이면 표지 지우기). 이전 임시 파일은 지운다. */
    fun setCover(name: String?) {
        val clean = name?.trim().orEmpty()
        if (clean == current) {
            refreshUi()
            return
        }
        val prev = current
        if (prev.isNotEmpty() && prev != initialPath) {
            CoverStore.delete(activity, prev)
            newFiles.remove(prev)
        }
        current = clean
        if (clean.isNotEmpty() && clean != initialPath && !newFiles.contains(clean)) {
            newFiles.add(clean)
        }
        refreshUi()
    }

    fun setStatus(text: String) {
        statusView.text = text
        statusView.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
    }

    fun loadBitmap(): Bitmap? = if (current.isEmpty()) null else CoverStore.load(activity, current)

    /** 저장 시 호출 — 바뀐 표지면 예전 파일을 지우고 새 파일을 확정한다. */
    fun commit() {
        if (initialPath.isNotEmpty() && initialPath != current) {
            CoverStore.delete(activity, initialPath)
        }
        newFiles.clear()
    }

    /** 저장하지 않고 닫을 때 호출 — 이 다이얼로그에서 만든 임시 표지 파일만 지운다. */
    fun discard() {
        for (f in newFiles) CoverStore.delete(activity, f)
        newFiles.clear()
    }

    internal fun refreshUi() {
        val exists = current.isNotEmpty() && CoverStore.exists(activity, current)
        val bmp = if (exists) CoverStore.load(activity, current, dp(76f), dp(106f)) else null
        if (bmp != null) {
            imageView.setImageBitmap(bmp)
            imageView.visibility = View.VISIBLE
            placeholder.visibility = View.GONE
        } else {
            imageView.setImageDrawable(null)
            imageView.visibility = View.GONE
            placeholder.visibility = View.VISIBLE
        }
        removeBtn.visibility = if (exists) View.VISIBLE else View.GONE
        searchBtn.visibility = if (exists) View.VISIBLE else View.GONE
        previewFrame.invalidate()
    }
}

// ───────────────────────── 카메라 · 앨범 · 바코드 진입 ─────────────────────────

internal fun MainActivity.startCoverCamera() {
    if (activeCoverEditor == null) return
    if (androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        launchCameraCapture()
    } else {
        requestCameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
    }
}

internal fun MainActivity.launchCameraCapture() {
    if (activeCoverEditor == null) return
    try {
        val dir = java.io.File(cacheDir, "camera").apply { mkdirs() }
        val file = java.io.File(dir, "capture_${System.currentTimeMillis()}.jpg")
        pendingCameraFile = file
        val uri = androidx.core.content.FileProvider.getUriForFile(
            this, "$packageName.fileprovider", file
        )
        takePictureLauncher.launch(uri)
    } catch (_: Throwable) {
        toast(getString(R.string.scan_camera_unavailable))
    }
}

internal fun MainActivity.onCameraPictureResult(ok: Boolean) {
    val act = this
    val file = pendingCameraFile
    pendingCameraFile = null
    val editor = activeCoverEditor
    if (!ok || file == null || editor == null) {
        try {
            file?.delete()
        } catch (_: Throwable) {
        }
        return
    }
    lookupScope.launch {
        val name = try {
            withContext(ioDispatcher) { CoverStore.saveFromFile(act, file) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        } finally {
            try {
                file.delete()
            } catch (_: Throwable) {
            }
        }
        if (name == null) {
            toast(getString(R.string.cover_save_failed))
        } else if (activeCoverEditor === editor) {
            editor.setCover(name)
            onCoverPhotoReady(editor)
        } else {
            CoverStore.delete(act, name)
        }
    }
}

internal fun MainActivity.pickCoverFromGallery() {
    if (activeCoverEditor == null) return
    try {
        pickImageLauncher.launch("image/*")
    } catch (_: Throwable) {
        toast(getString(R.string.cover_save_failed))
    }
}

internal fun MainActivity.onGalleryImagePicked(uri: Uri) {
    val act = this
    val editor = activeCoverEditor ?: return
    lookupScope.launch {
        val name = try {
            withContext(ioDispatcher) { CoverStore.saveFromUri(act, uri) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (name == null) {
            toast(getString(R.string.cover_save_failed))
        } else if (activeCoverEditor === editor) {
            editor.setCover(name)
            onCoverPhotoReady(editor)
        } else {
            CoverStore.delete(act, name)
        }
    }
}

internal fun MainActivity.showCameraPermissionDialog() {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.camera_permission_title)
        .setMessage(R.string.camera_permission_msg)
        .setPositiveButton(R.string.btn_open_settings) { _, _ -> openAppSettings() }
        .setNeutralButton(R.string.btn_cover_gallery) { _, _ -> pickCoverFromGallery() }
        .setNegativeButton(R.string.btn_cancel, null)
        .show()
}

internal fun MainActivity.openAppSettings() {
    try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: Throwable) {
        toast(getString(R.string.toast_open_failed))
    }
}

internal fun MainActivity.startBarcodeScan() {
    if (activeCoverEditor == null) return
    try {
        scanBarcodeLauncher.launch(Intent(this, BarcodeScanActivity::class.java))
    } catch (_: Throwable) {
        toast(getString(R.string.scan_camera_unavailable))
    }
}

// ───────────────────────── 표지 OCR → 책 정보 검색 ─────────────────────────

internal fun MainActivity.showProgressDialog(messageRes: Int): AlertDialog {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(24f), dp(20f), dp(24f), dp(20f))
        tag = "progress_content"
    }
    row.addView(
        ProgressBar(this).apply { isIndeterminate = true },
        LinearLayout.LayoutParams(dp(28f), dp(28f))
    )
    row.addView(
        styledText(getString(messageRes), 14.5f, col(R.color.text_primary)).apply {
            tag = "progress_text"
        },
        LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(14f) }
    )
    val dialog = MaterialAlertDialogBuilder(this).setView(row).setCancelable(false).create()
    dialog.show()
    return dialog
}

/** 표지 사진이 준비되면 OCR 로 글자를 읽고 온라인에서 책 정보를 찾는다. */
internal fun MainActivity.onCoverPhotoReady(editor: CoverEditor) {
    val form = activeForm ?: return
    val bitmap = editor.loadBitmap() ?: run {
        toast(getString(R.string.cover_save_failed))
        return
    }
    editor.setStatus(getString(R.string.cover_searching))
    runCoverOcrSearch(editor, form, bitmap)
}

internal fun MainActivity.onCoverSearchButton(editor: CoverEditor) {
    onCoverPhotoReady(editor)
}

private fun MainActivity.runCoverOcrSearch(editor: CoverEditor, form: BookFormFields, bitmap: Bitmap) {
    val engine = ocrEngineFactory()
    lookupScope.launch {
        val lines = try {
            withContext(ioDispatcher) { engine.recognize(bitmap) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }
        val query = try {
            OcrQueryExtractor.extract(lines)
        } catch (_: Throwable) {
            ""
        }
        if (query.isBlank()) {
            editor.setStatus("")
            toast(getString(R.string.cover_ocr_empty))
            showBookCandidatesDialog(editor, form, "", emptyList())
            return@launch
        }
        val results = try {
            withContext(ioDispatcher) { bookApiClient.search(query) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            editor.setStatus("")
            showSearchFailedDialog(editor, form, query)
            return@launch
        } catch (_: Throwable) {
            editor.setStatus("")
            showSearchFailedDialog(editor, form, query)
            return@launch
        }
        editor.setStatus("")
        showBookCandidatesDialog(editor, form, query, results)
    }
}

internal fun MainActivity.showSearchFailedDialog(editor: CoverEditor, form: BookFormFields, query: String) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.cover_search_title)
        .setMessage(R.string.search_failed)
        .setPositiveButton(R.string.btn_retry) { _, _ ->
            runQuerySearch(editor, form, query)
        }
        .setNegativeButton(R.string.btn_manual_input, null)
        .show()
}

private fun MainActivity.runQuerySearch(editor: CoverEditor, form: BookFormFields, query: String) {
    lookupScope.launch {
        try {
            val results = withContext(ioDispatcher) { bookApiClient.search(query) }
            showBookCandidatesDialog(editor, form, query, results)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            showSearchFailedDialog(editor, form, query)
        }
    }
}

/** 검색어 + 후보 목록 다이얼로그. 검색어·범위(전체/제목/저자)를 고쳐 다시 검색할 수 있다. */
internal fun MainActivity.showBookCandidatesDialog(
    editor: CoverEditor,
    form: BookFormFields,
    initialQuery: String,
    initialResults: List<BookInfo>?,
    initialScope: SearchScope = SearchScope.ALL,
) {
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22f), dp(12f), dp(22f), dp(8f))
        tag = "candidate_content"
    }
    val queryRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val queryEt = buildInputField(getString(R.string.cover_search_hint), "candidate_query", initial = initialQuery)
    queryEt.imeOptions = EditorInfo.IME_ACTION_SEARCH
    val searchBtn = pillButton(
        text = getString(R.string.btn_search),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "candidate_search_btn",
        heightDp = 46f,
        radiusDp = 12f,
        sizeSp = 13.5f,
        hPadDp = 12f,
    )
    queryRow.addView(queryEt, LinearLayout.LayoutParams(0, dp(46f), 1f))
    queryRow.addView(searchBtn, LinearLayout.LayoutParams(WRAP, dp(46f)).apply { marginStart = dp(6f) })
    col.addView(queryRow, LinearLayout.LayoutParams(MATCH, WRAP))

    var onScopeChanged: () -> Unit = {}
    val scopeChips = ScopeChipRow(this, "candidate_scope", initialScope) { onScopeChanged() }
    col.addView(
        scopeChips.view,
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f) }
    )

    val statusTv = styledText("", 12.5f, col(R.color.text_secondary)).apply {
        setLineSpacing(dp(2f).toFloat(), 1f)
        tag = "candidate_status"
    }
    col.addView(
        statusTv,
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f); bottomMargin = dp(4f) }
    )

    val list = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "candidate_list"
    }
    val scroll = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = false
    }
    scroll.addView(list, FrameLayout.LayoutParams(MATCH, WRAP))
    col.addView(scroll, LinearLayout.LayoutParams(MATCH, WRAP))

    val dialog = MaterialAlertDialogBuilder(this)
        .setTitle(R.string.cover_search_title)
        .setView(col)
        .setNegativeButton(R.string.btn_close, null)
        .create()

    fun render(results: List<BookInfo>?, failed: Boolean) {
        list.removeAllViews()
        if (failed) {
            statusTv.text = getString(R.string.search_failed)
            return
        }
        val items = results.orEmpty().let { list ->
            // 한글 검색어(표지 OCR 글자 포함)로 찾을 때는 로마자 표기 레코드를 후보에서 걸러 낸다.
            val koreanQuery = BookApi.containsHangul(queryEt.text?.toString().orEmpty()) ||
                BookApi.containsHangul(initialQuery)
            if (koreanQuery) list.filterNot { BookApi.isRomanizedKorean(it) } else list
        }
        if (items.isEmpty()) {
            statusTv.text = getString(R.string.search_no_results)
            return
        }
        statusTv.text = getString(R.string.search_results_count, items.size)
        for ((i, info) in items.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rippleBg(col(R.color.fill), 14f)
                setPadding(dp(10f), dp(9f), dp(10f), dp(9f))
                tag = "candidate_row_$i"
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    dialog.dismiss()
                    applyBookCandidate(editor, form, info)
                }
            }
            val thumbFrame = FrameLayout(this).apply {
                background = rounded(BookCovers.color(i), 8f)
                clipToOutline = true
            }
            val letter = TextView(this).apply {
                text = info.title.trim().firstOrNull()?.toString() ?: "📖"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setTextColor(col(R.color.white))
                typeface = boldTypeface()
                includeFontPadding = false
                tag = "candidate_thumb_letter_$i"
            }
            thumbFrame.addView(letter, FrameLayout.LayoutParams(MATCH, MATCH))
            val thumb = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                visibility = View.GONE
                tag = "candidate_thumb_$i"
            }
            thumbFrame.addView(thumb, FrameLayout.LayoutParams(MATCH, MATCH))
            row.addView(thumbFrame, LinearLayout.LayoutParams(dp(44f), dp(60f)))

            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(
                styledText(info.title, 14.5f, col(R.color.text_primary), bold = true).apply {
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    tag = "candidate_title_$i"
                }
            )
            val metaParts = ArrayList<String>()
            if (info.author.isNotBlank()) metaParts.add(info.author)
            if (info.publisher.isNotBlank()) metaParts.add(info.publisher)
            if (metaParts.isNotEmpty()) {
                texts.addView(
                    styledText(metaParts.joinToString(" · "), 12f, col(R.color.text_secondary)).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        tag = "candidate_meta_$i"
                    },
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
                )
            }
            if (info.totalPages > 0) {
                texts.addView(
                    styledText(getString(R.string.book_pages_short, info.totalPages), 11.5f, col(R.color.text_muted)).apply {
                        tag = "candidate_pages_$i"
                    },
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(2f) }
                )
            }
            if (info.language.isNotBlank()) {
                texts.addView(
                    styledText(info.language.uppercase(Locale.ROOT), 10.5f, col(R.color.brand_deep), bold = true).apply {
                        setPadding(dp(6f), dp(2f), dp(6f), dp(2f))
                        background = rounded(col(R.color.brand_soft), 6f)
                        tag = "candidate_lang_$i"
                    },
                    LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(4f) }
                )
            }
            row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(10f) })
            list.addView(
                row,
                LinearLayout.LayoutParams(MATCH, WRAP).apply { if (i > 0) topMargin = dp(6f) }
            )
            loadThumbnail(info.coverUrl, thumb, letter)
        }
    }

    fun runSearch(q: String, sc: SearchScope) {
        val query = q.trim()
        if (query.isEmpty()) {
            list.removeAllViews()
            statusTv.text = getString(R.string.search_empty_query)
            return
        }
        statusTv.text = getString(R.string.isbn_looking_up)
        list.removeAllViews()
        lookupScope.launch {
            try {
                val res = withContext(ioDispatcher) { bookApiClient.search(query, sc) }
                render(res, false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                render(null, true)
            }
        }
    }

    searchBtn.setOnClickListener { runSearch(queryEt.text?.toString().orEmpty(), scopeChips.scope) }
    queryEt.setOnEditorActionListener { _, actionId, _ ->
        if (actionId == EditorInfo.IME_ACTION_SEARCH) {
            runSearch(queryEt.text?.toString().orEmpty(), scopeChips.scope)
            true
        } else false
    }
    onScopeChanged = {
        val q = queryEt.text?.toString()?.trim().orEmpty()
        if (q.isNotEmpty()) runSearch(q, scopeChips.scope)
    }

    if (initialResults != null) render(initialResults, false)
    dialog.show()
    if (initialResults == null) runSearch(initialQuery, scopeChips.scope)
}

private fun MainActivity.loadThumbnail(url: String, imageView: ImageView, letter: TextView?) {
    if (url.isBlank()) return
    lookupScope.launch {
        val bmp = try {
            withContext(ioDispatcher) {
                val bytes = imageFetcher.get(url)
                if (bytes == null || bytes.isEmpty()) null
                else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (bmp != null && bmp.width > 0 && bmp.height > 0) {
            imageView.setImageBitmap(bmp)
            imageView.visibility = View.VISIBLE
            letter?.visibility = View.GONE
        }
    }
}

internal fun MainActivity.applyBookCandidate(editor: CoverEditor, form: BookFormFields, info: BookInfo) {
    if (BookApi.isRomanizedKorean(info)) {
        // 로마자 표기 한국 도서로는 입력칸을 덮어쓰지 않고 한글 정보를 다시 찾도록 안내한다.
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.cover_search_title)
            .setMessage(R.string.isbn_korean_not_found)
            .setPositiveButton(R.string.btn_ok, null)
            .show()
        return
    }
    form.applyInfo(info)
    toast(getString(R.string.toast_book_info_applied))
    if (info.coverUrl.isBlank()) return
    if (editor.hasCover()) {
        showCoverChoiceDialog(editor, info)
    } else {
        downloadOfficialCover(editor, info)
    }
}

internal fun MainActivity.showCoverChoiceDialog(editor: CoverEditor, info: BookInfo) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.cover_choice_title)
        .setMessage(R.string.cover_choice_msg)
        .setPositiveButton(R.string.btn_use_official_cover) { _, _ -> downloadOfficialCover(editor, info) }
        .setNegativeButton(R.string.btn_keep_my_photo, null)
        .show()
}

internal fun MainActivity.downloadOfficialCover(editor: CoverEditor, info: BookInfo) {
    val act = this
    val url = info.coverUrl.trim()
    if (url.isEmpty()) return
    lookupScope.launch {
        val name = try {
            withContext(ioDispatcher) {
                val bytes = imageFetcher.get(url)
                if (bytes == null || bytes.isEmpty()) null else CoverStore.saveFromBytes(act, bytes)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (name != null) {
            editor.setCover(name)
        } else {
            toast(getString(R.string.cover_download_failed))
        }
    }
}

// ───────────────────────── 바코드(ISBN) → 책 정보 ─────────────────────────

internal fun MainActivity.onIsbnScanned(raw: String) {
    val act = this
    val isbn = IsbnUtils.toIsbn13(raw)
    if (isbn == null) {
        toast(getString(R.string.scan_invalid_isbn))
        return
    }
    val form = activeForm ?: return
    val editor = activeCoverEditor ?: return
    form.isbnEt.setText(isbn)
    val progress = showProgressDialog(R.string.isbn_looking_up)
    lookupScope.launch {
        try {
            val info = withContext(ioDispatcher) { bookApiClient.lookupByIsbn(isbn) }
            progress.dismiss()
            if (info == null) {
                MaterialAlertDialogBuilder(act)
                    .setTitle(R.string.cover_search_title)
                    .setMessage(if (IsbnUtils.isKoreanIsbn(isbn)) R.string.isbn_korean_not_found else R.string.isbn_not_found)
                    .setPositiveButton(R.string.btn_ok, null)
                    .setNeutralButton(R.string.btn_search_title_author) { _, _ ->
                        val q = form.titleEt.text?.toString()?.trim().orEmpty()
                        showBookCandidatesDialog(editor, form, q, null, SearchScope.ALL)
                    }
                    .setNegativeButton(R.string.btn_manual_input, null)
                    .show()
            } else {
                form.applyInfo(info)
                if (info.coverUrl.isNotBlank()) downloadOfficialCover(editor, info)
                toast(getString(R.string.toast_book_info_applied))
                if (BookApi.isForeignEdition(info)) showForeignEditionDialog(editor, form, info)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            progress.dismiss()
            MaterialAlertDialogBuilder(act)
                .setTitle(R.string.cover_search_title)
                .setMessage(R.string.search_failed)
                .setPositiveButton(R.string.btn_retry) { _, _ -> onIsbnScanned(isbn) }
                .setNegativeButton(R.string.btn_manual_input, null)
                .show()
        }
    }
}

/**
 * ISBN 으로 찾은 책이 외국어 판본뿐일 때 — 적용한 정보는 그대로 두고,
 * 제목·저자로 한국어판을 바로 다시 찾아볼 수 있게 후보 검색으로 연결한다.
 */
internal fun MainActivity.showForeignEditionDialog(editor: CoverEditor, form: BookFormFields, info: BookInfo) {
    val lang = info.language.uppercase(Locale.ROOT)
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.scan_foreign_title)
        .setMessage(getString(R.string.scan_foreign_msg, lang))
        .setPositiveButton(R.string.btn_search_korean_edition) { _, _ ->
            showBookCandidatesDialog(editor, form, info.title, null, SearchScope.TITLE)
        }
        .setNegativeButton(R.string.btn_use_this_info, null)
        .show()
}

/** 테스트·미리보기에서 쓰는 결과 코드 상수 재노출. */
internal const val RESULT_OK_CODE = Activity.RESULT_OK
