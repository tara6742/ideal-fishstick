package com.nova.cerebro

import android.content.Context

/**
 * Dúvidas da Nova: perguntas que ela fez ao Cérebro e que ele não soube responder bem.
 * Ficam só aqui no celular. Nada é estudado sozinho: só quando você toca em "Estudar o que a Nova não soube".
 */
object Doubts {

    private const val KEY = "doubts"

    fun list(ctx: Context): List<String> =
        (StudyService.prefs(ctx).getString(KEY, "") ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    @Synchronized
    fun add(ctx: Context, question: String) {
        val p = StudyService.prefs(ctx)
        if (!p.getBoolean("log_doubts", true)) return
        val t = question.replace('\n', ' ').trim().take(120)
        if (t.length < 4) return
        val l = list(ctx).toMutableList()
        if (l.any { it.equals(t, ignoreCase = true) }) return
        l.add(t)
        while (l.size > 40) l.removeAt(0)
        p.edit().putString(KEY, l.joinToString("\n")).apply()
    }

    @Synchronized
    fun remove(ctx: Context, question: String) {
        val l = list(ctx).filter { !it.equals(question, ignoreCase = true) }
        StudyService.prefs(ctx).edit().putString(KEY, l.joinToString("\n")).apply()
    }
}
