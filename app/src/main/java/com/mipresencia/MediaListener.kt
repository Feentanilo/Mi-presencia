package com.mipresencia

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import kotlin.math.abs

/** Android solo deja ver las sesiones multimedia a un lector de notificaciones activo. */
class MediaListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var last: Presence? = null
    private var lastSent = 0L

    private val loop = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 3000)
        }
    }

    override fun onListenerConnected() {
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(loop)
        Discord.clear()
        last = null
    }

    private fun refresh() {
        val prefs = getSharedPreferences("cfg", Context.MODE_PRIVATE)
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val sessions = try {
            manager.getActiveSessions(ComponentName(this, MediaListener::class.java))
        } catch (e: SecurityException) {
            return
        }
        diagnostics = sessions.joinToString("\n\n") { describe(it) }

        val enabled = APPS.filter { prefs.getBoolean(it.pkg, false) }.associateBy { it.pkg }
        val candidates = sessions.filter { it.packageName in enabled }
        val chosen = candidates.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: candidates.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
        val presence = if (prefs.getBoolean("on", true) && chosen != null)
            build(chosen, enabled.getValue(chosen.packageName)) else null

        if (presence == null) {
            if (last != null) Discord.clear()
            last = null
            return
        }
        if (!Discord.ready) return
        // Se reenvia si cambia algo, si adelantas el video, o cada minuto por si Discord se reinicio.
        val old = last
        val now = SystemClock.elapsedRealtime()
        val same = old != null &&
            old.copy(start = 0, end = 0) == presence.copy(start = 0, end = 0) &&
            abs(old.start - presence.start) <= 3
        if (same && now - lastSent < 60_000) return
        Discord.update(presence)
        last = presence
        lastSent = now
    }

    private fun build(c: MediaController, app: App): Presence {
        val m = c.metadata
        val s = c.playbackState!!
        fun text(vararg keys: String) =
            keys.firstNotNullOfOrNull { m?.getText(it)?.toString()?.takeIf { v -> v.isNotBlank() } } ?: ""

        val title = text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, MediaMetadata.METADATA_KEY_TITLE)
        var sub = text(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,
            MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION, MediaMetadata.METADATA_KEY_ALBUM)
        val image = text(MediaMetadata.METADATA_KEY_ART_URI, MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI).takeIf { it.startsWith("https://") } ?: ""

        var start = 0L
        var end = 0L
        if (s.state == PlaybackState.STATE_PLAYING && s.position >= 0) {
            val elapsed = SystemClock.elapsedRealtime() - s.lastPositionUpdateTime
            val position = s.position + (elapsed * s.playbackSpeed).toLong()
            start = (System.currentTimeMillis() - position) / 1000
            val duration = m?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            if (duration > 0) end = start + duration / 1000
        } else {
            sub = if (sub.isEmpty()) "En pausa" else "En pausa · $sub"
        }
        return Presence(app.name, title.ifEmpty { "Viendo ${app.name}" }, sub, image,
            app.listening, start, end)
    }

    /** Lo que cada app le entrega a Android; sirve para ajustar la deteccion. */
    private fun describe(c: MediaController): String {
        val m = c.metadata
        val fields = m?.keySet()?.mapNotNull { key ->
            val value = m.getText(key)?.toString() ?: m.getLong(key).takeIf { it != 0L }?.toString()
            value?.let { "  ${key.substringAfterLast('.')}: $it" }
        }?.joinToString("\n") ?: "  (sin datos)"
        return "${c.packageName}\n  estado: ${c.playbackState?.state}  posicion: ${c.playbackState?.position}\n$fields"
    }

    companion object {
        var diagnostics = ""
    }
}
