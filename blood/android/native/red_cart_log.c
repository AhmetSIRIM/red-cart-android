#include <android/log.h>
#include <stdint.h>

void red_cart_log_warn(const uint8_t *text, uint64_t len) {
    __android_log_print(ANDROID_LOG_WARN, "RedCart", "%.*s", (int)len, (const char *)text);
}
