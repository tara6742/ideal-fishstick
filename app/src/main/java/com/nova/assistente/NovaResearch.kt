package com.nova.assistente

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Pesquisa de verdade: busca vários artigos da Wikipédia (e o DuckDuckGo se precisar), escolhe as frases que
 * respondem à pergunta e guarda tudo na base de conhecimento do celular. Sem chave. Chamar fora da thread principal.
 */
object NovaResearch {

    class Result(val text: String, val title: String)

    private class Page(val title: String, val intro: String)

    private val SENT = Regex("(?<=[.!?])\\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ0-9])")

    /** Responde uma pergunta livre. Null se não achou nada. */
    fun answer(question: String): Result? {
        val words = queryWords(question)
        if (words.isEmpty()) return null
        val tokens = NovaText.tokens(question).distinct()
        val pages = try { search(words.joinToString(" "), 3) } catch (e: IOException) { return null }
        if (pages.isEmpty()) return duck(words.joinToString(" "))

        val top = pages[0]
        val full = try { fullText(top.title) } catch (e: IOException) { "" }

        class Cand(val text: String, val score: Double, val order: Int)
        val cands = ArrayList<Cand>()
        var order = 0
        fun consider(text: String, bonus: Double) {
            for (s in sentences(text)) {
                val st = NovaText.tokens(s).toSet()
                val sc = tokens.count { it in st } + bonus
                cands.add(Cand(s, sc, order++))
            }
        }
        pages.forEachIndexed { i, p -> consider(p.intro, if (i == 0) 0.3 else 0.0) }
        if (full.isNotEmpty()) consider(full, 0.0)

        val best = cands.filter { it.score >= 1.0 }.sortedByDescending { it.score }.distinctBy { it.text }.take(2)
            .sortedBy { it.order }
        val text = if (best.isEmpty()) {
            sentences(top.intro).take(2).joinToString(" ")
        } else best.joinToString(" ") { it.text }
        if (text.isBlank()) return null

        // guarda o que leu
        val chunks = ArrayList<String>()
        chunks.addAll(chunk(sentences(top.intro)))
        chunks.addAll(chunk(sentences(full)).take(40))
        pages.drop(1).forEach { chunks.addAll(chunk(sentences(it.intro)).take(2)) }
        NovaKb.add(top.title, chunks)

        val exact = best.isNotEmpty() && best[0].score >= Math.max(1.0, tokens.size * 0.5)
        val lead = if (exact) "Pelo que encontrei na Wikipédia, em ${top.title}: " else
            "Não achei algo exato, mas em ${top.title} a Wikipédia diz: "
        return Result(lead + shorten(text, 520), top.title)
    }

    /** "Aprenda sobre X": lê os artigos e guarda na base. Devolve o título e quantos trechos novos. */
    fun study(subject: String): Pair<String, Int>? {
        return try {
            val pages = search(subject, 3)
            if (pages.isEmpty()) return null
            val top = pages[0]
            val full = fullText(top.title)
            val chunks = ArrayList<String>()
            chunks.addAll(chunk(sentences(top.intro)))
            chunks.addAll(chunk(sentences(full)).take(60))
            pages.drop(1).forEach { chunks.addAll(chunk(sentences(it.intro)).take(3)) }
            Pair(top.title, NovaKb.add(top.title, chunks))
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------

    private fun queryWords(question: String): List<String> =
        question.trim().trimEnd('?', '.', '!').split(Regex("[^\\p{L}\\p{N}-]+"))
            .filter { it.length >= 3 && !NovaText.isStop(it) }.take(6)

    private fun search(q: String, limit: Int): List<Page> {
        val url = "https://pt.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=" + enc(q) +
            "&gsrlimit=" + limit + "&prop=extracts&exintro=1&explaintext=1&exsentences=8&exlimit=" + limit +
            "&redirects=1&format=json"
        val body = get(url) ?: throw IOException("sem resposta")
        val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val list = ArrayList<Triple<Int, String, String>>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val p = pages.getJSONObject(keys.next())
            val intro = clean(p.optString("extract"))
            if (intro.isEmpty()) continue
            if (Regex("pode (?:se )?(?:referir|significar)|refere-se a|pode ser:", RegexOption.IGNORE_CASE).containsMatchIn(intro)) continue
            list.add(Triple(p.optInt("index", 99), p.optString("title"), intro))
        }
        return list.sortedBy { it.first }.map { Page(it.second, it.third) }
    }

    private fun fullText(title: String): String {
        val url = "https://pt.wikipedia.org/w/api.php?action=query&prop=extracts&explaintext=1&exlimit=1&redirects=1&titles=" +
            enc(title) + "&format=json"
        val body = get(url) ?: return ""
        val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return ""
        val keys = pages.keys()
        if (!keys.hasNext()) return ""
        return clean(pages.getJSONObject(keys.next()).optString("extract")).take(14000)
    }

    private fun duck(q: String): Result? {
        return try {
            val body = get("https://api.duckduckgo.com/?q=" + enc(q) + "&format=json&no_html=1&skip_disambig=1&t=nova") ?: return null
            val o = JSONObject(body)
            val abs = o.optString("AbstractText").replace(Regex("\\s+"), " ").trim()
            if (abs.isEmpty()) return null
            val title = o.optString("Heading", q).ifBlank { q }
            NovaKb.add(title, chunk(sentences(abs)))
            Result("Pelo que encontrei no DuckDuckGo, sobre $title: " + shorten(abs, 480), title)
        } catch (e: Exception) {
            null
        }
    }

    private fun clean(raw: String): String =
        raw.lines().filter { !it.trim().startsWith("=") }.joinToString(" ")
            .replace(Regex("\\s*\\([^)]*\\)"), "").replace(Regex("\\s+"), " ").trim()

    private fun sentences(text: String): List<String> =
        text.split(SENT).map { it.trim() }.filter { it.length in 25..420 }

    private fun chunk(sents: List<String>): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < sents.size) {
            out.add(sents.subList(i, Math.min(i + 3, sents.size)).joinToString(" "))
            i += 3
        }
        return out
    }

    private fun shorten(t: String, max: Int): String {
        if (t.length <= max) return t
        val cut = t.lastIndexOf('.', max)
        return if (cut > 80) t.substring(0, cut + 1) else t.substring(0, max)
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun get(url: String): String? {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 10000
            conn.readTimeout = 20000
            conn.setRequestProperty("User-Agent", "NovaAssistente/2.1 (assistente de voz para Android)")
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
