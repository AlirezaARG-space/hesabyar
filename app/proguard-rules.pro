# Preserve generic signatures and annotations for Gson TypeToken and reflection metadata.
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Room and Hilt ship consumer rules. Keep entity names out of reflection risk.
-keep class ir.hesabyar.app.data.local.entity.** { *; }

# Gson reads/writes these DTO field names reflectively; R8 must not rename them.
-keep class ir.hesabyar.app.domain.backup.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }

# ONNX Runtime Android invokes Java/JNI methods reflectively across the native bridge.
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# WorkManager instantiates Worker/CoroutineWorker classes reflectively by class name.
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep debug log metadata and app version info readable in release crash/log reports.
-keep class ir.hesabyar.app.BuildConfig { *; }

# Keep JNI native bridge signatures for libtinyasr_jni.so.
-keep class ir.hesabyar.app.data.voice.TinyAsrNative { *; }
