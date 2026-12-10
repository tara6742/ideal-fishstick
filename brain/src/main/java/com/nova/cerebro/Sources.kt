package com.nova.cerebro

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Outros lugares de estudo, usados no modo "4 lugares ao mesmo tempo". Todos gratuitos e sem chave. Wikilivros, Wikiversidade, Wikinotícias e Wikcionário. */
object Sources {

    private val SISTERS = listOf("pt.wikibooks.org" to "Wikilivros", "pt.wikiversity.org" to "Wikiversidade", "pt.wikinews.org" to "Wikinotícias")

    /** Wikilivros e Wikiversidade (sites irmãos da Wikipédia): artigos mais relevantes de cada palavra, alternando. */
    fun sisters(ctx: Context, words: List<String>) {
        val db = BrainDb.get(ctx)
        val cap = StudyService.prefs(ctx).getInt("cap_mb", 200) * 1_000_000L
        val start = db.passages()
        val offset = HashMap<String, Int>()
        val done = HashSet<String>()
        var artigos = 0
        // definição de cada palavra no Wikcionário (busca exata, uma vez)
        for (w in words) {
            if (Status.stop) break
            for (form in listOf(w, w.lowercase()).distinct()) {
                val saved = "Wikcionário: $form"
                if (db.hasPage(saved)) continue
                Status.line = "Wikcionário: definição de \"$form\"…"
                val page = try { Wiki.fetch(form, "pt.wiktionary.org") } catch (e: Exception) { null } ?: continue
                db.addPassages(saved, "wiki", Wiki.chunks(page.text))
                artigos++
            }
        }
        while (!Status.stop && done.size < words.size * SISTERS.size) {
            for (w in words) {
                for ((host, label) in SISTERS) {
                    if (Status.stop) break
                    val key = "$host|$w"
                    if (key in done) continue
                    if (db.bytes() >= cap) { Status.line = "Cheguei no limite de tamanho."; return }
                    val off = offset[key] ?: 0
                    Status.line = "$label: buscando \"$w\"…  ($artigos artigos, ${db.passages() - start} trechos novos)"
                    val titles = try { Wiki.search(w, off, 10, host) } catch (e: Exception) {
                        Status.line = "$label: sem internet agora. Tentando de novo…"; Thread.sleep(8000); continue
                    }
                    if (titles.isEmpty()) { done.add(key); continue }
                    offset[key] = off + titles.size
                    for (t in titles) {
                        if (Status.stop) break
                        val saved = "$label: $t"
                        if (db.hasPage(saved)) continue
                        Status.line = "$label: estudando \"$t\"  ($artigos artigos, ${db.passages() - start} trechos novos)"
                        val page = try { Wiki.fetch(t, host) } catch (e: Exception) { null } ?: continue
                        db.addPassages(saved, "wiki", Wiki.chunks(page.text))
                        artigos++
                        Thread.sleep(600)
                    }
                }
            }
        }
        Status.line = if (Status.stop) "Parei. $artigos artigos, ${db.passages() - start} trechos novos."
        else "Acabaram os artigos dessas palavras: $artigos, ${db.passages() - start} trechos novos."
    }

    /**
     * DuckDuckGo (resposta instantânea). Dá pouco texto por busca, então faz várias buscas por palavra
     * ("o que é", "história de", "curiosidades sobre"...), com pausas, e guarda o resumo e os assuntos relacionados.
     */
    fun duck(ctx: Context, words: List<String>) {
        val db = BrainDb.get(ctx)
        val cap = StudyService.prefs(ctx).getInt("cap_mb", 200) * 1_000_000L
        val start = db.passages()
        val variants = listOf("", "o que é ", "história de ", "como funciona ", "curiosidades sobre ", "exemplos de ", "significado de ")
        var buscas = 0
        var sem = 0
        for (v in variants) {
            for (w in words) {
                if (Status.stop) break
                if (db.bytes() >= cap) { Status.line = "Cheguei no limite de tamanho."; return }
                val q = v + w
                Status.line = "Buscando \"$q\"…  ($buscas buscas, ${db.passages() - start} trechos novos)"
                val body = try {
                    Wiki.get("https://api.duckduckgo.com/?q=" + URLEncoder.encode(q, "UTF-8") + "&format=json&no_html=1&skip_disambig=1&kl=br-pt&t=nova-cerebro")
                } catch (e: Exception) { null }
                buscas++
                if (body.isNullOrBlank()) { sem++; Thread.sleep(1500); continue }
                val o = try { JSONObject(body) } catch (e: Exception) { sem++; continue }
                val list = ArrayList<String>()
                val abs = o.optString("AbstractText", "").trim()
                if (abs.length >= 25) list.add(abs)
                val rel = ArrayList<String>()
                collect(o.optJSONArray("RelatedTopics"), rel)
                val sb = StringBuilder()
                for (r in rel) {
                    if (sb.length + r.length > 650 && sb.isNotEmpty()) { list.add(sb.toString().trim()); sb.setLength(0) }
                    sb.append(r).append(' ')
                }
                if (sb.isNotBlank()) list.add(sb.toString().trim())
                if (list.isNotEmpty()) db.addPassages("Web: " + o.optString("Heading", w).ifBlank { w }, "web", list) else sem++
                Thread.sleep(1500)
            }
        }
        Status.line = if (Status.stop) "Parei. $buscas buscas, ${db.passages() - start} trechos novos."
        else "Terminei: $buscas buscas ($sem sem resposta), ${db.passages() - start} trechos novos."
    }

    private fun collect(arr: JSONArray?, out: MutableList<String>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val t = o.optString("Text", "").trim()
            if (t.length >= 25) out.add(t)
            collect(o.optJSONArray("Topics"), out)
        }
    }
}
