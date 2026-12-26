package com.nova.assistente

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/** Manda comandos ao bot de Minecraft Java (pasta minecraft-bot, Mineflayer) que roda no Termux, no PC ou em outro aparelho. */
object NovaBot {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)
    private fun base(ctx: Context) = prefs(ctx).getString("mcbot_url", "http://127.0.0.1:3000").orEmpty().trimEnd('/')

    private fun send(ctx: Context, path: String, body: String?): String = try {
        val c = URL(base(ctx) + path).openConnection() as HttpURLConnection
        c.connectTimeout = 4000; c.readTimeout = 8000
        c.requestMethod = if (body == null) "GET" else "POST"
        if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) } }
        val s = (if (c.responseCode in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
        c.disconnect(); s.ifBlank { "Pronto." }
    } catch (e: Exception) {
        "Não achei o bot de Minecraft. Ele precisa estar rodando (Termux ou PC) e dentro do seu servidor Java. Veja a pasta minecraft-bot, arquivo LEIA-ME."
    }

    fun handle(ctx: Context, n: String, async: ((String) -> Unit)?): String? {
        val a = async ?: return null
        Regex("""^bot (?:do )?minecraft (?:fica |esta )?(?:em |no endereco )(\S+)$""").find(n)?.let {
            val h = it.groupValues[1].removePrefix("http://").trimEnd('/')
            prefs(ctx).edit().putString("mcbot_url", "http://" + (if (h.contains(':')) h else "$h:3000")).apply()
            return "Certo, vou falar com o bot em $h."
        }
        val cmd = when {
            Regex("""^(?:minere|minerar|colete|coletar|pegue|pegar)\s+\d+\s+(?:diamantes?|ferro|ouro|carvao|redstone|lapis|cobre|esmeraldas?|madeira|troncos?|pedras?|areia)$""").matches(n) -> n
            Regex("""^(?:parar|pare|para) (?:o )?bot(?: do minecraft)?$""").matches(n) -> "parar"
            Regex("""^(?:status|como esta) (?:do )?bot(?: do minecraft)?$""").matches(n) -> "status"
            Regex("""^bot (?:venha|vem aqui)$""").matches(n) -> "venha"
            else -> return null
        }
        Thread { a(send(ctx, "/cmd", cmd)) }.start()
        return CommandProcessor.ASYNC
    }
}
