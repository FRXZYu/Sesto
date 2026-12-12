package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Almacena la foto de perfil en almacenamiento interno privado de la app y gestiona
 * su miniatura Base64 para respaldo y restauración en Firestore tras reinstalación.
 */
object ProfilePhotoStorage {
  private const val DIR_NAME = "profile_photos"
  private const val MAX_INTERNAL_EDGE_PX = 512
  private const val MAX_CLOUD_THUMB_EDGE_PX = 256
  private const val MAX_SOURCE_BYTES = 12 * 1024 * 1024
  private const val MAX_CLOUD_JPEG_BYTES = 95_000
  const val MAX_CLOUD_BASE64_CHARS = 150_000

  private fun photosDir(context: Context): File {
    return File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
  }

  private fun deletePreviousFiles(dir: File, keepFile: File? = null) {
    runCatching {
      dir.listFiles()?.forEach { file ->
        if (keepFile == null || file.absolutePath != keepFile.absolutePath) {
          file.delete()
        }
      }
    }
  }

  fun persistPickedPhotoToInternalStorage(context: Context, sourceUri: Uri): String? {
    val appContext = context.applicationContext
    val dir = photosDir(appContext)

    if (sourceUri.scheme.equals("file", ignoreCase = true)) {
      val path = sourceUri.path ?: return null
      val existing = File(path)
      if (!existing.exists() || existing.length() <= 0L) return null
      if (existing.parentFile?.absolutePath == dir.absolutePath) {
        return Uri.fromFile(existing).toString()
      }
    }

    val rawBytes = readUriBytesBounded(appContext, sourceUri) ?: return null
    if (rawBytes.isEmpty()) return null

    val destFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
    val scaledBitmap = decodeScaledBitmap(rawBytes, MAX_INTERNAL_EDGE_PX)
    val saved = runCatching {
      FileOutputStream(destFile).use { out ->
        if (scaledBitmap != null) {
          try {
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
          } finally {
            scaledBitmap.recycle()
          }
        } else {
          out.write(rawBytes)
        }
        out.flush()
      }
      destFile.exists() && destFile.length() > 0L
    }.getOrDefault(false)

    if (!saved) {
      runCatching { destFile.delete() }
      return null
    }
    deletePreviousFiles(dir, keepFile = destFile)
    return Uri.fromFile(destFile).toString()
  }

  fun encodePhotoThumbnailBase64(context: Context, photoUri: String?): String? {
    if (photoUri.isNullOrBlank()) return null
    if (photoUri.startsWith("http://", ignoreCase = true) ||
      photoUri.startsWith("https://", ignoreCase = true)
    ) {
      return null
    }

    val parsed = runCatching { Uri.parse(photoUri) }.getOrNull() ?: return null
    val rawBytes = readUriBytesBounded(context.applicationContext, parsed) ?: return null
    if (rawBytes.isEmpty()) return null

    val thumbBitmap = decodeScaledBitmap(rawBytes, MAX_CLOUD_THUMB_EDGE_PX)
    val jpegBytes: ByteArray? = if (thumbBitmap != null) {
      try {
        compressBitmapUnderBudget(thumbBitmap, MAX_CLOUD_JPEG_BYTES)
      } finally {
        thumbBitmap.recycle()
      }
    } else if (rawBytes.size <= MAX_CLOUD_JPEG_BYTES) {
      rawBytes
    } else {
      null
    }

    if (jpegBytes == null || jpegBytes.isEmpty()) return null
    val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    return encoded.takeIf { it.length <= MAX_CLOUD_BASE64_CHARS }
  }

  fun restorePhotoFromCloudBackup(
    context: Context,
    cloudPhotoUri: String?,
    photoBase64: String?
  ): String? {
    val appContext = context.applicationContext
    if (!photoBase64.isNullOrBlank()) {
      val bytes = runCatching { Base64.decode(photoBase64, Base64.DEFAULT) }.getOrNull()
      if (bytes != null && bytes.isNotEmpty()) {
        val dir = photosDir(appContext)
        val destFile = File(dir, "avatar_cloud_${System.currentTimeMillis()}.jpg")
        val wrote = runCatching {
          FileOutputStream(destFile).use { out ->
            out.write(bytes)
            out.flush()
          }
          destFile.exists() && destFile.length() > 0L
        }.getOrDefault(false)
        if (wrote) {
          deletePreviousFiles(dir, keepFile = destFile)
          return Uri.fromFile(destFile).toString()
        }
        runCatching { destFile.delete() }
      }
    }

    if (cloudPhotoUri.isNullOrBlank()) return null
    if (cloudPhotoUri.startsWith("http://", ignoreCase = true) ||
      cloudPhotoUri.startsWith("https://", ignoreCase = true)
    ) {
      return cloudPhotoUri
    }
    if (cloudPhotoUri.startsWith("file://", ignoreCase = true)) {
      val path = runCatching { Uri.parse(cloudPhotoUri).path }.getOrNull() ?: return null
      val file = File(path)
      return if (file.exists() && file.length() > 0L) cloudPhotoUri else null
    }
    return null
  }

  fun ensureDurablePhotoUri(context: Context, storedUri: String?): String? {
    if (storedUri.isNullOrBlank()) return null
    if (storedUri.startsWith("http://", ignoreCase = true) ||
      storedUri.startsWith("https://", ignoreCase = true)
    ) {
      return storedUri
    }
    if (storedUri.startsWith("file://", ignoreCase = true)) {
      val path = runCatching { Uri.parse(storedUri).path }.getOrNull() ?: return null
      val file = File(path)
      return if (file.exists() && file.length() > 0L) storedUri else null
    }
    if (storedUri.startsWith("content://", ignoreCase = true)) {
      val parsed = runCatching { Uri.parse(storedUri) }.getOrNull() ?: return null
      return persistPickedPhotoToInternalStorage(context, parsed)
    }
    return null
  }

  fun clearLocalProfilePhotos(context: Context) {
    runCatching {
      File(context.applicationContext.filesDir, DIR_NAME).deleteRecursively()
    }
  }

  private fun readUriBytesBounded(context: Context, uri: Uri): ByteArray? {
    return runCatching {
      if (uri.scheme.equals("file", ignoreCase = true)) {
        val path = uri.path ?: return null
        val file = File(path)
        if (!file.exists() || !file.canRead() || file.length() > MAX_SOURCE_BYTES) return null
        return file.readBytes()
      }
      context.contentResolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
          val read = input.read(buffer)
          if (read <= 0) break
          total += read
          if (total > MAX_SOURCE_BYTES) return null
          out.write(buffer, 0, read)
        }
        out.toByteArray()
      }
    }.getOrNull()
  }

  private fun decodeScaledBitmap(bytes: ByteArray, maxEdgePx: Int): Bitmap? {
    return runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
      val srcW = boundsOpts.outWidth
      val srcH = boundsOpts.outHeight
      if (srcW <= 0 || srcH <= 0) return null

      var sampleSize = 1
      while ((srcW / sampleSize) > maxEdgePx * 2 || (srcH / sampleSize) > maxEdgePx * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
      val longest = maxOf(decoded.width, decoded.height)
      if (longest <= maxEdgePx) return decoded

      val ratio = maxEdgePx.toFloat() / longest.toFloat()
      val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
      val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
      val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
      if (scaled !== decoded) {
        decoded.recycle()
      }
      scaled
    }.getOrNull()
  }

  private fun compressBitmapUnderBudget(bitmap: Bitmap, maxBytes: Int): ByteArray? {
    val qualities = intArrayOf(80, 66, 52, 38)
    for (quality in qualities) {
      val stream = ByteArrayOutputStream()
      if (bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
        val bytes = stream.toByteArray()
        if (bytes.size <= maxBytes || quality == qualities.last()) {
          return bytes.takeIf { it.size <= maxBytes }
        }
      }
    }
    return null
  }
}
