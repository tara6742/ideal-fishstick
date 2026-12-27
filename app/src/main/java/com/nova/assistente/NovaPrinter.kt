package com.nova.assistente

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

/**
 * Impressora 3D (v4.2): Klipper/Moonraker (Mainsail, Fluidd) e OctoPrint, pela rede.
 * Status, progresso, pausar/retomar, pré-aquecer, esfriar, listar e iniciar arquivos.
 * Segurança: iniciar impressão, cancelar e levar à origem pedem "confirmo"; temperaturas têm limite
 * (bico até 280, mesa até 110); não mexe em temperatura nem na origem com a impressão em andamento;
 * parada de emergência só no botão da própria impressora.
 */
object NovaPrinter {

    private class St(val state: String, val file: String, val prog: Double, val leftSec: Long, val nozzle: Double, val nozzleT: Double, val bed: Double, val bedT: Double)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)
    private fun norm(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

    fun configured(ctx: Context) = prefs(ctx).getString("printer_url", "").orEmpty().isNotBlank()
    private fun octo(ctx: Context) = prefs(ctx).getString("printer_type", "moonraker") == "octoprint"

    private fun call(ctx: Context, method: String, path: String, body: String? = null): Pair<Int, String> {
        val c = URL(prefs(ctx).getString("printer_url", "").orEmpty().trim().trimEnd('/') + path).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000; c.requestMethod = method
        val key = NovaVault.get(prefs(ctx), "printer_key").orEmpty().trim()
        if (key.isNotEmpty()) { c.setRequestProperty("X-Api-Key", key); c.setRequestProperty("Authorization", "Bearer $key") }
        c.setRequestProperty("Content-Type", "application/json")
        return try {
            if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
            val code = c.responseCode
            Pair(code, (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty())
        } finally { c.disconnect() }
    }

    private fun status(ctx: Context): St {
        if (octo(ctx)) {
            val (c1, s1) = call(ctx, "GET", "/api/printer")
            val st = if (c1 == 409) "offline" else { if (c1 !in 200..299) throw IllegalStateException("$c1"); null }
            if (st != null) return St("offline", "", 0.0, 0, 0.0, 0.0, 0.0, 0.0)
            val p = JSONObject(s1)
            val t = p.optJSONObject("temperature")
            val tool = t?.optJSONObject("tool0"); val bed = t?.optJSONObject("bed")
            val j = JSONObject(call(ctx, "GET", "/api/job").second)
            val pr = j.optJSONObject("progress")
            val state = p.optJSONObject("state")?.optJSONObject("flags").let { f ->
                when { f?.optBoolean("printing") == true -> "printing"; f?.optBoolean("paused") == true -> "paused"; f?.optBoolean("error") == true -> "error"; else -> "standby" }
            }
            return St(state, j.optJSONObject("job")?.optJSONObject("file")?.optString("name", "").orEmpty(),
                (pr?.optDouble("completion", 0.0) ?: 0.0) / 100.0, pr?.optLong("printTimeLeft", 0) ?: 0,
                tool?.optDouble("actual", 0.0) ?: 0.0, tool?.optDouble("target", 0.0) ?: 0.0, bed?.optDouble("actual", 0.0) ?: 0.0, bed?.optDouble("target", 0.0) ?: 0.0)
        }
        val (c, s) = call(ctx, "GET", "/printer/objects/query?extruder&heater_bed&print_stats&virtual_sdcard")
        if (c !in 200..299) throw IllegalStateException("$c")
        val o = JSONObject(s).getJSONObject("result").getJSONObject("status")
        val ps = o.optJSONObject("print_stats"); val ex = o.optJSONObject("extruder"); val hb = o.optJSONObject("heater_bed")
        val prog = o.optJSONObject("virtual_sdcard")?.optDouble("progress", 0.0) ?: 0.0
        val dur = ps?.optDouble("print_duration", 0.0) ?: 0.0
        val left = if (prog > 0.02) (dur / prog - dur).toLong() else 0L
        return St(ps?.optString("state", "standby").orEmpty(), ps?.optString("filename", "").orEmpty(), prog, left,
            ex?.optDouble("temperature", 0.0) ?: 0.0, ex?.optDouble("target", 0.0) ?: 0.0, hb?.optDouble("temperature", 0.0) ?: 0.0, hb?.optDouble("target", 0.0) ?: 0.0)
    }

    private fun gcode(ctx: Context, nozzle: Int?, bed: Int?): Boolean {
        if (octo(ctx)) {
            var ok = true
            if (nozzle != null) ok = ok && call(ctx, "POST", "/api/printer/tool", """{"command":"target","targets":{"tool0":$nozzle}}""").first in 200..299
            if (bed != null) ok = ok && call(ctx, "POST", "/api/printer/bed", """{"command":"target","target":$bed}""").first in 200..299
            return ok
        }
        val sb = StringBuilder()
        if (nozzle != null) sb.append("M104 S$nozzle\n")
        if (bed != null) sb.append("M140 S$bed")
        return call(ctx, "POST", "/printer/gcode/script?script=" + URLEncoder.encode(sb.toString().trim(), "UTF-8")).first in 200..299
    }

    private fun job(ctx: Context, what: String): Boolean = if (octo(ctx)) {
        val b = when (what) { "pause" -> """{"command":"pause","action":"pause"}"""; "resume" -> """{"command":"pause","action":"resume"}"""; else -> """{"command":"cancel"}""" }
        call(ctx, "POST", "/api/job", b).first in 200..299
    } else call(ctx, "POST", "/printer/print/$what").first in 200..299

    private fun files(ctx: Context): List<String> = if (octo(ctx)) {
        val a = JSONObject(call(ctx, "GET", "/api/files/local?recursive=true").second).optJSONArray("files") ?: JSONArray()
        (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("type") == "machinecode" }.map { it.optString("path") }
    } else {
        val a = JSONObject(call(ctx, "GET", "/server/files/list?root=gcodes").second).optJSONArray("result") ?: JSONArray()
        (0 until a.length()).map { a.getJSONObject(it) }.sortedByDescending { it.optDouble("modified", 0.0) }.map { it.optString("path") }
    }

    private fun startFile(ctx: Context, f: String): Boolean = if (octo(ctx))
        call(ctx, "POST", "/api/files/local/" + URLEncoder.encode(f, "UTF-8").replace("%2F", "/").replace("+", "%20"), """{"command":"select","print":true}""").first in 200..299
    else call(ctx, "POST", "/printer/print/start?filename=" + URLEncoder.encode(f, "UTF-8")).first in 200..299

    private fun hm(s: Long): String { val h = s / 3600; val m = (s % 3600) / 60; return if (h > 0) "${h} h e ${m} min" else "${m} min" }

    private fun describe(s: St): String {
        val st = when (s.state) { "printing" -> "imprimindo"; "paused" -> "pausada"; "complete" -> "terminou a última impressão"; "cancelled" -> "cancelada"; "error" -> "com erro"; "offline" -> "desconectada da placa"; else -> "parada" }
        val sb = StringBuilder("A impressora está $st")
        if ((s.state == "printing" || s.state == "paused") && s.file.isNotEmpty()) {
            sb.append(" (${s.file.substringAfterLast('/')}, ${Math.round(s.prog * 100)}%")
            if (s.leftSec > 0) sb.append(", faltam ${hm(s.leftSec)}")
            sb.append(")")
        }
        sb.append(". Bico ${Math.round(s.nozzle)}°C").append(if (s.nozzleT > 0) " (alvo ${Math.round(s.nozzleT)})" else "")
        sb.append(", mesa ${Math.round(s.bed)}°C").append(if (s.bedT > 0) " (alvo ${Math.round(s.bedT)})." else ".")
        return sb.toString()
    }

    private val filaments = mapOf("pla" to (200 to 60), "petg" to (235 to 75), "abs" to (245 to 100), "asa" to (245 to 100), "tpu" to (220 to 50))

    private var pending: (() -> String)? = null
    private var pendingAt = 0L

    private val tips = listOf(
        Regex("""empen\w+|warping|descolando|levantando (?:o|a) canto""") to "Empenamento: limpe a mesa com álcool isopropílico, suba a mesa 5 a 10 graus, use brim, evite corrente de ar (ABS pede câmara fechada) e confira o nivelamento.",
        Regex("""stringing|fiozinho\w*|fios finos|teia""") to "Fiozinhos: seque o filamento, baixe a temperatura do bico em 5 a 10 graus e ajuste a retração (comece com 0,8 mm em direct drive e 5 mm em bowden).",
        Regex("""primeira camada|nao gruda|nao adere|solta da mesa""") to "Primeira camada: nivele de novo, ajuste o Z-offset (o filamento deve ficar levemente achatado), limpe a mesa e imprima a primeira camada devagar (20 mm/s).",
        Regex("""entupi\w+|bico entupido|nao sai filamento|nao extruda""") to "Bico entupido: aqueça a 20 graus acima do normal e empurre o filamento à mão; se não sair, faça uma limpeza a frio (cold pull) com nylon ou filamento branco.",
        Regex("""subextrus\w+|camadas (?:falhando|com falha|finas)|falhando extrusao""") to "Subextrusão: confira se o bico não está parcialmente entupido, suba a temperatura 5 a 10 graus, calibre o fluxo e os passos do extrusor e veja se a bobina gira solta."
    )

    fun handle(ctx: Context, t: String, n: String, async: ((String) -> Unit)?): String? {
        fun m(p: String) = Regex(p).find(n)
        val ASYNC = CommandProcessor.ASYNC

        // dicas de impressão 3D (funcionam sem configurar)
        if (Regex("""impress\w+|filamento|3d|bico|mesa""").containsMatchIn(n) || Regex("""empen\w+|stringing""").containsMatchIn(n)) {
            for ((r, a) in tips) if (r.containsMatchIn(n) && Regex("""\b(como|por que|porque|meu|minha|problema|resolver|arrumar|consertar|ajuda)\b""").containsMatchIn(n)) return a
        }

        if (!configured(ctx)) return null
        val a = async ?: return null

        if (m("""^(?:sim )?(?:confirmo|pode confirmar)$""") != null) {
            val p = pending
            if (p != null && System.currentTimeMillis() - pendingAt < 60_000) { pending = null; Thread { a(p()) }.start(); return ASYNC }
            return null
        }
        val P = """(?:impressora(?: 3d)?|impressao(?: 3d)?)"""

        fun bg(f: () -> String): String {
            Thread { a(try { f() } catch (e: Exception) { "Não consegui falar com a impressora. Confira o endereço e se ela está ligada e na mesma rede." }) }.start()
            return ASYNC
        }

        if (m("""^(?:status|situacao|progresso|como esta|como anda|quanto falta pra? terminar|quanto falta (?:para|pra) (?:a )?$P(?: terminar)?)(?: d\w+)? ?(?:a |da )?$P?$""") != null && Regex("""impress|falta""").containsMatchIn(n))
            return bg { describe(status(ctx)) }

        if (m("""^me avis\w+ quando (?:a )?$P (?:terminar|acabar|ficar pronta)$|^me avis\w+ quando terminar (?:a )?$P$""") != null) return bg {
            val s = status(ctx)
            if (s.state != "printing" || s.leftSec <= 0) "Não há uma impressão em andamento com tempo estimado."
            else { NovaAgenda.addReminder(ctx, "Impressão 3D deve terminar (confira a mesa)", System.currentTimeMillis() + (s.leftSec + 60) * 1000); "Aviso marcado para daqui a ${hm(s.leftSec + 60)}. É uma estimativa e pode variar." }
        }

        m("""^(pausar?|pausa|retome|retoma|retomar|continue|continua|continuar)\s+(?:a )?$P$""")?.let {
            val pause = it.groupValues[1].startsWith("paus")
            return bg { if (job(ctx, if (pause) "pause" else "resume")) (if (pause) "Impressão pausada." else "Impressão retomada.") else "A impressora recusou o comando." }
        }
        if (m("""^(?:cancele|cancela|cancelar|aborte|aborta|abortar)\s+(?:a )?$P$""") != null) {
            pending = { try { if (job(ctx, "cancel")) "Impressão cancelada." else "A impressora recusou." } catch (e: Exception) { "Não consegui falar com a impressora." } }; pendingAt = System.currentTimeMillis()
            return "Quer mesmo cancelar a impressão? Isso não dá para desfazer. Diga: confirmo."
        }
        if (m("""\b(?:parada de emergencia|emergencia)\b.*$P|$P.*\bemergencia\b""") != null)
            return "Parada de emergência eu não faço por voz. Use o botão da própria impressora ou desligue da tomada."

        m("""^(?:preaque\w*|aqueca|aquece|aquecer)\s+(?:a )?(?:$P )?(?:para |pra |com )?(pla|petg|abs|asa|tpu)$""")?.let {
            val f = filaments[it.groupValues[1]]!!
            return bg {
                if (status(ctx).state == "printing") "Ela está imprimindo, não mexo na temperatura agora."
                else if (gcode(ctx, f.first, f.second)) "Aquecendo para ${it.groupValues[1].uppercase()}: bico ${f.first} e mesa ${f.second}." else "A impressora recusou."
            }
        }
        m("""^(?:aqueca|aquece|ponha|coloca|ajusta|ajuste)\s+(?:o |a )?(bico|mesa)\s+(?:para|pra|em|a)\s+(\d{1,3})(?: graus)?$""")?.let {
            val v = it.groupValues[2].toInt(); val bico = it.groupValues[1] == "bico"
            if (bico && v > 280) return "Limite de segurança: bico até 280 graus."
            if (!bico && v > 110) return "Limite de segurança: mesa até 110 graus."
            return bg {
                if (status(ctx).state == "printing") "Ela está imprimindo, não mexo na temperatura agora."
                else if (if (bico) gcode(ctx, v, null) else gcode(ctx, null, v)) "${if (bico) "Bico" else "Mesa"} indo para $v graus." else "A impressora recusou."
            }
        }
        if (m("""^(?:esfrie|esfria|esfriar|desligue o aquecimento d\w+|desliga o aquecimento d\w+|apague o aquecimento d\w+)\s+(?:a )?$P$""") != null)
            return bg { if (status(ctx).state == "printing") "Ela está imprimindo, não desligo o aquecimento agora." else if (gcode(ctx, 0, 0)) "Aquecimento desligado." else "A impressora recusou." }

        if (m("""^(?:arquivos d\w+ $P|o que (?:posso|da pra) imprimir|meus arquivos de impressao)$""") != null)
            return bg { val l = files(ctx); if (l.isEmpty()) "Não achei arquivos na impressora." else "Arquivos mais recentes: " + l.take(8).joinToString(", ") { it.substringAfterLast('/').removeSuffix(".gcode") } + "." }

        m("""^(?:imprima|imprime|imprimir|inicie a impressao d\w+|comece a imprimir)\s+(?:o |a |o arquivo |arquivo )?(.+)$""")?.let {
            val q = norm(it.groupValues[1]).split(" ").filter { w -> w.length > 1 }
            if (q.isEmpty()) return@let
            return bg {
                val s = status(ctx)
                if (s.state == "printing" || s.state == "paused") "Já há uma impressão em andamento."
                else {
                    val f = files(ctx).firstOrNull { x -> val nx = norm(x); q.all { w -> nx.contains(w) } }
                    if (f == null) "Não achei esse arquivo. Diga: arquivos da impressora."
                    else {
                        pending = { try { if (startFile(ctx, f)) "Impressão de ${f.substringAfterLast('/')} iniciada." else "A impressora recusou." } catch (e: Exception) { "Não consegui falar com a impressora." } }
                        pendingAt = System.currentTimeMillis()
                        "Achei ${f.substringAfterLast('/')}. Confira se a mesa está limpa e livre. Diga: confirmo, para começar."
                    }
                }
            }
        }
        return null
    }
}
