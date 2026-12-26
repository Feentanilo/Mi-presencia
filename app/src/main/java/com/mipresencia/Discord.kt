package com.mipresencia

import android.os.Handler
import android.os.Looper

/** Puente con el SDK. Todo se llama desde el hilo principal. */
object Discord {
    private val handler = Handler(Looper.getMainLooper())
    var ready = false
        private set
    var error = ""
        private set

    private val tick = object : Runnable {
        override fun run() {
            error = nativeTick()
            handler.postDelayed(this, 200)
        }
    }

    fun start(appId: Long) {
        if (!ready) System.loadLibrary("presencia")
        nativeInit(appId)
        if (!ready) handler.post(tick)
        ready = true
    }

    fun update(p: Presence) {
        if (ready) nativeUpdate(p.app, p.title, p.subtitle, p.image, p.listening, p.start, p.end)
    }

    fun clear() { if (ready) nativeClear() }

    private external fun nativeInit(appId: Long)
    private external fun nativeUpdate(name: String, details: String, state: String, image: String,
                                      listening: Boolean, start: Long, end: Long)
    private external fun nativeClear()
    private external fun nativeTick(): String
}
