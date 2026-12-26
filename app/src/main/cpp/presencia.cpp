#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"
#include <android/log.h>
#include <jni.h>
#include <memory>
#include <string>

static std::shared_ptr<discordpp::Client> client;
static std::string lastError;

static std::string str(JNIEnv *env, jstring s) {
    if (!s) return "";
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

// Discord pide entre 2 y 128 caracteres; se corta sin partir un caracter UTF-8.
static std::string fit(std::string s) {
    if (s.size() > 127) {
        size_t n = 127;
        while (n > 0 && (static_cast<unsigned char>(s[n]) & 0xC0) == 0x80) n--;
        s.resize(n);
    }
    if (s.size() == 1) s += " ";
    return s;
}

extern "C" JNIEXPORT void JNICALL
Java_com_mipresencia_Discord_nativeInit(JNIEnv *, jobject, jlong appId) {
    client = std::make_shared<discordpp::Client>();
    client->SetApplicationId(static_cast<uint64_t>(appId));
}

extern "C" JNIEXPORT void JNICALL
Java_com_mipresencia_Discord_nativeUpdate(JNIEnv *env, jobject, jstring name, jstring details,
        jstring state, jstring image, jboolean listening, jlong start, jlong end) {
    if (!client) return;
    discordpp::Activity activity;
    activity.SetType(listening ? discordpp::ActivityTypes::Listening
                               : discordpp::ActivityTypes::Watching);
    activity.SetName(str(env, name));
    std::string d = fit(str(env, details)), s = fit(str(env, state)), img = str(env, image);
    if (!d.empty()) activity.SetDetails(d);
    if (!s.empty()) activity.SetState(s);
    if (!img.empty()) {
        discordpp::ActivityAssets assets;
        assets.SetLargeImage(img);
        activity.SetAssets(assets);
    }
    if (start > 0) {
        discordpp::ActivityTimestamps t;
        t.SetStart(static_cast<uint64_t>(start));
        if (end > start) t.SetEnd(static_cast<uint64_t>(end));
        activity.SetTimestamps(t);
    }
    client->UpdateRichPresence(activity, [](const discordpp::ClientResult &r) {
        lastError = r.Successful() ? "" : r.ToString();
        if (!r.Successful())
            __android_log_print(ANDROID_LOG_WARN, "MiPresencia", "%s", lastError.c_str());
    });
}

extern "C" JNIEXPORT void JNICALL
Java_com_mipresencia_Discord_nativeClear(JNIEnv *, jobject) {
    if (client) client->ClearRichPresence();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_mipresencia_Discord_nativeTick(JNIEnv *env, jobject) {
    discordpp::RunCallbacks();
    return env->NewStringUTF(lastError.c_str());
}
