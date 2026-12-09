package com.mauridev.maurivoice

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class GeminiActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var keyInput: EditText
    private lateinit var modelSpinner: Spinner
    private lateinit var sourceInput: EditText
    private lateinit var resultView: TextView
    private lateinit var statusView: TextView
    private lateinit var modelStatus: TextView
    private var models: List<GeminiModel> = emptyList()
    private var selectedModelId = GeminiClient.DEFAULT_MODEL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MauriUi.applyDarkSystemBars(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 24)
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0B1020.toInt(), 0xFF172544.toInt(), 0xFF0B1020.toInt())
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        content.addView(MauriUi.eyebrow(this, "MAURIVOICE  /  INTELIGENCIA ARTIFICIAL"))
        content.addView(MauriUi.gap(this, 8))
        content.addView(MauriUi.text(this, "Inteligencia a tu manera", 29f, MauriUi.TEXT, true))
        content.addView(MauriUi.text(this, "Tu asistente privado con Gemini", 14f, MauriUi.MUTED))
        content.addView(MauriUi.gap(this, 20))

        val keyCard = MauriUi.card(this)
        keyCard.addView(MauriUi.eyebrow(this, "01  ·  CONEXIÓN SEGURA"))
        keyCard.addView(MauriUi.gap(this, 8))
        keyCard.addView(MauriUi.text(this, "Tu API Key", 19f, MauriUi.TEXT, true))
        keyCard.addView(MauriUi.text(this, "Se guarda cifrada en este dispositivo. Nunca la incluyas en GitHub.", 13f, MauriUi.MUTED))
        keyInput = EditText(this).apply {
            hint = "Pega tu API Key de Google AI Studio"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(MauriUi.TEXT); setHintTextColor(MauriUi.MUTED)
            background = MauriUi.rounded(0xFF202C45.toInt(), 16, 0xFF3B4D70.toInt())
            setPadding(16, 12, 16, 12)
        }
        keyCard.addView(MauriUi.gap(this, 10)); keyCard.addView(keyInput)
        keyCard.addView(MauriUi.gap(this, 8))
        keyCard.addView(MauriUi.button(this, "Guardar clave cifrada", true) {
            val key = keyInput.text.toString().trim()
            if (key.isBlank()) toast("Pega primero tu API Key.")
            else try {
                GeminiKeyStore.save(this, key); keyInput.text.clear()
                statusView.text = "Clave guardada de forma cifrada en este dispositivo."
                toast("API Key guardada.")
                loadModels()
            } catch (e: Exception) { toast("No se pudo guardar la clave: ${e.message}") }
        })
        keyCard.addView(MauriUi.button(this, "Eliminar mi API Key") {
            GeminiKeyStore.delete(this); keyInput.text.clear()
            models = emptyList(); updateModelSpinner()
            statusView.text = "API Key eliminada de este dispositivo."
        })
        content.addView(keyCard)
        content.addView(MauriUi.gap(this, 16))

        val modelCard = MauriUi.card(this)
        modelCard.addView(MauriUi.eyebrow(this, "02  ·  MODELOS"))
        modelCard.addView(MauriUi.gap(this, 8))
        modelCard.addView(MauriUi.text(this, "Elige tu modelo", 19f, MauriUi.TEXT, true))
        modelCard.addView(MauriUi.text(this, "Consulta el catálogo real de Google y muestra los modelos compatibles con generación de texto.", 13f, MauriUi.MUTED))
        modelSpinner = Spinner(this).apply { background = MauriUi.rounded(0xFF202C45.toInt(), 16, 0xFF3B4D70.toInt()); setPadding(12, 8, 12, 8) }
        modelCard.addView(MauriUi.gap(this, 10)); modelCard.addView(modelSpinner)
        modelStatus = MauriUi.text(this, "Pulsa actualizar para consultar los modelos de tu API Key.", 12f, MauriUi.MUTED)
        modelCard.addView(MauriUi.gap(this, 8)); modelCard.addView(modelStatus)
        modelCard.addView(MauriUi.gap(this, 8))
        modelCard.addView(MauriUi.button(this, "↻  Actualizar modelos", true) { loadModels() })
        modelCard.addView(MauriUi.text(this, "La API de Google no indica la cuota gratuita disponible para cada proyecto. Se marca el modelo que figura en la tarifa gratuita pública; el acceso real depende de tu proyecto y sus límites.", 11f, MauriUi.MUTED))
        content.addView(modelCard)
        content.addView(MauriUi.gap(this, 16))

        val taskCard = MauriUi.card(this)
        taskCard.addView(MauriUi.eyebrow(this, "03  ·  HERRAMIENTAS IA"))
        taskCard.addView(MauriUi.gap(this, 8))
        taskCard.addView(MauriUi.text(this, "¿Qué hacemos con el texto?", 19f, MauriUi.TEXT, true))
        sourceInput = EditText(this).apply {
            hint = "Pega aquí un mensaje o conversación. No se envía nada hasta que pulses una herramienta."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 5; gravity = Gravity.TOP
            setTextColor(MauriUi.TEXT); setHintTextColor(MauriUi.MUTED)
            background = MauriUi.rounded(0xFF202C45.toInt(), 16, 0xFF3B4D70.toInt())
            setPadding(16, 14, 16, 14)
        }
        taskCard.addView(MauriUi.gap(this, 10)); taskCard.addView(sourceInput)
        taskCard.addView(MauriUi.gap(this, 8))
        taskCard.addView(MauriUi.button(this, "Resumir texto", true) { runGemini("Resume en español el texto de forma clara y breve. No inventes datos.") })
        taskCard.addView(MauriUi.button(this, "Traducir al español") { runGemini("Traduce al español natural conservando el sentido, nombres y cifras.") })
        taskCard.addView(MauriUi.button(this, "Preparar respuesta") { runGemini("Redacta una respuesta breve, natural y respetuosa en español. Devuelve solo el borrador y no afirmes que lo has enviado.") })
        taskCard.addView(MauriUi.button(this, "Explicar mensaje") { runGemini("Explica en español qué quiere decir el texto y si contiene alguna pregunta o petición. No inventes contexto.") })
        content.addView(taskCard)
        content.addView(MauriUi.gap(this, 16))

        val resultCard = MauriUi.card(this)
        resultCard.addView(MauriUi.eyebrow(this, "04  ·  RESULTADO"))
        statusView = MauriUi.text(this, if (GeminiKeyStore.isConfigured(this)) "API Key configurada." else "Falta configurar la API Key.", 13f, MauriUi.MUTED)
        resultCard.addView(MauriUi.gap(this, 8)); resultCard.addView(statusView)
        resultView = MauriUi.text(this, "Aquí aparecerán tus resultados.", 16f, MauriUi.TEXT)
        resultView.setTextIsSelectable(true)
        resultCard.addView(MauriUi.gap(this, 10)); resultCard.addView(resultView)
        content.addView(resultCard)
        content.addView(MauriUi.gap(this, 14))
        content.addView(MauriUi.button(this, "Volver al inicio") { finish() })
        setContentView(scroll)
        if (GeminiKeyStore.isConfigured(this)) loadModels() else updateModelSpinner()
    }

    private fun updateModelSpinner() {
        val names = if (models.isEmpty()) listOf("Sin modelos cargados · actualiza el catálogo") else models.map { it.label + "  [" + it.id + "]" }
        modelSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        if (models.isNotEmpty()) {
            val idx = models.indexOfFirst { it.id == selectedModelId }.takeIf { it >= 0 } ?: 0
            modelSpinner.setSelection(idx); selectedModelId = models[idx].id
        }
        modelSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position in models.indices) {
                    selectedModelId = models[position].id
                    getSharedPreferences("maurivoice", MODE_PRIVATE).edit().putString("gemini_model", selectedModelId).apply()
                }
            }
        }
    }

    private fun loadModels() {
        if (!GeminiKeyStore.isConfigured(this)) { modelStatus.text = "Guarda primero tu API Key."; return }
        modelStatus.text = "Consultando catálogo de Google…"
        executor.execute {
            try {
                val found = GeminiModels.fetch(this)
                runOnUiThread {
                    models = found
                    selectedModelId = getSharedPreferences("maurivoice", MODE_PRIVATE).getString("gemini_model", GeminiClient.DEFAULT_MODEL) ?: GeminiClient.DEFAULT_MODEL
                    updateModelSpinner()
                    modelStatus.text = if (found.isEmpty()) "Google no devolvió modelos compatibles." else "${found.size} modelos compatibles encontrados. El distintivo GRATIS se basa en la tarifa pública, no garantiza cuota en tu proyecto."
                }
            } catch (e: Exception) { runOnUiThread { modelStatus.text = e.message ?: "No se pudo cargar el catálogo." } }
        }
    }

    private fun runGemini(instruction: String) {
        val source = sourceInput.text.toString().trim()
        if (source.isBlank()) { toast("Pega primero el texto que quieres analizar."); return }
        if (!GeminiKeyStore.isConfigured(this)) { toast("Configura primero tu API Key."); return }
        statusView.text = "Conectando con ${selectedModelId}…"
        resultView.text = "Procesando…"
        executor.execute {
            try {
                val result = GeminiClient.generate(this, source, instruction, selectedModelId)
                runOnUiThread {
                    resultView.text = result
                    statusView.text = "Respuesta recibida. Revisa el borrador antes de utilizarlo."
                }
            } catch (e: Exception) { runOnUiThread { statusView.text = e.message ?: "No se pudo conectar con Gemini."; resultView.text = "No se ha generado ningún resultado." } }
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
}
