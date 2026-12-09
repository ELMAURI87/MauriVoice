package com.mauridev.maurivoice

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GeminiModel(val id: String, val displayName: String, val description: String) {
    val freeTierListed: Boolean get() = id == "gemini-3.5-flash-lite"
    val label: String get() = if (freeTierListed) "$displayName · GRATIS (según tarifa publicada)" else displayName
}

object GeminiModels {
    fun fetch(context: Context): List<GeminiModel> {
        val key = GeminiKeyStore.read(context) ?: error("Guarda primero tu API Key de Gemini.")
        val found = mutableListOf<GeminiModel>()
        var pageToken: String? = null
        var pages = 0
        do {
            val suffix = pageToken?.let { "&pageToken=" + java.net.URLEncoder.encode(it, "UTF-8") } ?: ""
            val connection = (URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100$suffix").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("x-goog-api-key", key)
            }
            try {
                val status = connection.responseCode
                val response = (if (status in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) {
                    val message = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
                    error(when (status) {
                        401, 403 -> "Google rechazó la clave o el acceso (HTTP $status). $message"
                        429 -> "Límite de consultas alcanzado (HTTP 429). $message"
                        else -> "No se pudo consultar el catálogo (HTTP $status). $message"
                    })
                }
                val json = JSONObject(response)
                val items = json.optJSONArray("models")
                if (items != null) for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
                    val supportsText = (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                    val fullName = item.optString("name")
                    val id = fullName.removePrefix("models/")
                    if (supportsText && id.startsWith("gemini-") && !id.contains("image") && !id.contains("embedding")) {
                        found.add(GeminiModel(id, item.optString("displayName").ifBlank { id }, item.optString("description")))
                    }
                }
                pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() && it != "null" }
            } finally { connection.disconnect() }
            pages++
        } while (pageToken != null && pages < 5)
        return found.distinctBy { it.id }.sortedWith(compareBy<GeminiModel>({ !it.freeTierListed }, { it.displayName.lowercase() }))
    }
}
