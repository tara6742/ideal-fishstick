package com.nova.assistente

import android.content.Context
import java.text.Normalizer

/**
 * Assuntos prontos e aprofundamento da conversa, tudo offline.
 * - assets/topics_pt.txt traz centenas de assuntos com resumo e paragrafos de aprofundamento.
 * - "mais", "conte mais", "aprofunde" continua o ultimo assunto, inclusive respostas do Cerebro e da internet.
 */
object NovaTopics {
    class Topic(val keys: List<String>, val summary: String, val deep: List<String>) {
        val name: String get() = keys.first()
    }

    @Volatile var topics: List<Topic> = emptyList()
    private var regs: List<List<Regex>> = emptyList()

    // estado do aprofundamento
    private var curTitle = ""
    private var curDeep: List<String> = emptyList()
    private var curIdx = 0
    private var curText = ""
    private var curPos = 0
    private var hints = 0

    fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun parse(text: String): List<Topic> {
        val out = ArrayList<Topic>()
        var keys: List<String>? = null
        var summary = ""
        val deep = ArrayList<String>()
        fun flush() {
            val k = keys
            if (k != null && k.isNotEmpty() && summary.isNotBlank()) out.add(Topic(k, summary, ArrayList(deep)))
            keys = null; summary = ""; deep.clear()
        }
        for (raw in text.lines()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") && !line.startsWith("##")) continue
            if (line.startsWith("## ")) {
                flush()
                keys = line.substring(3).split("|").map { norm(it) }.filter { it.isNotEmpty() }
            } else if (line.startsWith("+ ")) {
                deep.add(line.substring(2).trim())
            } else if (keys != null && summary.isEmpty()) {
                summary = line
            }
        }
        flush()
        return out
    }

    fun load(text: String) {
        topics = parse(text)
        regs = topics.map { t -> t.keys.map { Regex("\\b" + Regex.escape(it) + "\\b") } }
    }

    fun init(ctx: Context) {
        if (topics.isNotEmpty()) return
        try {
            ctx.assets.open("topics_pt.txt").use { load(it.readBytes().toString(Charsets.UTF_8)) }
        } catch (e: Exception) {
            try { NovaLog.err("topics", e) } catch (_: Throwable) {}
        }
    }

    private val STOP = setOf(
        "o", "a", "os", "as", "um", "uma", "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas", "que", "e", "eh",
        "como", "quem", "qual", "quais", "quando", "onde", "por", "porque", "pq", "foi", "era", "sao", "ser", "para", "pra",
        "fale", "fala", "conte", "conta", "explique", "explica", "diga", "me", "sobre", "pode", "voce", "vc", "sabe",
        "funciona", "funcionam", "significa", "origem", "historia", "curiosidades", "curiosidade", "definicao", "defina",
        "isso", "esse", "essa", "mais", "um", "pouco", "resumo", "resuma", "quero", "saber", "tudo", "favor", "por", "vai"
    )
    private val ASK = Regex("\\b(o que|oque|quem|qual|quais|quando|onde|como|por que|porque|pq|quanto|quantos|quantas|fale|fala|conte|conta|explique|explica|defina|significa|sabe|sobre|curiosidades?|me diga)\\b")
    private val ABOUT_NOVA = Regex("\\b(voce|vc|seu|sua|seus|suas)\\b")
    private val MORE = Regex("^(ok |certo |entao )?(mais|continue|continua|pode continuar|conte mais|fale mais|diga mais|me conte mais|me fale mais|mais detalhes|aprofunde|aprofunda|aprofundar|explique melhor|quero saber mais|e depois|e mais|mais um pouco|mais alguma coisa|e ai)( por favor| pf)?$")

    /** Acha o assunto cuja chave cobre a maior parte da pergunta. */
    fun find(n: String): Topic? {
        if (topics.isEmpty() || n.isBlank()) return null
        if (ABOUT_NOVA.containsMatchIn(n)) return null
        val words = n.split(" ").filter { it.isNotEmpty() }
        if (!(ASK.containsMatchIn(n) || words.size <= 3)) return null
        val content = words.filter { it !in STOP }
        if (content.isEmpty()) return null
        var best: Topic? = null
        var bestLen = 0
        for ((i, t) in topics.withIndex()) {
            for ((j, r) in regs[i].withIndex()) {
                if (!r.containsMatchIn(n)) continue
                val kw = t.keys[j].split(" ").filter { it !in STOP }.size.coerceAtLeast(1)
                if (kw.toDouble() / content.size <= 0.5) continue
                val len = t.keys[j].length
                if (len > bestLen) { best = t; bestLen = len }
            }
        }
        return best
    }

    /** Responde um assunto conhecido. Guarda o aprofundamento para o "mais". */
    fun answer(q: String): String? {
        val t = find(norm(q)) ?: return null
        curTitle = t.name
        curDeep = t.deep
        curIdx = 0
        curText = ""
        curPos = 0
        val hint = if (t.deep.isNotEmpty() && hints < 3) { hints++; " Se quiser que eu aprofunde, diga: mais." } else ""
        return t.summary + hint
    }

    /** Guarda o texto longo de uma resposta (Cerebro, internet) para aprofundar depois. */
    fun setText(title: String, full: String, shown: Int) {
        curTitle = title
        curDeep = emptyList()
        curIdx = 0
        curText = full
        curPos = shown.coerceIn(0, full.length)
    }

    fun clear() { curDeep = emptyList(); curText = ""; curPos = 0; curIdx = 0; curTitle = "" }

    fun isMore(n: String) = MORE.matches(n)

    /** "mais": proximo paragrafo do assunto atual. */
    fun more(q: String): String? {
        val n = norm(q)
        if (!isMore(n)) return null
        if (curIdx < curDeep.size) return curDeep[curIdx++]
        if (curText.isNotEmpty() && curPos < curText.length) {
            val next = nextChunk() ?: return finished()
            return next
        }
        return if (curTitle.isEmpty()) null else finished()
    }

    private fun finished(): String {
        val t = curTitle
        clear()
        return "Esse foi todo o aprofundamento que tenho sobre $t. Se quiser, peça outro ângulo, por exemplo: explique de um jeito mais simples, ou me diga o que mais quer saber."
    }

    private fun nextChunk(): String? {
        var start = curPos
        // alinha no comeco de uma frase
        if (start > 0 && start < curText.length) {
            val dot = curText.indexOf(". ", start - 1)
            if (dot >= 0 && dot - start < 200) start = dot + 2
        }
        if (start >= curText.length) return null
        var end = minOf(curText.length, start + 480)
        if (end < curText.length) {
            val dot = curText.lastIndexOf(". ", end)
            if (dot > start + 120) end = dot + 1
        }
        val chunk = curText.substring(start, end).trim()
        curPos = end
        return chunk.ifBlank { null }
    }
}
