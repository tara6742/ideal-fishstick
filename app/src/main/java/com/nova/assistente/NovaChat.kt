package com.nova.assistente

import android.content.SharedPreferences

/**
 * Caminho de resposta da Nova sem chave, compartilhado pelo app e pela bolha:
 * comandos de aprender > conversa (fale mais, e ele?) > cérebro próprio > o que já aprendeu >
 * internet (Wikipédia, DuckDuckGo) > IA do celular > IA gratuita (se ligada).
 * Chamar fora da thread principal.
 */
class NovaChat(
    private val prefs: SharedPreferences,
    private val brain: NovaBrain,
    private val web: NovaWeb,
    private val local: LocalAi,
    private val free: FreeAi,
    private val persona: () -> String
) {
    private val learn = NovaLearn(prefs)

    private val LEARN = Regex("^(?:aprenda|aprende|estude|estuda)\\s+(?:sobre|a respeito de|tudo sobre)\\s+(.+)$", RegexOption.IGNORE_CASE)

    fun ask(raw: String): String {
        val n = NovaBrain.norm(raw)

        command(raw, n)?.let { return it }

        val c = NovaContext.chat(n)
        if (c != null) {
            if (c != NovaContext.MORE) return c
            if (!prefs.getBoolean("web_free", true)) {
                return "A internet está desligada nos Ajustes, então só sei o que já te contei."
            }
            val s = NovaContext.subject
            val r = web.more(s)
            val t = web.lastTitle
            if (t != null) learn.save(s, t, web.lastText.orEmpty())
            return r
        }

        return route(NovaContext.rewrite(raw))
    }

    private fun command(raw: String, n: String): String? {
        LEARN.find(raw.trim().trimEnd('?', '.', '!'))?.let { m ->
            val subject = m.groupValues[1].trim()
            if (subject.length < 2) return null
            if (!prefs.getBoolean("web_free", true)) return "A internet está desligada nos Ajustes."
            val f = web.learn(subject)
                ?: return "Não consegui aprender sobre $subject agora. Pode ser falta de internet ou não achei nada."
            learn.save(NovaContext.guess(subject).ifBlank { subject }, f.title, f.text)
            NovaContext.remember(subject, f.title)
            val resumo = f.text.take(260).let { t -> t.substring(0, (t.lastIndexOf('.') + 1).takeIf { it > 60 } ?: t.length) }
            return "Aprendi sobre ${f.title}. Guardei no celular e agora respondo até sem internet. Resumo: $resumo"
        }
        if (Regex("\\bo que (voce )?(ja )?aprendeu\\b.*\\b(internet|sozinha)\\b|\\bo que voce sabe da internet\\b").containsMatchIn(n)) {
            val t = learn.titles()
            return if (t.isEmpty()) "Ainda não aprendi nada novo da internet. Diga: aprenda sobre, e o assunto."
            else "Aprendi com a internet: " + t.takeLast(15).joinToString(", ") + "."
        }
        if (Regex("\\besqueca\\b.*\\baprendeu\\b.*\\binternet\\b|\\blimpe (a )?(sua )?memoria da internet\\b").containsMatchIn(n)) {
            learn.clear()
            return "Pronto, apaguei o que aprendi da internet."
        }
        return null
    }

    private fun route(q: String): String {
        // 1) cérebro próprio, no celular
        brain.answer(q)?.let {
            NovaContext.remember(q, null)
            return it
        }

        // 1b) o que já aprendeu da internet
        if (NovaContext.looksLikeQuestion(q)) {
            val g = NovaContext.guess(q)
            if (g.isNotBlank()) {
                learn.find(g)?.let {
                    NovaContext.remember(q, g)
                    return it
                }
            }
        }

        // 2) internet pública, sem chave
        if (prefs.getBoolean("web_free", true)) {
            val w = web.answer(q, prefs.getString("user_city", "").orEmpty())
            if (w != null) {
                val title = web.lastTitle
                if (title != null) {
                    NovaContext.remember(q, title)
                    learn.save(NovaContext.guess(q).ifBlank { title }, title, web.lastText.orEmpty())
                }
                if (!prefs.getBoolean("web_notice", false)) {
                    prefs.edit().putBoolean("web_notice", true).apply()
                    return "Aviso: para isso consultei a internet (Wikipédia ou DuckDuckGo) e guardei no celular o que aprendi. " +
                        "Só o assunto da busca é enviado. Dá para desligar nos Ajustes. $w"
                }
                return w
            }
        }

        // 3) IA embutida do Google, nos celulares que têm
        val l = local.ask(q, persona())
        if (l != LocalAi.UNSUPPORTED) return l

        // 4) serviço gratuito de terceiros, só se ligado
        if (!prefs.getBoolean("free_ai", false)) return brain.unknown()
        val reply = free.ask(q, persona())
        if (!prefs.getBoolean("free_notice", false)) {
            prefs.edit().putBoolean("free_notice", true).apply()
            return "Aviso: sem chave, uso um serviço gratuito de terceiros, e suas perguntas vão para ele. " +
                "Você pode desligar isso nos Ajustes. $reply"
        }
        return reply
    }
}
