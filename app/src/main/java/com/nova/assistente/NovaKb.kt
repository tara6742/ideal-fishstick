package com.nova.assistente

import android.content.Context
import java.io.File

/** Utilidades de texto para buscar por assunto: tira acentos, palavras vazias e plural. */
object NovaText {
    private val STOP = setOf(
        "que", "qual", "quais", "quem", "quando", "onde", "como", "quanto", "quantos", "quantas", "porque", "por", "para", "pra",
        "com", "sem", "sobre", "entre", "ate", "uma", "uns", "umas", "dos", "das", "nos", "nas", "foi", "era", "sao", "ser", "ele",
        "ela", "eles", "elas", "voce", "fale", "diga", "conte", "explique", "explica", "significa", "pesquise", "pode", "podem",
        "tem", "ter", "tinha", "mais", "menos", "muito", "muita", "isso", "isto", "esse", "essa", "esses", "essas", "aquele", "aquela",
        "seu", "sua", "seus", "suas", "meu", "minha", "dele", "dela", "nao", "sim", "ainda", "tambem", "apenas", "qualquer", "cada",
        "existe", "existem", "fazer", "faz", "fez", "foram", "estao", "esta", "estou", "estamos", "mim", "algo", "alguma", "algum"
    )

    fun stem(w: String): String = if (w.length > 4 && w.endsWith("s")) w.dropLast(1) else w

    fun tokens(s: String): List<String> =
        NovaBrain.norm(s).split(' ').filter { it.length >= 3 && it !in STOP }.map { stem(it) }

    fun isStop(w: String) = NovaBrain.norm(w) in STOP
}

/**
 * Base de conhecimento da Nova, guardada no celular. Tudo que ela estuda da internet entra aqui em trechos pequenos
 * e depois é encontrado por palavras-chave, sem precisar de internet. Fica em um arquivo (limite de ~3 MB).
 */
object NovaKb {

    class Hit(val title: String, val text: String, val score: Double, val coverage: Double)

    private class Entry(val title: String, val text: String) {
        val tokens: Set<String> = NovaText.tokens(text).toSet()
        val titleTokens: Set<String> = NovaText.tokens(title).toSet()
    }

    private const val MAX_BYTES = 3_000_000L

    private var file: File? = null
    private var entries = ArrayList<Entry>()
    private val df = HashMap<String, Int>()
    private var loaded = false

    fun init(ctx: Context) {
        if (file == null) file = File(ctx.applicationContext.filesDir, "nova_kb.tsv")
        NovaBrainLink.init(ctx)
    }

    @Synchronized
    private fun load() {
        if (loaded) return
        loaded = true
        val f = file ?: return
        if (!f.exists()) return
        try {
            f.forEachLine { line ->
                val i = line.indexOf('\t')
                if (i > 0) addMem(line.substring(0, i), line.substring(i + 1))
            }
        } catch (e: Exception) {
            // arquivo estragado: começa vazio
        }
    }

    private fun addMem(title: String, text: String): Boolean {
        if (text.length < 25) return false
        if (entries.any { it.text == text }) return false
        val e = Entry(title, text)
        entries.add(e)
        for (t in e.tokens) df[t] = (df[t] ?: 0) + 1
        return true
    }

    /** Guarda trechos de um assunto. Devolve quantos trechos novos entraram. */
    @Synchronized
    fun add(title: String, passages: List<String>): Int {
        val f = file ?: return 0
        load()
        val novos = ArrayList<String>()
        for (p in passages) {
            val clean = p.replace('\t', ' ').replace('\n', ' ').trim()
            if (addMem(title, clean)) novos.add(clean)
        }
        if (novos.isEmpty()) return 0
        try {
            f.appendText(novos.joinToString("") { "$title\t$it\n" })
            if (f.length() > MAX_BYTES) trim(f)
        } catch (e: Exception) {
            // sem espaço: ignora
        }
        return novos.size
    }

    private fun trim(f: File) {
        val keep = entries.takeLast(entries.size * 2 / 3)
        entries = ArrayList(keep)
        df.clear()
        for (e in entries) for (t in e.tokens) df[t] = (df[t] ?: 0) + 1
        f.writeText(entries.joinToString("") { it.title + "\t" + it.text + "\n" })
    }

    /** Busca no que a Nova guardou e, se o Nova Cérebro estiver instalado, também nele. */
    fun search(question: String, k: Int = 3): List<Hit> {
        val local = searchLocal(question, k)
        val brain = NovaBrainLink.search(question, k)
        if (brain.isEmpty()) return local
        return (local + brain).sortedWith(compareByDescending<Hit> { it.coverage }.thenByDescending { it.score }).take(k)
    }

    @Synchronized
    private fun searchLocal(question: String, k: Int): List<Hit> {
        load()
        val qs = NovaText.tokens(question).distinct()
        if (qs.isEmpty() || entries.isEmpty()) return emptyList()
        val n = entries.size.toDouble()
        fun idf(t: String) = Math.log(1.0 + n / (1.0 + (df[t] ?: 0)))
        val total = qs.sumOf { idf(it) }
        val hits = ArrayList<Hit>()
        for (e in entries) {
            var s = 0.0
            var m = 0
            for (t in qs) if (t in e.tokens) { s += idf(t); m++ }
            if (m == 0) continue
            val cov = s / total
            val bonus = if (e.titleTokens.any { it in qs }) 1.0 else 0.0
            val ok = if (qs.size == 1) bonus > 0 else m >= 2
            hits.add(Hit(e.title, e.text, s + bonus, if (ok) cov else 0.0))
        }
        return hits.sortedByDescending { it.score }.take(k)
    }

    @Synchronized
    fun size(): Int {
        load()
        return entries.size
    }

    @Synchronized
    fun topics(): List<String> {
        load()
        return entries.map { it.title }.distinct()
    }

    @Synchronized
    fun clear() {
        entries = ArrayList()
        df.clear()
        loaded = true
        try { file?.delete() } catch (e: Exception) { }
    }
}
