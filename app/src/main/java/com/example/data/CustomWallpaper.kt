package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.File
import kotlin.math.max

enum class SystemWallpaperTarget { HOME, LOCK, BOTH }

/**
 * Stores the user's own wallpaper image in app-private storage.
 *
 * Imported photos are downscaled (max dimension 1920px, JPEG) so decoding
 * them for the home backdrop or as the system wallpaper is memory-safe
 * even for huge gallery photos. EXIF rotation is applied so photos do
 * not appear sideways. No storage permission is needed: images arrive
 * through the system photo picker as content URIs.
 */
object CustomWallpaperStore {

    private const val TAG = "CustomWallpaper"
    private const val MAX_DIMENSION = 1920
    private const val JPEG_QUALITY = 88

    fun wallpaperFile(context: Context): File =
        File(File(context.filesDir, "wallpaper").apply { mkdirs() }, "custom_wallpaper.jpg")

    /** Copies [uri] into app storage downscaled; returns the stored path or null. */
    fun importFromUri(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // NOTE: with inJustDecodeBounds the decode returns null BY DESIGN;
        // success is judged from bounds.outWidth/outHeight, not the result.
        val boundsStream = resolver.openInputStream(uri)
        if (boundsStream == null) {
            Log.w(TAG, "importFromUri: cannot open stream for $uri")
            return null
        }
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.w(TAG, "importFromUri: undecodable image $uri (${bounds.outWidth}x${bounds.outHeight}, mime=${bounds.outMimeType})")
            return null
        }

        val rotation = resolver.openInputStream(uri)?.use { input ->
            runCatching {
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
        } ?: 0f

        val options = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
        }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        if (bitmap == null) {
            Log.w(TAG, "importFromUri: bitmap decode failed for $uri")
            return null
        }

        if (rotation != 0f) {
            val rotated = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height,
                Matrix().apply { postRotate(rotation) }, true,
            )
            if (rotated !== bitmap) bitmap.recycle()
            bitmap = rotated
        }
        val longest = max(bitmap.width, bitmap.height)
        if (longest > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }

        val file = wallpaperFile(context)
        val ok = runCatching {
            file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
        }.getOrDefault(false)
        bitmap.recycle()
        if (!ok) {
            Log.w(TAG, "importFromUri: failed to write $file")
            file.delete()
            return null
        }
        return file.absolutePath
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank() || !File(path).isFile) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    fun deleteStored(context: Context) {
        runCatching { wallpaperFile(context).delete() }
    }

    /** Applies the stored image as the real system wallpaper (home and/or lock). */
    fun applyAsSystemWallpaper(context: Context, path: String, target: SystemWallpaperTarget): Boolean {
        val bitmap = loadBitmap(path) ?: return false
        val flags = when (target) {
            SystemWallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
            SystemWallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
            SystemWallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        val manager = WallpaperManager.getInstance(context)
        return runCatching {
            manager.setBitmap(bitmap, null, true, flags)
            true
        }.onFailure { Log.w(TAG, "applyAsSystemWallpaper($target) failed", it) }
            .getOrDefault(false).also { bitmap.recycle() }
    }

    // -- Backup helpers: the (already downscaled) JPEG rides inside the
    // encrypted backup envelope as Base64 so restores keep the wallpaper.

    fun encodeStoredAsBase64(context: Context): String? {
        val file = wallpaperFile(context)
        if (!file.isFile) return null
        return runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull()
    }

    fun importFromBase64(context: Context, base64: String): String? = runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        val file = wallpaperFile(context)
        file.writeBytes(bytes)
        file.absolutePath
    }.getOrNull()

    private fun computeSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (max(w, h) / 2 >= maxDimension) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }
}
