package com.mauridev.maurivoice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class VoiceCommandActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var output: TextView
    private var tts: TextToSpeech? = null
    private var recognized = ""
    private var audioFlow = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioFlow = intent.getBooleanExtra("intent_audio", false)
        tts = TextToSpeech(this, this)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
        output = TextView(this).apply {
            textSize = 18f
            text = if (audioFlow) "Di el nombre de la persona a quien quieres enviar una nota de voz." else "Pulsa el botón y dicta tu respuesta."
        }
        layout.addView(output)
        layout.addView(Button(this).apply {
            text = "🎙️ EMPEZAR A ESCUCHAR"
            setOnClickListener { listen() }
        })
        layout.addView(Button(this).apply {
            text = "Leer texto dictado"
            setOnClickListener {
                if (recognized.isBlank()) toast("Primero dicta un texto.")
                else tts?.speak(recognized, TextToSpeech.QUEUE_FLUSH, null, "dictation_preview")
            }
        })
        layout.addView(Button(this).apply {
            text = "Confirmar y responder al último mensaje"
            setOnClickListener {
                if (recognized.isBlank()) toast("No hay texto dictado.")
                else if (NotificationReplyStore.sendReply(this@VoiceCommandActivity, recognized)) {
                    output.text = "Respuesta enviada mediante la acción de la notificación."
                    toast("Respuesta enviada.")
                } else {
                    output.text = "No hay una acción de respuesta disponible. Comprueba que la notificación tenga opción de responder."
                    toast("No se encontró una acción RemoteInput válida.")
                }
            }
        })
        layout.addView(Button(this).apply {
            text = "Abrir WhatsApp"
            setOnClickListener { openWhatsApp() }
        })
        layout.addView(Button(this).apply { text = "Cerrar"; setOnClickListener { finish() } })
        setContentView(layout)
        if (audioFlow) output.append("\nDespués de abrir WhatsApp, revisa el chat y controla tú la grabación y el envío.")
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
                "Contacto dictado: $recognized\nPulsa Abrir WhatsApp y confirma manualmente la conversación."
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
