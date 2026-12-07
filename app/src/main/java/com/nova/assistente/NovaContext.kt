package com.nova.assistente

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Memória da conversa: guarda o assunto atual para a Nova entender "fale mais", "e ele?", "e a Itália?".
 * Fica na memória do app (some quando o app fecha). Compartilhada entre o app e a bolha.
 */
object NovaContext {

    const val MORE = "@@MAIS@@"

    private const val WINDOW_MS = 10 * 60 * 1000L

    private class Turn(val user: String, val subject: String)

    private val turns = ArrayList<Turn>()

    @Volatile
    var subject = ""
        private set

    @Volatile
    private var lastQuestion = ""

    @Volatile
    private var at = 0L

    @Volatile
    private var offered = false

    private fun fresh() = subject.isNotEmpty() && System.currentTimeMillis() - at < WINDOW_MS

    private val QUESTION = Regex(
        "^(?:quem|o que|qual|quais|onde|quando|como|quanto|quantos|quantas|por ?que|por quê|me (?:fale|diga|conte)|fale|conte|explique|explica|diga)\\b",
        RegexOption.IGNORE_CASE
    )

    fun looksLikeQuestion(raw: String) = QUESTION.containsMatchIn(raw.trim())

    /** Tira da pergunta só o assunto: "qual a capital da França?" vira "França". */
    fun guess(raw: String): String {
        var t = raw.lowercase().trim().trimEnd('?', '!', '.', ' ', ',')
        t = t.replace(Regex("^(?:me )?(?:fale|fala|diga|conte|explique|explica|pesquise)(?: mais)?(?: sobre| de| do| da)? "), "")
        t = t.replace(
            Regex("^(?:quem|o que|qual|quais|onde|quando|como|quanto|quantos|quantas|por ?que|por quê)(?: (?:é|e|foi|são|sao|era|eram|fica|ficam|nasceu|morreu|inventou|criou|descobriu|funciona))* "),
            ""
        )
        repeat(3) { t = t.replace(Regex("^(?:o|a|os|as|um|uma|de|do|da|dos|das|em|no|na|sobre) "), "") }
        val m = Regex(" (?:de|do|da|dos|das) ").findAll(t).lastOrNull()
        if (m != null) t = t.substring(m.range.last + 1)
        t = t.trim()
        val n = NovaBrain.norm(t)
        if (n.isEmpty() || n.any { it.isDigit() }) return ""
        if (Regex("\\b(?:voce|vc|eu|tu|isso|ele|ela|mim|seu|sua|meu|minha|nos)\\b").containsMatchIn(n)) return ""
        return t
    }

    /** Guarda o assunto depois de uma resposta boa. [title] vem da internet, se foi o caso. */
    @Synchronized
    fun remember(raw: String, title: String?) {
        val s = when {
            !title.isNullOrBlank() -> title
            looksLikeQuestion(raw) -> guess(raw)
            else -> ""
        }
        if (s.isBlank() || s.split(" ").size > 6) return
        subject = s
        lastQuestion = raw
        at = System.currentTimeMillis()
        offered = false
        turns.add(Turn(raw, s))
        if (turns.size > 12) turns.removeAt(0)
    }

    /** Respostas que dependem só da conversa. Devolve [MORE] quando é preciso buscar mais sobre o assunto. */
    @Synchronized
    fun chat(n: String): String? {
        if (Regex("^(?:o que (?:eu )?(?:te )?perguntei(?: antes)?|qual (?:foi )?(?:a )?minha ultima pergunta|o que eu disse antes)$").containsMatchIn(n)) {
            val last = turns.lastOrNull() ?: return "Ainda não conversamos sobre nada."
            return "Você perguntou: " + last.user + "."
        }
        if (Regex("^(?:resuma|resumo d[ae]) (?:nossa|a) conversa$|^sobre o que (?:a gente )?(?:falamos|conversamos)$|^o que (?:a gente )?(?:falou|conversou)$").containsMatchIn(n)) {
            val list = turns.map { it.subject }.distinct()
            return if (list.isEmpty()) "Ainda não conversamos sobre nada." else "Falamos sobre: " + list.joinToString(", ") + "."
        }
        if (Regex("^(?:(?:me )?(?:fale|conte|diga) mais(?: sobre (?:isso|ele|ela|esse assunto|o assunto|o tema))?|mais detalhes|continue|continua|prossiga|aprofunde|aprofunda|(?:explique|explica) melhor|pode explicar melhor|quero saber mais)$").containsMatchIn(n)) {
            return if (fresh()) MORE else "Sobre o que você quer saber mais? Faça uma pergunta primeiro, como: quem foi Santos Dumont."
        }
        if (fresh() && Regex("^(?:entendi|legal|interessante|nossa|uau|serio|que bacana|bacana|show|massa|que legal|caramba)$").containsMatchIn(n)) {
            offered = true
            return "É mesmo, né? Quer que eu conte mais sobre $subject? É só dizer sim."
        }
        if (offered && fresh() && Regex("^(?:sim|quero|pode|claro|manda|pode ser|por favor|uhum|aham)$").containsMatchIn(n)) {
            offered = false
            return MORE
        }
        if (offered && Regex("^(?:nao|agora nao|deixa|deixa pra la)$").containsMatchIn(n)) {
            offered = false
            return "Tudo bem. Quando quiser, é só pedir."
        }
        return null
    }

    /** Resolve "e ele?", "onde ela nasceu?", "e a Itália?" usando o assunto anterior. */
    @Synchronized
    fun rewrite(raw: String): String {
        if (!fresh()) return raw
        val t = raw.trim().trimEnd('?', '!', '.')
        val words = t.split(Regex("\\s+"))
        if (words.size > 9) return raw

        Regex("^e\\s+(?:o |a |os |as )?(.+)$", RegexOption.IGNORE_CASE).find(t)?.let { m ->
            val novo = m.groupValues[1].trim()
            val nn = NovaBrain.norm(novo)
            val skip = setOf("voce", "vc", "tu", "ai", "entao", "depois", "mais", "isso", "ele", "ela", "tudo bem")
            if (words.size <= 5 && novo.isNotEmpty() && nn !in skip && nn.none { it.isDigit() }) {
                if (lastQuestion.contains(subject, ignoreCase = true)) {
                    return lastQuestion.replace(subject, novo, ignoreCase = true)
                }
                return "o que é $novo"
            }
        }

        var out = t
        out = out.replace(Regex("\\b(?:dele|dela|deles|delas)\\b", RegexOption.IGNORE_CASE), "de $subject")
        out = out.replace(Regex("\\b(?:nele|nela)\\b", RegexOption.IGNORE_CASE), "em $subject")
        out = out.replace(Regex("\\b(?:ele|ela)\\b", RegexOption.IGNORE_CASE), subject)
        if (out == t) return raw
        if (out.equals("e $subject", ignoreCase = true)) return "o que é $subject"
        return out
    }
}

/** O que a Nova aprendeu da internet. Fica guardado no celular e responde sem internet depois. */
class NovaLearn(private val prefs: SharedPreferences) {

    private val key = "learned_web"
    private val maxItems = 120

    private fun load(): JSONArray = try {
        JSONArray(prefs.getString(key, "[]"))
    } catch (e: Exception) {
        JSONArray()
    }

    fun find(subject: String): String? {
        val k = NovaBrain.norm(subject)
        if (k.length < 3) return null
        val a = load()
        for (i in a.length() - 1 downTo 0) {
            val o = a.getJSONObject(i)
            val ks = o.getJSONArray("k")
            for (j in 0 until ks.length()) {
                if (ks.getString(j) == k) return "Do que aprendi, sobre " + o.optString("t") + ": " + o.optString("a")
            }
        }
        return null
    }

    fun save(query: String, title: String, text: String) {
        if (text.isBlank()) return
        val keys = listOf(NovaBrain.norm(query), NovaBrain.norm(title)).filter { it.length >= 3 }.distinct()
        if (keys.isEmpty()) return
        val old = load()
        val kept = ArrayList<JSONObject>()
        for (i in 0 until old.length()) {
            val o = old.getJSONObject(i)
            val ks = o.getJSONArray("k")
            var clash = false
            for (j in 0 until ks.length()) if (ks.getString(j) in keys) clash = true
            if (!clash) kept.add(o)
        }
        kept.add(JSONObject().put("k", JSONArray(keys)).put("t", title).put("a", text))
        val out = JSONArray()
        for (o in kept.takeLast(maxItems)) out.put(o)
        prefs.edit().putString(key, out.toString()).apply()
    }

    fun titles(): List<String> {
        val a = load()
        return (0 until a.length()).map { a.getJSONObject(it).optString("t") }.filter { it.isNotBlank() }.distinct()
    }

    fun clear() {
        prefs.edit().remove(key).apply()
    }
}
