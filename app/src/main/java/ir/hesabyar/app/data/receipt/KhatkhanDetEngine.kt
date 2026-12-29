package ir.hesabyar.app.data.receipt

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import ir.hesabyar.app.data.debug.AppLogStore
import java.io.File
import java.io.FileOutputStream
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin DBNet text detector backed by `khatkhan` (`PP-OCRv6_small_det`, Apache-2.0) running
 * on ONNX Runtime Android with zero OpenCV dependency.
 *
 * Detects text polygons on both digital transfer screenshots (light/dark) and paper POS receipts,
 * straightens tilted boxes via pixel-covariance PCA angle estimation, applies per-crop polarity
 * inversion based on the crop's outer ring median luminance, and also finds inverted white-on-black
 * POS total bars on light receipts.
 */
object KhatkhanDetEngine {

    private const val TAG = "KhatkhanDet"
    private const val ASSET_DIR = "khatkhan"
    private const val MODEL_NAME = "det.onnx"
    private const val MAX_DET_SIDE = 960
    private const val PROB_THRESH = 0.22f
    private const val BOX_SCORE_THRESH = 0.40f
    private const val UNCLIP_X = 1.60f
    private const val UNCLIP_Y = 1.45f
    private const val MIN_COMPONENT_PIXELS = 18
    private const val MIN_BOX_W = 16
    private const val MIN_BOX_H = 10
    private const val QUIET_PAD_PX = 4
    private const val DARK_BAR_PAD_PX = 10

    // ImageNet normalization constants required by PP-OCRv6 DBNet (BGR channel order).
    private val MEAN_BGR = floatArrayOf(0.406f, 0.456f, 0.485f)
    private val STD_BGR = floatArrayOf(0.225f, 0.224f, 0.229f)

    data class DetectedBox(
        val rect: RectF,
        val centerX: Float,
        val centerY: Float,
        val width: Float,
        val height: Float,
        val angleDeg: Float,
        val score: Float
    )

    @Volatile
    private var env: OrtEnvironment? = null

    @Volatile
    private var session: OrtSession? = null

    @Volatile
    private var inputName: String = "x"

    /** Detects oriented text line boxes on [detInput] (already dark-mode inverted if needed). */
    fun detectBoxes(context: Context, detInput: Bitmap): List<DetectedBox> {
        ensureLoaded(context)
        val ortEnv = env ?: return emptyList()
        val ortSession = session ?: return emptyList()

        val origW = detInput.width
        val origH = detInput.height
        if (origW <= 0 || origH <= 0) return emptyList()

        val scale = min(1f, MAX_DET_SIDE.toFloat() / max(origW, origH).toFloat())
        val netW = max(32, ((origW * scale) / 32f).roundToInt() * 32)
        val netH = max(32, ((origH * scale) / 32f).roundToInt() * 32)
        val resized = if (netW == origW && netH == origH) {
            detInput
        } else {
            Bitmap.createScaledBitmap(detInput, netW, netH, true)
        }

        val tensor = try {
            val inputData = bitmapToNormalizedBgrChw(resized, netW, netH)
            OnnxTensor.createTensor(
                ortEnv,
                FloatBuffer.wrap(inputData),
                longArrayOf(1L, 3L, netH.toLong(), netW.toLong())
            )
        } finally {
            if (resized !== detInput) resized.recycle()
        }

        val probMap: FloatArray
        val outH: Int
        val outW: Int
        try {
            ortSession.run(mapOf(inputName to tensor)).use { outputs ->
                @Suppress("UNCHECKED_CAST")
                val out4d = outputs[0].value as Array<Array<Array<FloatArray>>>
                val plane = out4d[0][0]
                outH = plane.size
                outW = plane[0].size
                probMap = FloatArray(outH * outW)
                for (y in 0 until outH) {
                    System.arraycopy(plane[y], 0, probMap, y * outW, outW)
                }
            }
        } finally {
            tensor.close()
        }

        return extractBoxesFromProbMap(
            probMap = probMap,
            mapW = outW,
            mapH = outH,
            origW = origW,
            origH = origH
        )
    }

    /**
     * Crops, deskews (when tilted > 0.8°), smart-inverts dark-background boxes, and adds a clean
     * white quiet border ready for `KetabOcrEngine.recognizeCrop`.
     */
    fun cropAndPrepare(source: Bitmap, box: DetectedBox, quietPad: Int = QUIET_PAD_PX): Bitmap? {
        val w = box.width.roundToInt().coerceAtLeast(1)
        val h = box.height.roundToInt().coerceAtLeast(1)
        if (w < MIN_BOX_W || h < MIN_BOX_H) return null

        val rawCrop = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rawCrop)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val matrix = Matrix()
        matrix.postTranslate(-box.centerX, -box.centerY)
        if (abs(box.angleDeg) > 0.8f) {
            matrix.postRotate(-box.angleDeg)
        }
        matrix.postTranslate(w * 0.5f, h * 0.5f)
        canvas.drawBitmap(source, matrix, paint)

        val invertedIfDark = invertIfDarkCrop(rawCrop)
        if (invertedIfDark !== rawCrop) rawCrop.recycle()

        if (quietPad <= 0) return invertedIfDark
        val padded = addWhiteBorder(invertedIfDark, quietPad)
        invertedIfDark.recycle()
        return padded
    }

    /**
     * Detects white-on-black horizontal total amount bars on light paper/POS receipts, splits
     * bright text segments horizontally, inverts them, and pads with a `10px` white border.
     */
    fun findInvertedDarkBarCrops(source: Bitmap): List<Pair<RectF, Bitmap>> {
        val w = source.width
        val h = source.height
        if (w < 64 || h < 64) return emptyList()

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val gray = IntArray(pixels.size)
        var lumSum = 0L
        for (i in pixels.indices) {
            val c = pixels[i]
            val g = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
            gray[i] = g
            lumSum += g
        }
        if (lumSum.toFloat() / max(1, gray.size) < 115f) return emptyList()

        val bands = mutableListOf<Pair<Int, Int>>()
        var inBand = false
        var startY = 0
        for (y in 0 until h) {
            val off = y * w
            var darkCount = 0
            for (x in 0 until w) {
                if (gray[off + x] < 95) darkCount++
            }
            val isDarkRow = darkCount.toFloat() / w >= 0.55f
            if (isDarkRow && !inBand) {
                inBand = true
                startY = y
            } else if (!isDarkRow && inBand) {
                inBand = false
                val bh = y - startY
                if (bh in 18..(h * 0.22f).toInt()) {
                    bands.add(max(0, startY - 2) to min(h, y + 2))
                }
            }
        }
        if (inBand) {
            val bh = h - startY
            if (bh in 18..(h * 0.22f).toInt()) {
                bands.add(max(0, startY - 2) to h)
            }
        }

        val minWidth = max(24, w / 12)
        val mergeRadius = max(4, w / 70)
        val results = mutableListOf<Pair<RectF, Bitmap>>()
        for ((y1, y2) in bands) {
            val bh = y2 - y1
            val active = BooleanArray(w)
            for (x in 0 until w) {
                var bright = 0
                for (y in y1 until y2) {
                    if (gray[y * w + x] > 165) bright++
                }
                if (bright.toFloat() / max(1, bh) > 0.08f) {
                    val left = max(0, x - mergeRadius)
                    val right = min(w - 1, x + mergeRadius)
                    for (k in left..right) active[k] = true
                }
            }

            var inSeg = false
            var sx = 0
            for (x in 0 until w) {
                if (active[x] && !inSeg) {
                    inSeg = true
                    sx = x
                } else if (!active[x] && inSeg) {
                    inSeg = false
                    if (x - sx >= minWidth) {
                        val x1 = max(0, sx - 6)
                        val x2 = min(w, x + 6)
                        results.add(makeInvertedPaddedCrop(source, x1, y1, x2, y2))
                    }
                }
            }
            if (inSeg && w - sx >= minWidth) {
                val x1 = max(0, sx - 6)
                results.add(makeInvertedPaddedCrop(source, x1, y1, w, y2))
            }
        }
        return results
    }

    private fun makeInvertedPaddedCrop(
        source: Bitmap,
        x1: Int,
        y1: Int,
        x2: Int,
        y2: Int
    ): Pair<RectF, Bitmap> {
        val raw = Bitmap.createBitmap(source, x1, y1, x2 - x1, y2 - y1)
        val inv = invertBitmap(raw)
        raw.recycle()
        val padded = addWhiteBorder(inv, DARK_BAR_PAD_PX)
        inv.recycle()
        return RectF(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat()) to padded
    }

    private fun bitmapToNormalizedBgrChw(bitmap: Bitmap, w: Int, h: Int): FloatArray {
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val planeSize = w * h
        val out = FloatArray(3 * planeSize)
        val inv255 = 1f / 255f
        for (i in 0 until planeSize) {
            val c = pixels[i]
            val b = (Color.blue(c) * inv255 - MEAN_BGR[0]) / STD_BGR[0]
            val g = (Color.green(c) * inv255 - MEAN_BGR[1]) / STD_BGR[1]
            val r = (Color.red(c) * inv255 - MEAN_BGR[2]) / STD_BGR[2]
            out[i] = b
            out[planeSize + i] = g
            out[2 * planeSize + i] = r
        }
        return out
    }

    private fun extractBoxesFromProbMap(
        probMap: FloatArray,
        mapW: Int,
        mapH: Int,
        origW: Int,
        origH: Int
    ): List<DetectedBox> {
        val visited = BooleanArray(mapW * mapH)
        val queue = IntArray(mapW * mapH)
        val scaleX = origW.toFloat() / mapW.toFloat()
        val scaleY = origH.toFloat() / mapH.toFloat()
        val boxes = mutableListOf<DetectedBox>()

        for (startY in 0 until mapH) {
            val rowOff = startY * mapW
            for (startX in 0 until mapW) {
                val startIdx = rowOff + startX
                if (visited[startIdx] || probMap[startIdx] <= PROB_THRESH) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                var scoreSum = 0f
                var minX = startX
                var maxX = startX
                var minY = startY
                var maxY = startY
                var sumX = 0.0
                var sumY = 0.0
                var sumXX = 0.0
                var sumYY = 0.0
                var sumXY = 0.0
                var perim = 0

                while (head < tail) {
                    val idx = queue[head++]
                    val y = idx / mapW
                    val x = idx - y * mapW
                    scoreSum += probMap[idx]
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y

                    val dx = x.toDouble()
                    val dy = y.toDouble()
                    sumX += dx
                    sumY += dy
                    sumXX += dx * dx
                    sumYY += dy * dy
                    sumXY += dx * dy

                    var boundary = false
                    if (x > 0) {
                        val n = idx - 1
                        if (probMap[n] > PROB_THRESH) {
                            if (!visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        } else {
                            boundary = true
                        }
                    } else {
                        boundary = true
                    }
                    if (x < mapW - 1) {
                        val n = idx + 1
                        if (probMap[n] > PROB_THRESH) {
                            if (!visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        } else {
                            boundary = true
                        }
                    } else {
                        boundary = true
                    }
                    if (y > 0) {
                        val n = idx - mapW
                        if (probMap[n] > PROB_THRESH) {
                            if (!visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        } else {
                            boundary = true
                        }
                    } else {
                        boundary = true
                    }
                    if (y < mapH - 1) {
                        val n = idx + mapW
                        if (probMap[n] > PROB_THRESH) {
                            if (!visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        } else {
                            boundary = true
                        }
                    } else {
                        boundary = true
                    }
                    if (boundary) perim++
                }

                val area = tail
                if (area < MIN_COMPONENT_PIXELS) continue
                val meanScore = scoreSum / area.toFloat()
                if (meanScore < BOX_SCORE_THRESH) continue

                val meanX = sumX / area
                val meanY = sumY / area
                val covXX = sumXX / area - meanX * meanX
                val covYY = sumYY / area - meanY * meanY
                val covXY = sumXY / area - meanX * meanY
                var angleRad = 0.5 * atan2(2.0 * covXY, covXX - covYY)
                var angleDeg = Math.toDegrees(angleRad).toFloat()
                if (abs(angleDeg) > 25f || (maxX - minX) < (maxY - minY)) {
                    angleRad = 0.0
                    angleDeg = 0f
                }

                val dist = area.toFloat() / max(1, perim).toFloat()
                val rawBoxW: Float
                val rawBoxH: Float
                val cx: Float
                val cy: Float

                if (abs(angleDeg) > 0.8f) {
                    val cosA = cos(angleRad)
                    val sinA = sin(angleRad)
                    var minU = Double.POSITIVE_INFINITY
                    var maxU = Double.NEGATIVE_INFINITY
                    var minV = Double.POSITIVE_INFINITY
                    var maxV = Double.NEGATIVE_INFINITY
                    for (k in 0 until area) {
                        val idx = queue[k]
                        val py = idx / mapW
                        val px = idx - py * mapW
                        val dx = px - meanX
                        val dy = py - meanY
                        val u = dx * cosA + dy * sinA
                        val v = -dx * sinA + dy * cosA
                        if (u < minU) minU = u
                        if (u > maxU) maxU = u
                        if (v < minV) minV = v
                        if (v > maxV) maxV = v
                    }
                    rawBoxW = (maxU - minU).toFloat() + 1f
                    rawBoxH = (maxV - minV).toFloat() + 1f
                    val midU = (minU + maxU) * 0.5
                    val midV = (minV + maxV) * 0.5
                    cx = ((meanX + midU * cosA - midV * sinA) * scaleX).toFloat()
                    cy = ((meanY + midU * sinA + midV * cosA) * scaleY).toFloat()
                } else {
                    rawBoxW = (maxX - minX + 1).toFloat()
                    rawBoxH = (maxY - minY + 1).toFloat()
                    cx = ((minX + maxX + 1) * 0.5f) * scaleX
                    cy = ((minY + maxY + 1) * 0.5f) * scaleY
                }

                val outW = (rawBoxW + 2f * dist * UNCLIP_X + 2f) * scaleX
                val outH = (rawBoxH + 2f * dist * UNCLIP_Y + 1f) * scaleY
                if (outW < MIN_BOX_W || outH < MIN_BOX_H) continue

                val radAbs = Math.toRadians(abs(angleDeg.toDouble()))
                val aabbHalfW = (outW * cos(radAbs) + outH * sin(radAbs)).toFloat() * 0.5f
                val aabbHalfH = (outW * sin(radAbs) + outH * cos(radAbs)).toFloat() * 0.5f
                val rect = RectF(
                    max(0f, cx - aabbHalfW),
                    max(0f, cy - aabbHalfH),
                    min(origW.toFloat(), cx + aabbHalfW),
                    min(origH.toFloat(), cy + aabbHalfH)
                )
                val finalW = if (abs(angleDeg) > 0.8f) min(outW, origW.toFloat()) else rect.width()
                val finalH = if (abs(angleDeg) > 0.8f) min(outH, origH.toFloat()) else rect.height()
                if (finalW < MIN_BOX_W || finalH < MIN_BOX_H) continue

                boxes.add(
                    DetectedBox(
                        rect = rect,
                        centerX = if (abs(angleDeg) > 0.8f) cx else rect.centerX(),
                        centerY = if (abs(angleDeg) > 0.8f) cy else rect.centerY(),
                        width = finalW,
                        height = finalH,
                        angleDeg = angleDeg,
                        score = meanScore
                    )
                )
            }
        }
        return boxes
    }

    private fun invertIfDarkCrop(crop: Bitmap): Bitmap {
        val w = crop.width
        val h = crop.height
        val pixels = IntArray(w * h)
        crop.getPixels(pixels, 0, w, 0, 0, w, h)
        val ring = IntArray(min(pixels.size, (w * 4 + h * 4).coerceAtLeast(1)))
        var rIdx = 0
        for (y in 0 until h) {
            val isEdgeY = y < 2 || y >= h - 2
            val off = y * w
            for (x in 0 until w) {
                if ((isEdgeY || x < 2 || x >= w - 2) && rIdx < ring.size) {
                    val c = pixels[off + x]
                    ring[rIdx++] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                }
            }
        }
        val borderMed = if (rIdx > 0) {
            val used = ring.copyOf(rIdx).apply { sort() }
            used[used.size / 2]
        } else {
            255
        }
        if (borderMed < 115) return invertBitmap(crop)

        val sampleStep = max(1, pixels.size / 512)
        val samples = IntArray((pixels.size + sampleStep - 1) / sampleStep)
        var sIdx = 0
        var sum = 0L
        var i = 0
        while (i < pixels.size && sIdx < samples.size) {
            val c = pixels[i]
            val g = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
            samples[sIdx++] = g
            sum += g
            i += sampleStep
        }
        if (sIdx > 0) {
            val used = samples.copyOf(sIdx).apply { sort() }
            val median = used[used.size / 2]
            val mean = sum.toFloat() / sIdx
            if (median < 100 && mean < 115f) return invertBitmap(crop)
        }
        return crop
    }

    private fun invertBitmap(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        canvas.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) })
        return out
    }

    private fun addWhiteBorder(src: Bitmap, pad: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, pad.toFloat(), pad.toFloat(), null)
        return out
    }

    private fun ensureLoaded(context: Context) {
        if (session != null) return
        synchronized(this) {
            if (session != null) return
            val dir = File(context.filesDir, ASSET_DIR).apply { mkdirs() }
            val modelFile = File(dir, MODEL_NAME)
            if (!modelFile.exists() || modelFile.length() == 0L) {
                context.assets.open("$ASSET_DIR/$MODEL_NAME").use { input ->
                    FileOutputStream(modelFile).use { output -> input.copyTo(output) }
                }
            }
            val ortEnv = OrtEnvironment.getEnvironment()
            val opts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            val created = ortEnv.createSession(modelFile.absolutePath, opts)
            inputName = created.inputNames.firstOrNull() ?: "x"
            env = ortEnv
            session = created
            AppLogStore.info(TAG, "Loaded PP-OCRv6 det.onnx (input=$inputName)")
        }
    }
}
