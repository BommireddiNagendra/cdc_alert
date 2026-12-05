package com.example.cdcalert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class NoticeListener : NotificationListenerService(), TextToSpeech.OnInitListener {

    companion object {
        // Change this if the group name differs (case-insensitive match)
        const val GROUP_NAME = "CDC notice board"
        const val REPEAT_TIMES = 2

        val TELEGRAM_PACKAGES = setOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.telegram.plus",
            "org.thunderdog.challegram"
        )
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val seen = LinkedHashSet<String>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (tts == null) tts = TextToSpeech(applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM) // loud, bypasses media volume
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            ttsReady = true
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in TELEGRAM_PACKAGES) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()

        val isTarget = listOf(title, convTitle, subText).any {
            it.contains(GROUP_NAME, ignoreCase = true)
        }
        if (!isTarget || text.isBlank()) return

        // Avoid speaking the same notification update twice
        val key = "${sbn.key}|$text"
        synchronized(seen) {
            if (!seen.add(key)) return
            if (seen.size > 50) seen.remove(seen.first())
        }

        speak("Notice from $GROUP_NAME. $text")
    }

    private fun speak(message: String) {
        if (!ttsReady) return
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.setStreamVolume(
            AudioManager.STREAM_ALARM,
            am.getStreamMaxVolume(AudioManager.STREAM_ALARM),
            0
        )
        repeat(REPEAT_TIMES) { i ->
            tts?.speak(message, TextToSpeech.QUEUE_ADD, null, "cdc_${System.nanoTime()}_$i")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
