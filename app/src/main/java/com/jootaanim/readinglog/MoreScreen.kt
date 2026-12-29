package com.jootaanim.readinglog

import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

const val OPERATOR_NAME = "psdus"
const val CONTACT_EMAIL = "psdus0331@gmail.com"

internal fun MainActivity.buildMoreScreen(): View {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        tag = "more_scroll"
    }
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20f), dp(4f), dp(20f), dp(18f))
        tag = "more_screen"
    }
    scroll.addView(column, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))

    // ── 광고 제거 (인앱 결제) — 개인용 무광고 빌드(billing_enabled=false)에는 나오지 않는다.
    if (billingEnabled()) {
        column.addView(sectionTitle(R.string.remove_ads_title))
        column.addView(buildRemoveAdsCard())
    }

    // ── 백업 · 복원 (CSV / JSON, 무료)
    column.addView(sectionTitle(R.string.settings_section_backup))
    val backupCard = sectionCard("backup_card")
    backupCard.addView(
        actionRow(
            title = getString(R.string.backup_csv_export),
            desc = getString(R.string.backup_csv_export_desc),
            rowTag = "row_csv_export",
        ) { openCsvExport() }
    )
    backupCard.addView(divider())
    backupCard.addView(
        actionRow(
            title = getString(R.string.backup_json_export),
            desc = getString(R.string.backup_json_export_desc),
            rowTag = "row_json_export",
        ) { openJsonExport() }
    )
    backupCard.addView(divider())
    backupCard.addView(
        actionRow(
            title = getString(R.string.backup_csv_import),
            desc = getString(R.string.backup_csv_import_desc),
            rowTag = "row_csv_import",
        ) { openCsvImport() }
    )
    backupCard.addView(divider())
    backupCard.addView(
        actionRow(
            title = getString(R.string.backup_json_import),
            desc = getString(R.string.backup_json_import_desc),
            rowTag = "row_json_import",
        ) { openJsonImport() }
    )
    column.addView(backupCard)

    // ── 화면: 언어 · 테마
    column.addView(sectionTitle(R.string.settings_section_display))
    val displayCard = sectionCard("display_card")
    displayCard.addView(
        valueRow(
            title = getString(R.string.settings_language),
            value = currentLanguageLabel(),
            tag = "row_language",
            valueTag = "row_language_value",
        ) { showLanguageDialog() }
    )
    displayCard.addView(divider())
    val themeLabel = when (settings.theme) {
        SettingsStore.THEME_LIGHT -> getString(R.string.theme_light)
        SettingsStore.THEME_DARK -> getString(R.string.theme_dark)
        else -> getString(R.string.theme_system)
    }
    displayCard.addView(
        valueRow(
            title = getString(R.string.settings_theme),
            value = themeLabel,
            tag = "row_theme",
            valueTag = "row_theme_value",
        ) { showThemeDialog() }
    )
    column.addView(displayCard)

    // ── 안내: 문의하기 · 개인정보처리방침 · 버전
    column.addView(sectionTitle(R.string.settings_section_about))
    val aboutCard = sectionCard("about_card")
    aboutCard.addView(
        valueRow(
            title = getString(R.string.settings_contact),
            value = OPERATOR_NAME,
            tag = "row_contact",
            valueTag = "row_contact_value",
        ) { showContactDialog() }
    )
    aboutCard.addView(divider())
    aboutCard.addView(
        valueRow(
            title = getString(R.string.settings_privacy),
            value = "",
            tag = "row_privacy",
            valueTag = "row_privacy_value",
        ) { openPrivacyPolicy() }
    )
    aboutCard.addView(divider())
    aboutCard.addView(
        valueRow(
            title = getString(R.string.settings_version),
            value = getString(R.string.app_version_label),
            tag = "row_version",
            valueTag = "row_version_value",
            clickable = false,
        ) { }
    )
    column.addView(aboutCard)

    // ── 고지 문구
    column.addView(
        styledText(getString(R.string.settings_local_only), 12.5f, col(R.color.text_secondary)).apply {
            setLineSpacing(dp(3f).toFloat(), 1f)
            tag = "notice_local_only"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14f); leftMargin = dp(4f); rightMargin = dp(4f) }
    )
    column.addView(
        styledText(getString(R.string.settings_admob_notice), 12.5f, col(R.color.text_muted)).apply {
            setLineSpacing(dp(3f).toFloat(), 1f)
            tag = "notice_admob"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f); leftMargin = dp(4f); rightMargin = dp(4f) }
    )
    return scroll
}

private fun MainActivity.sectionTitle(res: Int): TextView =
    styledText(getString(res), 13f, col(R.color.text_secondary), bold = true).apply {
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
            topMargin = dp(14f)
            bottomMargin = dp(8f)
            leftMargin = dp(4f)
        }
    }

// ───────────────────────── 광고 제거 (인앱 결제) ─────────────────────────

private fun MainActivity.buildRemoveAdsCard(): View {
    val card = sectionCard("remove_ads_card").apply {
        setPadding(dp(16f), dp(16f), dp(16f), dp(16f))
    }
    removeAdsCard = card

    val badge = styledText(getString(R.string.remove_ads_done_badge), 12.5f, col(R.color.brand_deep), bold = true).apply {
        gravity = Gravity.CENTER
        includeFontPadding = false
        setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
        background = rounded(col(R.color.brand_soft), 14f)
        visibility = View.GONE
        tag = "remove_ads_badge"
    }
    card.addView(badge, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10f) })
    removeAdsBadge = badge

    val sub = styledText(getString(R.string.remove_ads_sub), 13f, col(R.color.text_secondary)).apply {
        setLineSpacing(dp(3f).toFloat(), 1f)
        tag = "remove_ads_sub"
    }
    card.addView(sub, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(14f) })
    removeAdsSub = sub

    val priceBtn = pillButton(
        text = getString(R.string.remove_ads_button, AdFreeStore.DEFAULT_PRICE),
        textColor = col(R.color.white),
        bg = col(R.color.brand),
        tag = "remove_ads_price_btn",
        heightDp = 52f,
        radiusDp = 16f,
        sizeSp = 15f,
        hPadDp = 14f,
    )
    priceBtn.setOnClickListener { onRemoveAdsBuyClick() }
    card.addView(priceBtn, LinearLayout.LayoutParams(MATCH, dp(52f)))
    removeAdsPriceBtn = priceBtn

    val restoreBtn = pillButton(
        text = getString(R.string.remove_ads_restore),
        textColor = col(R.color.text_primary),
        bg = col(R.color.fill),
        tag = "remove_ads_restore_btn",
        heightDp = 52f,
        radiusDp = 16f,
        sizeSp = 14.5f,
        hPadDp = 14f,
    )
    restoreBtn.setOnClickListener { onRemoveAdsRestoreClick() }
    card.addView(restoreBtn, LinearLayout.LayoutParams(MATCH, dp(52f)).apply { topMargin = dp(8f) })
    removeAdsRestoreBtn = restoreBtn

    val note = styledText(getString(R.string.remove_ads_play_note), 12f, col(R.color.text_muted)).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        tag = "remove_ads_play_note"
    }
    card.addView(note, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })
    removeAdsPlayNote = note

    val status = styledText("", 12.5f, col(R.color.brand), bold = true).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        visibility = View.GONE
        tag = "remove_ads_status"
    }
    card.addView(status, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8f) })
    removeAdsStatus = status

    renderRemoveAdsCard()
    return card
}

private fun MainActivity.sectionCard(tag: String): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground(22f)
        this.tag = tag
    }

private fun MainActivity.divider(): View = View(this).apply {
    setBackgroundColor(col(R.color.divider))
    layoutParams = LinearLayout.LayoutParams(MATCH, dp(1f)).apply {
        leftMargin = dp(16f)
        rightMargin = dp(16f)
    }
}

private fun MainActivity.valueRow(
    title: String,
    value: String,
    tag: String,
    valueTag: String,
    clickable: Boolean = true,
    onClick: () -> Unit,
): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16f), dp(15f), dp(16f), dp(15f))
        this.tag = tag
        if (clickable) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }
    row.addView(
        styledText(title, 15.5f, col(R.color.text_primary), medium = true).apply {
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
    )
    row.addView(
        styledText(value, 14f, col(R.color.text_secondary)).apply {
            this.tag = valueTag
        }
    )
    if (clickable) {
        row.addView(
            styledText("›", 19f, col(R.color.text_faint), bold = true),
            LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6f) }
        )
    }
    return row
}

private fun MainActivity.actionRow(
    title: String,
    desc: String,
    rowTag: String,
    onClick: () -> Unit,
): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16f), dp(13f), dp(14f), dp(13f))
        this.tag = rowTag
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }
    val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    texts.addView(
        styledText(title, 15.5f, col(R.color.text_primary), medium = true).apply {
            tag = rowTag + "_title"
        }
    )
    texts.addView(
        styledText(desc, 12.5f, col(R.color.text_secondary)).apply {
            setLineSpacing(dp(2f).toFloat(), 1f)
            tag = rowTag + "_desc"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
    )
    row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
    row.addView(
        styledText("›", 19f, col(R.color.text_faint), bold = true),
        LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8f) }
    )
    return row
}

/** 헤더 ⓘ · 더보기에서 여는 문의하기 · 앱 정보 내용. */
internal fun MainActivity.buildContactDialogView(): View {
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24f), dp(20f), dp(24f), dp(4f))
        tag = "contact_content"
    }
    column.addView(styledText(getString(R.string.contact_title), 19f, col(R.color.text_primary), bold = true))
    column.addView(
        styledText(
            getString(R.string.app_name) + " · " + getString(R.string.app_version_label),
            13f, col(R.color.text_secondary)
        ),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4f) }
    )

    column.addView(
        styledText(getString(R.string.contact_operator), 12f, col(R.color.text_muted), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16f) }
    )
    column.addView(
        styledText(OPERATOR_NAME, 16f, col(R.color.text_primary), bold = true).apply {
            tag = "contact_operator"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
    )

    column.addView(
        styledText(getString(R.string.contact_email), 12f, col(R.color.text_muted), medium = true),
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12f) }
    )
    column.addView(
        styledText(CONTACT_EMAIL, 16f, col(R.color.text_primary), bold = true).apply {
            tag = "contact_email"
        },
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3f) }
    )

    val btnRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    val mailBtn = TextView(this).apply {
        text = getString(R.string.contact_mail)
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setTextColor(col(R.color.brand_deep))
        typeface = boldTypeface()
        includeFontPadding = false
        isClickable = true
        isFocusable = true
        background = rippleBg(col(R.color.brand_soft), 12f)
        tag = "contact_mail"
        setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + CONTACT_EMAIL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (_: Throwable) {
                toast(getString(R.string.toast_open_failed))
            }
        }
    }
    val copyBtn = TextView(this).apply {
        text = getString(R.string.contact_copy_email)
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setTextColor(col(R.color.text_secondary))
        typeface = boldTypeface()
        includeFontPadding = false
        isClickable = true
        isFocusable = true
        background = rippleBg(col(R.color.fill), 12f)
        tag = "contact_copy"
        setOnClickListener { copyToClipboard(CONTACT_EMAIL, R.string.contact_email_copied) }
    }
    btnRow.addView(mailBtn, LinearLayout.LayoutParams(0, dp(40f), 1f))
    btnRow.addView(copyBtn, LinearLayout.LayoutParams(0, dp(40f), 1f).apply { marginStart = dp(8f) })
    column.addView(btnRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10f) })

    val d = View(this).apply {
        setBackgroundColor(col(R.color.divider))
    }
    column.addView(d, LinearLayout.LayoutParams(MATCH, dp(1f)).apply { topMargin = dp(14f) })

    column.addView(linkRow(getString(R.string.contact_page), "contact_page") { openContactPage() })
    column.addView(linkRow(getString(R.string.privacy_policy), "contact_privacy") { openPrivacyPolicy() })
    return column
}

private fun MainActivity.linkRow(label: String, tag: String, onClick: () -> Unit): TextView =
    TextView(this).apply {
        text = label
        gravity = Gravity.CENTER_VERTICAL
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(col(R.color.brand_deep))
        typeface = boldTypeface()
        includeFontPadding = false
        isClickable = true
        isFocusable = true
        background = rippleBg(0x00000000, 12f)
        setPadding(dp(4f), dp(13f), dp(4f), dp(13f))
        this.tag = tag
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
    }
