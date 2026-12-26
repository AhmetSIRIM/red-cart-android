#include <jni.h>
#include <stdbool.h>
#include <stdint.h>

// In `server.blood`. Waits for the server, and then hands its answer to `red_cart_server_answer` with the same `waiting`.
void red_cart_server_fetch(const uint8_t *address, uint64_t address_len, const uint8_t *request, uint64_t request_len, uint64_t waiting);

static JavaVM *java;
static jclass connection_class;
static jmethodID ask;

typedef struct {
    JNIEnv *env;
    jbyteArray answer;
} Waiting;

static jbyteArray to_java(JNIEnv *env, const uint8_t *bytes, uint64_t len) {
    jbyteArray array = (*env)->NewByteArray(env, (jsize)len);
    if (array) (*env)->SetByteArrayRegion(env, array, 0, (jsize)len, (const jbyte *)bytes);
    return array;
}

// Returns null when there is no answer or no memory for it.
static jbyteArray fetch(JNIEnv *env, jclass cls, jbyteArray address, jbyteArray request) {
    (void)cls;
    Waiting waiting = {.env = env};
    jbyte *to = (*env)->GetByteArrayElements(env, address, nullptr);
    jbyte *asked = (*env)->GetByteArrayElements(env, request, nullptr);
    if (to && asked) {
        red_cart_server_fetch((const uint8_t *)to, (uint64_t)(*env)->GetArrayLength(env, address),
                              (const uint8_t *)asked, (uint64_t)(*env)->GetArrayLength(env, request), (uint64_t)(uintptr_t)&waiting);
    }
    if (to) (*env)->ReleaseByteArrayElements(env, address, to, JNI_ABORT);
    if (asked) (*env)->ReleaseByteArrayElements(env, request, asked, JNI_ABORT);
    return waiting.answer;
}

void red_cart_server_answer(uint64_t waiting, const uint8_t *answer, uint64_t len) {
    Waiting *who = (Waiting *)(uintptr_t)waiting;
    who->answer = to_java(who->env, answer, len);
}

// While the library loads, Java finds the classes of the app. Later, on the thread that draws, it might not.
bool red_cart_server_register(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env;
    if ((*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) != JNI_OK) return false;
    jclass found = (*env)->FindClass(env, "com/redcart/android/ServerConnection");
    if (!found) return false;
    connection_class = (*env)->NewGlobalRef(env, found);
    ask = (*env)->GetStaticMethodID(env, found, "ask", "(I[B)V");
    const JNINativeMethod methods[] = {{"fetch", "([B[B)[B", (void *)fetch}};
    return connection_class && ask && (*env)->RegisterNatives(env, found, methods, 1) == JNI_OK;
}

// Called on the thread that draws, which belongs to Java. An exception stays pending, so Java throws it there.
void red_cart_server_ask(int32_t connection, const uint8_t *request, uint64_t len) {
    JNIEnv *env;
    if ((*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) != JNI_OK || (*env)->ExceptionCheck(env)) return;
    jbyteArray bytes = to_java(env, request, len);
    if (!bytes) return;
    (*env)->CallStaticVoidMethod(env, connection_class, ask, connection, bytes);
    (*env)->DeleteLocalRef(env, bytes);
}
