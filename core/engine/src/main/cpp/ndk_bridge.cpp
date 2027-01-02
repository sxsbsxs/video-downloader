#include <jni.h>
#include <string.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_sxsbsxs_videodownloader_engine_NdkBridge_nativeGetVersion(
        JNIEnv* env,
        jobject /* this */) {
    std::string version = "Native Media Engine v1.0.0 (NDK)";
    return env->NewStringUTF(version.c_str());
}
