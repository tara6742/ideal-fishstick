package com.nova.cerebro

import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.Random

/**
 * Rede neural do Cérebro, em duas partes, treinadas dentro do celular com os textos que ele guardou:
 *
 * 1) Embeddings de palavras (skip-gram com amostragem negativa, como o word2vec): cada palavra vira um vetor de
 *    96 números. Palavras usadas em contextos parecidos ficam perto.
 *
 * 2) Camada extra (um "encoder" com camada escondida): pega o vetor médio de um texto e o refina por
 *        z = e + W2 · tanh(W1 · e + b1)
 *    Ela aprende, com perda contrastiva (InfoNCE, com os outros itens do lote como exemplos errados), a aproximar
 *    título/pergunta do trecho certo e trecho do trecho seguinte. Começa idêntica à parte 1 (W2 = 0) e só é usada na
 *    busca se, num teste interno, achar o trecho certo mais vezes do que sem ela.
 *
 * É uma rede pequena e especializada, não um modelo de linguagem como o ChatGPT.
 */
object Neural {

    const val DIM = 96
    private const val WIN = 3
    private const val NEG = 5
    private const val HID = 128
    private const val MAX_VOCAB = 40_000
    private val PREFIX = Regex("^(Vídeo: |Web: |Wikilivros: |Wikiversidade: |App )")

    private class W(val v: FloatArray, val weight: Float)

    /** Camada extra: z = e + W2·tanh(W1·e + b1). */
    private class Enc(val d: Int, val h: Int) {
        val w1 = FloatArray(h * d)
        val b1 = FloatArray(h)
        val w2 = FloatArray(d * h)
        var evalEnc = 0f
        var evalBase = 0f
        var enabled = false

        fun forward(e: FloatArray, hid: FloatArray, z: FloatArray) {
            for (i in 0 until h) {
                var s = b1[i]
                val o = i * d
                for (k in 0 until d) s += w1[o + k] * e[k]
                hid[i] = Math.tanh(s.toDouble()).toFloat()
            }
            for (k in 0 until d) {
                var s = e[k]
                val o = k * h
                for (i in 0 until h) s += w2[o + i] * hid[i]
                z[k] = s
            }
        }

        fun finite(): Boolean {
            for (x in w1) if (x.isNaN() || x.isInfinite()) return false
            for (x in b1) if (x.isNaN() || x.isInfinite()) return false
            for (x in w2) if (x.isNaN() || x.isInfinite()) return false
            return true
        }
    }

    @Volatile
    private var model: HashMap<String, W>? = null

    @Volatile
    private var dim = DIM

    @Volatile
    private var enc: Enc? = null

    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, "neural.bin")
    private fun encFile(ctx: Context) = File(ctx.applicationContext.filesDir, "encoder.bin")

    fun vocabSize(ctx: Context): Int { load(ctx); return model?.size ?: 0 }

    private fun pct(x: Float) = Math.round(x * 100f)

    /** Resumo para mostrar na tela. */
    fun summary(ctx: Context): String {
        load(ctx)
        val m = model ?: return "Rede neural: ainda não treinada"
        val e = enc
        val extra = when {
            e == null -> "camada extra: ainda não treinada"
            e.enabled -> "camada extra: ligada, teste ${pct(e.evalEnc)}% contra ${pct(e.evalBase)}% sem ela"
            else -> "camada extra: desligada, teste ${pct(e.evalEnc)}% contra ${pct(e.evalBase)}%"
        }
        return "Rede neural: treinada (${m.size} palavras, $dim números por palavra; $extra)"
    }

    @Synchronized
    fun load(ctx: Context) {
        if (model != null) return
        val f = file(ctx)
        if (!f.exists()) return
        try {
            DataInputStream(f.inputStream().buffered()).use { inp ->
                val n = inp.readInt()
                val d = inp.readInt()
                if (d < 8 || d > 512 || n < 0 || n > 200_000) return
                val m = HashMap<String, W>(n * 2)
                repeat(n) {
                    val w = inp.readUTF()
                    val weight = inp.readFloat()
                    val v = FloatArray(d) { inp.readFloat() }
                    m[w] = W(v, weight)
                }
                model = m
                dim = d
            }
        } catch (e: Exception) {
            model = null
        }
        loadEnc(ctx)
    }

    private fun loadEnc(ctx: Context) {
        val f = encFile(ctx)
        if (!f.exists()) { enc = null; return }
        try {
            DataInputStream(f.inputStream().buffered()).use { inp ->
                val d = inp.readInt()
                val h = inp.readInt()
                if (d != dim || h != HID) { enc = null; return }
                val e = Enc(d, h)
                for (i in e.w1.indices) e.w1[i] = inp.readFloat()
                for (i in e.b1.indices) e.b1[i] = inp.readFloat()
                for (i in e.w2.indices) e.w2[i] = inp.readFloat()
                e.evalEnc = inp.readFloat()
                e.evalBase = inp.readFloat()
                e.enabled = inp.readBoolean()
                enc = if (e.finite()) e else null
            }
        } catch (e: Exception) {
            enc = null
        }
    }

    private fun saveEnc(ctx: Context, e: Enc) {
        val f = encFile(ctx)
        val tmp = File(f.path + ".tmp")
        DataOutputStream(tmp.outputStream().buffered()).use { out ->
            out.writeInt(e.d)
            out.writeInt(e.h)
            for (x in e.w1) out.writeFloat(x)
            for (x in e.b1) out.writeFloat(x)
            for (x in e.w2) out.writeFloat(x)
            out.writeFloat(e.evalEnc)
            out.writeFloat(e.evalBase)
            out.writeBoolean(e.enabled)
        }
        tmp.renameTo(f)
    }

    fun clear(ctx: Context) {
        model = null
        enc = null
        file(ctx).delete()
        encFile(ctx).delete()
    }

    private val SIG = FloatArray(1001) { i -> val x = (i - 500) / 500f * 6f; (1.0 / (1.0 + Math.exp(-x.toDouble()))).toFloat() }
    private fun sig(x: Float): Float = if (x >= 6f) 1f else if (x <= -6f) 0f else SIG[((x + 6f) / 12f * 1000f).toInt()]

    /**
     * Treina por até [budgetMs]: cerca de 70% nos embeddings de palavras e o resto na camada extra.
     * Com [warm] = true, os embeddings continuam do modelo salvo (se tiver o mesmo tamanho) e a camada extra continua
     * de onde parou. Devolve o tamanho do vocabulário, ou 0 se tem pouco texto.
     */
    fun train(ctx: Context, db: BrainDb, budgetMs: Long, progress: (String) -> Unit, stop: () -> Boolean, warm: Boolean = false): Int {
        val t0 = System.currentTimeMillis()
        val embBudget = Math.max(5_000L, (budgetMs * 0.7).toLong())
        progress("Neural: lendo textos…")
        var texts: List<String> = db.sample(40_000)
        if (texts.size < 300) { progress("Neural: poucos textos ainda (${texts.size}). Estude mais assuntos primeiro."); return 0 }
        var toks = ArrayList<List<String>>(texts.size)
        val freq = HashMap<String, Int>()
        var totalTokens = 0L
        for (t in texts) {
            val k = Txt.tokens(t)
            if (k.size < 4) continue
            toks.add(k)
            for (w in k) freq[w] = (freq[w] ?: 0) + 1
            totalTokens += k.size
        }
        texts = emptyList()
        val words = freq.entries.filter { it.value >= 3 }.sortedByDescending { it.value }.take(MAX_VOCAB).map { it.key }
        if (words.size < 200) { progress("Neural: vocabulário pequeno demais ainda."); return 0 }
        val idx = HashMap<String, Int>(words.size * 2)
        words.forEachIndexed { i, w -> idx[w] = i }
        val V = words.size
        val seqs = ArrayList<IntArray>(toks.size)
        for (k in toks) {
            val a = k.mapNotNull { idx[it] }.toIntArray()
            if (a.size >= 3) seqs.add(a)
        }
        toks = ArrayList()

        // só continua do modelo salvo se ele tem o mesmo tamanho de vetor
        load(ctx)
        val prev = model
        val cont = warm && prev != null && dim == DIM
        val rnd = if (cont) Random(System.nanoTime()) else Random(42)
        val syn0 = FloatArray(V * DIM) { (rnd.nextFloat() - 0.5f) / DIM }
        if (cont && prev != null) {
            for (i in 0 until V) {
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
                    if (el > embBudget || stop()) { done = true; break }
                    if (el - lastMsg > 2000) { lastMsg = el; progress("Neural: palavras, rodada $epoch (${el / 1000}s de ${embBudget / 1000}s)…") }
                }
                val frac = ((System.currentTimeMillis() - t0).toFloat() / embBudget).coerceIn(0f, 1f)
                val lr = (if (cont) 0.025f else 0.05f) * (1f - frac) + 0.005f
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

        val extra = try {
            trainEncoder(ctx, db, t0 + budgetMs, progress, stop)
        } catch (e: Throwable) {
            "Camada extra: erro (${e.message ?: e.javaClass.simpleName})."
        }
        progress("Neural: pronta! $V palavras, $DIM números cada, $epoch rodadas, ${(System.currentTimeMillis() - t0) / 1000}s. $extra")
        return V
    }

    private fun unit(z: FloatArray, u: FloatArray): Float {
        var n = 0f
        for (v in z) n += v * v
        n = Math.sqrt(n.toDouble()).toFloat()
        if (n < 1e-6f) n = 1e-6f
        for (k in z.indices) u[k] = z[k] / n
        return n
    }

    private fun dot(a: FloatArray, b: FloatArray, n: Int): Float {
        var s = 0f
        for (k in 0 until n) s += a[k] * b[k]
        return s
    }

    private fun adam(w: FloatArray, g: FloatArray, m: FloatArray, v: FloatArray, lr: Float, t: Int) {
        val b1 = 0.9f
        val b2 = 0.999f
        val c1 = (1.0 - Math.pow(0.9, t.toDouble())).toFloat()
        val c2 = (1.0 - Math.pow(0.999, t.toDouble())).toFloat()
        for (i in w.indices) {
            m[i] = b1 * m[i] + (1f - b1) * g[i]
            v[i] = b2 * v[i] + (1f - b2) * g[i] * g[i]
            w[i] -= lr * (m[i] / c1) / (Math.sqrt((v[i] / c2).toDouble()).toFloat() + 1e-8f)
        }
    }

    /** Em quantos casos o trecho certo ficou entre os 5 melhores, entre todos os trechos do teste. */
    private fun recall5(qv: List<FloatArray>, pv: List<FloatArray>, qt: List<String>, pt: List<String>): Float {
        if (qv.isEmpty()) return 0f
        var hit = 0
        for (i in qv.indices) {
            val target = dot(qv[i], pv[i], qv[i].size)
            var better = 0
            for (j in pv.indices) {
                if (j == i || pt[j] == qt[i]) continue
                if (dot(qv[i], pv[j], qv[i].size) > target) better++
            }
            if (better < 5) hit++
        }
        return hit.toFloat() / qv.size
    }

    /**
     * Treina a camada extra até [deadline]. Pares de treino: (título, trecho) e (trecho, trecho seguinte do mesmo artigo).
     * Separa uma parte para teste e só liga a camada se ela achar o trecho certo mais vezes do que os vetores sem ela.
     */
    private fun trainEncoder(ctx: Context, db: BrainDb, deadline: Long, progress: (String) -> Unit, stop: () -> Boolean): String {
        if (model == null || dim != DIM) return ""
        if (stop() || deadline - System.currentTimeMillis() < 4000) return ""
        progress("Neural: montando pares para a camada extra…")
        val rows = db.samplePairs(12_000)
        val qs = ArrayList<FloatArray>()
        val ps = ArrayList<FloatArray>()
        val qt = ArrayList<String>()
        val pt = ArrayList<String>()
        fun add(q: String, p: String) {
            val a = base(Txt.tokens(q)) ?: return
            val b = base(Txt.tokens(p)) ?: return
            qs.add(a); ps.add(b); qt.add(q); pt.add(p)
        }
        for (r in rows) {
            val title = r.title.replace(PREFIX, "").trim()
            if (title.length >= 3) add(title, r.a)
            val b = r.b
            if (b != null) add(r.a, b)
        }
        val n = qs.size
        if (n < 400) return "Camada extra: poucos pares ainda ($n). Estude mais assuntos."

        val rnd = Random(System.nanoTime())
        val order = (0 until n).toMutableList()
        order.shuffle(rnd)
        val nTest = Math.min(500, n / 5)
        val test = order.subList(0, nTest).toIntArray()
        val train = order.subList(nTest, n).toIntArray()

        val D = DIM
        val H = HID
        var e0 = enc
        if (e0 == null || e0.d != D || e0.h != H) {
            e0 = Enc(D, H)
            val sc = (1.0 / Math.sqrt(D.toDouble())).toFloat()
            for (i in e0.w1.indices) e0.w1[i] = rnd.nextGaussian().toFloat() * sc
        }
        val net: Enc = e0

        val B = Math.min(64, train.size)
        val hq = Array(B) { FloatArray(H) }
        val hp = Array(B) { FloatArray(H) }
        val zq = Array(B) { FloatArray(D) }
        val zp = Array(B) { FloatArray(D) }
        val uq = Array(B) { FloatArray(D) }
        val up = Array(B) { FloatArray(D) }
        val nq = FloatArray(B)
        val np = FloatArray(B)
        val dq = Array(B) { FloatArray(D) }
        val dp = Array(B) { FloatArray(D) }
        val S = Array(B) { FloatArray(B) }
        val G = Array(B) { FloatArray(B) }
        val tmp = FloatArray(B)
        val ids = IntArray(B)
        val gw1 = FloatArray(H * D)
        val gb1 = FloatArray(H)
        val gw2 = FloatArray(D * H)
        val mw1 = FloatArray(H * D); val vw1 = FloatArray(H * D)
        val mb1 = FloatArray(H); val vb1 = FloatArray(H)
        val mw2 = FloatArray(D * H); val vw2 = FloatArray(D * H)
        val dz = FloatArray(D)
        val dpre = FloatArray(H)
        val scale = 20f
        val lr = 0.003f

        fun back(e: FloatArray, hid: FloatArray, u: FloatArray, nz: Float, dU: FloatArray) {
            var dt = 0f
            for (k in 0 until D) dt += u[k] * dU[k]
            for (k in 0 until D) dz[k] = (dU[k] - u[k] * dt) / nz
            for (k in 0 until D) {
                val g = dz[k]
                val o = k * H
                for (i in 0 until H) gw2[o + i] += g * hid[i]
            }
            for (i in 0 until H) {
                var s = 0f
                for (k in 0 until D) s += net.w2[k * H + i] * dz[k]
                dpre[i] = s * (1f - hid[i] * hid[i])
            }
            for (i in 0 until H) {
                val g = dpre[i]
                gb1[i] += g
                val o = i * D
                for (k in 0 until D) gw1[o + k] += g * e[k]
            }
        }

        var step = 0
        val stopAt = deadline - 1500
        var lastMsg = 0L
        val tStart = System.currentTimeMillis()
        while (System.currentTimeMillis() < stopAt && !stop()) {
            for (i in 0 until B) ids[i] = train[rnd.nextInt(train.size)]
            for (i in 0 until B) {
                net.forward(qs[ids[i]], hq[i], zq[i]); nq[i] = unit(zq[i], uq[i])
                net.forward(ps[ids[i]], hp[i], zp[i]); np[i] = unit(zp[i], up[i])
            }
            for (i in 0 until B) for (j in 0 until B) S[i][j] = scale * dot(uq[i], up[j], D)
            // G = 1/2 (P + Q - 2*identidade) / B, com P = softmax por linha e Q = softmax por coluna
            for (i in 0 until B) {
                var mx = -1e30f
                for (j in 0 until B) if (S[i][j] > mx) mx = S[i][j]
                var sum = 0f
                for (j in 0 until B) { val x = Math.exp((S[i][j] - mx).toDouble()).toFloat(); G[i][j] = x; sum += x }
                for (j in 0 until B) G[i][j] /= sum
            }
            for (j in 0 until B) {
                var mx = -1e30f
                for (i in 0 until B) if (S[i][j] > mx) mx = S[i][j]
                var sum = 0f
                for (i in 0 until B) { val x = Math.exp((S[i][j] - mx).toDouble()).toFloat(); tmp[i] = x; sum += x }
                for (i in 0 until B) G[i][j] += tmp[i] / sum
            }
            for (i in 0 until B) for (j in 0 until B) G[i][j] = 0.5f * (G[i][j] - (if (i == j) 2f else 0f)) / B
            for (i in 0 until B) { java.util.Arrays.fill(dq[i], 0f); java.util.Arrays.fill(dp[i], 0f) }
            for (i in 0 until B) for (j in 0 until B) {
                val g = G[i][j] * scale
                for (k in 0 until D) { dq[i][k] += g * up[j][k]; dp[j][k] += g * uq[i][k] }
            }
            java.util.Arrays.fill(gw1, 0f); java.util.Arrays.fill(gb1, 0f); java.util.Arrays.fill(gw2, 0f)
            for (i in 0 until B) {
                back(qs[ids[i]], hq[i], uq[i], nq[i], dq[i])
                back(ps[ids[i]], hp[i], up[i], np[i], dp[i])
            }
            step++
            adam(net.w1, gw1, mw1, vw1, lr, step)
            adam(net.b1, gb1, mb1, vb1, lr, step)
            adam(net.w2, gw2, mw2, vw2, lr, step)
            val el = System.currentTimeMillis() - tStart
            if (el - lastMsg > 2000) { lastMsg = el; progress("Neural: camada extra, passo $step…") }
        }
        if (step == 0) return ""
        if (!net.finite()) { enc = null; encFile(ctx).delete(); return "Camada extra: ficou instável e foi descartada." }

        // teste interno com pares que ela não viu neste ciclo
        fun enc1(v: FloatArray): FloatArray {
            val hh = FloatArray(H)
            val z = FloatArray(D)
            net.forward(v, hh, z)
            val u = FloatArray(D)
            unit(z, u)
            return u
        }
        val tqB = test.map { qs[it] }
        val tpB = test.map { ps[it] }
        val tqt = test.map { qt[it] }
        val tpt = test.map { pt[it] }
        val rBase = recall5(tqB, tpB, tqt, tpt)
        val rEnc = recall5(tqB.map { enc1(it) }, tpB.map { enc1(it) }, tqt, tpt)
        net.evalBase = rBase
        net.evalEnc = rEnc
        net.enabled = step >= 50 && rEnc > rBase + 0.01f
        saveEnc(ctx, net)
        enc = net
        return "Camada extra: $step passos. Teste interno (achar o trecho certo entre ${test.size}): ${pct(rEnc)}% com ela e ${pct(rBase)}% sem ela. " +
            (if (net.enabled) "Ligada na busca." else "Desligada na busca (ainda não melhorou).")
    }

    /** Vetor médio (normalizado) das palavras do texto, ou null se nenhuma é conhecida. */
    private fun base(tokens: List<String>): FloatArray? {
        val m = model ?: return null
        val d = dim
        val out = FloatArray(d)
        var any = false
        for (t in tokens) {
            val w = m[t] ?: continue
            if (w.v.size != d) continue
            any = true
            for (k in 0 until d) out[k] += w.v[k] * w.weight
        }
        if (!any) return null
        var n = 0f
        for (k in 0 until d) n += out[k] * out[k]
        n = Math.sqrt(n.toDouble()).toFloat()
        if (n == 0f) return null
        for (k in 0 until d) out[k] /= n
        return out
    }

    /** Vetor do texto para a busca: o vetor médio, refinado pela camada extra quando ela está ligada. */
    fun embed(tokens: List<String>): FloatArray? {
        val e = base(tokens) ?: return null
        val x = enc
        if (x != null && x.enabled && x.d == e.size) {
            val hid = FloatArray(x.h)
            val z = FloatArray(x.d)
            x.forward(e, hid, z)
            val u = FloatArray(x.d)
            unit(z, u)
            return u
        }
        return e
    }

    fun cos(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (k in 0 until Math.min(a.size, b.size)) s += a[k] * b[k]
        return s
    }

    /** Palavras mais parecidas com [word], pelo que a rede aprendeu. */
    fun similar(word: String, n: Int = 8): List<String> {
        val m = model ?: return emptyList()
        val key = Txt.tokens(word).firstOrNull() ?: return emptyList()
        val base = m[key] ?: return emptyList()
        fun norm(v: FloatArray): Float { var s = 0f; for (x in v) s += x * x; return Math.sqrt(s.toDouble()).toFloat() }
        val nb = norm(base.v)
        return m.entries.filter { it.key != key && it.value.v.size == base.v.size }.map { e ->
            var s = 0f
            for (k in base.v.indices) s += base.v[k] * e.value.v[k]
            Pair(e.key, s / (nb * norm(e.value.v) + 1e-6f))
        }.sortedByDescending { it.second }.take(n).map { it.first }
    }
}
