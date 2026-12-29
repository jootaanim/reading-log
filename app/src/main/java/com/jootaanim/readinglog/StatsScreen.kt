package com.jootaanim.readinglog

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

internal fun MainActivity.buildStatsScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "stats_scroll"
    }
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20f), dp(4f), dp(20f), dp(18f))
        tag = "stats_screen"
    }
    scroll.addView(column, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))

    val (year, month) = todayYearMonth()
    val books = try { db.listBooks(null, "") } catch (_: Throwable) { emptyList() }
    val sessions = try { db.listAllSessions() } catch (_: Throwable) { emptyList() }

    val isMonth = statsPeriod == PERIOD_MONTH
    val summary = if (isMonth) ReadingStats.summaryForMonth(books, sessions, year, month)
    else ReadingStats.summaryForYear(books, sessions, year)

    // ── 기간 토글: 월별 / 연별
    val periodRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = rounded(col(R.color.fill), 14f)
        setPadding(dp(3f), dp(3f), dp(3f), dp(3f))
        tag = "stats_period_toggle"
    }
    for ((value, labelRes, tag) in listOf(
        Triple(PERIOD_MONTH, R.string.stats_period_month, "stats_period_month"),
        Triple(PERIOD_YEAR, R.string.stats_period_year, "stats_period_year"),
    )) {
        val selected = statsPeriod == value
        val tv = pillButton(
            text = getString(labelRes),
            textColor = if (selected) col(R.color.text_primary) else col(R.color.text_secondary),
            bg = col(if (selected) R.color.card else R.color.fill),
            tag = tag,
            heightDp = 36f,
            radiusDp = 11f,
            sizeSp = 13.5f,
            hPadDp = 8f,
        )
        tv.setOnClickListener {
            statsPeriod = value
            render()
        }
        periodRow.addView(tv, LinearLayout.LayoutParams(0, dp(36f), 1f))
    }
    column.addView(periodRow, LinearLayout.LayoutParams(MATCH, dp(42f)))

    // ── 요약 카드: 완독 권수 · 총 페이지 · 독서 시간
    val summaryCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(16f), dp(14f), dp(16f), dp(12f))
        tag = "stats_summary_card"
    }
    summaryCard.addView(
        styledText(
            getString(if (isMonth) R.string.stats_summary_month else R.string.stats_summary_year),
            12.5f, col(R.color.text_secondary), medium = true
        ).apply { tag = "stats_period_label" }
    )
    summaryCard.addView(
        statRow(getString(R.string.stats_metric_books), getString(R.string.stats_books_unit, summary.books), "stats_books"),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6f) }
    )
    summaryCard.addView(dividerView(), LinearLayout.LayoutParams(MATCH, dp(1f)))
    summaryCard.addView(
        statRow(getString(R.string.stats_metric_pages), getString(R.string.stats_pages_unit, summary.pages), "stats_pages"),
        LinearLayout.LayoutParams(MATCH, WRAP)
    )
    summaryCard.addView(dividerView(), LinearLayout.LayoutParams(MATCH, dp(1f)))
    summaryCard.addView(
        statRow(getString(R.string.stats_metric_time), durationLabel(summary.seconds), "stats_time"),
        LinearLayout.LayoutParams(MATCH, WRAP)
    )
    column.addView(summaryCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })

    // ── 지표 선택: 완독 권수 / 총 페이지 / 독서 시간
    val metricRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        tag = "stats_metric_toggle"
    }
    for ((i, entry) in listOf(
        Triple(ReadingStats.METRIC_BOOKS, R.string.stats_metric_books, "stats_metric_books"),
        Triple(ReadingStats.METRIC_PAGES, R.string.stats_metric_pages, "stats_metric_pages"),
        Triple(ReadingStats.METRIC_TIME, R.string.stats_metric_time, "stats_metric_time"),
    ).withIndex()) {
        val (value, labelRes, tag) = entry
        val selected = statsMetric == value
        val tv = pillButton(
            text = getString(labelRes),
            textColor = col(if (selected) R.color.white else R.color.text_secondary),
            bg = col(if (selected) R.color.brand else R.color.card),
            strokeColor = if (selected) 0 else col(R.color.card_stroke),
            tag = tag,
            heightDp = 34f,
            radiusDp = 12f,
            sizeSp = 12.5f,
            hPadDp = 6f,
        )
        tv.setOnClickListener {
            statsMetric = value
            render()
        }
        metricRow.addView(
            tv,
            LinearLayout.LayoutParams(0, dp(34f), 1f).apply { if (i > 0) marginStart = dp(6f) }
        )
    }
    column.addView(metricRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })

    // ── 막대 그래프 카드
    val chartCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        setPadding(dp(16f), dp(14f), dp(16f), dp(10f))
        tag = "stats_chart_card"
    }
    val metricLabel = getString(
        when (statsMetric) {
            ReadingStats.METRIC_PAGES -> R.string.stats_metric_pages
            ReadingStats.METRIC_TIME -> R.string.stats_metric_time
            else -> R.string.stats_metric_books
        }
    )
    val buckets = if (isMonth) ReadingStats.monthlyBuckets(books, sessions, statsMetric, year, month, 6)
    else ReadingStats.yearlyBuckets(books, sessions, statsMetric, year, 5)
    val periodCaption = getString(if (isMonth) R.string.stats_chart_month else R.string.stats_chart_year)
    chartCard.addView(
        styledText("$periodCaption · $metricLabel", 13f, col(R.color.text_secondary), medium = true).apply {
            tag = "stats_chart_title"
        }
    )
    val chart = BarChartView(this).apply {
        tag = "stats_chart"
        setData(buckets, statsMetric)
    }
    chartCard.addView(chart, LinearLayout.LayoutParams(MATCH, dp(168f)).apply { topMargin = dp(6f) })
    column.addView(chartCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })

    // 데이터가 하나도 없을 때 안내
    val totalValue = buckets.sumOf { it.value }
    if (totalValue == 0L) {
        column.addView(
            styledText(getString(R.string.stats_empty_hint), 12.5f, col(R.color.text_muted)).apply {
                setLineSpacing(dp(3f).toFloat(), 1f)
                tag = "stats_empty_hint"
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f); leftMargin = dp(4f); rightMargin = dp(4f) }
        )
    }
    return scroll
}

private fun MainActivity.statRow(label: String, value: String, valueTag: String): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(7f), 0, dp(7f))
    }
    row.addView(
        styledText(label, 13.5f, col(R.color.text_secondary), medium = true),
        LinearLayout.LayoutParams(0, WRAP, 1f)
    )
    row.addView(
        styledText(value, 16.5f, col(R.color.text_primary), bold = true).apply {
            tag = valueTag
        },
        LinearLayout.LayoutParams(WRAP, WRAP)
    )
    return row
}

/** 월별·연별 막대 그래프 — 값에 비례한 둥근 막대와 값/라벨을 그린다. */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var buckets: List<ReadingStats.Bucket> = emptyList()
    private var metric: String = ReadingStats.METRIC_BOOKS

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        barPaint.color = androidx.core.content.ContextCompat.getColor(context, R.color.brand)
        trackPaint.color = androidx.core.content.ContextCompat.getColor(context, R.color.fill)
        valuePaint.color = androidx.core.content.ContextCompat.getColor(context, R.color.text_secondary)
        valuePaint.textAlign = Paint.Align.CENTER
        labelPaint.color = androidx.core.content.ContextCompat.getColor(context, R.color.text_muted)
        labelPaint.textAlign = Paint.Align.CENTER
        val density = resources.displayMetrics.density
        valuePaint.textSize = 10.5f * resources.displayMetrics.scaledDensity
        valuePaint.isFakeBoldText = true
        labelPaint.textSize = 11f * resources.displayMetrics.scaledDensity
        barPaint.alpha = 255
        trackPaint.alpha = 255
        // 접근성용 설명은 setData 에서 설정한다.
    }

    fun setData(
        buckets: List<ReadingStats.Bucket>,
        metric: String,
    ) {
        this.buckets = buckets
        this.metric = metric
        contentDescription = buckets.joinToString(", ") { "${it.label}: ${ReadingStats.bucketValueText(metric, it.value)}" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (buckets.isEmpty()) return
        val density = resources.displayMetrics.density
        val padH = 6f * density
        val padTop = 20f * density
        val padBottom = 22f * density
        val w = width.toFloat() - padH * 2
        val h = height.toFloat() - padTop - padBottom
        if (w <= 0 || h <= 0) return

        val n = buckets.size
        val slot = w / n
        val barW = minOf(slot * 0.46f, 34f * density)
        val maxValue = maxOf(1L, buckets.maxOfOrNull { it.value } ?: 1L)
        val radius = 7f * density

        for (i in 0 until n) {
            val b = buckets[i]
            val cx = padH + slot * i + slot / 2f
            val left = cx - barW / 2f
            val right = cx + barW / 2f
            val bottom = padTop + h
            val trackTop = padTop
            // 트랙(배경 막대)
            canvas.drawRoundRect(RectF(left, trackTop, right, bottom), radius, radius, trackPaint)
            // 값 막대
            val ratio = (b.value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
            if (b.value > 0L) {
                val barH = maxOf(6f * density, h * ratio)
                barPaint.color = androidx.core.content.ContextCompat.getColor(
                    context, if (b.current) R.color.brand else R.color.brand_track
                )
                canvas.drawRoundRect(RectF(left, bottom - barH, right, bottom), radius, radius, barPaint)
            }
            // 값 라벨
            val valueText = ReadingStats.bucketValueText(metric, b.value)
            canvas.drawText(valueText, cx, bottom - maxOf(6f * density, h * ratio) - 5f * density, valuePaint)
            // 축 라벨
            canvas.drawText(b.label, cx, height.toFloat() - 6f * density, labelPaint)
        }
    }

    /** 테스트·접근성용 — 현재 버킷 값 목록. */
    internal fun bucketValues(): List<Long> = buckets.map { it.value }
}
