package com.mauridev.maurivoice

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class NotificationReaderService : NotificationListenerService(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) tts?.language = Locale("es", "ES")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!ready || sbn.packageName == packageName) return
        if (!prefs.getBoolean("app_${sbn.packageName}", false)) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (text.isBlank()) return
        val spoken = if (title.isBlank()) text else "Mensaje de $title. $text"
        tts?.speak(spoken, TextToSpeech.QUEUE_ADD, null, "notif_${sbn.id}_${sbn.postTime}")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
