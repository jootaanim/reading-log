package com.jootaanim.readinglog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/**
 * 책 표지 사진 내부 저장소(filesDir/covers).
 *
 * - 카메라로 찍거나 앨범에서 고른 사진을 최대 1000px 로 줄이고 JPEG(품질 85)로 저장한다.
 * - 파일 이름만 DB(books.cover_path)에 남기고, 사진 자체는 앱 내부 저장소에만 둔다.
 */
object CoverStore {
    const val DIR_NAME = "covers"
    const val MAX_DIM = 1000

    fun dir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    /** 이름 정리 — 경로 구분자·상위 이동이 섞이면 null. */
    fun file(context: Context, name: String): File? {
        val clean = name.trim()
        if (clean.isEmpty() || clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
        return File(dir(context), clean)
    }

    fun exists(context: Context, name: String): Boolean {
        if (name.isBlank()) return false
        val f = file(context, name) ?: return false
        return f.isFile && f.length() > 0L
    }

    fun saveBitmap(context: Context, bitmap: Bitmap, quality: Int = 85, prefix: String = "cover"): String {
        val name = "${prefix}_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}.jpg"
        val target = File(dir(context), name)
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        return name
    }

    /** 사진 바이트를 디코딩·축소해 저장하고 파일 이름을 돌려준다. 실패하면 null. */
    fun saveFromBytes(context: Context, bytes: ByteArray, maxDim: Int = MAX_DIM): String? {
        if (bytes.isEmpty()) return null
        val bmp = decodeScaled(bytes, maxDim) ?: return null
        val name = saveBitmap(context, bmp)
        bmp.recycle()
        return name
    }

    /** content:// URI(앨범 선택 등)에서 읽어 회전 보정 후 저장한다. 실패하면 null. */
    fun saveFromUri(context: Context, uri: Uri, maxDim: Int = MAX_DIM): String? {
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Throwable) {
            null
        } ?: return null
        val orientation = readExifOrientation(context, uri)
        val decoded = decodeScaled(bytes, maxDim) ?: return null
        val rotated = rotateIfNeeded(decoded, orientation)
        val name = saveBitmap(context, rotated)
        if (rotated !== decoded) decoded.recycle()
        rotated.recycle()
        return name
    }

    /** 카메라 임시 파일에서 읽어 회전 보정 후 저장한다. 실패하면 null. */
    fun saveFromFile(context: Context, source: File, maxDim: Int = MAX_DIM): String? {
        val bytes = try {
            if (source.isFile) source.readBytes() else null
        } catch (_: Throwable) {
            null
        } ?: return null
        val orientation = try {
            ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val decoded = decodeScaled(bytes, maxDim) ?: return null
        val rotated = rotateIfNeeded(decoded, orientation)
        val name = saveBitmap(context, rotated)
        if (rotated !== decoded) decoded.recycle()
        rotated.recycle()
        return name
    }

    /** 저장된 표지 사진을 읽는다. 요청 크기를 주면 그 안에 맞게 샘플링한다. */
    fun load(context: Context, name: String, reqW: Int = 0, reqH: Int = 0): Bitmap? {
        val f = file(context, name) ?: return null
        if (!f.isFile) return null
        return try {
            if (reqW <= 0 || reqH <= 0) {
                BitmapFactory.decodeFile(f.absolutePath)
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    while (bounds.outWidth / (sample * 2) >= reqW && bounds.outHeight / (sample * 2) >= reqH) sample *= 2
                }
                BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun delete(context: Context, name: String): Boolean {
        if (name.isBlank()) return false
        return try {
            file(context, name)?.delete() ?: false
        } catch (_: Throwable) {
            false
        }
    }

    fun deleteAll(context: Context) {
        try {
            dir(context).listFiles()?.forEach { it.delete() }
        } catch (_: Throwable) {
        }
    }

    fun decodeScaled(bytes: ByteArray, maxDim: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val big = maxOf(decoded.width, decoded.height)
        if (big <= maxDim) return decoded
        val scale = maxDim.toFloat() / big.toFloat()
        val w = (decoded.width * scale).toInt().coerceAtLeast(1)
        val h = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int = try {
        context.contentResolver.openInputStream(uri)?.use { ins ->
            ExifInterface(ins).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Throwable) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun rotateIfNeeded(src: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return src
        return try {
            val m = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        } catch (_: Throwable) {
            src
        }
    }
}
