package com.nova.cerebro

import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.Random

/**
 * Rede neural pequena do Cérebro: um modelo de "embeddings" de palavras (skip-gram com amostragem negativa, como o word2vec).
 * Ela é treinada dentro do celular com os textos que o Cérebro guardou. Cada palavra vira um vetor de 48 números;
 * palavras usadas em contextos parecidos ficam perto. Isso ajuda a achar trechos relevantes mesmo sem a palavra exata.
 * É uma rede pequena e especializada, não um modelo de linguagem como o ChatGPT.
 */
object Neural {

    const val DIM = 48
    private const val WIN = 3
    private const val NEG = 5

    private class W(val v: FloatArray, val weight: Float)

    @Volatile
    private var model: HashMap<String, W>? = null

    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, "neural.bin")

    fun vocabSize(ctx: Context): Int { load(ctx); return model?.size ?: 0 }

    @Synchronized
    fun load(ctx: Context) {
        if (model != null) return
        val f = file(ctx)
        if (!f.exists()) return
        try {
            DataInputStream(f.inputStream().buffered()).use { inp ->
                val n = inp.readInt()
                val dim = inp.readInt()
                if (dim != DIM) return
                val m = HashMap<String, W>(n * 2)
                repeat(n) {
                    val w = inp.readUTF()
                    val weight = inp.readFloat()
                    val v = FloatArray(DIM) { inp.readFloat() }
                    m[w] = W(v, weight)
                }
                model = m
            }
        } catch (e: Exception) {
            model = null
        }
    }

    fun clear(ctx: Context) { model = null; file(ctx).delete() }

    private val SIG = FloatArray(1001) { i -> val x = (i - 500) / 500f * 6f; (1.0 / (1.0 + Math.exp(-x.toDouble()))).toFloat() }
    private fun sig(x: Float): Float = if (x >= 6f) 1f else if (x <= -6f) 0f else SIG[((x + 6f) / 12f * 1000f).toInt()]

    /**
     * Treina por até [budgetMs]. Devolve o tamanho do vocabulário, ou 0 se tem pouco texto.
     * Com [warm] = true, continua de onde o modelo salvo parou (palavras já conhecidas mantêm o que aprenderam),
     * com taxa de aprendizado menor e sorteio diferente de textos. Sem isso, recomeça do zero.
     */
    fun train(ctx: Context, db: BrainDb, budgetMs: Long, progress: (String) -> Unit, stop: () -> Boolean, warm: Boolean = false): Int {
        val t0 = System.currentTimeMillis()
        progress("Neural: lendo textos…")
        val texts = db.sample(40_000)
        if (texts.size < 300) { progress("Neural: poucos textos ainda (${texts.size}). Estude mais assuntos primeiro."); return 0 }
        val toks = ArrayList<List<String>>(texts.size)
        val freq = HashMap<String, Int>()
        var totalTokens = 0L
        for (t in texts) {
            val k = Txt.tokens(t)
            if (k.size < 4) continue
            toks.add(k)
            for (w in k) freq[w] = (freq[w] ?: 0) + 1
            totalTokens += k.size
        }
        val words = freq.entries.filter { it.value >= 3 }.sortedByDescending { it.value }.take(25_000).map { it.key }
        if (words.size < 200) { progress("Neural: vocabulário pequeno demais ainda."); return 0 }
        val idx = HashMap<String, Int>(words.size * 2)
        words.forEachIndexed { i, w -> idx[w] = i }
        val V = words.size
        val seqs = ArrayList<IntArray>(toks.size)
        for (k in toks) {
            val a = k.mapNotNull { idx[it] }.toIntArray()
            if (a.size >= 3) seqs.add(a)
        }
        val rnd = if (warm) Random(System.nanoTime()) else Random(42)
        val syn0 = FloatArray(V * DIM) { (rnd.nextFloat() - 0.5f) / DIM }
        if (warm) {
            load(ctx)
            val prev = model
            if (prev != null) for (i in 0 until V) {
                val o = prev[words[i]] ?: continue
                System.arraycopy(o.v, 0, syn0, i * DIM, DIM)
            }
        }
        val syn1 = FloatArray(V * DIM)
        // tabela para sortear palavras "negativas" (mais comuns saem mais, com peso 0.75)
        val table = IntArray(200_000)
        var norm = 0.0
        for (w in words) norm += Math.pow(freq[w]!!.toDouble(), 0.75)
        var wi = 0
        var cum = Math.pow(freq[words[0]]!!.toDouble(), 0.75) / norm
        for (i in table.indices) {
            table[i] = wi
            if (i.toDouble() / table.size > cum && wi < V - 1) { wi++; cum += Math.pow(freq[words[wi]]!!.toDouble(), 0.75) / norm }
        }
        val neu = FloatArray(DIM)
        var epoch = 0
        var lastMsg = 0L
        var done = false
        while (!done) {
            epoch++
            seqs.shuffle(rnd)
            var count = 0
            for (s in seqs) {
                if (++count % 200 == 0) {
                    val el = System.currentTimeMillis() - t0
                    if (el > budgetMs || stop()) { done = true; break }
                    if (el - lastMsg > 2000) { lastMsg = el; progress("Neural: treinando (rodada $epoch, ${el / 1000}s de ${budgetMs / 1000}s)…") }
                }
                val frac = ((System.currentTimeMillis() - t0).toFloat() / budgetMs).coerceIn(0f, 1f)
                val lr = (if (warm) 0.025f else 0.05f) * (1f - frac) + 0.005f
                for (i in s.indices) {
                    val w = s[i]
                    val b = rnd.nextInt(WIN)
                    val from = Math.max(0, i - WIN + b)
                    val to = Math.min(s.size - 1, i + WIN - b)
                    val o0 = w * DIM
                    for (j in from..to) {
                        if (j == i) continue
                        val c = s[j]
                        java.util.Arrays.fill(neu, 0f)
                        for (d in 0..NEG) {
                            val target: Int
                            val label: Float
                            if (d == 0) { target = c; label = 1f } else {
                                target = table[rnd.nextInt(table.size)]
                                if (target == c) continue
                                label = 0f
                            }
                            val o1 = target * DIM
                            var f = 0f
                            for (k in 0 until DIM) f += syn0[o0 + k] * syn1[o1 + k]
                            val g = (label - sig(f)) * lr
                            for (k in 0 until DIM) { neu[k] += g * syn1[o1 + k]; syn1[o1 + k] += g * syn0[o0 + k] }
                        }
                        for (k in 0 until DIM) syn0[o0 + k] += neu[k]
                    }
                }
            }
            if (epoch >= 30) done = true
        }
        // guarda o modelo
        val f = file(ctx)
        val tmp = File(f.path + ".tmp")
        DataOutputStream(tmp.outputStream().buffered()).use { out ->
            out.writeInt(V)
            out.writeInt(DIM)
            for (i in 0 until V) {
                out.writeUTF(words[i])
                out.writeFloat(Math.log(totalTokens.toDouble() / freq[words[i]]!!).toFloat())
                for (k in 0 until DIM) out.writeFloat(syn0[i * DIM + k])
            }
        }
        tmp.renameTo(f)
        model = null
        load(ctx)
        progress("Neural: pronta! $V palavras, $epoch rodadas, ${(System.currentTimeMillis() - t0) / 1000}s.")
        return V
    }

    /** Vetor médio (normalizado) das palavras do texto, ou null se nenhuma é conhecida. */
    fun embed(tokens: List<String>): FloatArray? {
        val m = model ?: return null
        val out = FloatArray(DIM)
        var any = false
        for (t in tokens) {
            val w = m[t] ?: continue
            any = true
            for (k in 0 until DIM) out[k] += w.v[k] * w.weight
        }
        if (!any) return null
        var n = 0f
        for (k in 0 until DIM) n += out[k] * out[k]
        n = Math.sqrt(n.toDouble()).toFloat()
        if (n == 0f) return null
        for (k in 0 until DIM) out[k] /= n
        return out
    }

    fun cos(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (k in 0 until DIM) s += a[k] * b[k]
        return s
    }

    /** Palavras mais parecidas com [word], pelo que a rede aprendeu. */
    fun similar(word: String, n: Int = 8): List<String> {
        val m = model ?: return emptyList()
        val key = Txt.tokens(word).firstOrNull() ?: return emptyList()
        val base = m[key] ?: return emptyList()
        fun norm(v: FloatArray): Float { var s = 0f; for (x in v) s += x * x; return Math.sqrt(s.toDouble()).toFloat() }
        val nb = norm(base.v)
        return m.entries.filter { it.key != key }.map { e ->
            var s = 0f
            for (k in 0 until DIM) s += base.v[k] * e.value.v[k]
            Pair(e.key, s / (nb * norm(e.value.v) + 1e-6f))
        }.sortedByDescending { it.second }.take(n).map { it.first }
    }
}
