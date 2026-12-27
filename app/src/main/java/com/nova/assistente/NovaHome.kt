package com.nova.assistente

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

/**
 * Casa e nuvem (v4.1).
 *  - Home Assistant: luzes, tomadas, ventiladores, cortinas, cenas, scripts e sensores,
 *    pela API REST (URL e token que você coloca na tela do app; o token fica só neste celular).
 *  - Gatilhos (webhooks): qualquer URL, por exemplo IFTTT, Make, Zapier ou webhook do Home Assistant,
 *    que por sua vez controla Alexa, Google Home, Tuya, planilhas, e-mail etc. na nuvem.
 * Por segurança: nunca destranca portas, não desarma alarmes e pede confirmação para abrir portões.
 */
object NovaHome {

    private class Ent(val id: String, val name: String, val nameN: String) {
        val domain: String get() = id.substringBefore('.')
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)
    private fun norm(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

    fun configured(ctx: Context) = prefs(ctx).getString("home_url", "").orEmpty().isNotBlank() && NovaVault.get(prefs(ctx), "home_token").orEmpty().isNotBlank()

    fun hooks(ctx: Context): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        for (line in prefs(ctx).getString("home_hooks", "").orEmpty().lines()) {
            val i = line.indexOf('=')
            if (i < 1) continue
            val name = norm(line.substring(0, i)); val url = line.substring(i + 1).trim()
            if (name.isNotEmpty() && (url.startsWith("https://") || url.startsWith("http://"))) m[name] = url
        }
        return m
    }

    private fun ents(ctx: Context): List<Ent> = try {
        val a = JSONArray(prefs(ctx).getString("home_ents", "[]"))
        (0 until a.length()).map { val p = a.getJSONArray(it); Ent(p.getString(0), p.getString(1), norm(p.getString(1))) }
    } catch (e: Exception) { emptyList() }

    // ---------------- HTTP ----------------
    private fun base(ctx: Context) = prefs(ctx).getString("home_url", "").orEmpty().trim().trimEnd('/')

    private fun call(ctx: Context, method: String, path: String, body: String? = null): Pair<Int, String> {
        val c = URL(base(ctx) + path).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000
        c.requestMethod = method
        c.setRequestProperty("Authorization", "Bearer " + NovaVault.get(prefs(ctx), "home_token").orEmpty().trim())
        c.setRequestProperty("Content-Type", "application/json")
        return try {
            if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
            val code = c.responseCode
            val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            Pair(code, s)
        } finally { c.disconnect() }
    }

    /** Baixa a lista de aparelhos do Home Assistant. Rode fora da thread principal. */
    fun refresh(ctx: Context): String {
        if (!configured(ctx)) return "Casa não configurada."
        return try {
            val (code, s) = call(ctx, "GET", "/api/states")
            if (code == 401) return "O token foi recusado. Gere outro no Home Assistant."
            if (code !in 200..299) return "O Home Assistant respondeu erro $code."
            val a = JSONArray(s)
            val keep = setOf("light", "switch", "fan", "cover", "lock", "scene", "script", "climate", "media_player", "input_boolean", "sensor", "binary_sensor", "humidifier", "vacuum")
            val out = JSONArray()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val id = o.getString("entity_id")
                if (id.substringBefore('.') !in keep) continue
                val name = o.optJSONObject("attributes")?.optString("friendly_name", "")?.ifEmpty { null } ?: id.substringAfter('.').replace('_', ' ')
                out.put(JSONArray().put(id).put(name))
                if (out.length() >= 1500) break
            }
            prefs(ctx).edit().putString("home_ents", out.toString()).putLong("home_ents_at", System.currentTimeMillis()).apply()
            "Casa conectada: ${out.length()} aparelhos encontrados."
        } catch (e: Exception) {
            "Não consegui falar com o Home Assistant. Confira o endereço e se o celular está na mesma rede (ou use um endereço de fora de casa)."
        }
    }

    // ---------------- achar aparelho ----------------
    private val stop = setOf("a", "o", "as", "os", "do", "da", "dos", "das", "de", "no", "na", "nos", "nas", "em", "meu", "minha", "casa", "todas", "todos", "um", "uma")
    private fun hint(tk: String) = when (tk) {
        "luz", "luzes", "lampada", "lampadas" -> "light"
        "ventilador" -> "fan"
        "tv", "televisao", "som" -> "media_player"
        "cortina", "cortinas", "persiana", "persianas", "portao", "garagem" -> "cover"
        "tomada" -> "switch"
        "ar", "condicionado" -> "climate"
        "aspirador", "robo" -> "vacuum"
        else -> ""
    }

    private fun find(ctx: Context, q: String, domains: Set<String>): Ent? {
        val tokens = norm(q).split(Regex("\\s+")).filter { it.isNotEmpty() && it !in stop }
        if (tokens.isEmpty()) return null
        val cand = ents(ctx).filter { it.domain in domains }
        var best: Ent? = null; var bestScore = -1
        for (e in cand) {
            val need = tokens.filter { hint(it) != e.domain }
            if (need.isEmpty()) { if (cand.count { it.domain == e.domain } == 1) return e else continue }
            if (!need.all { e.nameN.contains(it) }) continue
            val score = need.size * 100 - e.nameN.length
            if (score > bestScore) { best = e; bestScore = score }
        }
        return best
    }

    // ---------------- confirmação ----------------
    private var pending: (() -> String)? = null
    private var pendingAt = 0L

    // ---------------- comandos ----------------
    fun handle(ctx: Context, t: String, n: String, async: ((String) -> Unit)?): String? {
        fun m(p: String) = Regex(p).find(n)
        val a = async ?: return null
        val ASYNC = CommandProcessor.ASYNC

        // confirmação de ação sensível
        if (m("""^(?:sim )?(?:confirmo|pode confirmar|pode abrir)$""") != null) {
            val p = pending
            if (p != null && System.currentTimeMillis() - pendingAt < 60_000) {
                pending = null
                Thread { a(p()) }.start(); return ASYNC
            }
            return null
        }
        if (m("""^(?:cancela\w*|deixa pra la)$""") != null && pending != null) { pending = null; return "Cancelado." }

        // gatilhos de nuvem (webhooks): "dispare luz do quarto"
        m("""^(?:dispare|dispara|disparar|acione|aciona|acionar|gatilho|gatilho para|execute o gatilho)\s+(?:o |a )?(?:gatilho )?(.+)$""")?.let {
            val hs = hooks(ctx)
            val q = norm(it.groupValues[1])
            val key = hs.keys.firstOrNull { k -> k == q } ?: hs.keys.firstOrNull { k -> k.contains(q) || q.contains(k) }
            if (key != null) {
                val url = hs[key]!!
                Thread {
                    a(try {
                        val c = URL(url).openConnection() as HttpURLConnection
                        c.connectTimeout = 8000; c.readTimeout = 10000; c.requestMethod = "POST"
                        c.setRequestProperty("Content-Type", "application/json"); c.doOutput = true
                        c.outputStream.use { o -> o.write("""{"source":"nova","trigger":"${key.replace("\"", "")}"}""".toByteArray()) }
                        val code = c.responseCode; c.disconnect()
                        if (code in 200..299) "Gatilho $key disparado." else "O gatilho $key respondeu erro $code."
                    } catch (e: Exception) { "Não consegui disparar o gatilho $key. Confira a internet e o link." })
                }.start()
                return ASYNC
            }
        }

        if (!configured(ctx)) return null

        if (m("""^(?:atualizar|atualiza|sincronizar|sincroniza|conectar|reconectar) (?:a )?casa$""") != null) {
            Thread { a(refresh(ctx)) }.start(); return ASYNC
        }
        val list = ents(ctx)
        if (list.isEmpty()) {
            // primeira vez: baixa a lista em segundo plano e deixa o comando seguir o caminho normal
            if (System.currentTimeMillis() - prefs(ctx).getLong("home_try", 0) > 60_000) {
                prefs(ctx).edit().putLong("home_try", System.currentTimeMillis()).apply()
                Thread { refresh(ctx) }.start()
            }
            return null
        }

        if (m("""^(?:meus aparelhos|o que (?:tem|ha) na casa|aparelhos da casa|lista de aparelhos)$""") != null) {
            val names = list.filter { it.domain in setOf("light", "switch", "fan", "cover", "climate", "scene", "script", "media_player") }.map { it.name }
            return "Na casa: " + names.take(25).joinToString(", ") + (if (names.size > 25) " e mais ${names.size - 25}." else ".")
        }

        // estado e sensores
        m("""^(?:como esta|qual (?:e )?(?:o |a )?(?:estado|status|temperatura|umidade|situacao)(?: d\w+| n\w+)?|esta (?:ligad\w+|acesa|apagada|aberta|fechada|trancada)(?: a| o)?|a luz d\w+ esta (?:ligada|acesa))\s+(.+)$""")?.let {
            val e = find(ctx, it.groupValues[1], setOf("light", "switch", "fan", "cover", "lock", "climate", "media_player", "sensor", "binary_sensor", "input_boolean", "vacuum"))
            if (e != null) {
                Thread {
                    a(try {
                        val (c, s) = call(ctx, "GET", "/api/states/" + e.id)
                        if (c !in 200..299) "Não consegui ler ${e.name}." else {
                            val o = JSONObject(s); val st = o.getString("state"); val u = o.optJSONObject("attributes")?.optString("unit_of_measurement", "").orEmpty()
                            "${e.name}: " + when (st) {
                                "on" -> "ligado"; "off" -> "desligado"; "open" -> "aberto"; "closed" -> "fechado"; "locked" -> "trancado"
                                "unlocked" -> "destrancado"; "unavailable" -> "indisponível"; else -> "$st $u".trim()
                            } + "."
                        }
                    } catch (ex: Exception) { "Não consegui falar com a casa." })
                }.start()
                return ASYNC
            }
        }

        // cenas e scripts
        m("""^(?:ative|ativa|ativar|execute|executa|executar|rode|roda|modo|cena)\s+(?:a |o )?(?:cena |modo |script )?(.+)$""")?.let {
            val e = find(ctx, it.groupValues[1], setOf("scene", "script"))
            if (e != null) return service(ctx, a, e, e.domain, "turn_on", "Pronto, ${e.name} ativada.")
        }

        // trancar (destrancar é recusado)
        if (m("""^(?:destranque|destranca|destrancar|desarme|desarma|desarmar|abra a fechadura|abrir a fechadura)\b""") != null) {
            return "Por segurança eu não destranco portas nem desarmo alarmes por voz. Faça isso pelo próprio aplicativo."
        }
        m("""^(?:tranque|tranca|trancar)\s+(.+)$""")?.let {
            val e = find(ctx, it.groupValues[1], setOf("lock"))
            if (e != null) return service(ctx, a, e, "lock", "lock", "${e.name} trancada.")
        }

        // abrir/fechar cortinas, portão
        m("""^(?:abra|abre|abrir|levante|levanta|suba|sobe)\s+(.+)$""")?.let {
            val e = find(ctx, it.groupValues[1], setOf("cover"))
            if (e != null) {
                val sens = Regex("portao|garagem|porta").containsMatchIn(e.nameN)
                if (sens) {
                    pending = { callSync(ctx, e, "cover", "open_cover", "${e.name} abrindo.") }; pendingAt = System.currentTimeMillis()
                    return "Quer mesmo abrir ${e.name}? Diga: confirmo."
                }
                return service(ctx, a, e, "cover", "open_cover", "${e.name} abrindo.")
            }
        }
        m("""^(?:feche|fecha|fechar|baixe|baixa|desca|desce)\s+(.+)$""")?.let {
            val e = find(ctx, it.groupValues[1], setOf("cover"))
            if (e != null) return service(ctx, a, e, "cover", "close_cover", "${e.name} fechando.")
        }

        // ligar / desligar (só atua se achar um aparelho da casa com esse nome)
        m("""^(?:ligue|liga|ligar|acenda|acende|acender|ative|ativa|ativar|desligue|desliga|desligar|apague|apaga|apagar|desative|desativa|desativar)\s+(.+)$""")?.let {
            val off = Regex("^(?:desl|apag|desat)").containsMatchIn(n)
            if (Regex("""\b(lanterna|bluetooth|wifi|wi-fi|dados|tela|volume|brilho|bolinha|modo)\b""").containsMatchIn(it.groupValues[1])) return@let
            val e = find(ctx, it.groupValues[1], setOf("light", "switch", "fan", "input_boolean", "climate", "media_player", "humidifier", "vacuum"))
            if (e != null) return service(ctx, a, e, e.domain, if (off) "turn_off" else "turn_on", "${e.name} ${if (off) "desligado" else "ligado"}.")
        }
        return null
    }

    private fun callSync(ctx: Context, e: Ent, domain: String, svc: String, ok: String): String = try {
        val (c, _) = call(ctx, "POST", "/api/services/$domain/$svc", JSONObject().put("entity_id", e.id).toString())
        when { c in 200..299 -> ok; c == 401 -> "O token foi recusado."; else -> "A casa respondeu erro $c." }
    } catch (ex: Exception) { NovaLog.err("casa", ex); "Não consegui falar com a casa." }

    private fun service(ctx: Context, a: (String) -> Unit, e: Ent, domain: String, svc: String, ok: String): String {
        Thread { a(callSync(ctx, e, domain, svc, ok)) }.start()
        return CommandProcessor.ASYNC
    }
}
