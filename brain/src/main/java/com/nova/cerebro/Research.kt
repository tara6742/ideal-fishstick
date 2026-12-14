package com.nova.cerebro

import android.content.Context

/** Se o cérebro não sabe, ele pesquisa na Wikipédia, estuda o que achou (fica guardado) e responde. */
object Research {

    fun answer(ctx: Context, question: String, k: Int): List<Hit> {
        val first = Search.search(ctx, question, k)
        if (first.firstOrNull()?.coverage ?: 0.0 >= 0.6) return first
        val db = BrainDb.get(ctx)
        val cap = StudyService.prefs(ctx).getInt("cap_mb", 200) * 1_000_000L
        if (db.bytes() >= cap) return first
        var added = 0
        try {
            val q = Txt.tokens(question).joinToString(" ").ifBlank { question }
            for (title in Wiki.searchTitles(q, 3).take(2)) {
                val page = Wiki.fetch(title) ?: continue
                added += db.addPassages(page.title, "web", Wiki.chunks(page.text, 30))
            }
        } catch (e: Exception) {
            return first
        }
        return if (added > 0) Search.search(ctx, question, k) else first
    }
}
