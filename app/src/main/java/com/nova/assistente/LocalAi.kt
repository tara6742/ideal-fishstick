package com.nova.assistente

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.runBlocking

/**
 * IA que roda dentro do celular (Gemini Nano, pelo app AICore do Google).
 * Não usa internet nem chave, mas só funciona em celulares compatíveis, e o modelo é pequeno:
 * serve para conversa simples, não para programar nem para pesquisas.
 * Chamar sempre fora da thread principal.
 */
class LocalAi {

    companion object {
        const val UNSUPPORTED =
            "Este celular não tem a IA embutida do Google, então não consigo conversar sem a chave da API. " +
                "Os comandos do celular continuam funcionando normalmente."
    }

    private val model by lazy { Generation.getClient() }

    fun ask(question: String, persona: String): String {
        return try {
            runBlocking { answer(question, persona) }
        } catch (e: Throwable) {
            UNSUPPORTED
        }
    }

    private suspend fun answer(question: String, persona: String): String {
        when (model.checkStatus()) {
            FeatureStatus.AVAILABLE -> {}
            FeatureStatus.DOWNLOADABLE -> {
                var ok = false
                model.download().collect { status ->
                    when (status) {
                        DownloadStatus.DownloadCompleted -> ok = true
                        else -> {}
                    }
                }
                if (!ok) return "Não consegui baixar a IA do celular agora. Verifique a internet e tente de novo."
            }
            FeatureStatus.DOWNLOADING ->
                return "A IA do celular ainda está sendo baixada. Tente de novo em alguns minutos."
            else -> return UNSUPPORTED
        }

        val prompt = persona + " Responda em português do Brasil, em no máximo três frases curtas, " +
            "sem markdown, listas, emojis ou símbolos, porque sua resposta será lida em voz alta.\n\n" +
            "Pergunta do usuário: " + question
        val response = model.generateContent(prompt)
        val text = response.candidates.firstOrNull()?.text.orEmpty().trim()
        return if (text.isEmpty()) "Não consegui formular uma resposta." else text
    }
}
