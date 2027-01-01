package com.jootaanim.readinglog

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 책 뒤표지의 ISBN 바코드를 실시간으로 읽는 화면.
 *
 * - CameraX Preview + ImageAnalysis, ML Kit Barcode Scanning(EAN-13 · EAN-8 · CODE-128).
 * - ISBN 이 인식되면 즉시 [EXTRA_ISBN] 결과(ISBN-13)를 돌려주고 닫힌다.
 * - 카메라 권한이 없거나 카메라를 열 수 없어도 ISBN 숫자를 직접 입력해 진행할 수 있다.
 */
class BarcodeScanActivity : AppCompatActivity() {

    private var scanner: BarcodeScanner? = null
    private var analysisExecutor: ExecutorService? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var finished = false

    private lateinit var previewView: PreviewView
    private lateinit var hintView: TextView
    private lateinit var manualInput: EditText
    private var lastScanAt = 0L

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else showCameraUnavailable()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildContent())
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onDestroy() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Throwable) {
        }
        try {
            scanner?.close()
        } catch (_: Throwable) {
        }
        analysisExecutor?.shutdown()
        analysisExecutor = null
        super.onDestroy()
    }

    private fun buildContent(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#101012"))
            tag = "scan_root"
        }

        // 상단 바: 닫기 + 제목
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16f), dp(14f), dp(16f), dp(10f))
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Color.WHITE)
            includeFontPadding = false
            isClickable = true
            isFocusable = true
            contentDescription = getString(R.string.btn_close)
            tag = "scan_close"
            background = rippleBg(0x33FFFFFF, 18f, Color.argb(60, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(dp(36f), dp(36f))
            setOnClickListener { finish() }
        }
        topBar.addView(closeBtn)
        topBar.addView(
            styledText(getString(R.string.scan_title), 18f, Color.WHITE, bold = true).apply {
                tag = "scan_title"
            },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(12f) }
        )
        root.addView(topBar, LinearLayout.LayoutParams(MATCH, WRAP))

        // 카메라 미리보기 + 안내
        val previewFrame = FrameLayout(this).apply {
            background = rounded(Color.parseColor("#1C1C21"), 0f)
        }
        previewView = PreviewView(this).apply { tag = "scan_preview" }
        previewFrame.addView(previewView, FrameLayout.LayoutParams(MATCH, MATCH))
        hintView = styledText(getString(R.string.scan_hint), 13.5f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            setPadding(dp(24f), dp(8f), dp(24f), dp(8f))
            tag = "scan_hint"
            background = rounded(Color.argb(150, 0, 0, 0), 0f)
        }
        previewFrame.addView(
            hintView,
            FrameLayout.LayoutParams(MATCH, WRAP).apply { gravity = Gravity.BOTTOM }
        )
        root.addView(previewFrame, LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f })

        // 하단: ISBN 직접 입력 폴백
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(col(R.color.card), 0f)
            setPadding(dp(20f), dp(16f), dp(20f), dp(18f))
        }
        bottom.addView(
            styledText(getString(R.string.scan_manual_hint), 12.5f, col(R.color.text_secondary), medium = true),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(6f) }
        )
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        manualInput = EditText(this).apply {
            hint = getString(R.string.field_isbn_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(col(R.color.text_primary))
            setHintTextColor(col(R.color.text_muted))
            background = rounded(col(R.color.fill), 12f)
            setPadding(dp(12f), 0, dp(12f), 0)
            includeFontPadding = false
            tag = "scan_manual_input"
        }
        val okBtn = pillButton(
            text = getString(R.string.btn_ok),
            textColor = col(R.color.white),
            bg = col(R.color.brand),
            tag = "scan_manual_ok",
            heightDp = 46f,
            radiusDp = 12f,
            sizeSp = 14f,
            hPadDp = 16f,
        )
        okBtn.setOnClickListener { submitManual() }
        row.addView(manualInput, LinearLayout.LayoutParams(0, dp(46f), 1f))
        row.addView(okBtn, LinearLayout.LayoutParams(WRAP, dp(46f)).apply { marginStart = dp(8f) })
        bottom.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
        root.addView(bottom, LinearLayout.LayoutParams(MATCH, WRAP))
        return root
    }

    private fun submitManual() {
        val raw = manualInput.text?.toString().orEmpty()
        val isbn = IsbnUtils.toIsbn13(raw)
        if (isbn == null) {
            Toast.makeText(this, R.string.scan_invalid_isbn, Toast.LENGTH_SHORT).show()
            return
        }
        finishWithIsbn(isbn)
    }

    private fun showCameraUnavailable() {
        previewView.visibility = View.GONE
        hintView.text = getString(R.string.scan_camera_unavailable)
        hintView.background = rounded(Color.parseColor("#1C1C21"), 0f)
    }

    private fun startCamera() {
        try {
            val providerFuture = ProcessCameraProvider.getInstance(this)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    val executor = Executors.newSingleThreadExecutor()
                    analysisExecutor = executor
                    analysis.setAnalyzer(executor) { imageProxy -> analyze(imageProxy) }
                    provider.unbindAll()
                    provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (_: Throwable) {
                    showCameraUnavailable()
                }
            }, ContextCompat.getMainExecutor(this))
        } catch (_: Throwable) {
            showCameraUnavailable()
        }
    }

    private fun getScanner(): BarcodeScanner {
        scanner?.let { return it }
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_CODE_128,
            )
            .build()
        return BarcodeScanning.getClient(options).also { scanner = it }
    }

    @ExperimentalGetImage
    private fun analyze(imageProxy: ImageProxy) {
        if (finished) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastScanAt < 500L) {
            imageProxy.close()
            return
        }
        lastScanAt = now
        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        try {
            getScanner().process(input)
                .addOnSuccessListener { barcodes ->
                    for (b in barcodes) {
                        val raw = b.rawValue ?: b.displayValue ?: continue
                        val isbn = IsbnUtils.extract(raw)
                        if (isbn != null) {
                            runOnUiThread { finishWithIsbn(isbn) }
                            break
                        }
                    }
                }
                .addOnCompleteListener { imageProxy.close() }
        } catch (_: Throwable) {
            imageProxy.close()
        }
    }

    private fun finishWithIsbn(isbn: String) {
        if (finished) return
        finished = true
        setResult(RESULT_OK, Intent().putExtra(EXTRA_ISBN, isbn))
        finish()
    }

    companion object {
        const val EXTRA_ISBN = "isbn"
    }
}
