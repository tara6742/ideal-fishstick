package com.nova.assistente

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * v4.0 "Jarvis": resumo do dia, clima, rotinas, memória pessoal, calculadora,
 * conversões, timer/alarme, status do aparelho e modo banco.
 * Nada aqui liga, manda mensagem ou paga sozinho.
 */
object NovaJarvis {

    private val ptBR = Locale("pt", "BR")
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)

    @Volatile private var depth = 0

    private fun orig(t: String, n: String, m: MatchResult, i: Int): String {
        val r = m.groups[i]?.range ?: return ""
        return if (t.length == n.length) t.substring(r).trim() else m.groupValues[i].trim()
    }

    /** Contexto que entra nas conversas com a IA: hora, nome, cidade e o que o usuário pediu para lembrar. */
    fun contextLine(p: android.content.SharedPreferences): String {
        val sb = StringBuilder("Agora são " + SimpleDateFormat("HH:mm 'de' EEEE, d 'de' MMMM 'de' yyyy", ptBR).format(Date()) + ". ")
        val nm = p.getString("jarvis_name", "").orEmpty()
        if (nm.isNotEmpty()) sb.append("O usuário se chama $nm. ")
        val city = p.getString("jarvis_city", "").orEmpty()
        if (city.isNotEmpty()) sb.append("Ele mora em $city. ")
        try {
            val a = JSONArray(p.getString("jarvis_facts", "[]"))
            if (a.length() > 0) sb.append("Coisas que ele pediu para você lembrar: " + (0 until minOf(a.length(), 20)).joinToString("; ") { a.getString(it) } + ". ")
        } catch (e: Exception) { }
        return sb.toString()
    }

    fun userName(ctx: Context): String = prefs(ctx).getString("jarvis_name", "") ?: ""

    // ------------------------------------------------------------------
    // Entrada
    // ------------------------------------------------------------------
    fun handle(ctx: Context, t: String, n: String, run: (String) -> String?, async: ((String) -> Unit)?): String? {
        fun m(p: String) = Regex(p).find(n)

        // ---- IA gratuita de terceiros (liga/desliga) ----
        m("""^(ligar|ativar|desligar|desativar) (?:a )?ia gratuita$""")?.let {
            val on = !it.groupValues[1].startsWith("des")
            prefs(ctx).edit().putBoolean("free_ai", on).apply()
            return if (on) "Ligada. Para conversar melhor sem chave, uso um serviço gratuito de terceiros e suas perguntas vão para ele. Ele pede um intervalo de uns 30 segundos entre perguntas. Para desligar, diga: desligar a IA gratuita."
            else "Desligada. Suas perguntas não vão mais para o serviço gratuito."
        }

        m("""^(ligar|desligar) (?:o )?cerebro primeiro$""")?.let {
            val on = it.groupValues[1] == "ligar"
            prefs(ctx).edit().putBoolean("brain_first", on).apply()
            return if (on) "Pronto, o Cérebro é a primeira fonte que eu consulto nas perguntas." else "Certo, o Cérebro volta a ser consultado depois das minhas respostas prontas."
        }

        // ---- modo banco ----
        if (m("""^(?:ativar |ligar |entrar no )?modo banco$|^vou (?:abrir|entrar n\w+|usar) (?:o )?(?:meu )?(?:banco|app do banco|aplicativo do banco)""") != null) {
            return bankMode(ctx)
        }

        // ---- resumo do dia ----
        if (m("""^(?:bom dia|resumo do dia|meu resumo|me atualiza|me atualize|briefing|me poe a par|status do dia)(?: nova)?$""") != null) {
            if (async == null) return "Não consegui montar o resumo agora."
            Thread { async(briefing(ctx)) }.start()
            return CommandProcessor.ASYNC
        }

        // ---- cidade e clima ----
        m("""^(?:minha cidade (?:e|eh)|moro (?:em|na|no)|estou (?:em|na|no)) (.+)$""")?.let {
            val c = orig(t, n, it, 1).trimEnd('.', '!')
            prefs(ctx).edit().putString("jarvis_city", c).apply()
            return "Certo, vou usar $c para o clima."
        }
        m("""^(?:(?:qual (?:e )?)?(?:a )?(?:previsao do tempo|previsao|clima|temperatura)(?: de hoje| agora| hoje)?(?: (?:em|de|para|pra|na|no) (.+))?|vai chover(?: hoje| amanha)?(?: (?:em|na|no) (.+))?|como (?:esta|ta) o tempo(?: (?:em|na|no) (.+))?)$""")?.let {
            val c = (1..3).map { i -> orig(t, n, it, i) }.firstOrNull { s -> s.isNotEmpty() }
                ?: prefs(ctx).getString("jarvis_city", "").orEmpty()
            if (c.isEmpty()) return "Qual é a sua cidade? Diga: minha cidade é São Paulo."
            if (async == null) return "Não consegui olhar o clima agora."
            Thread { async(weather(c)) }.start()
            return CommandProcessor.ASYNC
        }

        // ---- status do aparelho ----
        if (m("""^(?:status do sistema|status do aparelho|status do celular|diagnostico|como esta (?:o )?(?:meu )?(?:celular|aparelho))$""") != null) {
            return status(ctx)
        }

        // ---- timer e alarme ----
        m("""^(?:(?:coloca\w*|define\w*|ajusta\w*|cria\w*|criar|inicia\w*|me de) )?(?:um |uma )?(?:timer|temporizador) (?:de |para |pra )?(\d+) ?(segundo|seg|minuto|min|hora|h)\w*$""")?.let {
            val v = it.groupValues[1].toInt()
            val u = it.groupValues[2]
            val secs = when { u.startsWith("h") -> v * 3600; u.startsWith("s") -> v; else -> v * 60 }
            if (secs <= 0 || secs > 86400) return "Esse tempo não dá. Use de 1 segundo até 24 horas."
            return try {
                ctx.startActivity(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, secs)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true).putExtra(AlarmClock.EXTRA_MESSAGE, "Nova")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Timer de ${dur(secs)} começou."
            } catch (e: Exception) {
                "O seu relógio não deixou eu criar o timer."
            }
        }
        m("""^(?:(?:coloca\w*|define\w*|ajusta\w*|cria\w*|criar|me acorda\w*) )?(?:um |uma )?(?:alarme|despertador) (?:para |pra |as |a )*(\d{1,2})(?:(?::| ?h ?)(\d{2}))?(?: ?h(?:oras)?)?(?: da (manha|tarde|noite))?$""")?.let {
            var h = it.groupValues[1].toInt()
            val mi = it.groupValues[2].ifEmpty { "0" }.toInt()
            val p = it.groupValues[3]
            if ((p == "tarde" || p == "noite") && h in 1..11) h += 12
            if (h > 23 || mi > 59) return "Essa hora não existe."
            return try {
                ctx.startActivity(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, h)
                    .putExtra(AlarmClock.EXTRA_MINUTES, mi).putExtra(AlarmClock.EXTRA_MESSAGE, "Nova")
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                String.format("Alarme marcado para %d:%02d.", h, mi)
            } catch (e: Exception) {
                "O seu relógio não deixou eu criar o alarme."
            }
        }

        // ---- memória pessoal ----
        m("""^meu nome (?:e|eh) ([a-z ]{2,30})$""")?.let {
            val nm = orig(t, n, it, 1).replaceFirstChar { c -> c.uppercase() }
            prefs(ctx).edit().putString("jarvis_name", nm).apply()
            return "Prazer, $nm! Vou lembrar."
        }
        m("""^(?:saiba que|guarde que|guarda que|memorize que|memoriza que|lembre-se que|lembra-te que) (.+)$""")?.let {
            val f = orig(t, n, it, 1).trimEnd('.', '!')
            if (Regex("""senha|cpf|cartao|cvv|token|codigo de seguranca|pin\b|rg\b""").containsMatchIn(n))
                return "Isso parece dado sensível. Não guardo senhas, documentos nem cartões."
            val a = facts(ctx)
            if (a.length() >= 200) return "Minha memória pessoal está cheia. Peça: esqueça que, ou esqueça tudo sobre mim."
            a.put(f); prefs(ctx).edit().putString("jarvis_facts", a.toString()).apply()
            return "Guardado: $f."
        }
        if (m("""^o que (?:voce )?(?:sabe|lembra|guardou) (?:sobre|de) mim$|^o que voce sabe de mim$""") != null) {
            val a = facts(ctx)
            val nm = userName(ctx)
            if (a.length() == 0 && nm.isEmpty()) return "Ainda não sei nada de você. Diga: saiba que eu gosto de café."
            val l = (0 until a.length()).map { a.getString(it) }
            return (if (nm.isNotEmpty()) "Seu nome é $nm. " else "") +
                (if (l.isEmpty()) "" else "Eu sei que: " + l.joinToString("; ") + ".")
        }
        m("""^o que (?:voce )?(?:sabe|guardou|lembra) (?:sobre|do|da|de) (?!mim)(.+)$""")?.let {
            val w = it.groupValues[1].split(" ").filter { s -> s.length > 2 }
            val a = facts(ctx)
            val hit = (0 until a.length()).map { i -> a.getString(i) }.filter { f -> val nf = norm(f); w.any { x -> nf.contains(x) } }
            if (hit.isNotEmpty()) return "Sobre isso eu guardei: " + hit.joinToString("; ") + "."
        }
        if (m("""^(?:esqueca tudo(?: sobre mim)?|apague minha memoria|esqueca o que sabe sobre mim)$""") != null) {
            prefs(ctx).edit().remove("jarvis_facts").remove("jarvis_name").apply()
            return "Pronto, esqueci tudo o que você me contou."
        }
        m("""^esqueca que (.+)$""")?.let {
            val w = it.groupValues[1]
            val a = facts(ctx); val out = JSONArray(); var k = 0
            for (i in 0 until a.length()) if (norm(a.getString(i)).contains(w)) k++ else out.put(a.getString(i))
            prefs(ctx).edit().putString("jarvis_facts", out.toString()).apply()
            return if (k > 0) "Esqueci $k coisa(s)." else "Não achei isso na minha memória."
        }

        // ---- aprende sozinho o que voce conta sobre voce (fica so no celular) ----
        run {
            val pats = listOf(
                Regex("""^eu (?:gosto|adoro|amo|curto) (?:muito )?(?:de |do |da |dos |das )?(.+)$""") to "gosta de %s",
                Regex("""^eu (?:odeio|detesto|nao gosto (?:de |do |da )?)(.+)$""") to "não gosta de %s",
                Regex("""^eu moro (?:em|no|na|num|numa) (.+)$""") to "mora em %s",
                Regex("""^meu time (?:e|eh) (?:o |a )?(.+)$""") to "torce para o %s",
                Regex("""^eu trabalho (?:como|de|com|na|no) (.+)$""") to "trabalha com %s",
                Regex("""^eu estudo (.+)$""") to "estuda %s",
                Regex("""^eu tenho (?:um |uma )?(cachorro|cachorra|gato|gata|passaro|peixe|coelho) (?:chamad[oa] |que se chama |de nome )(.+)$""") to "tem um(a) %s chamado(a) %s"
            )
            for ((re, tpl) in pats) {
                val mm = re.find(n) ?: continue
                if (Regex("""senha|cpf|cartao|cvv|token|codigo|pin\b|rg\b|\bvoce\b|\bnova\b|\bvc\b""").containsMatchIn(n)) break
                val parts = (1 until mm.groupValues.size).map { i -> orig(t, n, mm, i).trim().trimEnd('.', '!', '?') }
                if (parts.any { it.isEmpty() || it.length > 60 }) break
                val fact = String.format(tpl, *parts.toTypedArray())
                val a = facts(ctx)
                if (a.length() >= 200) break
                for (i in 0 until a.length()) if (norm(a.getString(i)) == norm(fact)) return "Eu já sabia: você $fact."
                val first = a.length() == 0
                a.put(fact); prefs(ctx).edit().putString("jarvis_facts", a.toString()).apply()
                return "Anotei: você $fact." + if (first) " Guardo só no seu celular. Para esquecer, diga: esqueça que, e a palavra, ou: esqueça tudo sobre mim." else ""
            }
        }

        // ---- rotinas ----
        m("""^(?:crie|cria|criar|nova|salve|salva) (?:a |uma )?rotina (?:chamada |de |da |do )?([a-z0-9 ]{2,25}?)[:,] ?(.+)$""")?.let {
            val name = it.groupValues[1].trim()
            val src = if (t.length == n.length) t.substring(it.groups[2]!!.range) else it.groupValues[2]
            val steps = src.split(Regex("""\s*(?:;|,|\be depois\b|\bdepois\b|\be\b)\s*""")).map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
            if (steps.isEmpty()) return "Diga os passos. Exemplo: crie a rotina manhã: ligar lanterna, resumo do dia."
            if (steps.size > 12) return "No máximo 12 passos por rotina."
            val o = routines(ctx); o.put(name, JSONArray(steps)); prefs(ctx).edit().putString("jarvis_routines", o.toString()).apply()
            return "Rotina $name criada com ${steps.size} passo(s). Diga: rotina $name."
        }
        if (m("""^(?:minhas rotinas|quais (?:sao )?(?:as )?(?:minhas )?rotinas|lista de rotinas)$""") != null) {
            val k = routines(ctx).keys().asSequence().toList()
            return if (k.isEmpty()) "Você não tem rotinas. Diga: crie a rotina manhã: resumo do dia, ligar lanterna."
            else "Suas rotinas: " + k.joinToString(", ") + "."
        }
        m("""^(?:apague|apaga|apagar|remova|remove) (?:a )?rotina ([a-z0-9 ]+)$""")?.let {
            val o = routines(ctx)
            return if (o.has(it.groupValues[1].trim())) {
                o.remove(it.groupValues[1].trim()); prefs(ctx).edit().putString("jarvis_routines", o.toString()).apply(); "Rotina apagada."
            } else "Não achei essa rotina."
        }
        m("""^(?:executar |execute |executa |rodar |roda |inicia |iniciar )?(?:a )?rotina (?:de |da |do )?([a-z0-9 ]+)$""")?.let {
            val o = routines(ctx)
            val name = it.groupValues[1].trim()
            if (!o.has(name)) return null
            if (depth > 0) return "Rotina dentro de rotina não pode."
            val steps = o.getJSONArray(name)
            depth++
            try {
                val outs = ArrayList<String>()
                for (i in 0 until steps.length()) {
                    val r = try { run(steps.getString(i)) } catch (e: Exception) { null }
                    if (r != null && r != CommandProcessor.ASYNC) outs.add(r)
                }
                return "Rotina $name feita. " + outs.joinToString(" ")
            } finally { depth-- }
        }

        // ---- calculadora e conversões ----
        convert(n)?.let { return it }
        calc(n)?.let { return it }

        return null
    }

    // ------------------------------------------------------------------
    // Modo banco
    // ------------------------------------------------------------------
    private fun bankMode(ctx: Context): String {
        OverlayService.stop(ctx)
        val acc = NovaAccessibilityService.instance
        val off = try { acc?.disableSelf(); acc != null } catch (e: Exception) { false }
        return "Modo banco: fechei a bolinha" + (if (off) " e desliguei a acessibilidade" else "") +
            ", então os bancos devem abrir. Quando terminar, abra o Nova e ative a acessibilidade de novo em Ajustes. Eu não consigo me religar sozinha, por segurança do Android."
    }

    // ------------------------------------------------------------------
    // Resumo do dia
    // ------------------------------------------------------------------
    private fun briefing(ctx: Context): String {
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val sd = if (h < 12) "Bom dia" else if (h < 18) "Boa tarde" else "Boa noite"
        val nm = userName(ctx)
        val sb = StringBuilder()
        sb.append(sd).append(if (nm.isNotEmpty()) ", $nm. " else ". ")
        sb.append("Hoje é " + SimpleDateFormat("EEEE, d 'de' MMMM", ptBR).format(Date()) + ", ")
        sb.append(String.format("%d:%02d. ", h, cal.get(Calendar.MINUTE)))
        try { sb.append(NovaAgenda.dayText(ctx, 0)).append(' ') } catch (e: Exception) { }
        val b = battery(ctx)
        if (b != null) sb.append("Bateria em ${b.first} por cento${if (b.second) ", carregando" else ""}. ")
        val city = prefs(ctx).getString("jarvis_city", "").orEmpty()
        if (city.isNotEmpty()) sb.append(weather(city)) else sb.append("Diga minha cidade é e o nome, e eu incluo o clima.")
        return sb.toString().trim()
    }

    private fun battery(ctx: Context): Pair<Int, Boolean>? {
        val i = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (l < 0 || s <= 0) return null
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return Pair(l * 100 / s, st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL)
    }

    // ------------------------------------------------------------------
    // Clima (Open-Meteo, grátis e sem chave)
    // ------------------------------------------------------------------
    private fun http(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        return try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
    }

    fun weather(city: String): String = try {
        val g = JSONObject(http("https://geocoding-api.open-meteo.com/v1/search?count=1&language=pt&name=" + URLEncoder.encode(city, "UTF-8")))
        val r = g.optJSONArray("results")?.optJSONObject(0)
        if (r == null) "Não achei a cidade $city."
        else {
            val f = JSONObject(http("https://api.open-meteo.com/v1/forecast?latitude=${r.getDouble("latitude")}&longitude=${r.getDouble("longitude")}" +
                "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1"))
            val cur = f.getJSONObject("current")
            val d = f.getJSONObject("daily")
            val chuva = d.getJSONArray("precipitation_probability_max").optInt(0, -1)
            "Em ${r.getString("name")} agora faz ${Math.round(cur.getDouble("temperature_2m"))} graus, ${wcode(cur.getInt("weather_code"))}. " +
                "Hoje: mínima de ${Math.round(d.getJSONArray("temperature_2m_min").getDouble(0))} e máxima de ${Math.round(d.getJSONArray("temperature_2m_max").getDouble(0))}" +
                (if (chuva >= 0) ", chance de chuva de $chuva por cento." else ".")
        }
    } catch (e: Exception) {
        "Não consegui ver o clima agora. Confira a internet."
    }

    private fun wcode(c: Int) = when (c) {
        0 -> "céu limpo"; 1, 2 -> "parcialmente nublado"; 3 -> "nublado"; 45, 48 -> "com neblina"
        in 51..57 -> "com garoa"; in 61..67 -> "chovendo"; in 71..77 -> "com neve"
        in 80..82 -> "com pancadas de chuva"; in 95..99 -> "com tempestade"; else -> "tempo instável"
    }

    // ------------------------------------------------------------------
    // Status
    // ------------------------------------------------------------------
    private fun status(ctx: Context): String {
        val sb = StringBuilder("Diagnóstico: ")
        battery(ctx)?.let { sb.append("bateria ${it.first}%${if (it.second) " carregando" else ""}; ") }
        try {
            val mi = ActivityManager.MemoryInfo()
            (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            sb.append("memória livre ${mi.availMem / 1048576} de ${mi.totalMem / 1048576} MB; ")
            val sf = StatFs(Environment.getDataDirectory().path)
            sb.append(String.format(Locale.US, "armazenamento livre %.1f de %.1f GB; ", sf.availableBytes / 1e9, sf.totalBytes / 1e9))
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val cap = cm.getNetworkCapabilities(cm.activeNetwork)
            sb.append("rede: " + when {
                cap == null -> "sem internet"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "dados móveis"
                else -> "conectado"
            } + ".")
        } catch (e: Exception) { }
        return sb.toString()
    }

    // ------------------------------------------------------------------
    // Memória e rotinas (JSON nas preferências)
    // ------------------------------------------------------------------
    private fun facts(ctx: Context) = try { JSONArray(prefs(ctx).getString("jarvis_facts", "[]")) } catch (e: Exception) { JSONArray() }
    private fun routines(ctx: Context) = try { JSONObject(prefs(ctx).getString("jarvis_routines", "{}")) } catch (e: Exception) { JSONObject() }
    private fun norm(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

    private fun dur(s: Int): String = when {
        s % 3600 == 0 -> "${s / 3600} hora(s)"
        s % 60 == 0 -> "${s / 60} minuto(s)"
        else -> "$s segundo(s)"
    }

    // ------------------------------------------------------------------
    // Calculadora
    // ------------------------------------------------------------------
    fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "indefinido"
        if (abs(v - Math.rint(v)) < 1e-9 && abs(v) < 1e15) return Math.rint(v).toLong().toString()
        var s = String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
        s = s.replace('.', ',')
        return s
    }

    fun calc(n: String): String? {
        var e = Regex("""^(?:quanto (?:e|eh|da|fica|vale)|calcul\w+|conta)\s+""").replace(n.trim(), "").trimEnd('?', '.', '!')
        val onlyMath = Regex("""^[\d\s+\-*/x^().,%]+$""").matches(e)
        val had = e != n.trim().trimEnd('?', '.', '!')
        if (!had && !onlyMath) return null
        if (!had && Regex("""\d\s+\d""").containsMatchIn(e)) return null
        e = e.replace(Regex("""(\d),(\d)"""), "$1.$2")
        e = Regex("""(\d+(?:\.\d+)?)\s*%\s*de\s*(\d+(?:\.\d+)?)""").replace(e) { "(${it.groupValues[2]}*${it.groupValues[1]}/100)" }
        e = Regex("""raiz (?:quadrada )?de (\d+(?:\.\d+)?)""").replace(e) { "sqrt(${it.groupValues[1]})" }
        e = e.replace(" ao quadrado", "^2").replace(" ao cubo", "^3").replace(" elevado a ", "^")
            .replace(" mais ", "+").replace(" menos ", "-").replace(" vezes ", "*").replace(" multiplicado por ", "*")
            .replace(" dividido por ", "/").replace(" dividido ", "/").replace(" sobre ", "/")
        e = Regex("""(\d)\s*x\s*(\d)""").replace(e, "$1*$2")
        if (!Regex("""\d""").containsMatchIn(e)) return null
        if (!Regex("""[+\-*/^%]|sqrt""").containsMatchIn(e) && !had) return null
        return try {
            val v = Calc(e.replace(" ", "")).parse()
            "O resultado é ${fmt(v)}."
        } catch (ex: Exception) {
            null
        }
    }

    private class Calc(val s: String) {
        var i = 0
        fun parse(): Double { val v = expr(); if (i < s.length) throw IllegalStateException(); return v }
        fun expr(): Double {
            var v = term()
            while (i < s.length && (s[i] == '+' || s[i] == '-')) { val o = s[i++]; val r = term(); v = if (o == '+') v + r else v - r }
            return v
        }
        fun term(): Double {
            var v = pow()
            while (i < s.length && (s[i] == '*' || s[i] == '/')) { val o = s[i++]; val r = pow(); v = if (o == '*') v * r else v / r }
            return v
        }
        fun pow(): Double {
            val b = unary()
            if (i < s.length && s[i] == '^') { i++; return b.pow(pow()) }
            return b
        }
        fun unary(): Double {
            if (i < s.length && s[i] == '-') { i++; return -unary() }
            if (i < s.length && s[i] == '+') { i++; return unary() }
            return atom()
        }
        fun atom(): Double {
            if (s.startsWith("sqrt(", i)) { i += 5; val v = expr(); eat(')'); return sqrt(v) }
            if (i < s.length && s[i] == '(') { i++; val v = expr(); eat(')'); return post(v) }
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (st == i) throw IllegalStateException()
            return post(s.substring(st, i).toDouble())
        }
        fun post(v: Double): Double { if (i < s.length && s[i] == '%') { i++; return v / 100 }; return v }
        fun eat(c: Char) { if (i < s.length && s[i] == c) i++ else throw IllegalStateException() }
    }

    // ------------------------------------------------------------------
    // Conversões
    // ------------------------------------------------------------------
    private val units: Map<String, Pair<String, Double>> = mapOf(
        "km" to ("c" to 1000.0), "quilometro" to ("c" to 1000.0), "quilometros" to ("c" to 1000.0),
        "m" to ("c" to 1.0), "metro" to ("c" to 1.0), "metros" to ("c" to 1.0), "cm" to ("c" to 0.01), "centimetros" to ("c" to 0.01),
        "milha" to ("c" to 1609.344), "milhas" to ("c" to 1609.344), "pe" to ("c" to 0.3048), "pes" to ("c" to 0.3048),
        "polegada" to ("c" to 0.0254), "polegadas" to ("c" to 0.0254),
        "kg" to ("p" to 1000.0), "quilo" to ("p" to 1000.0), "quilos" to ("p" to 1000.0), "g" to ("p" to 1.0), "gramas" to ("p" to 1.0),
        "libra" to ("p" to 453.592), "libras" to ("p" to 453.592), "onca" to ("p" to 28.3495), "oncas" to ("p" to 28.3495),
        "litro" to ("v" to 1.0), "litros" to ("v" to 1.0), "l" to ("v" to 1.0), "ml" to ("v" to 0.001),
        "galao" to ("v" to 3.78541), "galoes" to ("v" to 3.78541),
        "celsius" to ("t" to 0.0), "c" to ("t" to 0.0), "fahrenheit" to ("t" to 1.0), "f" to ("t" to 1.0), "kelvin" to ("t" to 2.0)
    )

    fun convert(n: String): String? {
        val m = Regex("""^(?:converta?|converter|quanto (?:e|eh|sao|vale|da))\s+(-?\d+(?:[.,]\d+)?)\s*(?:graus? )?([a-z]+)\s+(?:em|para|pra)\s+(?:graus? )?([a-z]+)\??$""").find(n) ?: return null
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val a = units[m.groupValues[2]] ?: return null
        val b = units[m.groupValues[3]] ?: return null
        if (a.first != b.first) return "Essas unidades não combinam."
        val r = if (a.first == "t") {
            val c = when (a.second.toInt()) { 0 -> v; 1 -> (v - 32) * 5 / 9; else -> v - 273.15 }
            when (b.second.toInt()) { 0 -> c; 1 -> c * 9 / 5 + 32; else -> c + 273.15 }
        } else v * a.second / b.second
        return "${fmt(v)} ${m.groupValues[2]} são ${fmt(r)} ${m.groupValues[3]}."
    }
}
