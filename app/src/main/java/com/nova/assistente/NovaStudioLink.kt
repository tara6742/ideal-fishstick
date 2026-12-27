package com.nova.assistente

import android.content.Context
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicReference

/**
 * Ponte com o Roblox Studio (v4.8). O celular vira um pequeno servidor na rede local (porta 8765) e o plugin
 * Nova Importador, no PC, busca os projetos por ele e cria os scripts sozinho. O plugin também pode pedir
 * jogos à Nova pelo PC. Só aceita endereços da rede local e exige o código de 6 dígitos mostrado no app.
 * Só funciona com o app aberto ou a bolinha ativa, e com celular e PC na mesma rede Wi-Fi.
 */
object NovaStudioLink {
    private const val PORT = 8765
    @Volatile private var server: ServerSocket? = null
    private val pending = AtomicReference<String?>(null)
    @Volatile private var busy = false
    @Volatile private var last = "livre"
    @Volatile private var fails = 0
    @Volatile private var lockUntil = 0L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = prefs(ctx).getBoolean("studio_on", false)

    fun code(ctx: Context): String {
        var c = prefs(ctx).getString("studio_code", "").orEmpty()
        if (c.length != 6) { c = (100000 + SecureRandom().nextInt(900000)).toString(); prefs(ctx).edit().putString("studio_code", c).apply() }
        return c
    }

    fun ip(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }.filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress
    } catch (e: Exception) { null }

    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("studio_on", on).apply()
        if (on) start(ctx) else stop()
    }

    /** O app, ao gerar um projeto de Roblox, deixa-o na fila para o Studio buscar. */
    fun offer(text: String) { if (text.contains("```")) { pending.set(text); last = "pronto" } }

    fun start(ctx: Context) {
        if (server != null) return
        val app = ctx.applicationContext
        Thread {
            try {
                val s = ServerSocket(PORT, 8)
                server = s
                while (!s.isClosed) {
                    val c = s.accept()
                    Thread { try { handle(app, c) } catch (e: Exception) { NovaLog.err("studio", e) } }.start()
                }
            } catch (e: Exception) {
            } finally { server = null }
        }.start()
    }

    fun stop() { try { server?.close() } catch (e: Exception) { }; server = null }

    // ---------------- gerar o projeto (sem tela) ----------------
    fun generate(ctx: Context, request: String): String {
        val req = if (Regex("roblox", RegexOption.IGNORE_CASE).containsMatchIn(request)) request else "$request no Roblox"
        val key = NovaVault.get(prefs(ctx), "api_key").orEmpty().trim()
        val n0 = NovaBrain.norm(req)
        if (key.isNotEmpty()) {
            try { return ClaudeClient({ key }, { "" }, { false }).codeRoblox(req) } catch (e: Exception) { }
        } else if (NovaRoblox.isComplex(n0) || !NovaRoblox.hasTemplate(n0)) {
            FreeAi().codeRoblox(req)?.let { return it }
        }
        return OfflineCoder.generate(req) ?: ""
    }

    // ---------------- servidor HTTP mínimo ----------------
    private fun line(i: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 8192) {
            val b = i.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
        }
        return sb.toString()
    }

    private fun reply(s: Socket, code: Int, msg: String, body: String) {
        val b = body.toByteArray(Charsets.UTF_8)
        val h = "HTTP/1.1 $code $msg\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n"
        s.getOutputStream().apply { write(h.toByteArray()); write(b); flush() }
    }

    private fun handle(ctx: Context, sock: Socket) {
        sock.use { s ->
            s.soTimeout = 8000
            val a = s.inetAddress
            if (!(a.isSiteLocalAddress || a.isLoopbackAddress)) return
            val inp = s.getInputStream().buffered()
            val reqLine = line(inp) ?: return
            var len = 0
            while (true) {
                val h = line(inp) ?: break
                if (h.isEmpty()) break
                if (h.lowercase().startsWith("content-length:")) len = h.substring(15).trim().toIntOrNull() ?: 0
            }
            val body = if (len in 1..20000) {
                val buf = ByteArray(len); var r = 0
                while (r < len) { val n = inp.read(buf, r, len - r); if (n < 0) break; r += n }
                String(buf, 0, r, Charsets.UTF_8)
            } else ""
            val parts = reqLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]; val target = parts[1]
            val path = target.substringBefore('?')
            val c = Regex("[?&]c=(\\d+)").find(target)?.groupValues?.get(1)
            if (System.currentTimeMillis() < lockUntil) { reply(s, 429, "Too Many Requests", "bloqueado por 1 minuto"); return }
            if (c == null || c != code(ctx)) {
                if (++fails >= 10) { lockUntil = System.currentTimeMillis() + 60_000; fails = 0 }
                reply(s, 403, "Forbidden", "codigo errado"); return
            }
            fails = 0
            if (!enabled(ctx)) { reply(s, 503, "Unavailable", "desligado"); return }
            when {
                path == "/ping" -> reply(s, 200, "OK", "nova")
                path == "/status" -> reply(s, 200, "OK", last)
                path == "/pending" -> {
                    val p = pending.getAndSet(null)
                    if (p == null) reply(s, 204, "No Content", "") else { last = "livre"; reply(s, 200, "OK", p) }
                }
                path == "/request" && method == "POST" -> {
                    if (body.isBlank()) { reply(s, 400, "Bad Request", "pedido vazio"); return }
                    if (busy) { reply(s, 409, "Conflict", "ocupada gerando outro projeto"); return }
                    busy = true; last = "gerando"
                    reply(s, 202, "Accepted", "gerando")
                    Thread {
                        try {
                            val r = generate(ctx, body.trim())
                            if (r.contains("```")) { pending.set(r); last = "pronto" } else last = "falhou"
                        } catch (e: Exception) { last = "falhou" } finally { busy = false }
                    }.start()
                }
                else -> reply(s, 404, "Not Found", "?")
            }
        }
    }

    // ---------------- comandos de voz ----------------
    fun handle(ctx: Context, n: String): String? {
        val m = Regex("""^(ligar|ativar|conectar|desligar|desativar)\s+(?:o )?(?:roblox )?studio(?: do roblox)?$""").find(n) ?: return null
        val on = !m.groupValues[1].startsWith("des")
        setEnabled(ctx, on)
        if (!on) return "Ponte com o Roblox Studio desligada."
        val ip = ip() ?: return "Ligada, mas não achei o Wi-Fi. Conecte o celular na mesma rede do PC."
        return "Ponte ligada. No plugin do Studio use o endereço $ip e o código ${code(ctx)}."
    }
}
