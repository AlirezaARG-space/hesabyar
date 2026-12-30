package ir.hesabyar.app.data.voice

/**
 * Low-level JNI bridge to Telegram's offline `tinyasr` library (`libtinyasr_jni.so`).
 * Returns raw UTF-8 JSON bytes instead of JNI Modified-UTF-8 strings to prevent crashes
 * on any Unicode code point.
 */
internal object TinyAsrNative {
    private val loaded: Boolean by lazy {
        try {
            System.loadLibrary("tinyasr_jni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    val isAvailable: Boolean get() = loaded

    external fun nativePinBigCores(): Int
    external fun nativeLoad(asrPath: String, vadPath: String, threads: Int): Long
    external fun nativeFree(handle: Long)
    external fun nativeSessionNew(modelHandle: Long, lang: String, beam: Int): Long
    external fun nativeSessionPush(sessionHandle: Long, pcm: FloatArray, length: Int): ByteArray?
    external fun nativeSessionFinish(sessionHandle: Long): ByteArray?
    external fun nativeSessionFree(sessionHandle: Long)
}
