package com.jootaanim.readinglog

import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

internal var bookListContainer: LinearLayout? = null

/** 서재 카드·상세 헤더의 표지 — 표지 사진이 있으면 사진, 없으면 첫 글자 색상 표지. */
internal fun MainActivity.buildBookCoverView(book: Book, wDp: Float, hDp: Float, tagName: String): View {
    val frame = FrameLayout(this).apply {
        background = rounded(BookCovers.color(book.coverColor), 10f)
        clipToOutline = true
        this.tag = tagName
    }
    val bmp = if (book.coverPath.isNotBlank()) {
        CoverStore.load(this, book.coverPath, dp(wDp), dp(hDp))
    } else null
    val letter = TextView(this).apply {
        text = book.title.trim().firstOrNull()?.toString() ?: "📖"
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(col(R.color.white))
        typeface = boldTypeface()
        includeFontPadding = false
        background = rounded(BookCovers.color(book.coverColor), 10f)
        visibility = if (bmp != null) View.GONE else View.VISIBLE
        this.tag = tagName + "_letter"
    }
    frame.addView(letter, FrameLayout.LayoutParams(MATCH, MATCH))
    if (bmp != null) {
        val photo = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(bmp)
            contentDescription = getString(R.string.cover_photo_desc)
            this.tag = tagName + "_photo"
        }
        frame.addView(photo, FrameLayout.LayoutParams(MATCH, MATCH))
    }
    return frame
}

internal fun MainActivity.buildShelfScreen(): View {
    val outer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "shelf_screen"
    }

    // ── 상태 필터 칩: 읽는 중 / 완독 / 읽고 싶은
    val chipsRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(dp(20f), dp(4f), dp(20f), dp(6f))
        tag = "shelf_filters"
    }
    data class FilterChip(val status: String, val labelRes: Int, val tag: String)
    val chips = listOf(
        FilterChip(BookStatus.READING, R.string.filter_reading, "filter_reading"),
        FilterChip(BookStatus.DONE, R.string.filter_done, "filter_done"),
        FilterChip(BookStatus.WISH, R.string.filter_wish, "filter_wish"),
    )
    for ((i, chip) in chips.withIndex()) {
        val count = try {
            db.countByStatus(chip.status)
        } catch (_: Throwable) {
            0
        }
        val selected = shelfFilter == chip.status
        val label = getString(chip.labelRes) + " " + count
        val tv = pillButton(
            text = label,
            textColor = col(if (selected) R.color.white else R.color.text_secondary),
            bg = col(if (selected) R.color.brand else R.color.card),
            strokeColor = if (selected) 0 else col(R.color.card_stroke),
            tag = chip.tag,
            heightDp = 40f,
            radiusDp = 14f,
            sizeSp = 13.5f,
            hPadDp = 8f,
        )
        tv.setOnClickListener {
            shelfFilter = chip.status
            render()
        }
        chipsRow.addView(
            tv,
            LinearLayout.LayoutParams(0, dp(40f), 1f).apply {
                if (i > 0) marginStart = dp(8f)
            }
        )
    }
    outer.addView(chipsRow, LinearLayout.LayoutParams(MATCH, WRAP))

    // ── 검색 + 책 추가
    val searchRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(20f), dp(4f), dp(20f), dp(8f))
    }
    val search = EditText(this).apply {
        hint = getString(R.string.shelf_search_hint)
        setSingleLine(true)
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
        setTextColor(col(R.color.text_primary))
        setHintTextColor(col(R.color.text_muted))
        background = rounded(col(R.color.card), 14f, 1f, col(R.color.card_stroke))
        setPadding(dp(14f), 0, dp(14f), 0)
        includeFontPadding = false
        tag = "shelf_search"
        setText(shelfQuery)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                shelfQuery = s?.toString() ?: ""
                refreshBookList()
            }
        })
    }
    searchRow.addView(search, LinearLayout.LayoutParams(0, dp(44f), 1f))

    val addBtn = pillButton(
        text = getString(R.string.btn_add_book),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "add_book_btn",
        heightDp = 44f,
        radiusDp = 14f,
        sizeSp = 14f,
        hPadDp = 14f,
    )
    addBtn.setOnClickListener { showAddBookDialog() }
    searchRow.addView(addBtn, LinearLayout.LayoutParams(WRAP, dp(44f)).apply { marginStart = dp(8f) })
    outer.addView(searchRow, LinearLayout.LayoutParams(MATCH, WRAP))

    // ── 책 목록
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "shelf_scroll"
    }
    val list = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20f), dp(2f), dp(20f), dp(18f))
        tag = "book_list"
    }
    bookListContainer = list
    scroll.addView(list, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))
    outer.addView(scroll, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

    refreshBookList()
    return outer
}

internal fun MainActivity.refreshBookList() {
    val container = bookListContainer ?: return
    container.removeAllViews()
    val books = try {
        db.listBooks(shelfFilter, shelfQuery)
    } catch (_: Throwable) {
        emptyList()
    }
    if (books.isEmpty()) {
        container.addView(buildShelfEmptyState())
        return
    }
    for ((i, book) in books.withIndex()) {
        container.addView(
            buildBookCard(book),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { if (i > 0) topMargin = dp(10f) }
        )
    }
}

private fun MainActivity.buildShelfEmptyState(): View {
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(16f), dp(64f), dp(16f), dp(24f))
        tag = "shelf_empty"
    }
    val searching = shelfQuery.trim().isNotEmpty()
    col.addView(
        styledText(if (searching) "🔍" else "📚", 40f, col(R.color.text_secondary)).apply {
            gravity = Gravity.CENTER
        }
    )
    col.addView(
        styledText(
            getString(if (searching) R.string.shelf_empty_search else R.string.shelf_empty_title),
            17f, col(R.color.text_primary), bold = true
        ).apply {
            gravity = Gravity.CENTER
            tag = "shelf_empty_title"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f) }
    )
    if (!searching) {
        col.addView(
            styledText(getString(R.string.shelf_empty_sub), 13.5f, col(R.color.text_secondary)).apply {
                gravity = Gravity.CENTER
                tag = "shelf_empty_sub"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
        )
    }
    return col
}

private fun MainActivity.buildBookCard(book: Book): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rippleBg(col(R.color.card), 20f, strokeWidthDp = 1f, strokeColor = col(R.color.card_stroke))
        setPadding(dp(14f), dp(14f), dp(14f), dp(14f))
        tag = "book_card_${book.id}"
        isClickable = true
        isFocusable = true
        setOnClickListener { showBookDetailDialog(book.id) }
    }

    val cover = buildBookCoverView(book, 50f, 70f, "book_cover_${book.id}")
    card.addView(cover, LinearLayout.LayoutParams(dp(50f), dp(70f)))

    val texts = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    texts.addView(
        styledText(book.title, 15.5f, col(R.color.text_primary), bold = true).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            tag = "book_title_${book.id}"
        }
    )
    if (book.author.isNotBlank()) {
        texts.addView(
            styledText(book.author, 12.5f, col(R.color.text_secondary)).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                tag = "book_author_${book.id}"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(2f) }
        )
    }

    when (book.status) {
        BookStatus.DONE -> {
            val meta = buildString {
                if (book.rating > 0) append("★ ").append(book.rating).append(" · ")
                if (book.finishedAt > 0) append(getString(R.string.book_done_date, Readings.formatDate(book.finishedAt)))
                else append(getString(R.string.filter_done))
                if (book.totalPages > 0) append(" · ").append(getString(R.string.book_pages_short, book.totalPages))
            }
            texts.addView(
                styledText(meta, 12.5f, col(R.color.mint_deep), medium = true).apply {
                    tag = "book_meta_${book.id}"
                },
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
            )
        }
        BookStatus.WISH -> {
            texts.addView(
                styledText(getString(R.string.book_wish_label), 12.5f, col(R.color.amber_deep), medium = true).apply {
                    tag = "book_meta_${book.id}"
                },
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
            )
        }
        else -> {
            if (book.totalPages > 0) {
                val bar = ProgressBar(
                    this, null, android.R.attr.progressBarStyleHorizontal
                ).apply {
                    max = 100
                    progress = book.progressPercent
                    progressTintList = ColorStateList.valueOf(col(R.color.brand))
                    progressBackgroundTintList = ColorStateList.valueOf(col(R.color.brand_track))
                    tag = "book_bar_${book.id}"
                }
                texts.addView(
                    bar,
                    LinearLayout.LayoutParams(MATCH, dp(8f)).apply { topMargin = dp(8f) }
                )
                texts.addView(
                    styledText(
                        getString(R.string.book_pages_progress, book.currentPage, book.totalPages, book.progressPercent),
                        12.5f, col(R.color.text_secondary)
                    ).apply { tag = "book_meta_${book.id}" },
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
                )
            } else {
                texts.addView(
                    styledText(getString(R.string.book_reading_label), 12.5f, col(R.color.brand_deep), medium = true).apply {
                        tag = "book_meta_${book.id}"
                    },
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
                )
            }
        }
    }

    if (book.memo.isNotBlank()) {
        texts.addView(
            styledText("“" + book.memo + "”", 12f, col(R.color.text_muted)).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                tag = "book_memo_${book.id}"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
        )
    }
    card.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(14f) })

    if (book.status == BookStatus.READING) {
        val doneBtn = pillButton(
            text = getString(R.string.btn_mark_done),
            textColor = col(R.color.mint_deep),
            bg = col(R.color.mint_soft),
            tag = "book_done_${book.id}",
            heightDp = 36f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 10f,
        )
        doneBtn.setOnClickListener { markBookDone(book.id) }
        card.addView(doneBtn, LinearLayout.LayoutParams(WRAP, dp(36f)).apply { marginStart = dp(8f) })
    }
    return card
}

/** 1탭 완독 기록 — 버튼 한 번으로 완독으로 옮기고 완독 날짜를 남긴다. */
internal fun MainActivity.markBookDone(bookId: Long) {
    try {
        val updated = db.markDone(bookId)
        if (updated != null) {
            toast(getString(R.string.toast_book_done))
            render()
        }
    } catch (_: Throwable) {
        toast(getString(R.string.backup_failed))
    }
}

// ───────────────────────── 책 추가 다이얼로그 ─────────────────────────

private fun MainActivity.statusLabel(status: String): String = when (status) {
    BookStatus.DONE -> getString(R.string.filter_done)
    BookStatus.WISH -> getString(R.string.filter_wish)
    else -> getString(R.string.filter_reading)
}

private fun MainActivity.buildStatusChips(
    initial: String,
    tagPrefix: String,
    onChanged: (String) -> Unit,
): Pair<View, Array<TextView>> {
    var current = initial
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    val order = listOf(BookStatus.WISH, BookStatus.READING, BookStatus.DONE)
    val buttons = arrayOfNulls<TextView>(order.size)
    fun refresh() {
        for (i in order.indices) {
            val selected = order[i] == current
            buttons[i]?.apply {
                setTextColor(col(if (selected) R.color.white else R.color.text_secondary))
                background = rippleBg(col(if (selected) R.color.brand else R.color.fill), 12f)
            }
        }
    }
    for ((i, status) in order.withIndex()) {
        val tv = pillButton(
            text = statusLabel(status),
            textColor = col(R.color.text_secondary),
            bg = col(R.color.fill),
            tag = tagPrefix + "_" + status,
            heightDp = 38f,
            radiusDp = 12f,
            sizeSp = 13f,
            hPadDp = 8f,
        )
        tv.setOnClickListener {
            current = status
            refresh()
            onChanged(status)
        }
        buttons[i] = tv
        row.addView(
            tv,
            LinearLayout.LayoutParams(0, dp(38f), 1f).apply {
                if (i > 0) marginStart = dp(6f)
            }
        )
    }
    refresh()
    return row to buttons.requireNoNulls()
}

private fun MainActivity.buildStarRow(
    initial: Int,
    tagPrefix: String,
    onChanged: (Int) -> Unit,
): Pair<View, TextView> {
    var rating = initial.coerceIn(0, 5)
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val label = styledText("", 13f, col(R.color.text_secondary)).apply {
        tag = tagPrefix + "_rating_label"
    }
    val stars = ArrayList<TextView>()
    fun refresh() {
        for (i in stars.indices) {
            stars[i].setTextColor(col(if (i + 1 <= rating) R.color.star_on else R.color.star_off))
        }
        label.text = if (rating == 0) getString(R.string.field_rating_none) else "★ $rating"
    }
    for (i in 1..5) {
        val star = TextView(this).apply {
            text = "★"
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 26f)
            includeFontPadding = false
            isClickable = true
            isFocusable = true
            tag = tagPrefix + "_star_$i"
            setPadding(dp(4f), 0, dp(4f), 0)
            setOnClickListener {
                rating = if (rating == i) 0 else i
                refresh()
                onChanged(rating)
            }
        }
        stars.add(star)
        row.addView(star, LinearLayout.LayoutParams(WRAP, dp(38f)))
    }
    row.addView(label, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8f) })
    refresh()
    return row to label
}

private fun MainActivity.labeledField(labelRes: Int, edit: EditText): View {
    val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    col.addView(
        styledText(getString(labelRes), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(5f) }
    )
    col.addView(edit, LinearLayout.LayoutParams(MATCH, dp(46f)))
    return col
}

internal fun MainActivity.buildInputField(
    hint: String,
    tag: String,
    number: Boolean = false,
    initial: String = "",
): EditText = EditText(this).apply {
    this.hint = hint
    if (number) inputType = android.text.InputType.TYPE_CLASS_NUMBER else inputType = android.text.InputType.TYPE_CLASS_TEXT
    setSingleLine(true)
    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14.5f)
    setTextColor(col(R.color.text_primary))
    setHintTextColor(col(R.color.text_muted))
    background = rounded(col(R.color.fill), 12f)
    setPadding(dp(12f), 0, dp(12f), 0)
    includeFontPadding = false
    if (initial.isNotEmpty()) setText(initial)
    this.tag = tag
}

internal fun MainActivity.showAddBookDialog() {
    var status = BookStatus.READING
    var rating = 0
    var color = 0

    val scroll = ScrollView(this).apply { isFillVerticalScrollbarEnabledCompat() }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22f), dp(14f), dp(22f), dp(10f))
        tag = "add_content"
    }

    // ── 표지 사진(촬영·앨범·바코드 스캔·표지로 검색)
    val editor = CoverEditor(this, "add", "")

    // 입력칸을 먼저 만들어 두고, 표지 영역 아래에 '제목·저자로 책 찾기' 검색 영역을 놓는다.
    val titleEt = buildInputField(getString(R.string.field_title_hint), "add_title")
    val authorEt = buildInputField(getString(R.string.field_author_hint), "add_author")
    val publisherEt = buildInputField(getString(R.string.field_publisher_hint), "add_publisher")
    val isbnEt = buildInputField(getString(R.string.field_isbn_hint), "add_isbn")
    val totalEt = buildInputField(getString(R.string.field_total_pages_hint), "add_total_pages", number = true)
    val currentEt = buildInputField(getString(R.string.field_current_page_hint), "add_current_page", number = true)
    val form = BookFormFields(titleEt, authorEt, publisherEt, totalEt, currentEt, isbnEt)

    col.addView(editor.root, matchWrap())
    // ── 온라인 책 검색(제목·저자) → 후보 선택 시 입력칸·공식 표지 자동 채움
    col.addView(buildOnlineSearchSection(editor, form), matchWrap().apply { topMargin = dp(12f) })

    col.addView(labeledField(R.string.field_title, titleEt), matchWrap().apply { topMargin = dp(12f) })
    col.addView(labeledField(R.string.field_author, authorEt), matchWrap().apply { topMargin = dp(10f) })
    col.addView(labeledField(R.string.field_publisher, publisherEt), matchWrap().apply { topMargin = dp(10f) })
    col.addView(labeledField(R.string.field_isbn, isbnEt), matchWrap().apply { topMargin = dp(10f) })

    val pagesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    pagesRow.addView(labeledField(R.string.field_total_pages, totalEt), LinearLayout.LayoutParams(0, WRAP, 1f))
    pagesRow.addView(
        labeledField(R.string.field_current_page, currentEt),
        LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(10f) }
    )
    col.addView(pagesRow, matchWrap().apply { topMargin = dp(10f) })

    col.addView(
        styledText(getString(R.string.field_status), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(5f) }
    )
    val statusRow = buildStatusChips(BookStatus.READING, "add_status") { status = it }
    col.addView(statusRow.first, matchWrap())

    col.addView(
        styledText(getString(R.string.field_rating), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(2f) }
    )
    val starRow = buildStarRow(0, "add") { rating = it }
    col.addView(starRow.first, matchWrap())

    col.addView(
        styledText(getString(R.string.field_cover_color), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f); bottomMargin = dp(6f) }
    )
    val swatchRow = buildColorSwatches(0) { color = it }
    col.addView(swatchRow, matchWrap())

    val memoEt = buildInputField(getString(R.string.field_memo_hint), "add_memo")
    col.addView(labeledField(R.string.field_memo, memoEt), matchWrap().apply { topMargin = dp(12f) })

    scroll.addView(col, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))
    val dialog = MaterialAlertDialogBuilder(this)
        .setTitle(R.string.dialog_add_title)
        .setView(scroll)
        .setPositiveButton(R.string.btn_save, null)
        .setNegativeButton(R.string.btn_cancel, null)
        .create()
    dialog.setOnShowListener {
        activeForm = form
        activeCoverEditor = editor
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = titleEt.text.toString().trim()
            if (title.isEmpty()) {
                toast(getString(R.string.toast_title_required))
                return@setOnClickListener
            }
            val total = totalEt.text.toString().trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
            var current = currentEt.text.toString().trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
            if (total > 0) current = current.coerceAtMost(total)
            val book = Book(
                title = title,
                author = authorEt.text.toString().trim(),
                totalPages = total,
                currentPage = current,
                status = status,
                rating = rating,
                coverColor = color,
                memo = memoEt.text.toString().trim(),
                publisher = publisherEt.text.toString().trim(),
                isbn = isbnEt.text.toString().trim(),
                description = form.description.trim(),
                coverPath = editor.coverPath(),
            )
            try {
                db.insertBook(book)
            } catch (_: Throwable) {
                toast(getString(R.string.backup_failed))
                return@setOnClickListener
            }
            editor.commit()
            dialog.dismiss()
            toast(getString(R.string.toast_book_added))
            shelfFilter = status
            render()
        }
    }
    dialog.setOnDismissListener {
        if (activeCoverEditor === editor) {
            editor.discard()
            activeCoverEditor = null
            activeForm = null
        }
    }
    dialog.show()
}

private fun MainActivity.buildColorSwatches(initial: Int, onChanged: (Int) -> Unit): View {
    var selected = initial
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val swatches = ArrayList<View>()
    fun refresh() {
        for ((i, v) in swatches.withIndex()) {
            v.background = circleDrawable(
                BookCovers.color(i),
                if (i == selected) 3f else 0f,
                col(if (i == selected) R.color.text_primary else R.color.card),
            )
        }
    }
    for (i in BookCovers.COLORS.indices) {
        val v = View(this).apply {
            isClickable = true
            isFocusable = true
            tag = "add_color_$i"
            setOnClickListener {
                selected = i
                refresh()
                onChanged(i)
            }
        }
        swatches.add(v)
        row.addView(
            v,
            LinearLayout.LayoutParams(dp(32f), dp(32f)).apply {
                if (i > 0) marginStart = dp(8f)
            }
        )
    }
    refresh()
    return row
}

private fun matchWrap(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(MATCH, WRAP)

/** ScrollView 내용이 길 때 다이얼로그 안에서 스크롤되도록 하는 가벼운 설정(가독성용). */
private fun ScrollView.isFillVerticalScrollbarEnabledCompat() {
    isVerticalScrollBarEnabled = false
    clipToPadding = false
}

// ───────────────────────── 책 상세 다이얼로그 ─────────────────────────

internal fun MainActivity.showBookDetailDialog(bookId: Long) {
    val activity = this
    val book = try {
        db.getBook(bookId)
    } catch (_: Throwable) {
        null
    } ?: return

    var status = book.status
    var rating = book.rating

    val scroll = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = false
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22f), dp(14f), dp(22f), dp(10f))
        tag = "detail_content"
    }

    // 헤더: 표지 편집(사진 찍기·앨범·바코드 스캔) + 제목/저자
    val editor = CoverEditor(this, "detail", book.coverPath)
    col.addView(editor.root, matchWrap())

    val headerTexts = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f) }
    }
    headerTexts.addView(
        styledText(book.title, 17f, col(R.color.text_primary), bold = true).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            tag = "detail_header_title"
        }
    )
    if (book.author.isNotBlank()) {
        headerTexts.addView(
            styledText(book.author, 13f, col(R.color.text_secondary)),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
        )
    }
    col.addView(headerTexts, matchWrap())

    val titleEt = buildInputField(getString(R.string.field_title_hint), "detail_title", initial = book.title)
    col.addView(labeledField(R.string.field_title, titleEt), matchWrap().apply { topMargin = dp(12f) })

    val authorEt = buildInputField(getString(R.string.field_author_hint), "detail_author", initial = book.author)
    col.addView(labeledField(R.string.field_author, authorEt), matchWrap().apply { topMargin = dp(10f) })

    val publisherEt = buildInputField(getString(R.string.field_publisher_hint), "detail_publisher", initial = book.publisher)
    col.addView(labeledField(R.string.field_publisher, publisherEt), matchWrap().apply { topMargin = dp(10f) })

    val isbnEt = buildInputField(getString(R.string.field_isbn_hint), "detail_isbn", initial = book.isbn)
    col.addView(labeledField(R.string.field_isbn, isbnEt), matchWrap().apply { topMargin = dp(10f) })

    val pagesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val totalEt = buildInputField(
        getString(R.string.field_total_pages_hint), "detail_total_pages", number = true,
        initial = if (book.totalPages > 0) book.totalPages.toString() else ""
    )
    val currentEt = buildInputField(
        getString(R.string.field_current_page_hint), "detail_current_page", number = true,
        initial = if (book.currentPage > 0) book.currentPage.toString() else ""
    )
    pagesRow.addView(labeledField(R.string.field_total_pages, totalEt), LinearLayout.LayoutParams(0, WRAP, 1f))
    pagesRow.addView(
        labeledField(R.string.field_current_page, currentEt),
        LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(10f) }
    )
    col.addView(pagesRow, matchWrap().apply { topMargin = dp(10f) })

    val form = BookFormFields(titleEt, authorEt, publisherEt, totalEt, currentEt, isbnEt, book.description)
    val descriptionView = styledText("", 13f, col(R.color.text_secondary)).apply {
        setLineSpacing(dp(3f).toFloat(), 1f)
        tag = "detail_description"
    }
    fun refreshDescription() {
        val text = form.description.trim()
        descriptionView.text = text
        descriptionView.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
    }
    refreshDescription()
    col.addView(
        styledText(getString(R.string.field_description), 12.5f, col(R.color.text_secondary), medium = true).apply {
            tag = "detail_description_label"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(5f) }
    )
    col.addView(descriptionView, matchWrap())

    col.addView(
        styledText(getString(R.string.field_status), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(5f) }
    )
    val statusRow = buildStatusChips(book.status, "detail_status") { status = it }
    col.addView(statusRow.first, matchWrap())

    col.addView(
        styledText(getString(R.string.field_rating), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(2f) }
    )
    val starRow = buildStarRow(book.rating, "detail") { rating = it }
    col.addView(starRow.first, matchWrap())

    val memoEt = buildInputField(getString(R.string.field_memo_hint), "detail_memo", initial = book.memo)
    col.addView(labeledField(R.string.field_memo, memoEt), matchWrap().apply { topMargin = dp(12f) })

    // ── 메모·인용구
    col.addView(
        styledText(getString(R.string.field_notes), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14f); bottomMargin = dp(5f) }
    )
    val notesContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "detail_notes"
    }
    col.addView(notesContainer, matchWrap())

    val noteRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val noteInput = buildInputField(getString(R.string.field_note_hint), "detail_note_input")
    val notePage = buildInputField(getString(R.string.p_field_hint), "detail_note_page", number = true)
    val addNoteBtn = pillButton(
        text = getString(R.string.btn_add_note),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "detail_add_note",
        heightDp = 44f,
        radiusDp = 12f,
        sizeSp = 13.5f,
        hPadDp = 12f,
    )
    noteRow.addView(noteInput, LinearLayout.LayoutParams(0, dp(44f), 1f))
    noteRow.addView(notePage, LinearLayout.LayoutParams(dp(58f), dp(44f)).apply { marginStart = dp(6f) })
    noteRow.addView(addNoteBtn, LinearLayout.LayoutParams(WRAP, dp(44f)).apply { marginStart = dp(6f) })
    col.addView(noteRow, matchWrap().apply { topMargin = dp(4f) })

    fun refreshNotes() {
        notesContainer.removeAllViews()
        val notes = try {
            db.listNotes(bookId)
        } catch (_: Throwable) {
            emptyList()
        }
        if (notes.isEmpty()) {
            notesContainer.addView(
                styledText(getString(R.string.notes_empty), 13f, col(R.color.text_muted)).apply {
                    tag = "detail_notes_empty"
                },
                matchWrap().apply { topMargin = dp(4f); bottomMargin = dp(4f) }
            )
            return
        }
        for ((i, n) in notes.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(col(R.color.fill), 12f)
                setPadding(dp(12f), dp(9f), dp(8f), dp(9f))
                tag = "note_row_${n.id}"
            }
            val noteText = buildString {
                append("“").append(n.text).append("”")
                if (n.page > 0) append(" · p.").append(n.page)
            }
            row.addView(
                styledText(noteText, 13.5f, col(R.color.text_primary)).apply {
                    setLineSpacing(dp(2f).toFloat(), 1f)
                },
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            val del = TextView(this).apply {
                text = "✕"
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(col(R.color.text_muted))
                includeFontPadding = false
                isClickable = true
                isFocusable = true
                contentDescription = getString(R.string.btn_delete)
                tag = "note_del_${n.id}"
                setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
                setOnClickListener {
                    db.deleteNote(n.id)
                    refreshNotes()
                    toast(getString(R.string.toast_note_deleted))
                }
            }
            row.addView(del, LinearLayout.LayoutParams(WRAP, WRAP))
            notesContainer.addView(
                row,
                LinearLayout.LayoutParams(MATCH, WRAP).apply { if (i > 0) topMargin = dp(6f) }
            )
        }
    }
    refreshNotes()

    addNoteBtn.setOnClickListener {
        val text = noteInput.text.toString().trim()
        if (text.isEmpty()) {
            toast(getString(R.string.toast_note_empty))
            return@setOnClickListener
        }
        val page = notePage.text.toString().trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        try {
            db.addNote(bookId, text, page)
        } catch (_: Throwable) {
            toast(getString(R.string.backup_failed))
            return@setOnClickListener
        }
        noteInput.setText("")
        notePage.setText("")
        refreshNotes()
        toast(getString(R.string.toast_note_added))
    }

    scroll.addView(col, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))
    val dialog = MaterialAlertDialogBuilder(this)
        .setView(scroll)
        .setPositiveButton(R.string.btn_save, null)
        .setNegativeButton(R.string.btn_close, null)
        .setNeutralButton(R.string.btn_delete, null)
        .create()
    dialog.setOnShowListener {
        activeForm = form
        activeCoverEditor = editor
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = titleEt.text.toString().trim()
            if (title.isEmpty()) {
                toast(getString(R.string.toast_title_required))
                return@setOnClickListener
            }
            val total = totalEt.text.toString().trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
            var current = currentEt.text.toString().trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
            if (total > 0) current = current.coerceAtMost(total)
            val updated = book.copy(
                title = title,
                author = authorEt.text.toString().trim(),
                totalPages = total,
                currentPage = current,
                status = status,
                rating = rating,
                memo = memoEt.text.toString().trim(),
                publisher = publisherEt.text.toString().trim(),
                isbn = isbnEt.text.toString().trim(),
                description = form.description.trim(),
                coverPath = editor.coverPath(),
            )
            try {
                db.updateBook(updated)
            } catch (_: Throwable) {
                toast(getString(R.string.backup_failed))
                return@setOnClickListener
            }
            editor.commit()
            dialog.dismiss()
            toast(getString(R.string.toast_book_updated))
            render()
        }
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.dialog_delete_book_title)
                .setMessage(R.string.dialog_delete_book_msg)
                .setPositiveButton(R.string.btn_delete) { _, _ ->
                    val coverToDelete = editor.coverPath()
                    try {
                        db.deleteBook(bookId)
                    } catch (_: Throwable) {
                    }
                    if (coverToDelete.isNotBlank()) CoverStore.delete(activity, coverToDelete)
                    editor.commit()
                    dialog.dismiss()
                    toast(getString(R.string.toast_book_deleted))
                    render()
                }
                .setNegativeButton(R.string.btn_cancel, null)
                .show()
        }
    }
    dialog.setOnDismissListener {
        if (activeCoverEditor === editor) {
            editor.discard()
            activeCoverEditor = null
            activeForm = null
        }
    }
    dialog.show()
}
