package com.mauridev.maurivoice

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class NotificationReaderService : NotificationListenerService(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(applicationContext, this)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        prefs.edit().putBoolean("listener_connected", true).apply()
        Log.i(TAG, "Notification listener connected")
    }

    override fun onListenerDisconnected() {
        prefs.edit().putBoolean("listener_connected", false).apply()
        super.onListenerDisconnected()
    }

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            val result = tts?.setLanguage(Locale("es", "ES"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.getDefault()
            }
        }
        prefs.edit().putBoolean("tts_ready", ready).apply()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val readAll = prefs.getBoolean("read_all_apps", true)
        val appAllowed = prefs.getBoolean("app_${sbn.packageName}", false)
        if (!readAll && !appAllowed) return

        val notification = sbn.notification
        val extras = notification.extras ?: return
        val title = (extras.getCharSequence(Notification.EXTRA_TITLE_BIG)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()

        val textParts = mutableListOf<String>()
        extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()?.let { if (it.isNotBlank()) textParts.add(it) }
        extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.let { if (it.isNotBlank()) textParts.add(it) }
        extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach {
            it?.toString()?.trim()?.let { line -> if (line.isNotBlank()) textParts.add(line) }
        }
        @Suppress("DEPRECATION")
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        messages?.forEach { item ->
            val bundle = item as? android.os.Bundle ?: return@forEach
            val message = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (message.isNotBlank()) textParts.add(message)
        }

        val body = textParts.distinct().lastOrNull().orEmpty()
        if (body.isBlank()) return

        captureReplyAction(notification)
        if (!ready) {
            Log.w(TAG, "TTS not ready; notification skipped")
            return
        }
        val appName = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) { sbn.packageName }
        val spoken = buildString {
            append(appName)
            if (title.isNotBlank()) append(". Mensaje de ").append(title)
            append(". ").append(body)
        }
        tts?.speak(spoken, TextToSpeech.QUEUE_ADD, null, "notif_${sbn.key}_${sbn.postTime}")
    }

    private fun captureReplyAction(notification: Notification) {
        val actions = notification.actions ?: return
        for (action in actions.reversed()) {
            val remoteInputs = action.remoteInputs ?: continue
            if (remoteInputs.isEmpty()) continue
            NotificationReplyStore.save(action.actionIntent, remoteInputs)
            return
        }
    }

    override fun onDestroy() {
        prefs.edit().putBoolean("listener_connected", false).apply()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object { private const val TAG = "MauriVoiceListener" }
}
