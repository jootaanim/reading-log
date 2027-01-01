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
/** 앱 공유 시 함께 보내는 Google Play 링크. */
const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.jootaanim.readinglog"
/** 개발자가 만든 다른 앱을 모아 둔 안내 페이지. */
const val DEVELOPER_APPS_URL = "https://jootaanim.github.io/"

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

    // ── 도서 검색 API 인증키(선택) — 입력한 인증키는 기기에만 저장
    column.addView(sectionTitle(R.string.settings_section_book_search))
    val searchKeyCard = sectionCard("search_key_card")
    val keyConfigured = settings.nlCertKey.isNotBlank()
    searchKeyCard.addView(
        valueRow(
            title = getString(R.string.settings_nl_key),
            value = getString(if (keyConfigured) R.string.settings_nl_key_set else R.string.settings_nl_key_unset),
            tag = "row_nl_key",
            valueTag = "row_nl_key_value",
        ) { showNlKeyDialog() }
    )
    column.addView(searchKeyCard)

    // ── 공유 · 개발자의 다른 앱
    column.addView(sectionTitle(R.string.settings_section_share))
    val shareCard = sectionCard("share_card")
    shareCard.addView(
        actionRow(
            title = getString(R.string.settings_share_app),
            desc = getString(R.string.settings_share_app_desc),
            rowTag = "row_share_app",
        ) { shareApp() }
    )
    shareCard.addView(divider())
    shareCard.addView(
        actionRow(
            title = getString(R.string.settings_more_apps),
            desc = getString(R.string.settings_more_apps_desc),
            rowTag = "row_developer_apps",
        ) { openDeveloperApps() }
    )
    column.addView(shareCard)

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

/** 국립중앙도서관 ISBN 서지정보 OpenAPI 인증키 입력·저장(기기 SharedPreferences에만 저장). */
internal fun MainActivity.showNlKeyDialog() {
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22f), dp(12f), dp(22f), dp(6f))
        tag = "nl_key_dialog_content"
    }
    column.addView(
        styledText(getString(R.string.settings_nl_key_desc), 12.5f, col(R.color.text_secondary)).apply {
            setLineSpacing(dp(2f).toFloat(), 1f)
        }
    )
    val input = buildInputField(
        hint = getString(R.string.settings_nl_key_hint),
        tag = "nl_key_input",
        initial = settings.nlCertKeySaved,
    )
    input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
    column.addView(input, LinearLayout.LayoutParams(MATCH, dp(46f)).apply { topMargin = dp(10f) })
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings_nl_key_dialog_title)
        .setView(column)
        .setPositiveButton(R.string.btn_save) { _, _ ->
            settings.nlCertKeySaved = input.text?.toString().orEmpty()
            toast(getString(R.string.toast_nl_key_saved))
            render()
        }
        .setNeutralButton(R.string.settings_nl_key_clear) { _, _ ->
            settings.nlCertKeySaved = ""
            toast(getString(R.string.toast_nl_key_cleared))
            render()
        }
        .setNegativeButton(R.string.btn_cancel, null)
        .show()
}

/** 앱 공유하기 — 시스템 공유 시트(ACTION_SEND, text/plain)로 앱 이름·소개·Play 링크를 보낸다. */
internal fun MainActivity.shareApp() {
    try {
        val appName = getString(R.string.app_name)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, appName)
            putExtra(
                Intent.EXTRA_TEXT,
                getString(R.string.share_app_text, appName, PLAY_STORE_URL),
            )
        }
        startActivity(Intent.createChooser(send, getString(R.string.settings_share_app)))
    } catch (_: android.content.ActivityNotFoundException) {
        toast(getString(R.string.toast_open_failed))
    } catch (_: Throwable) {
        toast(getString(R.string.toast_open_failed))
    }
}

/** 개발자의 다른 앱 보기 — 개발자 앱 목록 페이지를 외부 브라우저(ACTION_VIEW)로 연다. */
internal fun MainActivity.openDeveloperApps() {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_APPS_URL))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        toast(getString(R.string.toast_cant_open_browser))
    } catch (_: Throwable) {
        toast(getString(R.string.toast_cant_open_browser))
    }
}

private fun MainActivity.sectionTitle(res: Int): TextView =
    styledText(getString(res), 13f, col(R.color.text_secondary), bold = true).apply {
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
            topMargin = dp(14f)
            bottomMargin = dp(8f)
            leftMargin = dp(4f)
        }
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
