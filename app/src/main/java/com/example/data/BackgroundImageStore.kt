package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Safely copies a photo picked via the zero-permission Android Photo Picker into
 * app-private storage (downsampled to <= 1080px) so both the Compose tester and
 * the system InputMethodService can render it reliably offline.
 */
object BackgroundImageStore {

    private const val FILE_PREFIX = "likhon_custom_bg_"
    private const val MAX_DIMENSION_PX = 1080

    suspend fun savePickedPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIMENSION_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            deleteOldFiles(appContext)
            val dest = File(appContext.filesDir, "${FILE_PREFIX}${System.currentTimeMillis()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            bitmap.recycle()
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhoto(context: Context, path: String?) {
        val appContext = context.applicationContext
        if (!path.isNullOrBlank()) {
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
        deleteOldFiles(appContext)
    }

    private fun deleteOldFiles(context: Context) {
        runCatching {
            context.filesDir.listFiles { f -> f.name.startsWith(FILE_PREFIX) }?.forEach { it.delete() }
        }
    }

    fun decodeScaledForIme(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > 900) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}
