package com.nova.assistente

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Voz da Nova: usa o motor de texto-para-fala do próprio Android, em português do Brasil. */
class Speaker(context: Context, private val onReady: () -> Unit = {}) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false

    @Volatile
    private var whenDone: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val result = tts.setLanguage(Locale("pt", "BR"))
        ready = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        tts.setSpeechRate(1.0f)
        tts.setPitch(0.95f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                whenDone?.invoke()
            }

            @Suppress("OVERRIDE_DEPRECATION")
            override fun onError(utteranceId: String?) {
                whenDone?.invoke()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                whenDone?.invoke()
            }
        })
        onReady()
    }

    /** Fala o texto. [done] roda (em outra thread) quando terminar. */
    fun speak(text: String, done: (() -> Unit)? = null) {
        whenDone = done
        if (!ready) {
            done?.invoke()
            return
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nova-" + System.nanoTime())
    }

    fun stop() {
        whenDone = null
        tts.stop()
    }

    fun shutdown() {
        whenDone = null
        tts.stop()
        tts.shutdown()
    }
}
