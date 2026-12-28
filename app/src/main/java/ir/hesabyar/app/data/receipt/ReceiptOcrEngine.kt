package ir.hesabyar.app.data.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.SystemClock
import com.googlecode.tesseract.android.TessBaseAPI
import ir.hesabyar.app.data.debug.AppLogStore
import ir.hesabyar.app.domain.ocr.ReceiptOcrParser
import ir.hesabyar.app.domain.ocr.ReceiptOcrResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 100% offline, on-device Persian + English OCR powered by Tesseract 5 (OpenMP).
 *
 * High-compatibility multi-pass pipeline for both **digital transfer screenshots** and **paper/POS
 * receipts**:
 * 1. Main pass: `fas+eng` with `PSM_AUTO` on gentle grayscale + white border (handles both
 *    multi-column digital screenshots and single-column receipts).
 * 2. Inverted dark-bar pass: detects white-on-black total amount bars common on Iranian POS slips,
 *    inverts + upscales + pads them, and runs a focused single-line pass.
 * 3. Sparse fallback pass: if pass 1 recovered very little text (< 25 chars), runs a lightly
 *    contrast-boosted pass with `PSM_SPARSE_TEXT` so faded/noisy receipts still dump usable text.
 */
object ReceiptOcrEngine {

    private const val TAG = "OCR"
    private const val TESSDATA_DIR = "tessdata"
    private const val LANGS_MAIN = "fas+eng"
    private const val LANG_AMOUNT = "fas"
    private const val PADDING_PX = 24
    private const val MAX_IMAGE_SIDE = 1800
    private const val MIN_TARGET_WIDTH = 900
    private const val DARK_MODE_LUMINANCE_THRESHOLD = 115
    private const val SPARSE_THRESHOLD_CHARS = 25
    private val MODEL_FILES = listOf("fas.traineddata", "eng.traineddata")
    private val mutex = Mutex()

    suspend fun recognize(context: Context, imageUri: Uri): Result<ReceiptOcrResult> =
        withContext(Dispatchers.Default) {
            runCatching {
                mutex.withLock {
                    val startedAt = SystemClock.elapsedRealtime()
                    val dataPath = ensureModelsCopied(context)
                    val source = ReceiptStorage.loadBitmap(
                        context,
                        imageUri.toString(),
                        maxSide = MAX_IMAGE_SIDE,
                    ) ?: error("تصویر رسید خوانده نشد.")

                    AppLogStore.info(TAG, "Start ${source.width}x${source.height} uri=$imageUri")
                    val rawGray = toGrayscale(source)
                    val meanLum = estimateMeanLuminance(rawGray)
                    val isDarkMode = meanLum < DARK_MODE_LUMINANCE_THRESHOLD
                    val oriented = if (isDarkMode) {
                        AppLogStore.info(TAG, "Dark mode detected (lum=$meanLum), inverting")
                        invertBitmap(rawGray)
                    } else {
                        rawGray
                    }
                    val gray = if (oriented.width < MIN_TARGET_WIDTH) {
                        val s = Bitmap.createScaledBitmap(
                            oriented,
                            oriented.width * 2,
                            oriented.height * 2,
                            true,
                        )
                        if (s !== oriented && oriented !== rawGray) oriented.recycle()
                        s
                    } else {
                        oriented
                    }
                    val padded = addWhiteBorder(gray, PADDING_PX)
                    val darkBar = if (!isDarkMode) extractInvertedDarkBar(gray) else null
                    var boosted: Bitmap? = null

                    val tess = TessBaseAPI()
                    try {
                        val ok = tess.init(dataPath, LANGS_MAIN, TessBaseAPI.OEM_LSTM_ONLY)
                        if (!ok) error("موتور OCR فارسی آماده نشد.")
                        tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        tess.setImage(padded)
                        val mainText = tess.utF8Text.orEmpty().trim()

                        val combined = buildString {
                            if (mainText.isNotEmpty()) append(mainText)

                            // Pass 2: focused Persian single-block pass catches `مبلغ به حروف`
                            // (e.g. «یکصد و پنجاه و دو هزار تومان») and dates that fas+eng splits.
                            val preliminary = ReceiptOcrParser.parse(mainText)
                            if (preliminary.amountRials == null || preliminary.date == null) {
                                tess.init(dataPath, LANG_AMOUNT, TessBaseAPI.OEM_LSTM_ONLY)
                                tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                                tess.setImage(padded)
                                val fasText = tess.utF8Text.orEmpty().trim()
                                if (fasText.isNotEmpty() && fasText != mainText) {
                                    if (isNotEmpty()) append('\n')
                                    append(fasText)
                                    AppLogStore.info(TAG, "Focused fas pass recovered ${fasText.length} chars")
                                }
                            }

                            // Pass 3: sparse contrast-boosted fallback for faded/noisy paper receipts.
                            if (mainText.length < SPARSE_THRESHOLD_CHARS) {
                                boosted = addWhiteBorder(boostContrast(gray), PADDING_PX)
                                tess.init(dataPath, LANGS_MAIN, TessBaseAPI.OEM_LSTM_ONLY)
                                tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                                tess.setImage(boosted)
                                val fallbackText = tess.utF8Text.orEmpty().trim()
                                if (fallbackText.isNotEmpty() && fallbackText != mainText) {
                                    if (isNotEmpty()) append('\n')
                                    append(fallbackText)
                                    AppLogStore.info(TAG, "Sparse fallback recovered ${fallbackText.length} chars")
                                }
                            }

                            // Pass 4: inverted dark horizontal amount bar common on Iranian POS slips.
                            if (darkBar != null) {
                                tess.init(dataPath, LANG_AMOUNT, TessBaseAPI.OEM_LSTM_ONLY)
                                tess.setVariable("load_system_dawg", "0")
                                tess.setVariable("load_freq_dawg", "0")
                                tess.setVariable("tessedit_char_whitelist", "0123456789۰۱۲۳۴۵۶۷۸۹,،")
                                tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_LINE
                                tess.setImage(darkBar)
                                val barText = tess.utF8Text.orEmpty().trim()
                                if (barText.isNotEmpty()) {
                                    if (isNotEmpty()) append('\n')
                                    append("مبلغ: ").append(barText)
                                    AppLogStore.info(TAG, "Dark bar pass: $barText")
                                }
                            }
                        }

                        val ketabHints = KetabOcrEngine.extractAmountHints(context, source)
                        val finalCombined = if (ketabHints.isNotEmpty()) {
                            (ketabHints + combined).joinToString("\n")
                        } else {
                            combined
                        }
                        val parsed = ReceiptOcrParser.parse(finalCombined)
                        val elapsedMs = SystemClock.elapsedRealtime() - startedAt
                        AppLogStore.info(
                            TAG,
                            "Done in ${elapsedMs}ms | dark=$isDarkMode | ketab=${ketabHints.size} | " +
                                "chars=${parsed.rawText.length} | amount=${parsed.amountRials} | " +
                                "date=${parsed.date} | track=${parsed.trackingCode}",
                        )
                        parsed
                    } finally {
                        tess.recycle()
                        boosted?.recycle()
                        darkBar?.recycle()
                        if (padded !== gray) padded.recycle()
                        if (gray !== oriented && gray !== rawGray) gray.recycle()
                        if (oriented !== rawGray) oriented.recycle()
                        if (rawGray !== source) rawGray.recycle()
                        source.recycle()
                    }
                }
            }.onFailure { err ->
                AppLogStore.error(TAG, "OCR failed", err)
            }
        }

    private fun ensureModelsCopied(context: Context): String {
        val baseDir = context.filesDir
        val tessDir = File(baseDir, TESSDATA_DIR).apply { mkdirs() }
        for (name in MODEL_FILES) {
            val target = File(tessDir, name)
            if (target.exists() && target.length() > 0L) continue
            context.assets.open("$TESSDATA_DIR/$name").use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
        }
        return baseDir.absolutePath
    }

    /** Gentle grayscale conversion preserving Persian diacritics/dots on scanned & digital receipts. */
    private fun toGrayscale(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(gray)
            isFilterBitmap = true
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    /** Mild contrast stretch used only when the primary pass returns very little text. */
    private fun boostContrast(gray: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(gray.width, gray.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val contrast = 1.45f
        val translate = -0.5f * contrast * 255f + 128f
        val matrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(matrix)
            isFilterBitmap = true
        }
        canvas.drawBitmap(gray, 0f, 0f, paint)
        return out
    }

    /** Samples a grid across [gray] to detect dark-mode screenshots without scanning every pixel. */
    private fun estimateMeanLuminance(gray: Bitmap): Int {
        val stepX = (gray.width / 24).coerceAtLeast(1)
        val stepY = (gray.height / 24).coerceAtLeast(1)
        var sum = 0L
        var count = 0
        var y = 0
        while (y < gray.height) {
            var x = 0
            while (x < gray.width) {
                sum += Color.red(gray.getPixel(x, y))
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count > 0) (sum / count).toInt() else 255
    }

    /** Inverts white-on-dark screenshots to black-on-white for Tesseract LSTM accuracy. */
    private fun invertBitmap(gray: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(gray.width, gray.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val invertMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(invertMatrix)
            isFilterBitmap = true
        }
        canvas.drawBitmap(gray, 0f, 0f, paint)
        return out
    }

    private fun addWhiteBorder(source: Bitmap, border: Int): Bitmap {
        val out = Bitmap.createBitmap(
            source.width + border * 2,
            source.height + border * 2,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, border.toFloat(), border.toFloat(), null)
        return out
    }

    /**
     * Scans the bottom 45% of [gray] for a dark horizontal band (typical Iranian POS amount bar).
     * When found, crops the bar, inverts it (white text on black -> black text on white), upscales
     * it 2x, and pads it with a white border for reliable single-line LSTM reading.
     */
    private fun extractInvertedDarkBar(gray: Bitmap): Bitmap? {
        val w = gray.width
        val h = gray.height
        val startY = (h * 0.55f).toInt().coerceAtLeast(0)
        val stepX = (w / 64).coerceAtLeast(1)

        var firstDark = -1
        var lastDark = -1
        for (y in startY until h) {
            var sum = 0L
            var count = 0
            var x = 0
            while (x < w) {
                sum += Color.red(gray.getPixel(x, y))
                count++
                x += stepX
            }
            val mean = if (count > 0) sum / count else 255L
            if (mean < 125L) {
                if (firstDark == -1) firstDark = y
                lastDark = y
            }
        }
        if (firstDark == -1 || (lastDark - firstDark) < 12) return null

        val y0 = (firstDark - 4).coerceAtLeast(0)
        val y1 = (lastDark + 4).coerceAtMost(h)
        val cropH = y1 - y0
        if (cropH <= 0) return null

        val cropped = Bitmap.createBitmap(gray, 0, y0, w, cropH)
        val inverted = Bitmap.createBitmap(w, cropH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(inverted)
        val invertMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(invertMatrix)
            isFilterBitmap = true
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        cropped.recycle()

        val scale = if (w < 900) 2 else 1
        val scaled = if (scale > 1) {
            val s = Bitmap.createScaledBitmap(inverted, w * scale, cropH * scale, true)
            inverted.recycle()
            s
        } else {
            inverted
        }
        val padded = addWhiteBorder(scaled, PADDING_PX)
        scaled.recycle()
        return padded
    }
}
