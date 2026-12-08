package com.mauridev.maurivoice

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 36) }
        layout.addView(TextView(this).apply { text = "MauriVoice"; textSize = 28f })
        layout.addView(TextView(this).apply {
            text = "Lector de notificaciones y asistente de voz gratuito."
            textSize = 16f
        })
        status = TextView(this).apply { textSize = 14f }
        layout.addView(status)

        layout.addView(Button(this).apply {
            text = "1. Activar acceso a notificaciones"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })

        layout.addView(TextView(this).apply { text = "\nControl de lectura"; textSize = 18f })
        layout.addView(Button(this).apply {
            text = "⏹ DETENER LECTURA AHORA"
            setOnClickListener {
                SpeechControl.send(this@MainActivity, SpeechControl.ACTION_STOP)
                Toast.makeText(this@MainActivity, "Lectura detenida y cola vaciada.", Toast.LENGTH_SHORT).show()
            }
        })
        layout.addView(Button(this).apply {
            text = "⏸ PAUSAR LECTURA"
            setOnClickListener {
                SpeechControl.send(this@MainActivity, SpeechControl.ACTION_PAUSE)
                Toast.makeText(this@MainActivity, "Lectura pausada.", Toast.LENGTH_SHORT).show()
            }
        })
        layout.addView(Button(this).apply {
            text = "▶ CONTINUAR LECTURA"
            setOnClickListener {
                SpeechControl.send(this@MainActivity, SpeechControl.ACTION_RESUME)
                Toast.makeText(this@MainActivity, "Reanudando lectura.", Toast.LENGTH_SHORT).show()
            }
        })
        layout.addView(Switch(this).apply {
            text = "Silenciar nuevas notificaciones"
            isChecked = prefs.getBoolean("reading_muted", false)
            setOnCheckedChangeListener { _, checked ->
                SpeechControl.send(this@MainActivity, if (checked) SpeechControl.ACTION_MUTE else SpeechControl.ACTION_UNMUTE)
            }
        })

        layout.addView(TextView(this).apply { text = "\nAplicaciones y permisos"; textSize = 18f })
        layout.addView(Switch(this).apply {
            text = "Leer notificaciones de todas las aplicaciones"
            isChecked = prefs.getBoolean("read_all_apps", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("read_all_apps", checked).apply() }
        })

        layout.addView(TextView(this).apply { text = "Aplicaciones permitidas cuando desactivas la lectura global:" })
        val apps = listOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "org.telegram.messenger" to "Telegram",
            "com.google.android.apps.messaging" to "Mensajes"
        )
        apps.forEach { (pkg, label) ->
            layout.addView(Switch(this).apply {
                text = label
                isChecked = prefs.getBoolean("app_$pkg", pkg == "com.whatsapp")
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("app_$pkg", checked).apply() }
            })
        }

        layout.addView(Button(this).apply {
            text = "2. Permitir uso del micrófono"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
                } else Toast.makeText(this@MainActivity, "Permiso de micrófono concedido.", Toast.LENGTH_SHORT).show()
            }
        })
        layout.addView(Button(this).apply {
            text = "MauriVoice AI – Configurar Gemini y herramientas inteligentes"
            setOnClickListener { startActivity(Intent(this@MainActivity, GeminiActivity::class.java)) }
        })

        layout.addView(Button(this).apply {
            text = "3. Dictar una respuesta"
            setOnClickListener { startActivity(Intent(this@MainActivity, VoiceCommandActivity::class.java)) }
        })
        layout.addView(Button(this).apply {
            text = "Preparar una nota de voz de WhatsApp"
            setOnClickListener { startActivity(Intent(this@MainActivity, VoiceCommandActivity::class.java).putExtra("intent_audio", true)) }
        })
        layout.addView(TextView(this).apply {
            text = "\nNota: Android no ofrece una API pública que permita grabar y enviar notas de voz nativas de WhatsApp de forma universal. MauriVoice abrirá WhatsApp para que controles la grabación. El dictado de texto puede enviarse mediante RemoteInput cuando la notificación ofrezca esa acción."
            textSize = 13f
        })
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val component = ComponentName(this, NotificationReaderService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(component.flattenToString()) == true
        status.text = if (enabled) {
            "Acceso a notificaciones: concedido. Servicio conectado: ${prefs.getBoolean("listener_connected", false)}. TTS: ${prefs.getBoolean("tts_ready", false)}"
        } else "Acceso a notificaciones: pendiente. Actívalo para que MauriVoice pueda leer."
    }
}
