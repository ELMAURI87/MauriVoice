package com.mauridev.maurivoice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Small REST client. Call from a worker thread only.
 * Sends only the text explicitly supplied by the user from the AI screen.
 */
object GeminiClient {
    private const val DEFAULT_MODEL = "gemini-2.5-flash"

    fun generate(context: Context, userText: String, instruction: String, model: String = DEFAULT_MODEL): String {
        require(userText.isNotBlank()) { "Escribe o pega primero un texto." }
        val apiKey = GeminiKeyStore.read(context) ?: throw IllegalStateException("Configura primero tu API Key de Gemini.")
        val safeModel = model.trim().ifBlank { DEFAULT_MODEL }
        require(safeModel.matches(Regex("[A-Za-z0-9._-]{2,80}"))) { "Nombre de modelo no válido." }

        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent")
        val requestText = "$instruction\n\nTexto proporcionado por el usuario:\n$userText"
        val body = JSONObject()
            .put("contents", JSONArray().put(
                JSONObject().put("role", "user").put(
                    "parts", JSONArray().put(JSONObject().put("text", requestText))
                )
            ))
            .put("generationConfig", JSONObject().put("temperature", 0.4).put("maxOutputTokens", 700))

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = try {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                } catch (_: Exception) { null }
                throw IllegalStateException(when (status) {
                    400 -> "Solicitud no válida. Revisa el modelo seleccionado. $detail"
                    401, 403 -> "Gemini rechazó la clave o los permisos. Comprueba tu API Key. $detail"
                    429 -> "Has alcanzado un límite o cuota de Gemini. Prueba más tarde. $detail"
                    else -> "Error de Gemini ($status). $detail"
                })
            }
            val json = JSONObject(responseText)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini no devolvió una respuesta.")
            val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("La respuesta de Gemini está vacía.")
            val result = buildString {
                for (i in 0 until parts.length()) {
                    val text = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (text.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(text)
                    }
                }
            }.trim()
            if (result.isBlank()) throw IllegalStateException("Gemini no generó texto.")
            return result
        } finally {
            connection.disconnect()
        }
    }
}
