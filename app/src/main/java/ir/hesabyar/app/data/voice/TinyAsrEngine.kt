package ir.hesabyar.app.data.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import ir.hesabyar.app.data.debug.AppLogStore
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Offline Persian speech-to-text manager backed by Telegram's `TinyASR` (`fa.tzf.gz` +
 * `silero_vad.onnx.gz`).
 *
 * Design choices:
 * - Lazy extraction: models are copied once from `assets/tinyasr/` to `filesDir/tinyasr/` the
 *   first time the user activates voice input.
 * - Single dedicated worker thread pinned to big CPU cores (per `tinyasr.h`).
 * - Strictly one active recording session at a time; tapping a second mic stops the first.
 */
object TinyAsrEngine {

    private const val SAMPLE_RATE_HZ = 16_000
    private const val CHUNK_SAMPLES = 5_120 // 320 ms chunks — matches tinyasr_chunk_ms(m)
    private const val BEAM_WIDTH = 1        // Greedy decode: fastest on mid-range ARM CPUs
    private const val MAX_RECORDING_MS = 45_000L
    private const val LANG_FA = "fa"
    private const val MODEL_ASSET_DIR = "tinyasr"
    private const val ASR_ASSET = "fa.tzf"
    private const val VAD_ASSET = "silero_vad.onnx"
    private const val ASR_FILE = "fa.tzf"
    private const val VAD_FILE = "silero_vad.onnx"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE)
            runnable.run()
        }, "tinyasr-worker").apply { isDaemon = true }
    }

    @Volatile
    private var modelHandle: Long = 0L

    @Volatile
    private var activeSessionId: Int = 0

    private val isRecording = AtomicBoolean(false)
    private val stopRequested = AtomicBoolean(false)

    @Volatile
    private var pinnedCores: Int = -1

    fun isSupported(): Boolean = TinyAsrNative.isAvailable

    fun startDictation(
        context: Context,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onStateChanged: (loading: Boolean, listening: Boolean) -> Unit,
        onError: (String) -> Unit
    ): Int {
        if (!TinyAsrNative.isAvailable) {
            onError("موتور تبدیل گفتار به متن روی این دستگاه در دسترس نیست.")
            return -1
        }
        // Cancel any previous recording cleanly before starting a new one.
        stopRequested.set(true)
        val sessionId = ++activeSessionId
        val appContext = context.applicationContext
        mainHandler.post { onStateChanged(true, false) }

        worker.execute {
            if (sessionId != activeSessionId) return@execute
            stopRequested.set(false)

            val handle = ensureModelLoaded(appContext)
            if (handle == 0L) {
                mainHandler.post {
                    onStateChanged(false, false)
                    onError("بارگذاری مدل صوتی آفلاین ناموفق بود.")
                }
                return@execute
            }
            if (sessionId != activeSessionId || stopRequested.get()) {
                mainHandler.post { onStateChanged(false, false) }
                return@execute
            }

            runRecordingLoop(
                sessionId = sessionId,
                modelHandle = handle,
                onPartial = onPartial,
                onFinal = onFinal,
                onStateChanged = onStateChanged,
                onError = onError
            )
        }
        return sessionId
    }

    fun stopDictation(sessionId: Int? = null) {
        if (sessionId == null || sessionId == activeSessionId) {
            stopRequested.set(true)
        }
    }

    private fun ensureModelLoaded(context: Context): Long {
        if (modelHandle != 0L) return modelHandle
        return runCatching {
            if (pinnedCores < 0) {
                pinnedCores = TinyAsrNative.nativePinBigCores().coerceAtLeast(1)
            }
            val dir = File(context.filesDir, MODEL_ASSET_DIR).apply { mkdirs() }
            val asrFile = copyAssetIfNeeded(context, "$MODEL_ASSET_DIR/$ASR_ASSET", File(dir, ASR_FILE))
            val vadFile = copyAssetIfNeeded(context, "$MODEL_ASSET_DIR/$VAD_ASSET", File(dir, VAD_FILE))

            val threads = pinnedCores.coerceIn(1, 4)
            val handle = TinyAsrNative.nativeLoad(asrFile.absolutePath, vadFile.absolutePath, threads)
            if (handle != 0L) {
                modelHandle = handle
                AppLogStore.info("TinyASR", "Loaded fa model (threads=$threads, asr=${asrFile.length() / 1024}KB)")
            } else {
                AppLogStore.error("TinyASR", "nativeLoad returned 0")
            }
            handle
        }.getOrElse { error ->
            AppLogStore.error("TinyASR", "Model extraction/load failed: ${error.message}")
            0L
        }
    }

    private fun copyAssetIfNeeded(context: Context, assetPath: String, target: File): File {
        if (target.exists() && target.length() > 1024L) return target
        val tmp = File(target.parentFile, "${target.name}.tmp")
        context.assets.open(assetPath).use { input ->
            FileOutputStream(tmp).use { out ->
                input.copyTo(out, bufferSize = 64 * 1024)
            }
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        return target
    }

    @SuppressLint("MissingPermission")
    private fun runRecordingLoop(
        sessionId: Int,
        modelHandle: Long,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onStateChanged: (loading: Boolean, listening: Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        val minBufBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) {
            mainHandler.post {
                onStateChanged(false, false)
                onError("میکروفون دستگاه قابل راه‌اندازی نیست.")
            }
            return
        }

        val audioRecord = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                (minBufBytes * 2).coerceAtLeast(CHUNK_SAMPLES * 4)
            )
        }.getOrNull()

        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord?.release()
            mainHandler.post {
                onStateChanged(false, false)
                onError("دسترسی به میکروفون ناموفق بود.")
            }
            return
        }

        val sessionHandle = TinyAsrNative.nativeSessionNew(modelHandle, LANG_FA, beam = BEAM_WIDTH)
        if (sessionHandle == 0L) {
            audioRecord.release()
            mainHandler.post {
                onStateChanged(false, false)
                onError("شروع جلسه تشخیص گفتار ناموفق بود.")
            }
            return
        }

        val accumulator = TinyAsrTranscriptAccumulator()
        val pcm16 = ShortArray(CHUNK_SAMPLES)
        val pcmFloat = FloatArray(CHUNK_SAMPLES)
        var lastPartial = ""
        val startedAt = System.currentTimeMillis()
        isRecording.set(true)
        mainHandler.post { onStateChanged(false, true) }

        try {
            audioRecord.startRecording()
            while (!stopRequested.get() && sessionId == activeSessionId) {
                if (System.currentTimeMillis() - startedAt > MAX_RECORDING_MS) break
                val read = audioRecord.read(pcm16, 0, pcm16.size)
                if (read <= 0) {
                    if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                        break
                    }
                    continue
                }
                for (i in 0 until read) {
                    pcmFloat[i] = pcm16[i] / 32768f
                }
                val bytes = TinyAsrNative.nativeSessionPush(sessionHandle, pcmFloat, read)
                if (bytes != null && bytes.isNotEmpty()) {
                    val text = accumulator.applyEventsJson(String(bytes, Charsets.UTF_8))
                    if (text.isNotEmpty() && text != lastPartial) {
                        lastPartial = text
                        val snapshot = text
                        mainHandler.post { onPartial(snapshot) }
                    }
                }
            }
            val finishStart = System.currentTimeMillis()
            val finalBytes = TinyAsrNative.nativeSessionFinish(sessionHandle)
            val finalText = if (finalBytes != null && finalBytes.isNotEmpty()) {
                accumulator.applyEventsJson(String(finalBytes, Charsets.UTF_8))
            } else {
                accumulator.currentText()
            }
            val finishMs = System.currentTimeMillis() - finishStart
            val cleaned = finalText.trim()
            AppLogStore.info("TinyASR", "Finish in ${finishMs}ms (beam=$BEAM_WIDTH, chars=${cleaned.length})")
            mainHandler.post {
                onStateChanged(false, false)
                onFinal(cleaned)
            }
        } catch (error: Throwable) {
            AppLogStore.error("TinyASR", "Recording/inference error: ${error.message}")
            mainHandler.post {
                onStateChanged(false, false)
                onError("خطا در پردازش صدا: ${error.message ?: "نامشخص"}")
            }
        } finally {
            isRecording.set(false)
            runCatching { audioRecord.stop() }
            audioRecord.release()
            TinyAsrNative.nativeSessionFree(sessionHandle)
        }
    }
}
