package com.nova.cerebro

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Wiki {

    class Page(val title: String, val text: String, val links: List<String>)

    private fun get(url: String): String {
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
    fun search(query: String, n: Int): List<String> {
        val u = "https://pt.wikipedia.org/w/api.php?action=query&format=json&list=search&srlimit=$n&srsearch=" + URLEncoder.encode(query, "UTF-8")
        val arr = JSONObject(get(u)).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out.add(arr.getJSONObject(i).optString("title"))
        return out.filter { it.isNotBlank() }
    }

    /** Baixa um artigo da Wikipédia em português (texto simples e links). Devolve null se não existir. */
    fun fetch(title: String): Page? {
        val u = "https://pt.wikipedia.org/w/api.php?action=query&format=json&redirects=1&prop=extracts%7Clinks" +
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
        return Page(p.optString("title", title), text.take(60_000), links)
    }

    /** Divide o artigo em trechos de até ~700 letras (os primeiros, que são os mais úteis). */
    fun chunks(text: String, max: Int = 50): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        for (raw in text.split('\n')) {
            val line = raw.trim()
            if (line.length < 40) continue
            if (sb.length + line.length > 700 && sb.isNotEmpty()) {
                out.add(sb.toString().trim())
                sb.setLength(0)
                if (out.size >= max) return out
            }
            sb.append(line).append(' ')
        }
        if (sb.isNotBlank() && out.size < max) out.add(sb.toString().trim())
        return out
    }
}
