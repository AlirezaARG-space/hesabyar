package ir.hesabyar.app.data.debug

import android.content.Context
import android.os.Build
import ir.hesabyar.app.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLogLevel(val label: String) {
    INFO("INFO"),
    WARN("WARN"),
    ERROR("ERROR")
}

data class AppLogEntry(val timestamp: String, val level: AppLogLevel, val tag: String, val message: String) {
    fun formatLine(): String = "[$timestamp] [${level.label}] [$tag] $message"
}

/**
 * Lightweight, 100% local in-memory ring buffer for app diagnostics.
 * Never sends data anywhere; only shown when the user toggles debug logs on in Settings.
 */
object AppLogStore {

    private const val MAX_ENTRIES = 300
    private const val CRASH_FILE = "last_crash.log"
    const val DEFAULT_COPY_TAIL_LINES = 30

    private val timeFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    }

    private val lock = Any()
    private val buffer = ArrayDeque<AppLogEntry>(MAX_ENTRIES)
    private val _entries = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val entries: StateFlow<List<AppLogEntry>> = _entries.asStateFlow()

    @Volatile
    private var crashHandlerInstalled = false

    fun info(tag: String, message: String) = add(AppLogLevel.INFO, tag, message)

    fun warn(tag: String, message: String) = add(AppLogLevel.WARN, tag, message)

    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val full = if (throwable != null) {
            val detail = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.javaClass.simpleName
            "$message: $detail"
        } else {
            message
        }
        add(AppLogLevel.ERROR, tag, full)
    }

    private fun add(level: AppLogLevel, tag: String, message: String) {
        val ts = timeFormat.get()?.format(Date()) ?: "--:--:--"
        val clean = message.replace('\r', ' ').replace('\n', ' ').trim().take(500)
        val entry = AppLogEntry(
            timestamp = ts,
            level = level,
            tag = tag.take(24),
            message = clean
        )
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) buffer.removeFirst()
            buffer.addLast(entry)
            _entries.value = buffer.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
    }

    /** Returns only the last [count] formatted log lines (default 30). */
    fun tailText(count: Int = DEFAULT_COPY_TAIL_LINES): String {
        val snapshot = _entries.value
        if (snapshot.isEmpty()) return ""
        return snapshot.takeLast(count).joinToString("\n") { it.formatLine() }
    }

    /** Chains onto the default uncaught exception handler so crashes appear in the next launch. */
    fun installCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        crashHandlerInstalled = true
        val appContext = context.applicationContext
        val crashFile = File(appContext.filesDir, CRASH_FILE)
        if (crashFile.exists()) {
            runCatching {
                val previous = crashFile.readText().trim()
                if (previous.isNotEmpty()) {
                    add(AppLogLevel.ERROR, "CrashPrev", previous.take(500))
                }
                crashFile.delete()
            }
        }
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val ts = timeFormat.get()?.format(Date()) ?: "--:--:--"
                val summary = "[$ts] ${thread.name}: ${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}"
                crashFile.writeText(summary)
                error("Crash", summary)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun techInfoPairs(context: Context): List<Pair<String, String>> {
        val dm = context.resources.displayMetrics
        val abis = Build.SUPPORTED_ABIS.joinToString(", ")
        return listOf(
            "نام برنامه" to "حساب‌یار (HesabYar)",
            "نسخه" to "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
            "شناسهٔ پکیج" to context.packageName,
            "حالت بیلد" to if (BuildConfig.DEBUG) "Debug" else "Release",
            "سیستم‌عامل" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            "دستگاه" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "معماری پردازنده" to abis,
            "صفحه‌نمایش" to "${dm.widthPixels}×${dm.heightPixels} (${dm.densityDpi} dpi)",
            "فریم‌ورک رابط" to "Kotlin + Jetpack Compose + Material 3",
            "پایگاه‌داده" to "Room SQLite (v13) + Hilt DI",
            "موتور OCR" to "Khatkhan + Ketab v10 (ONNX Runtime, آفلاین)",
            "موتور گفتار به متن" to buildString {
                append("TinyASR (fa, CPU SIMD, آفلاین) — ")
                append(if (ir.hesabyar.app.data.voice.TinyAsrNative.isAvailable) "فعال" else "غیرفعال")
            },
            "اسکنر سند" to "ML Kit Document Scanner (Play Services)"
        )
    }

    fun techInfoText(context: Context): String = techInfoPairs(context).joinToString("\n") { (k, v) -> "$k: $v" }
}
