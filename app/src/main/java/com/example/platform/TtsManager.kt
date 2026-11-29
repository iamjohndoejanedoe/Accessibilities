package com.example.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TtsManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var enabled = true
    private var rate = 1.2f

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.US)
            isReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setSpeechRate(rate)
        } else {
            Log.w("TtsManager", "TextToSpeech initialization failed with status $status")
        }
    }

    fun updateConfig(enabled: Boolean, speechRate: Float) {
        this.enabled = enabled
        this.rate = speechRate.coerceIn(0.6f, 2.2f)
        if (!enabled) {
            tts?.stop()
        } else if (isReady) {
            tts?.setSpeechRate(this.rate)
        }
    }

    fun speak(text: String, flush: Boolean = true) {
        if (!enabled || !isReady || text.isBlank()) return
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.setSpeechRate(rate)
        tts?.speak(text, mode, null, "utt_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
