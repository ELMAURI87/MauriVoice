package com.mauridev.maurivoice

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log

/**
 * Keeps the latest notification reply action in memory.
 * Android PendingIntent objects are deliberately not persisted to disk.
 */
object NotificationReplyStore {
    @Volatile private var replyIntent: PendingIntent? = null
    @Volatile private var replyInputs: Array<RemoteInput>? = null

    fun save(pendingIntent: PendingIntent, remoteInputs: Array<RemoteInput>) {
        replyIntent = pendingIntent
        replyInputs = remoteInputs
    }

    fun sendReply(context: Context, text: String): Boolean {
        if (text.isBlank()) return false
        val action = replyIntent ?: return false
        val inputs = replyInputs ?: return false
        val resultKey = inputs.firstOrNull()?.resultKey ?: return false
        return try {
            val fillInIntent = Intent()
            val results = Bundle().apply { putCharSequence(resultKey, text) }
            RemoteInput.addResultsToIntent(inputs, fillInIntent, results)
            action.send(context, 0, fillInIntent)
            replyIntent = null
            replyInputs = null
            true
        } catch (error: PendingIntent.CanceledException) {
            Log.w("MauriVoiceReply", "Notification reply action expired", error)
            replyIntent = null
            replyInputs = null
            false
        } catch (error: Exception) {
            Log.e("MauriVoiceReply", "Could not send notification reply", error)
            false
        }
    }
}
