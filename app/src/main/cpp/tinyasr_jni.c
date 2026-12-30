#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>
#include "tinyasr.h"

#define LOG_TAG "TinyAsrJNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

static int pin_to_big_cores(void) {
    int cap[CPU_SETSIZE];
    int n = 0;
    int max = 0;
    int big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) {
        if (max > 0 && cap[i] * 10 >= max * 9) {
            CPU_SET(i, &set);
            big++;
        }
    }
    if (big > 0) {
        sched_setaffinity(0, sizeof(set), &set);
    }
    return big;
}

static jbyteArray to_utf8_bytes(JNIEnv *env, const char *str) {
    if (str == NULL) return NULL;
    size_t len = strlen(str);
    if (len == 0) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, (jsize)len);
    if (arr == NULL) return NULL;
    (*env)->SetByteArrayRegion(env, arr, 0, (jsize)len, (const jbyte *)str);
    return arr;
}

JNIEXPORT jint JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativePinBigCores(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    return (jint)pin_to_big_cores();
}

JNIEXPORT jlong JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeLoad(
    JNIEnv *env,
    jobject thiz,
    jstring asr_path,
    jstring vad_path,
    jint threads
) {
    (void)thiz;
    if (asr_path == NULL || vad_path == NULL) return 0L;
    const char *c_asr = (*env)->GetStringUTFChars(env, asr_path, NULL);
    const char *c_vad = (*env)->GetStringUTFChars(env, vad_path, NULL);
    if (c_asr == NULL || c_vad == NULL) {
        if (c_asr != NULL) (*env)->ReleaseStringUTFChars(env, asr_path, c_asr);
        if (c_vad != NULL) (*env)->ReleaseStringUTFChars(env, vad_path, c_vad);
        return 0L;
    }

    char err[512];
    err[0] = '\0';
    tinyasr_models *m = tinyasr_load_file(c_asr, c_vad, err, sizeof(err));
    (*env)->ReleaseStringUTFChars(env, asr_path, c_asr);
    (*env)->ReleaseStringUTFChars(env, vad_path, c_vad);

    if (m == NULL) {
        LOGE("tinyasr_load_file failed: %s", err);
        return 0L;
    }

    int target_threads = threads > 0 ? threads : 1;
    tinyasr_set_threads(m, (uint32_t)target_threads);
    LOGI("TinyASR v%u loaded (threads=%d, chunk=%ums)", tinyasr_version(), target_threads, tinyasr_chunk_ms(m));
    return (jlong)(intptr_t)m;
}

JNIEXPORT void JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeFree(JNIEnv *env, jobject thiz, jlong handle) {
    (void)env;
    (void)thiz;
    if (handle == 0L) return;
    tinyasr_free((tinyasr_models *)(intptr_t)handle);
}

JNIEXPORT jlong JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeSessionNew(
    JNIEnv *env,
    jobject thiz,
    jlong model_handle,
    jstring lang,
    jint beam
) {
    (void)thiz;
    if (model_handle == 0L || lang == NULL) return 0L;
    const char *c_lang = (*env)->GetStringUTFChars(env, lang, NULL);
    if (c_lang == NULL) return 0L;

    char err[512];
    err[0] = '\0';
    tinyasr_session *s = tinyasr_session_new(
        (const tinyasr_models *)(intptr_t)model_handle,
        c_lang,
        NULL,
        (uint32_t)(beam >= 0 ? beam : 0),
        0,
        err,
        sizeof(err)
    );
    (*env)->ReleaseStringUTFChars(env, lang, c_lang);
    if (s == NULL) {
        LOGE("tinyasr_session_new failed: %s", err);
        return 0L;
    }
    return (jlong)(intptr_t)s;
}

JNIEXPORT jbyteArray JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeSessionPush(
    JNIEnv *env,
    jobject thiz,
    jlong session_handle,
    jfloatArray pcm,
    jint length
) {
    (void)thiz;
    if (session_handle == 0L || pcm == NULL || length <= 0) return NULL;
    jfloat *buf = (*env)->GetFloatArrayElements(env, pcm, NULL);
    if (buf == NULL) return NULL;
    const char *json = tinyasr_session_push((tinyasr_session *)(intptr_t)session_handle, buf, (size_t)length);
    (*env)->ReleaseFloatArrayElements(env, pcm, buf, JNI_ABORT);
    return to_utf8_bytes(env, json);
}

JNIEXPORT jbyteArray JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeSessionFinish(
    JNIEnv *env,
    jobject thiz,
    jlong session_handle
) {
    (void)thiz;
    if (session_handle == 0L) return NULL;
    const char *json = tinyasr_session_finish((tinyasr_session *)(intptr_t)session_handle);
    return to_utf8_bytes(env, json);
}

JNIEXPORT void JNICALL
Java_ir_hesabyar_app_data_voice_TinyAsrNative_nativeSessionFree(JNIEnv *env, jobject thiz, jlong session_handle) {
    (void)env;
    (void)thiz;
    if (session_handle == 0L) return;
    tinyasr_session_free((tinyasr_session *)(intptr_t)session_handle);
}
