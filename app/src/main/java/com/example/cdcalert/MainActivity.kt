package com.example.cdcalert

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        root.addView(TextView(this).apply {
            text = "CDC Notice Alert\n\n1. Grant notification access\n2. Disable battery optimisation\n3. Keep Telegram notifications ON (unmuted) for the group"
            textSize = 16f
        })

        root.addView(Button(this).apply {
            text = "1. Grant notification access"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        })

        root.addView(Button(this).apply {
            text = "2. Disable battery optimisation"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }
        })

        root.addView(Button(this).apply {
            text = "Test voice"
            setOnClickListener {
                tts?.shutdown()
                tts = TextToSpeech(this@MainActivity) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.speak(
                            "Notice from ${NoticeListener.GROUP_NAME}. This is a test.",
                            TextToSpeech.QUEUE_FLUSH, null, "test"
                        )
                    }
                }
            }
        })

        setContentView(root)
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
