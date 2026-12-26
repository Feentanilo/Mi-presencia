package com.mipresencia

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.widget.*
import com.discord.socialsdk.DiscordSocialSdkInit

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView

    private val loop = object : Runnable {
        override fun run() {
            val access = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
                ?.contains(packageName) == true
            status.text = "Permiso de notificaciones: ${if (access) "SI" else "NO"}\n" +
                "Discord: ${if (!Discord.ready) "falta el Application ID" else Discord.error.ifEmpty { "sin errores" }}\n\n" +
                "Diagnostico:\n${MediaListener.diagnostics.ifEmpty { "Nada reproduciendose" }}"
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiscordSocialSdkInit.setEngineActivity(this)
        val prefs = getSharedPreferences("cfg", Context.MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 96)
        }
        val id = EditText(this).apply {
            hint = "Application ID de Discord"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(prefs.getString("appId", ""))
        }
        box.addView(id)
        box.addView(Button(this).apply {
            text = "Guardar y conectar"
            setOnClickListener {
                val value = id.text.toString().toLongOrNull()
                if (value == null) id.error = "Solo numeros" else {
                    prefs.edit().putString("appId", value.toString()).apply()
                    Discord.start(value)
                }
            }
        })
        box.addView(Button(this).apply {
            text = "Dar permiso de notificaciones"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        fun toggle(label: String, key: String, default: Boolean) {
            if (!prefs.contains(key)) prefs.edit().putBoolean(key, default).apply()
            box.addView(Switch(this).apply {
                text = label
                isChecked = prefs.getBoolean(key, default)
                setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean(key, v).apply() }
            })
        }
        toggle("Presencia activada", "on", true)
        APPS.forEachIndexed { i, app -> toggle(app.name, app.pkg, i < 4) }
        status = TextView(this).apply { setTextIsSelectable(true) }
        box.addView(status)
        setContentView(ScrollView(this).apply { addView(box) })

        prefs.getString("appId", null)?.toLongOrNull()?.let { if (!Discord.ready) Discord.start(it) }
    }

    override fun onResume() { super.onResume(); handler.post(loop) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(loop) }
}
