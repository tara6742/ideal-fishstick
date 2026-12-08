package com.nova.assistente

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

/**
 * Deixa a Nova ler apps que VOCÊ escolheu, para aprender com o que aparece neles.
 * Ela só LÊ e ROLA a tela: não clica, não digita, não compra, não curte, não envia nada.
 * Apps sensíveis (bancos, mensagens, e-mail, senhas, galeria, ajustes) são bloqueados e nem aparecem na lista.
 * O que lê fica só neste celular, na base de conhecimento da Nova.
 */
object NovaExplore {

    private val BLOCK = Regex(
        "bank|banco|bradesco|itau|santander|nubank|caixa|sicredi|sicoob|picpay|mercadopago|paypal|wallet|carteira|pagamento|pix|" +
            "authenticator|password|senha|bitwarden|lastpass|keepass|whatsapp|telegram|signal|messenger|messaging|mensagens|sms|" +
            "mail|gmail|outlook|email|dialer|telefone|phone|contacts|contatos|settings|configura|packageinstaller|vending|" +
            "play store|tinder|bumble|photos|fotos|galeria|gallery|camera|files|arquivos|documents|drive|dropbox|gov|receita|inss"
    )

    private val STOP = Regex("\\b(parar|pare|para|cancelar|cancele|interromper)\\b.*\\bexplor\\w*\\b")
    private val ALL = Regex("\\b(explor\\w+|estud\\w+|aprend\\w+)\\b.*\\b(apps? (selecionados?|liberados?|escolhidos?)|meus apps)\\b")
    private val ONE = Regex("\\b(?:explore|explorar|aprenda com|aprender com|aprenda no|estude o app|estude no)\\s+(?:o |a |os |as )?(?:app |aplicativo )?(.+)$")

    @Volatile
    var running = false
        private set

    @Volatile
    private var stopFlag = false

    fun isBlocked(pkg: String, label: String): Boolean {
        val s = (pkg + " " + label).lowercase()
        return BLOCK.containsMatchIn(s)
    }

    fun selected(prefs: SharedPreferences): Set<String> = prefs.getStringSet("explore_apps", emptySet()) ?: emptySet()

    fun labelOf(ctx: Context, pkg: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    } catch (e: Exception) {
        pkg
    }

    private val SEARCH = Regex("^(?:pesquis\\w+|procur\\w+|busc\\w+)\\s+(.+?)\\s+(?:no|na|pelo|pela|dentro d[oa])\\s+(?:app |aplicativo )?(.+)$")

    /** "Pesquise gatos no app Wikipédia": abre o app liberado, usa a busca dele e lê o resultado. */
    private fun handleSearch(ctx: Context, prefs: SharedPreferences, n: String, say: (String) -> Unit): Boolean {
        val m = SEARCH.find(n) ?: return false
        val term = m.groupValues[1].trim()
        val name = m.groupValues[2].trim()
        val app = selected(prefs).map { Pair(it, labelOf(ctx, it)) }
            .filter { !isBlocked(it.first, it.second) }
            .firstOrNull { val l = NovaBrain.norm(it.second); l.isNotEmpty() && (l.contains(name) || name.contains(l)) }
            ?: return false
        val svc = NovaAccessibilityService.instance
        if (svc == null) {
            say("Ative o controle do celular da Nova, em Ajustes, Acessibilidade.")
            return true
        }
        if (running) {
            say("Já estou explorando outra coisa. Diga parar de explorar.")
            return true
        }
        say("Vou pesquisar $term no ${app.second}. Não mexa no celular até eu terminar.")
        running = true
        stopFlag = false
        Thread {
            val out = try {
                searchOne(ctx, svc, app.first, app.second, term)
            } catch (e: Exception) {
                "Não consegui pesquisar agora."
            } finally {
                running = false
            }
            say(out)
        }.start()
        return true
    }

    private fun searchOne(ctx: Context, svc: NovaAccessibilityService, pkg: String, label: String, term: String): String {
        val launch = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return "Não consegui abrir o $label."
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        var waited = 0
        while (svc.frontPackage() != pkg && waited < 8000) { Thread.sleep(500); waited += 500 }
        if (svc.frontPackage() != pkg) return "Não consegui abrir o $label."
        Thread.sleep(2000)
        if (!svc.searchInFrontApp(term)) return "Não achei onde pesquisar dentro do $label."
        Thread.sleep(3500)

        val seen = LinkedHashSet<String>()
        for (i in 0 until 4) {
            if (stopFlag || svc.frontPackage() != pkg) break
            seen.addAll(svc.visibleLines())
            if (!svc.scrollDown()) break
            Thread.sleep(1500)
        }
        val lines = seen.filter { it.length >= 25 }.distinct().take(40)
        if (lines.isEmpty()) return "Pesquisei $term no $label, mas não consegui ler os resultados."
        val passages = ArrayList<String>()
        val sb = StringBuilder()
        for (line in lines) {
            if (sb.length + line.length > 400) { passages.add(sb.toString().trim()); sb.setLength(0) }
            sb.append(line).append(' ')
        }
        if (sb.isNotBlank()) passages.add(sb.toString().trim())
        val novos = NovaKb.add("App $label: $term", passages)
        NovaMood.learned()
        val resumo = lines.take(3).joinToString(". ").take(380)
        return "Pesquisei $term no $label. Encontrei: $resumo. Guardei $novos trechos para lembrar depois."
    }

    /** Interpreta frases como "explore o app Wikipédia". Devolve verdadeiro se tratou a frase. */
    fun handle(ctx: Context, prefs: SharedPreferences, raw: String, say: (String) -> Unit): Boolean {
        val n = NovaBrain.norm(raw)
        if (STOP.containsMatchIn(n)) {
            if (running) { stopFlag = true; say("Parando de explorar.") } else say("Não estou explorando nada agora.")
            return true
        }
        if (handleSearch(ctx, prefs, n, say)) return true
        val all = ALL.containsMatchIn(n)
        val one = if (all) null else ONE.find(n)
        if (!all && one == null) return false

        val sel = selected(prefs)
        if (sel.isEmpty()) {
            say("Você ainda não escolheu apps. Em Ajustes, toque em Apps para a Nova explorar.")
            return true
        }
        val svc = NovaAccessibilityService.instance
        if (svc == null) {
            say("Ative o controle do celular da Nova, em Ajustes, Acessibilidade.")
            return true
        }
        if (running) {
            say("Já estou explorando. Diga parar de explorar para cancelar.")
            return true
        }
        val all2 = sel.map { Pair(it, labelOf(ctx, it)) }.filter { !isBlocked(it.first, it.second) }
        val targets = if (all) all2 else {
            val name = one!!.groupValues[1].trim()
            all2.filter { val l = NovaBrain.norm(it.second); l.contains(name) || name.contains(l) }
        }
        if (targets.isEmpty()) {
            say("Esse app não está na sua lista liberada. Em Ajustes, toque em Apps para a Nova explorar.")
            return true
        }
        say("Vou explorar " + targets.joinToString(", ") { it.second } + ". Deixe a tela ligada e não mexa no celular até eu terminar. Para parar, diga parar de explorar.")
        running = true
        stopFlag = false
        Thread {
            var total = 0
            val ok = ArrayList<String>()
            try {
                for ((pkg, label) in targets) {
                    if (stopFlag) break
                    val c = exploreOne(ctx, svc, pkg, label)
                    if (c >= 0) { total += c; ok.add(label) }
                }
            } catch (e: Exception) {
                // segue para o resumo
            } finally {
                running = false
            }
            say(
                if (ok.isEmpty()) "Não consegui explorar. Veja se a tela está desbloqueada e se o app abre."
                else "Terminei. Explorei " + ok.joinToString(", ") + " e guardei $total trechos novos. Pergunte sobre eles quando quiser."
            )
        }.start()
        return true
    }

    /** Abre o app, lê a tela, rola e repete. Devolve quantos trechos novos guardou, ou -1 se não abriu. */
    private fun exploreOne(ctx: Context, svc: NovaAccessibilityService, pkg: String, label: String): Int {
        val launch = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return -1
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)

        var waited = 0
        while (svc.frontPackage() != pkg && waited < 8000) {
            Thread.sleep(500)
            waited += 500
        }
        if (svc.frontPackage() != pkg) return -1
        Thread.sleep(1500)

        val seen = LinkedHashSet<String>()
        var still = 0
        for (i in 0 until 10) {
            if (stopFlag || svc.frontPackage() != pkg) break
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
            if (sb.length + line.length > 400) {
                passages.add(sb.toString().trim())
                sb.setLength(0)
            }
            sb.append(line).append(' ')
        }
        if (sb.isNotBlank()) passages.add(sb.toString().trim())
        return NovaKb.add("App $label", passages)
    }
}
