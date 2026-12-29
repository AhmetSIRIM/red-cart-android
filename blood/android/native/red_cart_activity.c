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
    open_link = fit_bars ? (*env)->GetStaticMethodID(env, found, "openLink", "([B)V") : nullptr;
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

void red_cart_activity_open_link(const uint8_t *address, uint64_t len) {
    JNIEnv *env = free_env();
    jbyteArray bytes = env ? (*env)->NewByteArray(env, (jsize)len) : nullptr;
    if (!bytes) return;
    (*env)->SetByteArrayRegion(env, bytes, 0, (jsize)len, (const jbyte *)address);
    (*env)->CallStaticVoidMethod(env, requests_class, open_link, bytes);
    (*env)->DeleteLocalRef(env, bytes);
}
