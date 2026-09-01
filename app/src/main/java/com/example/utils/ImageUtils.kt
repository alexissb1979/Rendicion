package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageUtils {

    private const val MAX_DIMENSION = 1280
    private const val COMPRESS_QUALITY = 80

    fun saveUriToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val file = File(context.filesDir, "receipt_uri_${System.currentTimeMillis()}.webp")
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val bytes = inputStream.readBytes()
                inputStream.close()

                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

                options.inSampleSize = calculateInSampleSize(options, MAX_DIMENSION, MAX_DIMENSION)
                options.inJustDecodeBounds = false

                val decodedBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                if (decodedBitmap != null) {
                    val scaledBitmap = scaleBitmapIfNeeded(decodedBitmap, MAX_DIMENSION)
                    val outputStream = FileOutputStream(file)
                    compressToWebp(scaledBitmap, outputStream, COMPRESS_QUALITY)
                    outputStream.flush()
                    outputStream.close()

                    if (scaledBitmap != decodedBitmap) {
                        scaledBitmap.recycle()
                    }
                    decodedBitmap.recycle()
                    file.absolutePath
                } else null
            } else null
        } catch (e: Exception) {
            Log.e("ImageUtils", "Error saving URI to internal storage", e)
            null
        }
    }

    fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap): String? {
        return try {
            val file = File(context.filesDir, "receipt_cam_${System.currentTimeMillis()}.webp")
            val scaledBitmap = scaleBitmapIfNeeded(bitmap, MAX_DIMENSION)
            val out = FileOutputStream(file)
            compressToWebp(scaledBitmap, out, COMPRESS_QUALITY)
            out.flush()
            out.close()

            if (scaledBitmap != bitmap) {
                scaledBitmap.recycle()
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e("ImageUtils", "Error saving bitmap to internal storage", e)
            null
        }
    }

    fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) {
            return bitmap
        }
        val ratio = Math.min(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newWidth = (width * ratio).toInt().coerceAtLeast(1)
        val newHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun compressToWebp(bitmap: Bitmap, outputStream: FileOutputStream, quality: Int) {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, quality, outputStream)
    }
}
