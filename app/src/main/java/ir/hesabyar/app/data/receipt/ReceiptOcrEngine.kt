package ir.hesabyar.app.data.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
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
 * The bundled `fas.traineddata` and `eng.traineddata` models are copied once from APK assets
 * into `filesDir/tessdata/`. Before recognition, the bitmap is scaled and contrast-enhanced so
 * faded thermal POS slips read significantly better.
 */
object ReceiptOcrEngine {

    private const val TESSDATA_DIR = "tessdata"
    private const val LANGS = "fas+eng"
    private val MODEL_FILES = listOf("fas.traineddata", "eng.traineddata")
    private val mutex = Mutex()

    suspend fun recognize(context: Context, imageUri: Uri): Result<ReceiptOcrResult> =
        withContext(Dispatchers.Default) {
            runCatching {
                mutex.withLock {
                    val dataPath = ensureModelsCopied(context)
                    val source = ReceiptStorage.loadBitmap(context, imageUri.toString(), maxSide = 1600)
                        ?: error("تصویر رسید خوانده نشد.")
                    val enhanced = enhanceForOcr(source)
                    val tess = TessBaseAPI()
                    try {
                        val ok = tess.init(dataPath, LANGS, TessBaseAPI.OEM_LSTM_ONLY)
                        if (!ok) error("موتور OCR فارسی آماده نشد.")
                        tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        tess.setImage(enhanced)
                        val text = tess.utF8Text.orEmpty()
                        ReceiptOcrParser.parse(text)
                    } finally {
                        tess.recycle()
                        if (enhanced !== source) enhanced.recycle()
                        source.recycle()
                    }
                }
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

    /** Grayscale + mild contrast boost to sharpen thermal receipt text before LSTM OCR. */
    private fun enhanceForOcr(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        gray.postConcat(contrastMatrix)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(gray)
            isFilterBitmap = true
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }
}
