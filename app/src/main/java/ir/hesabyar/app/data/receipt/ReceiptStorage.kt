package ir.hesabyar.app.data.receipt

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Two-stage private receipt photo storage:
 * 1. [stageToCache] decodes, EXIF-rotates, downscales, and writes a clean metadata-free JPEG inside
 *    `cacheDir/receipt_staging/` so previewing, OCR, or cancelling never consumes permanent storage.
 * 2. [commitToPrivate] moves the staged JPEG into private app storage (`filesDir/receipts/`)
 *    exposed via `FileProvider` **only** when the transaction is saved — hidden from all galleries
 *    and protected from accidental deletion.
 * 3. [exportToGallery] explicitly copies a receipt into user-visible `Pictures/HesabYar/` on demand.
 *
 * Legacy `content://media/...` URIs from earlier versions remain readable and untouched.
 */
object ReceiptStorage {

    private const val FOLDER_NAME = "HesabYar"
    private const val CAMERA_DIR = "camera_receipts"
    private const val STAGING_DIR = "receipt_staging"
    private const val PRIVATE_DIR = "receipts"
    private const val PRIVATE_URI_SEGMENT = "receipt_private"
    private const val MAX_IMAGE_SIDE = 3000
    private const val JPEG_QUALITY = 95

    /** Creates a FileProvider URI in app cache for capturing a temporary camera receipt photo. */
    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    /** True when [uriString] still points to an uncommitted temp file in app cache. */
    fun isStagedUri(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val authority = "${context.packageName}.fileprovider"
        return uriString.startsWith("content://$authority/$STAGING_DIR/") ||
            uriString.startsWith("content://$authority/$CAMERA_DIR/")
    }

    /** True when [uriString] points to a committed receipt inside private `filesDir/receipts/`. */
    fun isPrivateUri(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val authority = "${context.packageName}.fileprovider"
        return uriString.startsWith("content://$authority/$PRIVATE_URI_SEGMENT/")
    }

    /** Copies, EXIF-rotates, strips metadata, and scales [sourceUri] into a temporary cache file. */
    suspend fun stageToCache(context: Context, sourceUri: Uri): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeScaledBitmap(context, sourceUri, MAX_IMAGE_SIDE)
                    ?: return@withContext null
                try {
                    val dir = File(context.cacheDir, STAGING_DIR).apply { mkdirs() }
                    val file = File(dir, "staged_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    }
                    // If source was a camera temp file, clean it up once staged.
                    deleteStaged(context, sourceUri.toString())
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                } finally {
                    bitmap.recycle()
                }
            }.getOrNull()
        }

    /**
     * Commits a staged receipt URI into private `filesDir/receipts/` and deletes the cache copy.
     * Moves bytes directly without re-encoding since [stageToCache] already produced a clean,
     * metadata-free JPEG. Already-committed private or legacy MediaStore URIs are returned as-is.
     */
    suspend fun commitToPrivate(context: Context, uriString: String?): String? =
        withContext(Dispatchers.IO) {
            if (uriString.isNullOrBlank()) return@withContext null
            if (!isStagedUri(context, uriString)) return@withContext uriString

            runCatching {
                val dir = File(context.filesDir, PRIVATE_DIR).apply { mkdirs() }
                val destFile = File(dir, buildFileName())
                val stagedFile = resolveCacheFile(context, uriString)

                if (stagedFile != null && stagedFile.exists()) {
                    // Direct byte copy avoids double JPEG compression and RAM spikes.
                    if (!stagedFile.renameTo(destFile)) {
                        stagedFile.inputStream().use { input ->
                            FileOutputStream(destFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        stagedFile.delete()
                    }
                } else {
                    val bitmap = decodeScaledBitmap(context, Uri.parse(uriString), MAX_IMAGE_SIDE)
                        ?: return@withContext null
                    try {
                        FileOutputStream(destFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                    deleteStaged(context, uriString)
                }

                if (!destFile.exists() || destFile.length() == 0L) {
                    destFile.delete()
                    return@withContext null
                }

                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    destFile,
                ).toString()
            }.getOrNull()
        }

    /**
     * Copies a receipt (private or legacy) into the user-visible `Pictures/HesabYar/` gallery folder.
     * Always re-encodes to ensure zero sensitive EXIF/GPS metadata leaks into the shared gallery.
     */
    suspend fun exportToGallery(context: Context, uriString: String?): Uri? {
        if (uriString.isNullOrBlank()) return null
        return saveToPictures(context, Uri.parse(uriString))
    }

    /** Deletes a staged temp file in `cacheDir` (safe no-op for private or MediaStore URIs). */
    fun deleteStaged(context: Context, uriString: String?) {
        if (!isStagedUri(context, uriString)) return
        val file = resolveCacheFile(context, uriString) ?: return
        runCatching { if (file.exists()) file.delete() }
    }

    /** Deletes a committed receipt file inside private `filesDir/receipts/` (no-op for legacy URIs). */
    fun deletePrivate(context: Context, uriString: String?) {
        if (!isPrivateUri(context, uriString)) return
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        val fileName = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: return
        val privateDir = File(context.filesDir, PRIVATE_DIR)
        val file = File(privateDir, fileName)
        runCatching {
            if (file.canonicalPath.startsWith(privateDir.canonicalPath + File.separator) && file.exists()) {
                file.delete()
            }
        }
    }

    private fun resolveCacheFile(context: Context, uriString: String?): File? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val segments = uri.pathSegments
        if (segments.size < 2) return null
        val dirName = segments[segments.size - 2]
        val fileName = segments.last()
        if (dirName != STAGING_DIR && dirName != CAMERA_DIR) return null
        val dir = File(context.cacheDir, dirName)
        val file = File(dir, fileName)
        return file.takeIf {
            runCatching { it.canonicalPath.startsWith(dir.canonicalPath + File.separator) }.getOrDefault(false)
        }
    }

    /** Decodes, rotates, and saves [sourceUri] as a metadata-free JPEG under `Pictures/HesabYar/`. */
    suspend fun saveToPictures(context: Context, sourceUri: Uri): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeScaledBitmap(context, sourceUri, MAX_IMAGE_SIDE)
                    ?: return@withContext null
                try {
                    val fileName = buildFileName()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(
                                MediaStore.Images.Media.RELATIVE_PATH,
                                "${Environment.DIRECTORY_PICTURES}/$FOLDER_NAME",
                            )
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val resolver = context.contentResolver
                        val target = resolver.insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            values,
                        ) ?: return@withContext null
                        resolver.openOutputStream(target)?.use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                        } ?: return@withContext null
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(target, values, null, null)
                        target
                    } else {
                        @Suppress("DEPRECATION")
                        val dir = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                            FOLDER_NAME,
                        ).apply { mkdirs() }
                        val file = File(dir, fileName)
                        FileOutputStream(file).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                        }
                        Uri.fromFile(file)
                    }
                } finally {
                    bitmap.recycle()
                }
            }.getOrNull()
        }

    /** Loads and downscales a receipt bitmap from [uriString] so its largest side is at most [maxSide] px. */
    suspend fun loadBitmap(context: Context, uriString: String, maxSide: Int = 640): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                decodeScaledBitmap(context, Uri.parse(uriString), maxSide)
            }.getOrNull()
        }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSide * 2 ||
            bounds.outHeight / sampleSize > maxSide * 2
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val rotated = applyExifRotation(context, uri, decoded)
        val scale = minOf(
            1f,
            maxSide.toFloat() / maxOf(rotated.width, rotated.height).toFloat(),
        )
        return if (scale < 1f) {
            val scaled = Bitmap.createScaledBitmap(
                rotated,
                (rotated.width * scale).toInt().coerceAtLeast(1),
                (rotated.height * scale).toInt().coerceAtLeast(1),
                true,
            )
            if (scaled !== rotated) rotated.recycle()
            scaled
        } else {
            rotated
        }
    }

    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun buildFileName(): String {
        val now = Date()
        val jalali = JalaliDate.today().formatNumericLatin().replace('/', '-')
        val clock = SimpleDateFormat("HHmmss", Locale.US).format(now)
        val millis = String.format(Locale.US, "%03d", now.time % 1000L)
        return "receipt_${jalali}_${clock}_${millis}.jpg"
    }
}
