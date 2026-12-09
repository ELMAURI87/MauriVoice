package com.mauridev.maurivoice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/**
 * User-started, visible microphone service. Android's speech provider may use
 * network processing; EXTRA_PREFER_OFFLINE is only a preference, not a guarantee.
 */
class VoiceWakeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var restarting = false
    private var lastCommandAt = 0L

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopListeningAndSelf(); return START_NOT_STICKY }
            ACTION_START, null -> {
                startForeground(NOTIFICATION_ID, buildNotification("Escucha manos libres activa"))
                getSharedPreferences("maurivoice", MODE_PRIVATE).edit().putBoolean("voice_service_active", true).apply()
                applySilentModeIfEnabled()
                startRecognition()
            }
        }
        return START_STICKY
    }

    private fun startRecognition() {
        if (listening || isDestroyedCompat()) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            updateNotification("Reconocimiento de voz no disponible")
            stopSelf()
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { updateNotification("Escuchando «Mauri»") }
                    override fun onBeginningOfSpeech() { }
                    override fun onRmsChanged(rmsdB: Float) { }
                    override fun onBufferReceived(buffer: ByteArray?) { }
                    override fun onEndOfSpeech() { scheduleRestart(250) }
                    override fun onError(error: Int) {
                        listening = false
                        // Recover from normal end-of-utterance and provider timeouts.
                        scheduleRestart(if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) 0 else 650)
                    }
                    override fun onResults(results: Bundle?) {
                        listening = false
                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        handlePhrase(phrase)
                        scheduleRestart(350)
                    }
                    override fun onPartialResults(partialResults: Bundle?) { }
                    override fun onEvent(eventType: Int, params: Bundle?) { }
                })
            }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            listening = true
            recognizer?.startListening(request)
        } catch (e: Exception) {
            Log.e(TAG, "Could not start speech recognition", e)
            listening = false
            updateNotification("No se pudo iniciar el reconocimiento")
            scheduleRestart(1800)
        }
    }

    private fun handlePhrase(raw: String) {
        val phrase = raw.lowercase(Locale("es", "ES"))
            .replace("á", "a").replace("é", "e").replace("í", "i")
            .replace("ó", "o").replace("ú", "u").trim()
        if (!phrase.startsWith("mauri")) return
        val now = System.currentTimeMillis()
        if (now - lastCommandAt < 1200) return
        lastCommandAt = now
        val command = phrase.removePrefix("mauri").trim().trim(',', '.', ' ')
        when {
            command.contains("pausa") || command.contains("pausar") || command.contains("detente") ||
                command.contains("para") || command.contains("parar") -> {
                SpeechControl.send(this, SpeechControl.ACTION_PAUSE)
                updateNotification("Lectura pausada · di «Mauri continúa»")
            }
            command.contains("continua") || command.contains("reanuda") || command.contains("reanudar") -> {
                SpeechControl.send(this, SpeechControl.ACTION_RESUME)
                updateNotification("Lectura reanudada")
            }
            command.contains("silencio") || command.contains("silencia") || command.contains("calla") -> {
                SpeechControl.send(this, SpeechControl.ACTION_MUTE)
                updateNotification("Silencio activado · di «Mauri activa la lectura»")
            }
            command.contains("activa") || command.contains("activar") || command.contains("reactiva") -> {
                SpeechControl.send(this, SpeechControl.ACTION_UNMUTE)
                updateNotification("Lectura activada")
            }
            command.contains("deten") -> {
                SpeechControl.send(this, SpeechControl.ACTION_STOP)
                updateNotification("Lectura detenida")
            }
            else -> updateNotification("Comando no reconocido: «$raw»")
        }
    }

    private fun scheduleRestart(delay: Long) {
        if (restarting) return
        restarting = true
        handler.postDelayed({
            restarting = false
            if (Build.VERSION.SDK_INT >= 24 && !isDestroyedCompat()) startRecognition()
        }, delay)
    }

    private fun isDestroyedCompat() = false

    private fun applySilentModeIfEnabled() {
        val prefs = getSharedPreferences("maurivoice", MODE_PRIVATE)
        val manager = getSystemService(NotificationManager::class.java)
        if (!prefs.getBoolean("silence_with_dnd", false) || !manager.isNotificationPolicyAccessGranted) return
        if (!prefs.getBoolean("dnd_original_saved", false)) {
            val oldPolicy = manager.notificationPolicy
            prefs.edit()
                .putInt("dnd_original_filter", manager.currentInterruptionFilter)
                .putInt("dnd_original_categories", oldPolicy.priorityCategories)
                .putInt("dnd_original_call_senders", oldPolicy.priorityCallSenders)
                .putInt("dnd_original_message_senders", oldPolicy.priorityMessageSenders)
                .putInt("dnd_original_suppressed", oldPolicy.suppressedVisualEffects)
                .putBoolean("dnd_original_saved", true)
                .apply()
        }
        try {
            val allowCalls = prefs.getBoolean("dnd_allow_calls", false)
            val allowMessages = prefs.getBoolean("dnd_allow_messages", false)
            var categories = 0
            if (allowCalls) categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_CALLS
            if (allowMessages) categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES
            val policy = NotificationManager.Policy(
                categories,
                NotificationManager.Policy.PRIORITY_SENDERS_ANYONE,
                NotificationManager.Policy.PRIORITY_SENDERS_ANYONE,
                0
            )
            manager.setNotificationPolicy(policy)
            manager.setInterruptionFilter(
                if (allowCalls || allowMessages) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALARMS
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "No permission to change interruption filter", e)
        }
    }

    private fun stopListeningAndSelf() {
        getSharedPreferences("maurivoice", MODE_PRIVATE).edit().putBoolean("voice_service_active", false).apply()
        restoreInterruptionFilter(this)
        handler.removeCallbacksAndMessages(null)
        listening = false
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) { }
        recognizer = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Control por voz MauriVoice", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Indica cuándo MauriVoice mantiene activo el micrófono para escuchar comandos."
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(message: String): Notification {
        val stopIntent = PendingIntent.getService(this, 2, Intent(this, VoiceWakeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val openIntent = PendingIntent.getActivity(this, 3, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("MauriVoice · manos libres")
            .setContentText(message)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause, "Apagar micrófono", stopIntent).build())
        if (Build.VERSION.SDK_INT >= 16) return builder.build()
        @Suppress("DEPRECATION")
        return builder.getNotification()
    }
    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        getSharedPreferences("maurivoice", MODE_PRIVATE).edit().putBoolean("voice_service_active", false).apply()
        restoreInterruptionFilter(this)
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) { }
        recognizer = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun restoreInterruptionFilter(context: android.content.Context) {
            val prefs = context.getSharedPreferences("maurivoice", MODE_PRIVATE)
            if (!prefs.getBoolean("dnd_original_saved", false)) return
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.isNotificationPolicyAccessGranted) {
                try {
                    val oldPolicy = NotificationManager.Policy(
                        prefs.getInt("dnd_original_categories", 0),
                        prefs.getInt("dnd_original_call_senders", NotificationManager.Policy.PRIORITY_SENDERS_ANYONE),
                        prefs.getInt("dnd_original_message_senders", NotificationManager.Policy.PRIORITY_SENDERS_ANYONE),
                        prefs.getInt("dnd_original_suppressed", 0)
                    )
                    manager.setNotificationPolicy(oldPolicy)
                    manager.setInterruptionFilter(prefs.getInt("dnd_original_filter", NotificationManager.INTERRUPTION_FILTER_ALL))
                }
                catch (e: SecurityException) { Log.w(TAG, "Could not restore previous interruption filter", e) }
            }
            prefs.edit().remove("dnd_original_saved").remove("dnd_original_filter").remove("dnd_original_categories").remove("dnd_original_call_senders").remove("dnd_original_message_senders").remove("dnd_original_suppressed").apply()
        }

        const val ACTION_START = "com.mauridev.maurivoice.voice.START"
        const val ACTION_STOP = "com.mauridev.maurivoice.voice.STOP"
        private const val TAG = "MauriVoiceWake"
        private const val CHANNEL_ID = "maurivoice_voice_control"
        private const val NOTIFICATION_ID = 7402
    }
}