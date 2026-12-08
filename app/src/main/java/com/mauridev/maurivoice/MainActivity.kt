package com.mauridev.maurivoice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Switch
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 36)
        }
        layout.addView(TextView(this).apply { text = "MauriVoice"; textSize = 28f })
        layout.addView(TextView(this).apply {
            text = "Lee notificaciones y te ayuda a responder con voz."
            textSize = 16f
        })
        layout.addView(Button(this).apply {
            text = "1. Activar acceso a notificaciones"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "2. Activar servicio de accesibilidad (para flujo de audio)"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "3. Permisos de micrófono y contactos"
            setOnClickListener {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS), 100)
            }
        })
        layout.addView(TextView(this).apply { text = "\nAplicaciones permitidas para lectura" })
        val apps = listOf("com.whatsapp" to "WhatsApp", "org.telegram.messenger" to "Telegram", "com.google.android.apps.messaging" to "Mensajes")
        apps.forEach { (pkg, label) ->
            val sw = Switch(this).apply {
                text = label
                isChecked = prefs.getBoolean("app_$pkg", pkg == "com.whatsapp")
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("app_$pkg", checked).apply() }
            }
            layout.addView(sw)
        }
        layout.addView(TextView(this).apply { text = "\nModo de nota de voz" })
        layout.addView(Button(this).apply {
            text = "Modo automático (experimental)"
            setOnClickListener {
                prefs.edit().putString("voice_mode", "automatic").apply()
                Toast.makeText(this@MainActivity, "Modo automático seleccionado. Puede requerir intervención manual.", Toast.LENGTH_LONG).show()
            }
        })
        layout.addView(Button(this).apply {
            text = "Modo semiautomático"
            setOnClickListener {
                prefs.edit().putString("voice_mode", "semi").apply()
                Toast.makeText(this@MainActivity, "WhatsApp se abrirá y tú iniciarás la grabación.", Toast.LENGTH_LONG).show()
            }
        })
        layout.addView(Button(this).apply {
            text = "Probar dictado / comando de voz"
            setOnClickListener { startActivity(Intent(this@MainActivity, VoiceCommandActivity::class.java)) }
        })
        layout.addView(Button(this).apply {
            text = "Enviar nota de voz a un contacto"
            setOnClickListener { startActivity(Intent(this@MainActivity, VoiceCommandActivity::class.java).putExtra("intent_audio", true)) }
        })
        setContentView(layout)
    }
}
