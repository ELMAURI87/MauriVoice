package com.mauridev.maurivoice

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class GeminiActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var keyInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var sourceInput: EditText
    private lateinit var resultView: TextView
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
        }
        fun heading(text: String, size: Float = 18f) {
            root.addView(TextView(this).apply { this.text = text; textSize = size })
        }
        fun field(hint: String, multiline: Boolean = false): EditText {
            return EditText(this).apply {
                this.hint = hint
                inputType = if (multiline) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    else InputType.TYPE_CLASS_TEXT
                if (multiline) {
                    minLines = 4
                    gravity = android.view.Gravity.TOP
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                root.addView(this)
            }
        }
        fun button(label: String, action: () -> Unit) {
            root.addView(Button(this).apply { text = label; setOnClickListener { action() } })
        }

        heading("MauriVoice AI", 26f)
        heading("Tu clave personal de Gemini", 18f)
        keyInput = field("Pega aquí tu API Key (no se mostrará después de guardarla)")
        keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        button("GUARDAR CLAVE CIFRADA") {
            val key = keyInput.text.toString().trim()
            if (key.isBlank()) toast("Pega primero tu API Key.")
            else try {
                GeminiKeyStore.save(this, key)
                keyInput.text.clear()
                statusView.text = "API Key guardada cifrada en este dispositivo."
                toast("Clave guardada.")
            } catch (e: Exception) { toast("No se pudo guardar la clave: ${e.message}") }
        }
        button("BORRAR MI API KEY") {
            GeminiKeyStore.delete(this)
            keyInput.text.clear()
            statusView.text = "API Key eliminada de este dispositivo."
            toast("Clave eliminada.")
        }

        heading("\nModelo Gemini", 18f)
        modelInput = field("Modelo", false).apply { setText("gemini-2.5-flash") }
        heading("\nTexto que quieres analizar", 18f)
        sourceInput = field("Pega aquí un mensaje o conversación. No se envía nada hasta que pulses una función.", true)

        button("RESUMIR TEXTO") {
            runGemini("Resume en español el texto de forma clara y breve. No inventes datos.")
        }
        button("TRADUCIR AL ESPAÑOL") {
            runGemini("Traduce al español natural conservando el sentido, nombres y cifras.")
        }
        button("PREPARAR RESPUESTA") {
            runGemini("Redacta una respuesta breve, natural y respetuosa en español. Devuelve solo el borrador y no afirmes que lo has enviado.")
        }
        button("EXPLICAR MENSAJE") {
            runGemini("Explica en español qué quiere decir el texto y si contiene alguna pregunta o petición. No inventes contexto.")
        }

        heading("\nResultado", 18f)
        statusView = TextView(this).apply { textSize = 14f; text = if (GeminiKeyStore.isConfigured(this@GeminiActivity)) "API Key configurada." else "Falta configurar la API Key." }
        root.addView(statusView)
        resultView = TextView(this).apply { textSize = 16f; setTextIsSelectable(true); text = "Aquí aparecerán los resultados." }
        root.addView(resultView)
        button("CERRAR") { finish() }
        setContentView(root)
    }

    private fun runGemini(instruction: String) {
        val text = sourceInput.text.toString().trim()
        val model = modelInput.text.toString().trim()
        if (text.isBlank()) { toast("Pega primero el texto que quieres analizar."); return }
        statusView.text = "Conectando con Gemini…"
        resultView.text = ""
        executor.execute {
            try {
                val result = GeminiClient.generate(this, text, instruction, model)
                runOnUiThread {
                    resultView.text = result
                    statusView.text = "Respuesta recibida. Revisa el borrador antes de utilizarlo."
                }
            } catch (e: Exception) {
                runOnUiThread { statusView.text = e.message ?: "No se pudo conectar con Gemini." }
            }
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
