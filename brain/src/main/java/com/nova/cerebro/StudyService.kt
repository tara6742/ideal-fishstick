package com.nova.cerebro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Estado visível na tela do app. */
object Status {
    /** Modo "4 lugares ao mesmo tempo": cada lugar roda numa thread com nome "N Lugar" e tem a sua linha. */
    @Volatile var multi: Boolean = false
    val parts = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var single: String = "Parado."
    var line: String
        get() = if (multi) parts.entries.sortedBy { it.key }.joinToString("\n") { it.key.substringAfter(' ') + ": " + it.value } else single
        set(v) { if (multi) parts[Thread.currentThread().name] = v else single = v }
    @Volatile var busy: Boolean = false
    @Volatile var stop: Boolean = false
}

/** Faz o trabalho pesado em segundo plano: estudar a Wikipédia, explorar apps e treinar a rede neural. */
class StudyService : Service() {

    companion object {
        const val SEEDS = "seeds"
        const val TOPIC = "topic"
        const val EXPLORE = "explore"
        const val TRAIN = "train"
        const val QUEUE = "queue"
        const val WORDS = "words"
        const val VIDEOS = "videos"
        const val DOUBTS = "doubts"
        const val MULTI = "multi"
        const val AUTOPILOT = "autopilot"
        const val STOP = "stop"

        fun start(ctx: Context, action: String, extra: String? = null) {
            val i = Intent(ctx, StudyService::class.java).putExtra("act", action)
            if (extra != null) i.putExtra("extra", extra)
            if (action == STOP) { Status.stop = true; return }
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun prefs(ctx: Context) = ctx.getSharedPreferences("cerebro", Context.MODE_PRIVATE)

        /** Máximo do treino: 67000 horas. */
        const val MAX_TRAIN_MIN = 67_000L * 60L

        /** 3000 minutos vira "2 d 2 h". */
        fun fmtMin(min: Long): String {
            val d = min / 1440
            val h = (min % 1440) / 60
            val m = min % 60
            val parts = ArrayList<String>()
            if (d > 0) parts.add("$d d")
            if (h > 0) parts.add("$h h")
            if (m > 0 || parts.isEmpty()) parts.add("$m min")
            return parts.joinToString(" ")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun foreground(text: String) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("cerebro", "Cérebro estudando", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "cerebro")
            .setContentTitle("Nova Cérebro")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(7, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val act = intent?.getStringExtra("act") ?: STOP
        val extra = intent?.getStringExtra("extra")
        foreground("Trabalhando…")
        if (Status.busy) {
            Status.line = "Já estou trabalhando. Toque em Parar para interromper."
            return START_NOT_STICKY
        }
        Status.busy = true
        Status.stop = false
        // mantém o processador acordado com a tela apagada (senão o sistema pausa o estudo)
        // no modo vídeos a tela precisa ficar ligada (para o celular não bloquear e dar para tirar capturas)
        @Suppress("DEPRECATION")
        val wlType = if (act == VIDEOS || act == MULTI) android.os.PowerManager.SCREEN_DIM_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP
        else android.os.PowerManager.PARTIAL_WAKE_LOCK
        val wl = (getSystemService(POWER_SERVICE) as android.os.PowerManager).newWakeLock(wlType, "cerebro:estudo")
        try {
            val hours = if (act == TRAIN || act == AUTOPILOT) { val mm = extra?.toLongOrNull() ?: 0L; if (mm > 0) Math.min(mm / 60 + 1, 67_001L) else 67_000L } else 3L
            wl.acquire(hours * 60 * 60 * 1000L)
        } catch (e: Exception) { }
        Thread {
            try {
                when (act) {
                    SEEDS -> studySeeds()
                    TOPIC -> if (!extra.isNullOrBlank()) studyTopic(extra)
                    QUEUE -> crawl()
                    WORDS -> studyWords()
                    VIDEOS -> VideoStudy.run(this, wordList())
                    DOUBTS -> studyDoubts()
                    MULTI -> studyMulti()
                    AUTOPILOT -> autopilot((extra?.toLongOrNull() ?: 0L) * 60_000L)
                    EXPLORE -> exploreApps()
                    TRAIN -> trainLoop((extra?.toLongOrNull() ?: 0L) * 60_000L)
                }
            } catch (e: Throwable) {
                Status.line = "Parei por um erro: " + (e.message ?: e.javaClass.simpleName)
            } finally {
                try { if (wl.isHeld) wl.release() } catch (e: Exception) { }
                Status.busy = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    /**
     * Treina a rede em ciclos de até 4 minutos, cada um continuando do anterior (com outros textos sorteados) e salvando no fim.
     * [totalMs] = 0 treina sem parar, até você tocar em Parar. Se parar no meio, o que já aprendeu é salvo.
     */
    private fun trainLoop(totalMs: Long) {
        val db = BrainDb.get(this)
        val t0 = System.currentTimeMillis()
        val alvo = if (totalMs > 0) " de ${fmtMin(totalMs / 60_000)}" else " (sem parar)"
        var cycle = 0
        var vocab = 0
        while (!Status.stop) {
            val left = if (totalMs > 0) totalMs - (System.currentTimeMillis() - t0) else Long.MAX_VALUE
            if (left < 20_000) break
            cycle++
            val c = cycle
            val v = Neural.train(this, db, Math.min(left, 240_000L), {
                Status.line = "Treino, ciclo $c, ${fmtMin((System.currentTimeMillis() - t0) / 60_000)}$alvo. $it"
            }, { Status.stop }, Neural.vocabSize(this) > 0)
            if (v == 0) return
            vocab = v
            prefs(this).edit().putInt("trained_at", db.passages()).apply()
        }
        Status.line = (if (Status.stop) "Parei o treino. " else "Treino terminado. ") + "$cycle ciclos, ${fmtMin((System.currentTimeMillis() - t0) / 60_000)}, $vocab palavras na rede."
    }

    private fun train(ms: Long) {
        val v = Neural.train(this, BrainDb.get(this), ms, { Status.line = it }, { Status.stop }, Neural.vocabSize(this) > 0)
        if (v > 0) prefs(this).edit().putInt("trained_at", BrainDb.get(this).passages()).apply()
    }

    private fun studySeeds() {
        val db = BrainDb.get(this)
        val titles = assets.open("seeds.txt").bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
        db.enqueue(titles, 0)
        crawl()
    }

    /**
     * Estuda as palavras selecionadas em 4 lugares ao mesmo tempo, cada um numa thread:
     * Wikipédia, Wikilivros e Wikiversidade, DuckDuckGo e vídeos do YouTube. Treina a rede neural uma vez, no fim.
     */
    private fun studyMulti() {
        val words = wordList()
        if (words.isEmpty()) { Status.line = "Escreva as palavras selecionadas primeiro."; return }
        val db = BrainDb.get(this)
        val start = db.passages()
        Status.parts.clear()
        Status.multi = true
        val jobs = listOf<Pair<String, () -> Unit>>(
            "1 Wikipédia" to { studyWords() },
            "2 Wikilivros e Wikiversidade" to { Sources.sisters(this, words) },
            "3 DuckDuckGo" to { Sources.duck(this, words) },
            "4 YouTube" to { VideoStudy.run(this, words) }
        )
        val threads = jobs.map { (name, job) ->
            Thread({
                try { job() } catch (e: Throwable) { Status.line = "Parei por um erro: " + (e.message ?: e.javaClass.simpleName) }
            }, name).also { it.start() }
        }
        threads.forEach { try { it.join() } catch (e: InterruptedException) { } }
        val resumo = Status.line
        Status.multi = false
        val novos = db.passages() - start
        Status.line = (if (Status.stop) "Parei. " else "Terminei os 4 lugares. ") + "$novos trechos novos no total.\n" + resumo
        if (!Status.stop && novos >= 300) train(90_000)
    }

    /**
     * Modo Jarvis: repete rodadas de 20 min estudando as palavras nos 4 lugares e 10 min treinando a rede neural,
     * até acabar o tempo total ([totalMs] = 0 não tem fim) ou você tocar em Parar. A tela fica ligada só na fase de estudo.
     */
    private fun autopilot(totalMs: Long) {
        if (wordList().isEmpty()) { Status.line = "Marque pelo menos um tema ou escreva palavras."; return }
        val t0 = System.currentTimeMillis()
        val studyMs = 20 * 60_000L
        val trainMs = 10 * 60_000L
        val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
        var round = 0
        while (!Status.stop) {
            val roundStart = System.currentTimeMillis()
            var left = if (totalMs > 0) totalMs - (roundStart - t0) else Long.MAX_VALUE
            if (left < 60_000) break
            round++

            // fase 1: estudar (tela ligada por causa do YouTube); um "cão de guarda" encerra a fase no tempo
            val aMs = Math.min(studyMs, left)
            @Suppress("DEPRECATION")
            val sl = pm.newWakeLock(android.os.PowerManager.SCREEN_DIM_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP, "cerebro:tela")
            try { sl.acquire(aMs + 120_000L) } catch (e: Exception) { }
            val timeout = java.util.concurrent.atomic.AtomicBoolean(false)
            val dog = Thread {
                try { Thread.sleep(aMs); if (!Status.stop) { timeout.set(true); Status.stop = true } } catch (e: InterruptedException) { }
            }
            dog.start()
            try { studyMulti() } finally {
                dog.interrupt()
                try { if (sl.isHeld) sl.release() } catch (e: Exception) { }
            }
            if (timeout.get()) Status.stop = false
            if (Status.stop) break

            // fase 2: treinar a rede neural
            left = if (totalMs > 0) totalMs - (System.currentTimeMillis() - t0) else Long.MAX_VALUE
            val bMs = Math.min(trainMs, left)
            if (bMs >= 20_000) trainLoop(bMs)
            if (Status.stop) break

            // se a rodada acabou muito rápido (sem internet ou pouco texto), espera um pouco antes de repetir
            if (System.currentTimeMillis() - roundStart < 15_000) {
                Status.line = "Rodada $round sem novidades. Esperando 30 s para tentar de novo…"
                var w = 0
                while (w < 30_000 && !Status.stop) { Thread.sleep(500); w += 500 }
            }
        }
        Status.line = (if (Status.stop) "Parei o Modo Jarvis. " else "Modo Jarvis terminou. ") +
            "$round rodadas em ${fmtMin((System.currentTimeMillis() - t0) / 60_000)}."
    }

    /** Estuda as dúvidas da Nova (perguntas que o Cérebro não soube responder): 2 artigos por pergunta. */
    private fun studyDoubts() {
        val list = Doubts.list(this)
        if (list.isEmpty()) { Status.line = "A Nova ainda não fez perguntas que eu não soubesse responder."; return }
        val db = BrainDb.get(this)
        val cap = prefs(this).getInt("cap_mb", 200) * 1_000_000L
        val start = db.passages()
        var n = 0
        for (d in list) {
            if (Status.stop) break
            if (db.bytes() >= cap) { Status.line = "Cheguei no limite de tamanho. Aumente o limite ou apague algo."; return }
            Status.line = "Estudando dúvida da Nova: $d"
            val titles = try { Wiki.search(d, 0, 3) } catch (e: Exception) { Status.line = "Sem internet agora. Tente de novo mais tarde."; return }
            for (t in titles.take(2)) {
                if (Status.stop) break
                if (db.hasPage(t)) continue
                val page = try { Wiki.fetch(t) } catch (e: Exception) { null } ?: continue
                db.addPassages(page.title, "wiki", Wiki.chunks(page.text)); n++
                Thread.sleep(600)
            }
            if (!Status.stop) Doubts.remove(this, d)
        }
        val novos = db.passages() - start
        Status.line = if (Status.stop) "Parei. $n artigos, $novos trechos novos." else "Estudei as dúvidas da Nova: $n artigos, $novos trechos novos."
        if (!Status.stop && novos >= 300) train(90_000)
    }

    /** Palavras escolhidas por você (campo "Palavras selecionadas"), separadas por vírgula ou linha. */
    private fun wordList(): List<String> =
        (prefs(this).getString("words", "") ?: "").split(',', '\n', ';').map { it.trim() }.filter { it.length >= 2 }.distinct()

    /**
     * Fica estudando SÓ artigos que tratam das palavras escolhidas, alternando entre elas, até você tocar em Parar.
     * Não usa a fila e não segue links: cada passo é uma busca na Wikipédia pela palavra, do mais ao menos relevante.
     */
    private fun studyWords() {
        val words = wordList()
        if (words.isEmpty()) { Status.line = "Escreva as palavras selecionadas primeiro."; return }
        val db = BrainDb.get(this)
        val cap = prefs(this).getInt("cap_mb", 200) * 1_000_000L
        val offset = HashMap<String, Int>()
        val done = HashSet<String>()
        var artigos = 0
        var sinceTrain = 0
        val start = db.passages()
        while (!Status.stop && done.size < words.size) {
            for (w in words) {
                if (Status.stop) break
                if (w in done) continue
                if (db.bytes() >= cap) { Status.line = "Cheguei no limite de tamanho. Aumente o limite ou apague algo."; return }
                val off = offset[w] ?: 0
                Status.line = "Palavra \"$w\": buscando artigos…  ($artigos artigos, ${db.passages() - start} trechos novos)"
                val titles = try { Wiki.search(w, off) } catch (e: Exception) {
                    Status.line = "Sem internet agora. Tentando de novo…"; Thread.sleep(8000); continue
                }
                if (titles.isEmpty()) { done.add(w); continue }
                offset[w] = off + titles.size
                for (t in titles) {
                    if (Status.stop) break
                    if (db.hasPage(t)) continue
                    Status.line = "Estudando \"$t\" (palavra: $w)  ($artigos artigos, ${db.passages() - start} trechos novos)"
                    val page = try { Wiki.fetch(t) } catch (e: Exception) { null } ?: continue
                    val n = db.addPassages(page.title, "wiki", Wiki.chunks(page.text))
                    db.done(t, 1)
                    artigos++; sinceTrain += n
                    Thread.sleep(600)
                }
            }
            if (!Status.stop && !Status.multi && sinceTrain >= 500) { train(60_000); sinceTrain = 0 }
        }
        Status.line = if (Status.stop) "Parei. $artigos artigos estudados, ${db.passages() - start} trechos novos."
        else "Acabaram os artigos dessas palavras: $artigos estudados, ${db.passages() - start} trechos novos."
    }

    /** Estuda SÓ o assunto pedido, sem mexer na fila antiga. Com "ler links" ligado, lê no máximo 8 links dele. */
    private fun studyTopic(t: String) {
        val db = BrainDb.get(this)
        val cap = prefs(this).getInt("cap_mb", 200) * 1_000_000L
        val start = db.passages()
        Status.line = "Estudando: $t"
        val page = try { Wiki.fetch(t.trim()) } catch (e: Exception) { null }
        if (page == null) { Status.line = "Não achei \"$t\" na Wikipédia, ou estou sem internet."; return }
        db.addPassages(page.title, "wiki", Wiki.chunks(page.text))
        db.done(t.trim(), 1); db.done(page.title, 1)
        var n = 1
        if (prefs(this).getBoolean("auto", false)) {
            for (l in page.links.filter { !it.contains(':') && it.length in 3..40 }.take(8)) {
                if (Status.stop || db.bytes() >= cap) break
                Status.line = "Estudando link de $t: $l"
                val p2 = try { Wiki.fetch(l) } catch (e: Exception) { null } ?: continue
                db.addPassages(p2.title, "wiki", Wiki.chunks(p2.text)); db.done(l, 1); n++
                Thread.sleep(600)
            }
        }
        val novos = db.passages() - start
        Status.line = "Terminei \"$t\": $n artigo(s), $novos trechos novos."
        if (!Status.stop && novos >= 300) train(90_000)
    }

    /** Estuda a fila. Com "estudar sozinho" ligado, segue os links dos artigos até 2 níveis. */
    private fun crawl() {
        val db = BrainDb.get(this)
        val p = prefs(this)
        val cap = p.getInt("cap_mb", 200) * 1_000_000L
        val depthMax = 0
        var n = 0
        var fails = 0
        val start = db.passages()
        while (!Status.stop) {
            if (db.bytes() >= cap) { Status.line = "Cheguei no limite de tamanho. Aumente o limite ou apague algo."; break }
            val job = db.nextQueued()
            if (job == null) { Status.line = "Terminei a fila: estudei $n assuntos."; break }
            Status.line = "Estudando: ${job.first}  ($n assuntos, ${db.passages()} trechos, fila ${db.pending()})"
            val page = try { Wiki.fetch(job.first) } catch (e: Exception) { fails++; null }
            if (page == null) {
                db.done(job.first, 2)
                if (fails >= 6) { Status.line = "Sem internet ou a Wikipédia não respondeu. Tente de novo mais tarde."; break }
                Thread.sleep(300)
                continue
            }
            fails = 0
            db.addPassages(page.title, "wiki", Wiki.chunks(page.text))
            db.done(job.first, 1)
            if (page.title != job.first) db.done(page.title, 1)
            if (job.second < depthMax) db.enqueue(page.links.filter { !it.contains(':') && it.length in 3..40 }.take(40), job.second + 1)
            n++
            Thread.sleep(600)
        }
        val novos = db.passages() - start
        // depois de estudar bastante, treina a rede neural de novo
        if (!Status.stop && novos >= 300) train(90_000)
        else if (Status.stop) Status.line = "Parei. Guardei $novos trechos novos."
    }

    private val BLOCK = Regex(
        "bank|banco|bradesco|itau|santander|nubank|caixa|sicredi|sicoob|picpay|mercadopago|paypal|wallet|carteira|pagamento|pix|" +
            "authenticator|password|senha|bitwarden|lastpass|keepass|whatsapp|telegram|signal|messenger|messaging|mensagens|sms|" +
            "mail|gmail|outlook|email|dialer|telefone|phone|contacts|contatos|settings|configura|packageinstaller|vending|" +
            "play store|tinder|bumble|photos|fotos|galeria|gallery|camera|files|arquivos|documents|drive|dropbox|gov|receita|inss"
    )

    private fun exploreApps() {
        val svc = BrainAccess.instance
        if (svc == null) { Status.line = "Ative o acessibilidade do Nova Cérebro primeiro (botão na tela)."; return }
        val sel = prefs(this).getStringSet("explore_apps", emptySet()) ?: emptySet()
        if (sel.isEmpty()) { Status.line = "Escolha os apps que ele pode explorar."; return }
        val db = BrainDb.get(this)
        var total = 0
        for (pkg in sel) {
            if (Status.stop) break
            val label = try { packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString() } catch (e: Exception) { pkg }
            if (BLOCK.containsMatchIn((pkg + " " + label).lowercase())) continue
            Status.line = "Explorando $label… (não mexa no celular)"
            val launch = packageManager.getLaunchIntentForPackage(pkg) ?: continue
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
            var waited = 0
            while (svc.frontPackage() != pkg && waited < 8000) { Thread.sleep(500); waited += 500 }
            if (svc.frontPackage() != pkg) continue
            Thread.sleep(1500)
            val seen = LinkedHashSet<String>()
            var still = 0
            for (i in 0 until 12) {
                if (Status.stop || svc.frontPackage() != pkg) break
                val before = seen.size
                seen.addAll(svc.visibleLines())
                if (seen.size == before) still++ else still = 0
                if (still >= 2) break
                if (!svc.scrollDown()) break
                Thread.sleep(1800)
            }
            val passages = ArrayList<String>()
            val sb = StringBuilder()
            for (line in seen) {
                if (line.length < 20) continue
                if (sb.length + line.length > 500) { passages.add(sb.toString().trim()); sb.setLength(0) }
                sb.append(line).append(' ')
            }
            if (sb.isNotBlank()) passages.add(sb.toString().trim())
            total += db.addPassages("App $label", "app", passages)
        }
        Status.line = "Terminei de explorar: $total trechos novos."
        if (total >= 50 && !Status.stop) train(60_000)
    }
}
