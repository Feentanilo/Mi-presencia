package com.mipresencia

data class App(val pkg: String, val name: String, val listening: Boolean = false)

data class Presence(
    val app: String, val title: String, val subtitle: String, val image: String,
    val listening: Boolean, val start: Long, val end: Long
)

val APPS = listOf(
    App("com.google.android.youtube", "YouTube"),
    App("com.google.android.apps.youtube.music", "YouTube Music", true),
    App("com.netflix.mediaclient", "Netflix"),
    App("com.spotify.music", "Spotify", true),
    App("com.amazon.avod.thirdpartyclient", "Prime Video"),
    App("com.disney.disneyplus", "Disney+"),
    App("com.crunchyroll.crunchyroid", "Crunchyroll"),
    App("com.wbd.stream", "Max"),
    App("tv.twitch.android.app", "Twitch"),
    App("org.videolan.vlc", "VLC")
)
