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
import ir.hesabyar.app.data.debug.AppLogStore
import ir.hesabyar.app.domain.ocr.ReceiptOcrBidi
import ir.hesabyar.app.domain.ocr.ReceiptOcrParser
import ir.hesabyar.app.domain.ocr.ReceiptOcrResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 100% offline, pure-ONNX Persian + English receipt OCR engine (Tesseract-free).
 *
 * Pipeline (Arch A — verified 31/31 fields on real Iranian light/dark/POS receipts + tilted synthetic):
 * 1. Detect dark-mode screenshots and invert only the detector input when needed.
 * 2. Run `khatkhan` (`PP-OCRv6_small_det`, `det.onnx`) to locate oriented text boxes cleanly.
 * 3. Deskew tilted boxes, apply per-crop polarity inversion, add quiet border, and decode with
 *    `KetabOcrEngine` (`v10.onnx`).
 * 4. Run a dedicated inverted black-bar pass on light receipts for white-on-black POS totals.
 * 5. Normalize digits/separators **before** visual-LTR -> logical-RTL reordering (`ReceiptOcrBidi`)
 *    and group same-row boxes right-to-left before parsing via [ReceiptOcrParser].
 */
object ReceiptOcrEngine {

    private const val TAG = "OCR"
    private const val MAX_IMAGE_SIDE = 1800
    private const val DARK_MODE_LUMINANCE_THRESHOLD = 95
    private const val LEGACY_TESSDATA_DIR = "tessdata"
    private val TRIPLE_GROUP_AMOUNT = Regex("""\b\d{1,3}(?:,\d{3})+\b""")
    private val mutex = Mutex()

    suspend fun recognize(context: Context, imageUri: Uri): Result<ReceiptOcrResult> =
        withContext(Dispatchers.Default) {
            runCatching {
                mutex.withLock {
                    val startedAt = SystemClock.elapsedRealtime()
                    cleanupLegacyTessdata(context)

                    val source = ReceiptStorage.loadBitmap(
                        context,
                        imageUri.toString(),
                        maxSide = MAX_IMAGE_SIDE
                    ) ?: error("تصویر رسید خوانده نشد.")

                    var detInput: Bitmap? = null
                    try {
                        val meanLum = estimateMeanLuminance(source)
                        val isDarkMode = meanLum < DARK_MODE_LUMINANCE_THRESHOLD
                        AppLogStore.info(
                            TAG,
                            "Start ${source.width}x${source.height} | lum=$meanLum | dark=$isDarkMode"
                        )
                        detInput = if (isDarkMode) invertBitmap(source) else source

                        val boxes = KhatkhanDetEngine.detectBoxes(context, detInput)
                        val positioned = mutableListOf<ReceiptOcrBidi.PositionedText>()

                        for (box in boxes) {
                            val crop = KhatkhanDetEngine.cropAndPrepare(source, box) ?: continue
                            val rawText = try {
                                KetabOcrEngine.recognizeCrop(context, crop)
                            } finally {
                                crop.recycle()
                            }
                            val logical = ReceiptOcrBidi.visualToLogical(rawText)
                            if (logical.isNotBlank()) {
                                positioned.add(
                                    ReceiptOcrBidi.PositionedText(
                                        left = box.rect.left,
                                        top = box.rect.top,
                                        right = box.rect.right,
                                        bottom = box.rect.bottom,
                                        text = logical
                                    )
                                )
                            }
                        }

                        // Dedicated inverted dark horizontal bar pass (white-on-black POS totals).
                        var darkBarHits = 0
                        if (!isDarkMode) {
                            val barCrops = KhatkhanDetEngine.findInvertedDarkBarCrops(source)
                            for ((rect, barCrop) in barCrops) {
                                val rawBar = try {
                                    KetabOcrEngine.recognizeCrop(context, barCrop)
                                } finally {
                                    barCrop.recycle()
                                }
                                val normalized = ReceiptOcrBidi.normalizeDigitsAndSeparators(rawBar)
                                val match = TRIPLE_GROUP_AMOUNT.find(normalized)?.value
                                if (match != null) {
                                    darkBarHits++
                                    positioned.add(
                                        ReceiptOcrBidi.PositionedText(
                                            left = rect.left,
                                            top = rect.top,
                                            right = rect.right,
                                            bottom = rect.bottom,
                                            text = "مبلغ: $match ریال"
                                        )
                                    )
                                    AppLogStore.info(TAG, "Dark bar pass: $match")
                                }
                            }
                        }

                        val combinedText = if (positioned.isNotEmpty()) {
                            ReceiptOcrBidi.groupRowsRtl(positioned).joinToString("\n")
                        } else {
                            // Safety fallback if the detector finds zero boxes on an extreme image.
                            KetabOcrEngine.extractAmountHints(context, source).joinToString("\n")
                        }

                        val parsed = ReceiptOcrParser.parse(combinedText)
                        val elapsedMs = SystemClock.elapsedRealtime() - startedAt
                        AppLogStore.info(
                            TAG,
                            "Done in ${elapsedMs}ms | dark=$isDarkMode | boxes=${boxes.size} | " +
                                "bars=$darkBarHits | chars=${parsed.rawText.length} | " +
                                "amount=${parsed.amountRials} | date=${parsed.date} | " +
                                "time=${parsed.time} | track=${parsed.trackingCode}"
                        )
                        parsed
                    } finally {
                        if (detInput != null && detInput !== source) detInput.recycle()
                        source.recycle()
                    }
                }
            }.onFailure { err ->
                AppLogStore.error(TAG, "OCR failed", err)
            }
        }

    /** Removes obsolete Tesseract model files left in internal storage from earlier app versions. */
    private fun cleanupLegacyTessdata(context: Context) {
        runCatching {
            val legacy = File(context.filesDir, LEGACY_TESSDATA_DIR)
            if (legacy.exists()) legacy.deleteRecursively()
        }
    }

    /** Samples a grid across [bitmap] to detect dark-mode screenshots cheaply. */
    private fun estimateMeanLuminance(bitmap: Bitmap): Int {
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        var sum = 0L
        var count = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val c = bitmap.getPixel(x, y)
                sum += (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count > 0) (sum / count).toInt() else 255
    }

    /** Inverts white-on-dark screenshots so the text detector sees standard dark-on-light lines. */
    private fun invertBitmap(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val invertMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        canvas.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(invertMatrix) })
        return out
    }
}
