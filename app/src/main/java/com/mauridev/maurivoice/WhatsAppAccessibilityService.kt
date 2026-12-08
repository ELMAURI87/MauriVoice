package com.mauridev.maurivoice

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Punto de extensión para automatización asistida.
 * No pulsa controles por coordenadas ni envía mensajes sin consentimiento.
 * WhatsApp cambia etiquetas y jerarquía entre versiones; debe validarse en dispositivo.
 */
class WhatsAppAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // En esta versión inicial solo observa cambios de ventana.
    }
    override fun onInterrupt() = Unit

    fun findNodeByDescription(root: AccessibilityNodeInfo?, candidates: List<String>): AccessibilityNodeInfo? {
        if (root == null) return null
        val description = root.contentDescription?.toString()?.lowercase().orEmpty()
        if (candidates.any { description.contains(it.lowercase()) }) return root
        for (i in 0 until root.childCount) {
            val found = findNodeByDescription(root.getChild(i), candidates)
            if (found != null) return found
        }
        return null
    }
}
