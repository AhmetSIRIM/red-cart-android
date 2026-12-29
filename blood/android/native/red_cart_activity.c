#include <jni.h>
#include <stdbool.h>
#include <stdint.h>

static JavaVM *java;
static jclass requests_class;
static jmethodID fit_bars;
static jmethodID open_link;

// While the library loads, Java finds the classes of the app. Later it might not.
bool red_cart_activity_register(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env;
    if ((*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) != JNI_OK) return false;
    jclass found = (*env)->FindClass(env, "com/redcart/android/ActivityRequests");
    if (!found) return false;
    requests_class = (*env)->NewGlobalRef(env, found);
    fit_bars = (*env)->GetStaticMethodID(env, found, "fitBars", "(Z)V");
    open_link = fit_bars ? (*env)->GetStaticMethodID(env, found, "openLink", "([B[B)V") : nullptr;
    return requests_class && open_link;
}

// Null while an exception waits for Java to throw it.
static JNIEnv *free_env(void) {
    JNIEnv *env;
    return (*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) == JNI_OK && !(*env)->ExceptionCheck(env) ? env : nullptr;
}

void red_cart_activity_fit_bars(bool dark) {
    JNIEnv *env = free_env();
    if (env) (*env)->CallStaticVoidMethod(env, requests_class, fit_bars, (jboolean)dark);
}

// Null when there is no memory for it, which Java then throws.
static jbyteArray java_bytes(JNIEnv *env, const uint8_t *bytes, uint64_t len) {
    jbyteArray copy = (*env)->NewByteArray(env, (jsize)len);
    if (copy) (*env)->SetByteArrayRegion(env, copy, 0, (jsize)len, (const jbyte *)bytes);
    return copy;
}

void red_cart_activity_open_link(const uint8_t *address, uint64_t address_len, const uint8_t *refusal, uint64_t refusal_len) {
    JNIEnv *env = free_env();
    if (!env) return;
    jbyteArray where = java_bytes(env, address, address_len);
    jbyteArray otherwise = where ? java_bytes(env, refusal, refusal_len) : nullptr;
    if (otherwise) {
        (*env)->CallStaticVoidMethod(env, requests_class, open_link, where, otherwise);
        (*env)->DeleteLocalRef(env, otherwise);
    }
    if (where) (*env)->DeleteLocalRef(env, where);
}
