package com.mauridev.maurivoice

import android.app.Activity
import android.content.Intent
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
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,32,32,32) }
        output = TextView(this).apply {
            textSize = 18f
            text = if (audioFlow) "Di el nombre del contacto al que deseas enviar una nota de voz." else "Pulsa y dicta tu respuesta."
        }
        layout.addView(output)
        layout.addView(Button(this).apply {
            text = "Escuchar / dictar"
            setOnClickListener { listen() }
        })
        layout.addView(Button(this).apply {
            text = "Abrir WhatsApp con el contacto reconocido"
            setOnClickListener { openWhatsApp() }
        })
        layout.addView(Button(this).apply { text = "Cerrar"; setOnClickListener { finish() } })
        setContentView(layout)
        if (audioFlow) listen()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("es", "ES")
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "No hay reconocimiento de voz disponible.", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (audioFlow) "¿A quién deseas enviar el audio?" else "Dicta tu respuesta")
        }
        startActivityForResult(intent, 44)
    }

    @Deprecated("Deprecated by Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 44 && resultCode == RESULT_OK) {
            recognized = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            output.text = if (audioFlow) "Contacto indicado: $recognized\nRevisa el nombre y abre WhatsApp." else "Texto dictado:\n$recognized"
            if (!audioFlow) tts?.speak("Has dictado: $recognized", TextToSpeech.QUEUE_FLUSH, null, "preview")
        }
    }

    private fun openWhatsApp() {
        if (recognized.isBlank()) {
            Toast.makeText(this, "Primero dicta el nombre del contacto.", Toast.LENGTH_SHORT).show()
            return
        }
        val launch = packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (launch != null) startActivity(launch)
        else Toast.makeText(this, "WhatsApp no está instalado.", Toast.LENGTH_LONG).show()
        output.text = "WhatsApp abierto. Busca y confirma el chat de: $recognized. En modo semiautomático, inicia la grabación desde WhatsApp."
    }
    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
