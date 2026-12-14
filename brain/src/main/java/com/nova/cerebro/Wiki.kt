package com.nova.cerebro

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Wiki {

    class Page(val title: String, val text: String, val links: List<String>)

    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 12000
        c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "NovaCerebro/1.0 (app pessoal de estudo)")
        try {
            if (c.responseCode != 200) throw RuntimeException("http " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Procura artigos pelo texto da pergunta. Devolve os títulos mais prováveis. */
    fun searchTitles(query: String, n: Int): List<String> {
        val u = "https://pt.wikipedia.org/w/api.php?action=query&format=json&list=search&srlimit=$n&srsearch=" + URLEncoder.encode(query, "UTF-8")
        val arr = JSONObject(get(u)).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out.add(arr.getJSONObject(i).optString("title"))
        return out.filter { it.isNotBlank() }
    }

    /** Baixa um artigo da Wikipédia em português (texto simples e links). Devolve null se não existir. */
    fun fetch(title: String, host: String = "pt.wikipedia.org"): Page? {
        val u = "https://$host/w/api.php?action=query&format=json&redirects=1&prop=extracts%7Clinks%7Cdescription" +
            "&explaintext=1&exsectionformat=plain&plnamespace=0&pllimit=60&titles=" + URLEncoder.encode(title, "UTF-8")
        val root = JSONObject(get(u))
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val key = pages.keys().asSequence().firstOrNull() ?: return null
        val p = pages.getJSONObject(key)
        if (p.has("missing")) return null
        val text = p.optString("extract", "")
        if (text.length < 80) return null
        val links = ArrayList<String>()
        val arr = p.optJSONArray("links")
        if (arr != null) for (i in 0 until arr.length()) links.add(arr.getJSONObject(i).optString("title"))
        val desc = p.optString("description", "").trim()
        val body = if (desc.isNotEmpty()) p.optString("title", title) + " (descrição curta): " + desc + ".\n" + text else text
        return Page(p.optString("title", title), body.take(60_000), links)
    }

    /** Títulos de artigos que tratam da palavra, em ordem de relevância (offset = quantos pular). */
    fun search(term: String, offset: Int, limit: Int = 20, host: String = "pt.wikipedia.org"): List<String> {
        val u = "https://$host/w/api.php?action=query&format=json&list=search&srnamespace=0&srprop=&srlimit=$limit&sroffset=$offset&srsearch=" +
            URLEncoder.encode(term, "UTF-8")
        val arr = JSONObject(get(u)).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out.add(arr.getJSONObject(i).optString("title"))
        return out
    }

    /** Seções do fim do artigo que só têm listas de fontes e links: o resto do texto é ignorado. */
    private val END_SECTIONS = setOf(
        "referencias", "ligacoes externas", "ver tambem", "notas", "notas e referencias", "bibliografia", "fontes", "links externos",
        "leitura adicional", "referencias e notas", "notas de rodape"
    )

    /**
     * Divide o artigo em trechos de até ~700 letras (os primeiros, que são os mais úteis).
     * Linhas curtas sem ponto final são títulos de seção: o título vira o começo do trecho seguinte ("História: ..."),
     * para a busca saber de que parte do artigo ele fala. Para de ler em "Referências", "Ligações externas" etc.
     */
    fun chunks(text: String, max: Int = 50): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var heading = ""
        for (raw in text.split('\n')) {
            val line = raw.trim()
            if (line.length < 40) {
                if (line.length < 3) continue
                if (Txt.norm(line) in END_SECTIONS) break
                if (!line.endsWith(".") && !line.endsWith(":") && !line.endsWith(";")) heading = line
                continue
            }
            if (sb.length + line.length > 700 && sb.isNotEmpty()) {
                out.add(sb.toString().trim())
                sb.setLength(0)
                if (out.size >= max) return out
            }
            if (sb.isEmpty() && heading.isNotEmpty()) sb.append(heading).append(": ")
            sb.append(line).append(' ')
        }
        if (sb.isNotBlank() && out.size < max) out.add(sb.toString().trim())
        return out
    }
}
