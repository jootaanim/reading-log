package com.jootaanim.readinglog

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

internal fun MainActivity.buildTimerScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "timer_scroll"
    }
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20f), dp(4f), dp(20f), dp(18f))
        tag = "timer_screen"
    }
    scroll.addView(column, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))

    // ── 오늘 읽은 시간 요약 카드
    val todayCard = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = cardBackground(22f)
        setPadding(dp(18f), dp(16f), dp(18f), dp(16f))
        tag = "timer_today_card"
    }
    val todayTexts = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
    }
    todayTexts.addView(
        styledText(getString(R.string.timer_today), 13f, col(R.color.text_secondary), medium = true)
    )
    val todayValue = styledText(
        durationLabel(todaySecondsIncludingTimer()),
        21f, col(R.color.brand), bold = true
    ).apply { tag = "timer_today" }
    todayTexts.addView(todayValue, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) })
    todayCard.addView(todayTexts)
    todayCard.addView(
        styledText("⏱", 26f, col(R.color.text_secondary)).apply { gravity = Gravity.CENTER }
    )
    column.addView(todayCard, LinearLayout.LayoutParams(MATCH, WRAP))
    timerTodayView = todayValue

    // ── 타이머 카드
    val timerCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(18f), dp(16f), dp(18f), dp(18f))
        tag = "timer_card"
    }
    timerCard.addView(
        styledText(getString(R.string.timer_select_book), 12.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP)
    )
    val bookRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rippleBg(col(R.color.fill), 14f)
        setPadding(dp(14f), dp(11f), dp(14f), dp(11f))
        isClickable = true
        isFocusable = true
        tag = "timer_book_row"
        setOnClickListener { showTimerBookPicker() }
    }
    val bookName = styledText(currentTimerBookLabel(), 15f, col(R.color.text_primary), bold = true).apply {
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        tag = "timer_book_name"
    }
    bookRow.addView(bookName, LinearLayout.LayoutParams(0, WRAP, 1f))
    bookRow.addView(
        styledText("▾", 16f, col(R.color.text_muted), bold = true),
        LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8f) }
    )
    timerCard.addView(bookRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) })
    timerBookNameView = bookName

    val clock = styledText(Readings.clock(timerAccumulated), 46f, col(R.color.text_primary), bold = true).apply {
        gravity = Gravity.CENTER
        tag = "timer_clock"
    }
    timerCard.addView(clock, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(22f) })
    timerClockView = clock

    val status = styledText("", 13f, col(R.color.text_secondary)).apply {
        gravity = Gravity.CENTER
        tag = "timer_status"
    }
    timerCard.addView(status, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f); bottomMargin = dp(16f) })
    timerStatusView = status

    val buttonsRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    val toggleBtn = pillButton(
        text = getString(R.string.timer_start),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "timer_toggle",
        heightDp = 52f,
        radiusDp = 16f,
        sizeSp = 15.5f,
        hPadDp = 12f,
    )
    toggleBtn.setOnClickListener {
        if (timerRunning) pauseTimer() else startTimer()
        updateTimerViews()
    }
    val stopBtn = pillButton(
        text = getString(R.string.timer_stop),
        textColor = col(R.color.text_primary),
        bg = col(R.color.fill),
        tag = "timer_stop",
        heightDp = 52f,
        radiusDp = 16f,
        sizeSp = 14.5f,
        hPadDp = 12f,
    )
    stopBtn.setOnClickListener { stopAndSaveTimer() }
    buttonsRow.addView(toggleBtn, LinearLayout.LayoutParams(0, dp(52f), 1f))
    buttonsRow.addView(
        stopBtn,
        LinearLayout.LayoutParams(0, dp(52f), 1f).apply { marginStart = dp(8f) }
    )
    timerCard.addView(buttonsRow, LinearLayout.LayoutParams(MATCH, dp(52f)))
    timerToggleBtn = toggleBtn
    timerStopBtn = stopBtn

    column.addView(timerCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f) })

    // ── 최근 독서 기록
    column.addView(
        styledText(getString(R.string.timer_recent), 13f, col(R.color.text_secondary), bold = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(18f); bottomMargin = dp(8f); leftMargin = dp(4f) }
    )
    val sessionsCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(16f), dp(6f), dp(16f), dp(6f))
        tag = "timer_sessions"
    }
    val sessions = try {
        db.listSessions(5)
    } catch (_: Throwable) {
        emptyList()
    }
    if (sessions.isEmpty()) {
        sessionsCard.addView(
            styledText(getString(R.string.timer_no_sessions), 13.5f, col(R.color.text_muted)).apply {
                tag = "timer_no_sessions"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); bottomMargin = dp(12f) }
        )
    } else {
        for ((i, s) in sessions.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(11f), 0, dp(11f))
                tag = "session_row_$i"
            }
            val bookTitle = try {
                if (s.bookId > 0) db.getBook(s.bookId)?.title else null
            } catch (_: Throwable) {
                null
            } ?: getString(R.string.timer_session_unknown_book)
            row.addView(
                styledText(bookTitle, 14.5f, col(R.color.text_primary), medium = true).apply {
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            row.addView(
                styledText(durationLabel(s.seconds) + " · " + s.dateKey.substring(5).replace("-", "."), 12.5f, col(R.color.text_secondary)),
                LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8f) }
            )
            sessionsCard.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
            if (i < sessions.lastIndex) {
                sessionsCard.addView(dividerView(), LinearLayout.LayoutParams(MATCH, dp(1f)))
            }
        }
    }
    column.addView(sessionsCard, LinearLayout.LayoutParams(MATCH, WRAP))

    updateTimerViews()
    return scroll
}

internal fun MainActivity.dividerView(): View = View(this).apply {
    setBackgroundColor(col(R.color.divider))
}

private fun MainActivity.showTimerBookPicker() {
    val books = try {
        db.listBooks(null, "")
    } catch (_: Throwable) {
        emptyList()
    }
    val labels = ArrayList<String>()
    val ids = ArrayList<Long>()
    labels.add(getString(R.string.timer_no_book))
    ids.add(0L)
    // 읽는 중인 책을 먼저, 나머지는 뒤에
    val ordered = books.sortedBy { when (it.status) { BookStatus.READING -> 0; BookStatus.WISH -> 1; else -> 2 } }
    for (b in ordered) {
        labels.add(if (b.author.isNotBlank()) "${b.title} · ${b.author}" else b.title)
        ids.add(b.id)
    }
    val checked = ids.indexOf(timerBookId).let { if (it < 0) 0 else it }
    val dialog: AlertDialog = MaterialAlertDialogBuilder(this)
        .setTitle(R.string.timer_select_book)
        .setSingleChoiceItems(labels.toTypedArray(), checked) { d, which ->
            timerBookId = ids[which]
            d.dismiss()
            updateTimerViews()
        }
        .setNegativeButton(R.string.btn_cancel, null)
        .create()
    dialog.show()
}
