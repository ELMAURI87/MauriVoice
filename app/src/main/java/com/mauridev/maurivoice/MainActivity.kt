package com.mauridev.maurivoice

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MauriUi.applyDarkSystemBars(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0B1020.toInt(), 0xFF172544.toInt(), 0xFF0B1020.toInt())
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        content.addView(MauriUi.eyebrow(this, "MAURI  /  PERSONAL ASSISTANT"))
        content.addView(MauriUi.gap(this, 8))
        content.addView(MauriUi.text(this, "MauriVoice  ✦", 36f, MauriUi.TEXT, true))
        content.addView(MauriUi.text(this, "Tu voz. Tus mensajes. Tu control.", 15f, MauriUi.MUTED))
        content.addView(MauriUi.gap(this, 18))

        val hero = MauriUi.card(this).apply { background = MauriUi.gradient(); elevation = 14f }
        hero.addView(MauriUi.text(this, "🎙", 38f, MauriUi.CYAN, true))
        hero.addView(MauriUi.gap(this, 6))
        hero.addView(MauriUi.eyebrow(this, "CENTRO DE CONTROL"))
        hero.addView(MauriUi.gap(this, 8))
        hero.addView(MauriUi.text(this, "Asistente de voz inteligente", 22f, MauriUi.TEXT, true))
        hero.addView(MauriUi.text(this, "Lee tus notificaciones y te ayuda a preparar respuestas. Tú decides qué se comparte y cuándo se envía.", 14f, 0xFFD4DDF0.toInt()))
        status = MauriUi.text(this, "Comprobando permisos…", 13f, MauriUi.CYAN, true)
        hero.addView(MauriUi.gap(this, 12)); hero.addView(status)
        hero.addView(MauriUi.gap(this, 8))
        hero.addView(MauriUi.button(this, "Activar acceso a notificaciones", true) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        content.addView(hero)
        content.addView(MauriUi.gap(this, 16))

        val control = MauriUi.card(this)
        control.addView(MauriUi.eyebrow(this, "01  ·  CONTROL DE LECTURA"))
        control.addView(MauriUi.gap(this, 8))
        control.addView(MauriUi.text(this, "Gestiona la voz", 20f, MauriUi.TEXT, true))
        control.addView(MauriUi.button(this, "■  Detener lectura ahora", true) {
            SpeechControl.send(this, SpeechControl.ACTION_STOP)
            Toast.makeText(this, "Lectura detenida.", Toast.LENGTH_SHORT).show()
        })
        control.addView(MauriUi.button(this, "Ⅱ  Pausar lectura") { SpeechControl.send(this, SpeechControl.ACTION_PAUSE) })
        control.addView(MauriUi.button(this, "▶  Continuar lectura") { SpeechControl.send(this, SpeechControl.ACTION_RESUME) })
        control.addView(Switch(this).apply {
            text = "Silenciar nuevas notificaciones"
            setTextColor(MauriUi.TEXT)
            isChecked = prefs.getBoolean("reading_muted", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("reading_muted", checked).apply()
                SpeechControl.send(this@MainActivity, if (checked) SpeechControl.ACTION_MUTE else SpeechControl.ACTION_UNMUTE)
            }
        })
        content.addView(control)
        content.addView(MauriUi.gap(this, 16))

        val handsFree = MauriUi.card(this).apply { background = MauriUi.gradient() }
        handsFree.addView(MauriUi.eyebrow(this, "02  ·  CONTROL MANOS LIBRES"))
        handsFree.addView(MauriUi.gap(this, 8))
        handsFree.addView(MauriUi.text(this, "Di «Mauri» y da una orden", 21f, MauriUi.TEXT, true))
        handsFree.addView(MauriUi.text(this, "Mantiene un servicio visible de micrófono. Prueba: «Mauri pausa», «Mauri continúa», «Mauri silencio» o «Mauri activa la lectura».", 13f, 0xFFD4DDF0.toInt()))
        handsFree.addView(MauriUi.gap(this, 10))
        handsFree.addView(Switch(this).apply {
            text = "Silenciar sonidos mientras escucha Mauri"
            setTextColor(MauriUi.TEXT)
            isChecked = prefs.getBoolean("silence_with_dnd", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("silence_with_dnd", checked).apply()
                if (checked && !getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted) {
                    Toast.makeText(this@MainActivity, "Concede a MauriVoice acceso a No molestar para silenciar avisos.", Toast.LENGTH_LONG).show()
                    try { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                    catch (_: Exception) { Toast.makeText(this@MainActivity, "No se pudo abrir el ajuste No molestar.", Toast.LENGTH_LONG).show() }
                } else if (!checked) {
                    VoiceWakeService.restoreInterruptionFilter(this@MainActivity)
                } else {
                    startVoiceWakeService()
                }
            }
        })
        handsFree.addView(Switch(this).apply {
            text = "Permitir llamadas durante la escucha"
            setTextColor(MauriUi.TEXT)
            isChecked = prefs.getBoolean("dnd_allow_calls", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("dnd_allow_calls", checked).apply()
                if (prefs.getBoolean("voice_service_active", false)) startVoiceWakeService()
            }
        })
        handsFree.addView(Switch(this).apply {
            text = "Permitir mensajes prioritarios"
            setTextColor(MauriUi.TEXT)
            isChecked = prefs.getBoolean("dnd_allow_messages", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("dnd_allow_messages", checked).apply()
                if (prefs.getBoolean("voice_service_active", false)) startVoiceWakeService()
            }
        })
        handsFree.addView(MauriUi.text(this, "Modo MauriVoice: silencia avisos y llamadas, conserva alarmas. Modo personalizado: permite llamadas y/o mensajes prioritarios. Modo normal: apaga el interruptor de silencio. Android no permite a MauriVoice crear excepciones fiables por aplicación; puedes configurar excepciones adicionales en los ajustes de No molestar del teléfono. Se restaura la política anterior al apagar la escucha.", 12f, MauriUi.MUTED))
        handsFree.addView(MauriUi.button(this, "Activar control por voz", true) { startVoiceWakeService() })
        handsFree.addView(MauriUi.button(this, "Apagar escucha de «Mauri»") {
            stopService(Intent(this, VoiceWakeService::class.java).setAction(VoiceWakeService.ACTION_STOP))
            Toast.makeText(this, "Micrófono manos libres apagado.", Toast.LENGTH_SHORT).show()
        })
        handsFree.addView(MauriUi.text(this, "Android mostrará una notificación mientras el micrófono esté activo. El reconocimiento depende del servicio de voz del teléfono y puede requerir conexión.", 12f, MauriUi.MUTED))
        content.addView(handsFree)
        content.addView(MauriUi.gap(this, 16))

        val appsCard = MauriUi.card(this)
        appsCard.addView(MauriUi.eyebrow(this, "02  ·  APLICACIONES"))
        appsCard.addView(MauriUi.gap(this, 8))
        appsCard.addView(MauriUi.text(this, "¿Qué aplicaciones puede leer?", 19f, MauriUi.TEXT, true))
        appsCard.addView(Switch(this).apply {
            text = "Leer notificaciones de todas las aplicaciones"
            setTextColor(MauriUi.TEXT)
            isChecked = prefs.getBoolean("read_all_apps", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("read_all_apps", checked).apply() }
        })
        val apps = listOf("com.whatsapp" to "WhatsApp", "com.whatsapp.w4b" to "WhatsApp Business", "org.telegram.messenger" to "Telegram", "com.google.android.apps.messaging" to "Mensajes")
        apps.forEach { (pkg, label) ->
            appsCard.addView(Switch(this).apply {
                text = label; setTextColor(MauriUi.TEXT)
                isChecked = prefs.getBoolean("app_$pkg", pkg == "com.whatsapp")
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("app_$pkg", checked).apply() }
            })
        }
        content.addView(appsCard)
        content.addView(MauriUi.gap(this, 16))

        val aiCard = MauriUi.card(this).apply { background = MauriUi.gradient() }
        aiCard.addView(MauriUi.eyebrow(this, "03  ·  INTELIGENCIA ARTIFICIAL"))
        aiCard.addView(MauriUi.gap(this, 8))
        aiCard.addView(MauriUi.text(this, "Gemini a tu elección", 21f, MauriUi.TEXT, true))
        aiCard.addView(MauriUi.text(this, "Descubre modelos compatibles, selecciona opciones con nivel gratuito y utiliza herramientas de resumen, traducción y redacción.", 14f, 0xFFD4DDF0.toInt()))
        aiCard.addView(MauriUi.gap(this, 10))
        aiCard.addView(MauriUi.button(this, "Abrir MauriVoice AI", true) {
            startActivity(Intent(this, GeminiActivity::class.java))
        })
        content.addView(aiCard)
        content.addView(MauriUi.gap(this, 16))

        val voiceCard = MauriUi.card(this)
        voiceCard.addView(MauriUi.eyebrow(this, "04  ·  RESPUESTA POR VOZ"))
        voiceCard.addView(MauriUi.gap(this, 8))
        voiceCard.addView(MauriUi.button(this, "Dictar una respuesta") {
            startActivity(Intent(this, VoiceCommandActivity::class.java))
        })
        voiceCard.addView(MauriUi.button(this, "Preparar una nota de voz de WhatsApp") {
            startActivity(Intent(this, VoiceCommandActivity::class.java).putExtra("intent_audio", true))
        })
        voiceCard.addView(MauriUi.text(this, "Nota: Android no ofrece una API pública para grabar y enviar notas de voz nativas de WhatsApp de forma universal. MauriVoice abrirá WhatsApp para que controles la grabación y el envío.", 12f, MauriUi.MUTED))
        content.addView(voiceCard)
        content.addView(MauriUi.gap(this, 16))

        val permissions = MauriUi.card(this)
        permissions.addView(MauriUi.text(this, "PERMISOS DEL DISPOSITIVO", 12f, MauriUi.CYAN, true))
        permissions.addView(MauriUi.button(this, "Permitir uso del micrófono") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
            else Toast.makeText(this, "Permiso de micrófono concedido.", Toast.LENGTH_SHORT).show()
        })
        content.addView(permissions)
        content.addView(MauriUi.gap(this, 16))
        content.addView(MauriUi.text(this, "MAURIDEV  ·  MAURIVOICE PERSONAL", 11f, MauriUi.MUTED))
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        if (!::status.isInitialized) return
        val dnd = getSystemService(NotificationManager::class.java)
        if (prefs.getBoolean("silence_with_dnd", false) && dnd.isNotificationPolicyAccessGranted &&
            prefs.getBoolean("voice_service_active", false)) {
            val restart = Intent(this, VoiceWakeService::class.java).setAction(VoiceWakeService.ACTION_START)
            try { if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(restart) else startService(restart) } catch (_: Exception) { }
        }
        val component = ComponentName(this, NotificationReaderService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(component.flattenToString()) == true
        status.text = if (enabled) {
            "● Acceso a notificaciones concedido  ·  Servicio: ${prefs.getBoolean("listener_connected", false)}  ·  Voz: ${prefs.getBoolean("tts_ready", false)}"
        } else "○ Acceso a notificaciones pendiente. Actívalo para que MauriVoice pueda leer."
    }    
    private fun startVoiceWakeService() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 102)
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 103)
            return
        }
        val intent = Intent(this, VoiceWakeService::class.java).setAction(VoiceWakeService.ACTION_START)
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            // Activación silenciosa: sin aviso emergente ni confirmación hablada.
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo activar el micrófono: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if ((requestCode == 102 || requestCode == 103) && grantResults.isNotEmpty() &&
            grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startVoiceWakeService()
        }
    }

}
