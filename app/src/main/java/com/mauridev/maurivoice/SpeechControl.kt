package com.mauridev.maurivoice

import android.content.Context
import android.content.Intent

/** Commands sent from the UI to the notification-reading service. */
object SpeechControl {
    const val ACTION_STOP = "com.mauridev.maurivoice.action.STOP"
    const val ACTION_PAUSE = "com.mauridev.maurivoice.action.PAUSE"
    const val ACTION_RESUME = "com.mauridev.maurivoice.action.RESUME"
    const val ACTION_MUTE = "com.mauridev.maurivoice.action.MUTE"
    const val ACTION_UNMUTE = "com.mauridev.maurivoice.action.UNMUTE"

    fun send(context: Context, action: String) {
        context.sendBroadcast(Intent(action).setPackage(context.packageName))
    }
}
