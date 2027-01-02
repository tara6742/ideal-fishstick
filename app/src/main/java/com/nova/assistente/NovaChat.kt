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
    private var unknownCount = 0

    init {
        NovaMood.init(prefs)
    }

    private val LEARN = Regex("^(?:aprenda|aprende|estude|estuda)\\s+(?:sobre|a respeito de|tudo sobre)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val STUDY_MANY = Regex("^(?:estude|estuda|aprenda|aprende)\\s+(?:os |esses |estes )?(?:assuntos|temas|topicos|tópicos)[:\\s]+(.+)$", RegexOption.IGNORE_CASE)

    fun ask(raw: String): String {
        val n = NovaBrain.norm(raw)
        NovaSprites.command(n)?.let { return it }
        NovaMood.react(n)?.let { return it }
        NovaMood.chat(n)?.let { return it }
        val out = core(raw, n)
        if (NovaBrain.UNKNOWN.contains(out)) NovaMood.stumped()
        return NovaMood.decorate(out)
    }

    private fun core(raw: String, n: String): String {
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
            if (t != null) { learn.save(s, t, web.lastText.orEmpty()); NovaMood.learned() }
            return r
        }

        return route(NovaContext.rewrite(raw))
    }

    private fun command(raw: String, n: String): String? {
        STUDY_MANY.find(raw.trim().trimEnd('?', '.', '!'))?.let { m ->
            if (!prefs.getBoolean("web_free", true)) return "A internet está desligada nos Ajustes."
            val list = m.groupValues[1].split(Regex(",|;| e ")).map { it.trim() }.filter { it.length >= 2 }.take(8)
            if (list.isEmpty()) return null
            val done = ArrayList<String>()
            var trechos = 0
            for (item in list) {
                val r = NovaResearch.study(item)
                if (r != null) { done.add(r.first); trechos += r.second }
            }
            return if (done.isEmpty()) "Não consegui estudar esses assuntos agora. Pode ser falta de internet."
            else "Estudei " + done.joinToString(", ") + ". Guardei $trechos trechos novos no celular."
        }
        LEARN.find(raw.trim().trimEnd('?', '.', '!'))?.let { m ->
            val subject = m.groupValues[1].trim()
            if (subject.length < 2) return null
            if (!prefs.getBoolean("web_free", true)) return "A internet está desligada nos Ajustes."
            val studied = NovaResearch.study(subject)
            val f = web.learn(subject)
                ?: return "Não consegui aprender sobre $subject agora. Pode ser falta de internet ou não achei nada."
            learn.save(NovaContext.guess(subject).ifBlank { subject }, f.title, f.text)
            NovaContext.remember(subject, f.title)
            val resumo = f.text.take(260).let { t -> t.substring(0, (t.lastIndexOf('.') + 1).takeIf { it > 60 } ?: t.length) }
            val extra = if (studied != null) " Li o artigo e guardei ${studied.second} trechos novos." else ""
            return "Aprendi sobre ${f.title}.$extra Agora respondo até sem internet. Resumo: $resumo"
        }
        if (Regex("\\b(abr\\w+|abra|inicie|iniciar) (o )?(nova )?cerebro\\b").containsMatchIn(n)) return NovaBrainLink.open()
        if (Regex("\\bcerebro\\b.*\\b(como esta|status|quanto sabe|o que sabe|quantos trechos)\\b|\\bcomo esta (o |seu )?cerebro\\b|\\bquanto (o )?cerebro sabe\\b").containsMatchIn(n)) return NovaBrainLink.status()
        if (Regex("\\bo que (voce )?(ja )?aprendeu\\b.*\\b(internet|sozinha)\\b|\\bo que voce sabe da internet\\b").containsMatchIn(n)) {
            val t = (learn.titles() + NovaKb.topics()).distinct()
            return if (t.isEmpty()) "Ainda não aprendi nada novo da internet. Diga: aprenda sobre, e o assunto."
            else "Tenho " + NovaKb.size() + " trechos guardados. Assuntos: " + t.takeLast(15).joinToString(", ") + "."
        }
        if (Regex("\\besqueca\\b.*\\baprendeu\\b.*\\binternet\\b|\\blimpe (a )?(sua )?memoria da internet\\b").containsMatchIn(n)) {
            learn.clear()
            NovaKb.clear()
            return "Pronto, apaguei o que aprendi da internet."
        }
        return null
    }

    private fun route(q: String): String {
        // aprofundar o assunto anterior ("mais", "conte mais")
        NovaTopics.more(q)?.let { return it }
        // 0) Nova Cérebro primeiro: em perguntas sobre o mundo, ele é a primeira fonte consultada
        val isQuestion = NovaContext.looksLikeQuestion(q) || q.trim().endsWith("?")
        if (isQuestion && prefs.getBoolean("brain_first", true) && NovaBrainLink.installed() &&
            !Regex("\\b(voce|você|vc|seu|sua|eu|meu|minha|me|nova)\\b", RegexOption.IGNORE_CASE).containsMatchIn(q)) {
            val h = try { NovaBrainLink.search(q, 2).firstOrNull() } catch (e: Exception) { null }
            if (h != null && h.coverage >= 0.6) {
                NovaContext.remember(q, h.title)
                NovaTopics.setText(h.title, h.text, 480)
                return "Consultei o Cérebro: em ${h.title}, " + h.text.take(480)
            }
        }

        // 0b) assuntos prontos do celular, com aprofundamento
        NovaTopics.answer(q)?.let {
            NovaContext.remember(q, null)
            return it
        }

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

        // 1c) base de conhecimento do celular (tudo que já estudou)
        val question = NovaContext.looksLikeQuestion(q) || q.trim().endsWith("?")
        if (question) {
            val hits = NovaKb.search(q, 2)
            val h = hits.firstOrNull()
            if (h != null && h.coverage >= 0.6) {
                NovaContext.remember(q, h.title)
                NovaTopics.setText(h.title, h.text, 480)
                return "Do que estudei, em ${h.title}: " + h.text.take(480)
            }
        }

        // 1d) o Nova Cérebro não sabia: ele mesmo pesquisa, estuda e responde
        if (question && prefs.getBoolean("web_free", true) && NovaBrainLink.installed()) {
            val h = NovaBrainLink.research(q, 2).firstOrNull()
            if (h != null && h.coverage >= 0.6) {
                NovaContext.remember(q, h.title)
                NovaMood.learned()
                NovaTopics.setText(h.title, h.text, 480)
                return "O Cérebro pesquisou e achou, em ${h.title}: " + h.text.take(480)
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
                    web.lastText?.let { NovaTopics.setText(title, it, 300) }
                }
                if (!prefs.getBoolean("web_notice", false)) {
                    prefs.edit().putBoolean("web_notice", true).apply()
                    return "Aviso: para isso consultei a internet (Wikipédia ou DuckDuckGo) e guardei no celular o que aprendi. " +
                        "Só o assunto da busca é enviado. Dá para desligar nos Ajustes. $w"
                }
                return w
            }
        }

        // 2b) pesquisa livre: vários artigos, escolhe as frases que respondem e guarda
        if (question && prefs.getBoolean("web_free", true) && !Regex("\\b(voce|você|vc|eu|meu|minha|me)\\b", RegexOption.IGNORE_CASE).containsMatchIn(q)) {
            val r = try { NovaResearch.answer(q) } catch (e: Exception) { null }
            if (r != null) {
                NovaContext.remember(q, r.title)
                NovaMood.learned()
                return r.text
            }
        }

        // 2c) IA que roda no celular, com o modelo que o usuário instalou (sem internet e sem chave)
        NovaOnDevice.ask(q, persona() + " " + NovaJarvis.contextLine(prefs))?.let { return it }

        // 3) IA embutida do Google, nos celulares que têm
        val l = local.ask(q, persona() + " " + NovaJarvis.contextLine(prefs))
        if (l != LocalAi.UNSUPPORTED) return l

        // 4) serviço gratuito de terceiros, só se ligado
        if (!prefs.getBoolean("free_ai", false)) {
            unknownCount++
            if (unknownCount % 4 == 1) return brain.unknown() + " Para eu conversar melhor sem chave, diga: ligar a IA gratuita (suas perguntas vão para um serviço de terceiros), ou instale a IA no celular no botão IA no celular."
            return brain.unknown()
        }
        val reply = free.ask(q, persona() + " " + NovaJarvis.contextLine(prefs))
        if (!prefs.getBoolean("free_notice", false)) {
            prefs.edit().putBoolean("free_notice", true).apply()
            return "Aviso: sem chave, uso um serviço gratuito de terceiros, e suas perguntas vão para ele. " +
                "Você pode desligar isso nos Ajustes. $reply"
        }
        return reply
    }
}
