package com.mauridev.maurivoice

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.ArrayDeque
import java.util.Locale

class NotificationReaderService : NotificationListenerService(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    private val speechQueue = ArrayDeque<String>()
    private var currentText: String? = null
    private var pausedText: String? = null
    private var controlReceiverRegistered = false
    private val prefs by lazy { getSharedPreferences("maurivoice", MODE_PRIVATE) }

    private val controlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                SpeechControl.ACTION_STOP -> stopCurrentAndQueue()
                SpeechControl.ACTION_PAUSE -> pauseReading()
                SpeechControl.ACTION_RESUME -> resumeReading()
                SpeechControl.ACTION_MUTE -> {
                    prefs.edit().putBoolean("reading_muted", true).apply()
                    stopCurrentAndQueue()
                }
                SpeechControl.ACTION_UNMUTE ->
                    prefs.edit().putBoolean("reading_muted", false).putBoolean("reading_paused", false).apply()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(SpeechControl.ACTION_STOP)
            addAction(SpeechControl.ACTION_PAUSE)
            addAction(SpeechControl.ACTION_RESUME)
            addAction(SpeechControl.ACTION_MUTE)
            addAction(SpeechControl.ACTION_UNMUTE)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(controlReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(controlReceiver, filter)
        }
        controlReceiverRegistered = true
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
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { speakNext() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { speakNext() }
            })
            speakNext()
        }
        prefs.edit().putBoolean("tts_ready", ready).apply()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        if (prefs.getBoolean("reading_muted", false) || prefs.getBoolean("reading_paused", false)) return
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
        val appName = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) { sbn.packageName }
        val spoken = buildString {
            append(appName)
            if (title.isNotBlank()) append(". Mensaje de ").append(title)
            append(". ").append(body)
        }
        synchronized(this) {
            speechQueue.addLast(spoken)
            speakNextLocked()
        }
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

    @Synchronized
    private fun stopCurrentAndQueue() {
        tts?.stop()
        currentText = null
        pausedText = null
        speechQueue.clear()
        prefs.edit().putBoolean("reading_paused", false).apply()
    }

    @Synchronized
    private fun pauseReading() {
        if (currentText != null) pausedText = currentText
        currentText = null
        prefs.edit().putBoolean("reading_paused", true).apply()
        tts?.stop()
    }

    @Synchronized
    private fun resumeReading() {
        prefs.edit().putBoolean("reading_paused", false).apply()
        if (prefs.getBoolean("reading_muted", false)) return
        val saved = pausedText
        pausedText = null
        if (saved != null) {
            currentText = saved
            speakText(saved)
        } else {
            speakNextLocked()
        }
    }

    @Synchronized
    private fun speakNext() {
        speakNextLocked()
    }

    private fun speakNextLocked() {
        if (!ready || currentText != null || prefs.getBoolean("reading_paused", false) ||
            prefs.getBoolean("reading_muted", false) || speechQueue.isEmpty()) return
        val next = speechQueue.removeFirst()
        currentText = next
        speakText(next)
    }

    private fun speakText(text: String) {
        val id = "maurivoice_${System.currentTimeMillis()}"
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (result == TextToSpeech.ERROR) {
            currentText = null
            speakNextLocked()
        }
    }

    override fun onDestroy() {
        prefs.edit().putBoolean("listener_connected", false).apply()
        if (controlReceiverRegistered) {
            try { unregisterReceiver(controlReceiver) } catch (_: Exception) { }
        }
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object { private const val TAG = "MauriVoiceListener" }
}
