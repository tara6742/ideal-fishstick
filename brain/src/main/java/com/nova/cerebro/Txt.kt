package com.nova.cerebro

import java.text.Normalizer

/** Texto para busca: sem acentos, minúsculo, sem palavras vazias e sem plural simples. */
object Txt {
    private val STOP = setOf(
        "que", "qual", "quais", "quem", "quando", "onde", "como", "quanto", "quantos", "quantas", "porque", "por", "para", "pra",
        "com", "sem", "sobre", "entre", "ate", "uma", "uns", "umas", "dos", "das", "nos", "nas", "foi", "era", "sao", "ser", "ele",
        "ela", "eles", "elas", "voce", "fale", "diga", "conte", "explique", "explica", "significa", "pesquise", "pode", "podem",
        "tem", "ter", "tinha", "mais", "menos", "muito", "muita", "isso", "isto", "esse", "essa", "esses", "essas", "aquele", "aquela",
        "seu", "sua", "seus", "suas", "meu", "minha", "dele", "dela", "nao", "sim", "ainda", "tambem", "apenas", "qualquer", "cada",
        "existe", "existem", "fazer", "faz", "fez", "foram", "estao", "esta", "estou", "estamos", "mim", "algo", "alguma", "algum"
    )

    private val MARKS = Regex("\\p{Mn}+")
    private val NONALNUM = Regex("[^a-z0-9 ]")
    private val SPACES = Regex("\\s+")

    fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(MARKS, "").replace(NONALNUM, " ").replace(SPACES, " ").trim()

    fun stem(w: String): String = if (w.length > 4 && w.endsWith("s")) w.dropLast(1) else w

    fun tokens(s: String): List<String> = norm(s).split(' ').filter { it.length >= 3 && it !in STOP }.map { stem(it) }
}
