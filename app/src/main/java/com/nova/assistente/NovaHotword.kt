package com.nova.assistente

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.text.Normalizer

/**
 * "Ei Nova": escuta em ciclos curtos com o reconhecedor de voz do Android e acorda quando ouve o nome.
 * Nao e uma palavra de ativacao de verdade (sem biblioteca propria): usa o reconhecedor do sistema,
 * que pode precisar de internet, gastar bateria e fazer um pequeno som a cada ciclo.
 */
class NovaHotword(
    private val ctx: Context,
    private val canListen: () -> Boolean,
    private val onWake: (String) -> Unit
) {
    companion object {
        private val PREFIXED = Regex("""(?:^|[\s,.!?])(?:ei|hey|oi|ola|ok|opa|fala|e ai|eae)[\s,]+nova\b[\s,.:;!?-]*(.*)$""", RegexOption.DOT_MATCHES_ALL)
        private val BARE = Regex("""^[\s,.!?]*nova\b[\s,.:;!?-]*(.*)$""", RegexOption.DOT_MATCHES_ALL)

        fun norm(s: String): String =
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
                .replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

        /** Se o texto chama a Nova, devolve o que veio depois do nome, com a grafia original (pode ser vazio). */
        fun extract(text: String): String? {
            val plain = Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
            // mesmo tamanho do original (letras acentuadas compostas viram uma letra so), entao o indice vale para o texto original
            val same = plain.length == text.length
            val m = PREFIXED.find(plain) ?: BARE.find(plain) ?: return null
            val r = m.groups[1]?.range ?: return ""
            val rest = if (same) text.substring(r) else m.groupValues[1]
            return rest.trim().trimEnd('.', '!', '?', ',')
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var running = false
    private var fired = false

    private val tick = Runnable {
        if (!running) return@Runnable
        if (!canListen()) { schedule(1000); return@Runnable }
        begin()
    }

    val isRunning: Boolean get() = running

    fun start() {
        if (running) return
        running = true
        schedule(300)
    }

    fun stop() {
        running = false
        main.removeCallbacksAndMessages(null)
        destroy()
    }

    /** A Nova vai falar ou ouvir: larga o microfone e volta depois. */
    fun interrupt() {
        destroy()
        if (running) schedule(1500)
    }

    private fun schedule(ms: Long) {
        main.removeCallbacks(tick)
        main.postDelayed(tick, ms)
    }

    private fun destroy() {
        try { rec?.cancel() } catch (_: Exception) {}
        try { rec?.destroy() } catch (_: Exception) {}
        rec = null
    }

    private fun begin() {
        destroy()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { running = false; return }
        fired = false
        val r = try { SpeechRecognizer.createSpeechRecognizer(ctx) } catch (e: Exception) { running = false; return }
        rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onError(error: Int) {
                if (!running || fired) return
                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { running = false; destroy() }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> { destroy(); schedule(5000) }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> { destroy(); schedule(8000) }
                    else -> { destroy(); schedule(400) }
                }
            }

            override fun onResults(results: Bundle?) {
                if (!running || fired) return
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                for (t in list) {
                    val rest = extract(t) ?: continue
                    fired = true
                    destroy()
                    main.post { if (running) onWake(rest) }
                    schedule(3000)
                    return
                }
                destroy()
                schedule(300)
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        try { r.startListening(i) } catch (e: Exception) { destroy(); schedule(3000) }
    }
}
