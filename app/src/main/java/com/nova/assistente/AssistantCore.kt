package com.nova.assistente

import android.content.SharedPreferences

/**
 * Cérebro de respostas usado pela bolha flutuante (mesma ordem do app principal):
 * Claude (se houver chave) > cérebro próprio > internet pública > IA do celular > IA gratuita (se ligada).
 * Chamar sempre fora da thread principal.
 */
class AssistantCore(private val prefs: SharedPreferences) {

    private fun name(): String = (prefs.getString("assistant_name", "Nova") ?: "Nova").ifBlank { "Nova" }

    private fun persona(): String {
        val p = prefs.getString("personality", "").orEmpty().trim()
        return "Seu nome é ${name()}." + (if (p.isNotEmpty()) " Personalidade e estilo: $p" else "")
    }

    private val brain = NovaBrain(prefs) { name() }
    private val web = NovaWeb()
    private val local = LocalAi()
    private val free = FreeAi()
    private val claude = ClaudeClient(
        { prefs.getString("api_key", "") ?: "" },
        { persona() },
        { prefs.getBoolean("websearch", true) }
    )

    fun ask(text: String): String {
        val key = prefs.getString("api_key", "").orEmpty().trim()
        if (key.isNotEmpty()) return claude.ask(text)

        brain.answer(text)?.let { return it }

        if (prefs.getBoolean("web_free", true)) {
            val w = web.answer(text, prefs.getString("user_city", "").orEmpty())
            if (w != null) return w
        }

        val l = local.ask(text, persona())
        if (l != LocalAi.UNSUPPORTED) return l

        if (!prefs.getBoolean("free_ai", false)) return brain.unknown()
        return free.ask(text, persona())
    }
}
