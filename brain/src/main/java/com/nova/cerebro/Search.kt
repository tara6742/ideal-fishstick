package com.nova.cerebro

import android.content.Context

/** Busca do cérebro: palavras-chave (FTS) + refinamento pela rede neural. */
object Search {

    fun search(ctx: Context, question: String, k: Int): List<Hit> {
        val db = BrainDb.get(ctx)
        Neural.load(ctx)
        val base = db.keywordSearch(question, 40)
        val q = Neural.embed(Txt.tokens(question))
        if (q == null || base.isEmpty()) return base.take(k)
        val scale = Math.max(1.0, base.first().score)
        val out = base.map { h ->
            val v = Neural.embed(Txt.tokens(h.text))
            val c = if (v == null) 0f else Neural.cos(q, v)
            val bonus = Math.max(0f, c).toDouble()
            // o neural reforça trechos parecidos em sentido; coverage sobe um pouco quando o sentido bate
            val cov = if (h.coverage > 0.0) Math.min(1.0, h.coverage + 0.25 * bonus) else 0.0
            Hit(h.title, h.text, h.score + bonus * scale * 0.5, cov)
        }
        return out.sortedByDescending { it.score }.take(k)
    }
}
