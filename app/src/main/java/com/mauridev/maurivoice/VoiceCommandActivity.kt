package com.mauridev.maurivoice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceCommandActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var output: TextView
    private var tts: TextToSpeech? = null
    private var recognized = ""
    private var audioFlow = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MauriUi.applyDarkSystemBars(this)
        audioFlow = intent.getBooleanExtra("intent_audio", false)
        tts = TextToSpeech(this, this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF070D1B.toInt(), 0xFF142746.toInt(), 0xFF090F20.toInt())
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        content.addView(MauriUi.eyebrow(this, "MAURIVOICE  /  VOZ INTELIGENTE"))
        content.addView(MauriUi.gap(this, 10))
        content.addView(MauriUi.text(this, if (audioFlow) "Prepara tu nota de voz" else "Habla y responde", 29f, MauriUi.TEXT, true))
        content.addView(MauriUi.text(this,
            if (audioFlow) "Dicta el nombre del contacto. MauriVoice abrirá WhatsApp para que revises y grabes el audio." else "Dicta tu mensaje, escucha una vista previa y confirma antes de responder.",
            14f, MauriUi.MUTED))
        content.addView(MauriUi.gap(this, 20))

        val micCard = MauriUi.card(this).apply { background = MauriUi.glowGradient(0xFF063A5B.toInt(), 0xFF151B3B.toInt(), MauriUi.CYAN) }
        micCard.addView(MauriUi.text(this, "🎙", 42f, MauriUi.CYAN, true))
        micCard.addView(MauriUi.gap(this, 8))
        micCard.addView(MauriUi.text(this, if (audioFlow) "¿A quién quieres enviar el audio?" else "Tu voz, convertida en texto", 20f, MauriUi.TEXT, true))
        micCard.addView(MauriUi.gap(this, 12))
        micCard.addView(MauriUi.button(this, "INICIAR DICTADO", true) { listen() })
        content.addView(micCard)
        content.addView(MauriUi.gap(this, 16))

        val previewCard = MauriUi.card(this)
        previewCard.addView(MauriUi.eyebrow(this, "01  ·  TRANSCRIPCIÓN"))
        previewCard.addView(MauriUi.gap(this, 8))
        output = MauriUi.text(this,
            if (audioFlow) "Todavía no has indicado un contacto." else "Tu texto reconocido aparecerá aquí. Podrás revisarlo antes de enviarlo.",
            16f, MauriUi.TEXT)
        output.setTextIsSelectable(true)
        previewCard.addView(output)
        previewCard.addView(MauriUi.gap(this, 12))
        previewCard.addView(MauriUi.button(this, "Escuchar texto dictado") {
            if (recognized.isBlank()) toast("Primero dicta un texto.")
            else tts?.speak(recognized, TextToSpeech.QUEUE_FLUSH, null, "dictation_preview")
        })
        content.addView(previewCard)
        content.addView(MauriUi.gap(this, 16))

        val actionCard = MauriUi.card(this)
        actionCard.addView(MauriUi.eyebrow(this, "02  ·  ACCIONES"))
        actionCard.addView(MauriUi.gap(this, 8))
        if (!audioFlow) {
            actionCard.addView(MauriUi.button(this, "Confirmar y responder al último mensaje", true) {
                if (recognized.isBlank()) toast("No hay texto dictado.")
                else if (NotificationReplyStore.sendReply(this@VoiceCommandActivity, recognized)) {
                    output.text = "Respuesta enviada mediante la acción de la notificación."
                    toast("Respuesta enviada.")
                } else {
                    output.text = "No hay una acción de respuesta disponible. Comprueba que la notificación tenga opción de responder."
                    toast("No se encontró una acción RemoteInput válida.")
                }
            })
        }
        actionCard.addView(MauriUi.button(this, if (audioFlow) "Abrir WhatsApp para grabar" else "Abrir WhatsApp") { openWhatsApp() })
        actionCard.addView(MauriUi.button(this, "Volver al inicio") { finish() })
        content.addView(actionCard)
        content.addView(MauriUi.gap(this, 16))
        content.addView(MauriUi.text(this,
            if (audioFlow) "Por seguridad, la grabación y el envío de la nota de voz se completan manualmente en WhatsApp." else "MauriVoice no envía nada sin tu confirmación. La respuesta depende de que la notificación ofrezca una acción RemoteInput compatible.",
            12f, MauriUi.MUTED))
        setContentView(scroll)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("es", "ES")
    }

    private fun listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Este dispositivo no ofrece un servicio de reconocimiento de voz.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (audioFlow) "¿A quién deseas enviar el audio?" else "Dicta tu respuesta")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { startActivityForResult(intent, REQUEST_SPEECH) }
        catch (_: Exception) { toast("No se pudo iniciar el reconocimiento de voz.") }
    }

    @Deprecated("Deprecated API retained for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK) {
            recognized = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            output.text = if (audioFlow) {
                "Contacto dictado: $recognized\n\nPulsa Abrir WhatsApp y confirma manualmente la conversación."
            } else "Texto reconocido:\n$recognized\n\nRevisa el texto antes de enviarlo."
        }
    }

    private fun openWhatsApp() {
        if (!audioFlow && recognized.isBlank()) { toast("Primero dicta el texto o el nombre del contacto."); return }
        val launch = packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (launch != null) startActivity(launch) else toast("WhatsApp no está instalado.")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object { private const val REQUEST_SPEECH = 44 }
}
