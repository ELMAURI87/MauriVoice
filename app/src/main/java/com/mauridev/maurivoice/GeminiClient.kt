package com.mauridev.maurivoice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    fun generate(context: Context, userText: String, instruction: String, model: String = DEFAULT_MODEL): String {
        require(userText.isNotBlank()) { "Escribe o pega primero un texto." }
        val apiKey = GeminiKeyStore.read(context) ?: throw IllegalStateException("Configura primero tu API Key de Gemini.")
        val safeModel = model.trim().ifBlank { DEFAULT_MODEL }
        require(safeModel.matches(Regex("[A-Za-z0-9._-]{2,80}"))) { "Nombre de modelo no válido." }
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent")
        val requestText = "$instruction\n\nTexto proporcionado por el usuario:\n$userText"
        val body = JSONObject().put("contents", JSONArray().put(
            JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", requestText)))
        )).put("generationConfig", JSONObject().put("temperature", 0.4).put("maxOutputTokens", 700))
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 30000; doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val responseText = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(responseText).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(when (status) {
                    400 -> "Solicitud no válida para $safeModel. $detail"
                    401, 403 -> "Google rechazó la clave o el acceso del proyecto (HTTP $status). $detail"
                    404 -> "El modelo $safeModel ya no está disponible para esta solicitud. Actualiza el catálogo y elige otro. $detail"
                    429 -> "Se alcanzó el límite o cuota del proyecto (HTTP 429). $detail"
                    503 -> "El modelo está temporalmente saturado. Inténtalo más tarde. $detail"
                    else -> "Error de Gemini ($status). $detail"
                })
            }
            val candidates = JSONObject(responseText).optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini no devolvió una respuesta.")
            val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("La respuesta de Gemini está vacía.")
            val result = buildString {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotBlank()) { if (isNotEmpty()) append("\n"); append(partText) }
                }
            }.trim()
            if (result.isBlank()) throw IllegalStateException("Gemini no generó texto.")
            return result
        } finally { connection.disconnect() }
    }
}
