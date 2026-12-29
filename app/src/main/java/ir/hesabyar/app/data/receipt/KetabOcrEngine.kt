package ir.hesabyar.app.data.receipt

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import ir.hesabyar.app.data.debug.AppLogStore
import ir.hesabyar.app.util.PersianDigits
import java.io.File
import java.io.FileOutputStream
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% offline Persian amount & line OCR powered by `iw4p/ketab-ocr` (`models/v10.onnx`,
 * Apache-2.0) running on ONNX Runtime Android.
 *
 * Implements the exact preprocessing contract verified against real Iranian receipts:
 * - Grayscale -> auto-invert if dark mode -> 2-98 percentile contrast stretch
 * - Resize to height 48 preserving aspect ratio (no padding around crop)
 * - Tensor `image` `[1, 1, 48, W]` float32 (`ink = 1`, `bg = 0`), right-pad 16 blank columns
 * - Greedy CTC decode where class `0` is blank and class `k` maps to `alphabet[k - 1]`
 * - Digit-restricted decode moves disallowed class probabilities into `blank`
 */
object KetabOcrEngine {

    private const val TAG = "KetabOCR"
    private const val ASSET_DIR = "ketab"
    private const val MODEL_NAME = "v10.onnx"
    private const val ALPHABET_NAME = "alphabet.json"
    private const val TARGET_H = 48
    private const val RIGHT_PAD_COLS = 16
    private const val ALLOWED_AMOUNT_CHARS = "۰۱۲۳۴۵۶۷۸۹0123456789٬،,."

    private val TRIPLE_GROUP_AMOUNT = Regex("""\b\d{1,3}(?:[٬،,]\d{3})+\b""")

    @Volatile
    private var env: OrtEnvironment? = null

    @Volatile
    private var session: OrtSession? = null

    @Volatile
    private var alphabet: List<String> = emptyList()

    /**
     * Scans horizontal text bands in [source] (full receipt bitmap, already oriented) and returns
     * formatted `مبلغ: <amount> ریال` hints for any validated 3-digit-grouped amounts found.
     */
    fun extractAmountHints(context: Context, source: Bitmap): List<String> {
        return runCatching {
            ensureLoaded(context)
            val s = session ?: return emptyList()
            val e = env ?: return emptyList()
            val alpha = alphabet
            if (alpha.isEmpty()) return emptyList()

            val gray = toGrayArray(source)
            val w = source.width
            val h = source.height
            val bands = detectHorizontalBands(gray, w, h)
            val results = mutableListOf<String>()
            val seen = mutableSetOf<String>()

            for ((y0, y1) in bands) {
                val bh = y1 - y0
                if (bh < 10 || bh > h * 0.25) continue
                val crop = Bitmap.createBitmap(source, 0, y0, w, bh)
                try {
                    val (fullText, digitText) = runLineInference(e, s, alpha, crop)
                    val candidate = extractValidTripleAmount(digitText)
                        ?: extractValidTripleAmount(fullText)
                    if (candidate != null) {
                        val isToman = fullText.contains("تومان") || fullText.contains("نـاموت")
                        val unit = if (isToman) "تومان" else "ریال"
                        val key = "$candidate|$unit"
                        if (seen.add(key)) {
                            results.add("مبلغ: $candidate $unit")
                            AppLogStore.info(TAG, "Band [$y0..$y1] full=[$fullText] -> $candidate $unit")
                        }
                    }
                } finally {
                    crop.recycle()
                }
            }
            results
        }.onFailure { err ->
            AppLogStore.error(TAG, "Ketab OCR failed", err)
        }.getOrDefault(emptyList())
    }

    private fun extractValidTripleAmount(text: String): String? {
        val normalized = PersianDigits.normalize(text)
            .replace('٬', ',')
            .replace('،', ',')
        val matches = TRIPLE_GROUP_AMOUNT.findAll(normalized)
            .map { it.value }
            .filter { match ->
                val digits = match.filter { it.isDigit() }
                digits.length in 4..12 && (digits.toLongOrNull() ?: 0L) >= 1_000L
            }
            .toList()
        return matches.maxByOrNull { it.filter { c -> c.isDigit() }.toLongOrNull() ?: 0L }
    }

    /** Recognizes a single pre-detected, already-oriented (dark-on-light) text crop. */
    fun recognizeCrop(context: Context, crop: Bitmap): String = runCatching {
        ensureLoaded(context)
        val s = session ?: return ""
        val e = env ?: return ""
        val alpha = alphabet
        if (alpha.isEmpty()) return ""
        runLineInference(e, s, alpha, crop, allowAutoInvert = false).first
    }.onFailure { err ->
        AppLogStore.error(TAG, "Ketab crop OCR failed", err)
    }.getOrDefault("")

    private fun runLineInference(
        env: OrtEnvironment,
        session: OrtSession,
        alpha: List<String>,
        crop: Bitmap,
        allowAutoInvert: Boolean = true
    ): Pair<String, String> {
        val cw = crop.width
        val ch = crop.height
        val raw = toGrayArray(crop)

        // Invert if dark background (only for legacy un-oriented full-width bands).
        if (allowAutoInvert) {
            var sum = 0L
            for (v in raw) sum += v
            val mean = sum.toDouble() / max(1, raw.size)
            if (mean < 127.0) {
                for (i in raw.indices) raw[i] = 255 - raw[i]
            }
        }

        // 2-98 percentile contrast stretch
        val sorted = raw.copyOf()
        sorted.sort()
        val lo = sorted[(sorted.size * 0.02).toInt().coerceIn(0, sorted.lastIndex)]
        val hi = sorted[(sorted.size * 0.98).toInt().coerceIn(0, sorted.lastIndex)]
        val span = max(1, hi - lo).toFloat()
        for (i in raw.indices) {
            raw[i] = (((raw[i] - lo).toFloat() * 255f) / span).roundToInt().coerceIn(0, 255)
        }

        // Resize to height 48 preserving aspect ratio (no border padding)
        val newW = max(8, (cw * (TARGET_H.toFloat() / ch.toFloat())).roundToInt())
        val paddedW = newW + RIGHT_PAD_COLS
        val input = FloatArray(TARGET_H * paddedW)

        for (y in 0 until TARGET_H) {
            val sy = min(ch - 1, (y * ch) / TARGET_H)
            val rowOff = y * paddedW
            val srcOff = sy * cw
            for (x in 0 until newW) {
                val sx = min(cw - 1, (x * cw) / newW)
                // ink = 1, bg = 0
                input[rowOff + x] = 1f - (raw[srcOff + sx] / 255f)
            }
        }

        val imageTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(input),
            longArrayOf(1L, 1L, TARGET_H.toLong(), paddedW.toLong())
        )
        val widthsTensor = OnnxTensor.createTensor(
            env,
            LongBuffer.wrap(longArrayOf(newW.toLong())),
            longArrayOf(1L)
        )
        try {
            session.run(mapOf("image" to imageTensor, "widths" to widthsTensor)).use { outputs ->
                @Suppress("UNCHECKED_CAST")
                val logprobs = outputs[0].value as Array<Array<FloatArray>>
                val lengths = outputs[1].value as LongArray
                val len = lengths[0].toInt().coerceAtMost(logprobs[0].size)
                val full = decodeCtc(logprobs[0], len, alpha, restrictToAmount = false)
                val digits = decodeCtc(logprobs[0], len, alpha, restrictToAmount = true)
                return full to digits
            }
        } finally {
            imageTensor.close()
            widthsTensor.close()
        }
    }

    private fun decodeCtc(lp: Array<FloatArray>, length: Int, alpha: List<String>, restrictToAmount: Boolean): String {
        val sb = StringBuilder()
        var prev = -1
        for (t in 0 until length) {
            val row = lp[t]
            val numClasses = row.size
            // Numerically stable softmax
            var maxVal = Float.NEGATIVE_INFINITY
            for (k in 0 until numClasses) {
                if (row[k] > maxVal) maxVal = row[k]
            }
            var sumExp = 0.0
            for (k in 0 until numClasses) {
                sumExp += exp((row[k] - maxVal).toDouble())
            }
            val invSum = if (sumExp > 0.0) 1.0 / sumExp else 1.0

            var bestIdx = 0
            var bestProb = 0.0
            if (restrictToAmount) {
                var blankProb = exp((row[0] - maxVal).toDouble()) * invSum
                for (k in 1 until min(numClasses, alpha.size + 1)) {
                    val ch = alpha[k - 1]
                    val p = exp((row[k] - maxVal).toDouble()) * invSum
                    if (ch.length == 1 && ALLOWED_AMOUNT_CHARS.contains(ch[0])) {
                        if (p > bestProb) {
                            bestProb = p
                            bestIdx = k
                        }
                    } else {
                        blankProb += p
                    }
                }
                if (blankProb >= bestProb) {
                    bestIdx = 0
                }
            } else {
                for (k in 0 until numClasses) {
                    val p = exp((row[k] - maxVal).toDouble()) * invSum
                    if (p > bestProb) {
                        bestProb = p
                        bestIdx = k
                    }
                }
            }

            if (bestIdx != 0 && bestIdx != prev && bestIdx - 1 < alpha.size) {
                sb.append(alpha[bestIdx - 1])
            }
            prev = bestIdx
        }
        return sb.toString()
    }

    private fun toGrayArray(bitmap: Bitmap): IntArray {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val gray = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            gray[i] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        }
        return gray
    }

    /**
     * Finds horizontal line bands using row-wise intensity variance so both dark-mode and
     * light-mode receipts are sliced cleanly without any extra detector model.
     */
    private fun detectHorizontalBands(gray: IntArray, w: Int, h: Int): List<Pair<Int, Int>> {
        val stepX = max(1, w / 128)
        val rowActive = BooleanArray(h)
        for (y in 0 until h) {
            val off = y * w
            var minV = 255
            var maxV = 0
            var x = 0
            while (x < w) {
                val v = gray[off + x]
                if (v < minV) minV = v
                if (v > maxV) maxV = v
                x += stepX
            }
            rowActive[y] = (maxV - minV) >= 48
        }
        val bands = mutableListOf<Pair<Int, Int>>()
        var start = -1
        var gap = 0
        for (y in 0 until h) {
            if (rowActive[y]) {
                if (start == -1) start = y
                gap = 0
            } else if (start != -1) {
                gap++
                if (gap >= 4) {
                    val end = y - gap + 1
                    if (end - start >= 10) {
                        bands.add(max(0, start - 2) to min(h, end + 2))
                    }
                    start = -1
                    gap = 0
                }
            }
        }
        if (start != -1 && h - start >= 10) {
            bands.add(max(0, start - 2) to h)
        }
        return bands
    }

    private fun ensureLoaded(context: Context) {
        if (session != null && alphabet.isNotEmpty()) return
        synchronized(this) {
            if (session != null && alphabet.isNotEmpty()) return
            val dir = File(context.filesDir, ASSET_DIR).apply { mkdirs() }
            val modelFile = File(dir, MODEL_NAME)
            if (!modelFile.exists() || modelFile.length() == 0L) {
                context.assets.open("$ASSET_DIR/$MODEL_NAME").use { input ->
                    FileOutputStream(modelFile).use { output -> input.copyTo(output) }
                }
            }
            val alphaFile = File(dir, ALPHABET_NAME)
            if (!alphaFile.exists() || alphaFile.length() == 0L) {
                context.assets.open("$ASSET_DIR/$ALPHABET_NAME").use { input ->
                    FileOutputStream(alphaFile).use { output -> input.copyTo(output) }
                }
            }
            val listType = object : TypeToken<List<String>>() {}.type
            alphabet = Gson().fromJson(alphaFile.readText(), listType)
            val ortEnv = OrtEnvironment.getEnvironment()
            env = ortEnv
            val options = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            session = ortEnv.createSession(modelFile.absolutePath, options)
            AppLogStore.info(TAG, "Loaded ketab-ocr v10.onnx (alphabet=${alphabet.size})")
        }
    }
}
