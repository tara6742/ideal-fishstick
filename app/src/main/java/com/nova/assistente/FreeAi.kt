package com.nova.assistente

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Conversa gratuita e sem chave, por um serviço de terceiros (Pollinations, API de texto "clássica").
 * Limites: uma pergunta por vez, com intervalo de cerca de 30 segundos, sem garantia de funcionar
 * (o serviço é gratuito e pode mudar ou sair do ar). As perguntas vão para esse serviço.
 * Chamar sempre fora da thread principal.
 */
class FreeAi {

    companion object {
        private const val ENDPOINT = "https://text.pollinations.ai/"
        private const val GAP_MS = 31_000L
    }

    private val history = JSONArray()
    private var lastCall = 0L

    @Synchronized
    fun ask(question: String, persona: String): String {
        val wait = GAP_MS - (System.currentTimeMillis() - lastCall)
        if (wait > 0) {
            return "O serviço gratuito pede um intervalo entre perguntas. Tente de novo em " +
                (wait / 1000 + 1) + " segundos."
        }

        val system = persona + " Responda em português do Brasil, de forma natural e calorosa, em no máximo quatro frases curtas, " +
            "sem markdown, listas, emojis ou símbolos, porque sua resposta será lida em voz alta."
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
        for (i in 0 until history.length()) messages.put(history.get(i))
        val user = JSONObject().put("role", "user").put("content", question)
        messages.put(user)

        lastCall = System.currentTimeMillis()
        try {
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("content-type", "application/json")
            }
            val body = JSONObject().put("messages", messages).toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code == 402 || code == 429) {
                return "O serviço gratuito está ocupado ou pediu para esperar. Tente de novo em um minuto."
            }
            if (code !in 200..299) return "O serviço gratuito falhou (erro $code). Tente de novo mais tarde."

            val reply = parse(raw).take(900)
            if (reply.isEmpty()) return "Não consegui formular uma resposta."

            history.put(user)
            history.put(JSONObject().put("role", "assistant").put("content", reply))
            while (history.length() > 8) {
                history.remove(0)
                history.remove(0)
            }
            return reply
        } catch (e: IOException) {
            return "Não consegui falar com o serviço gratuito. Verifique a internet."
        } catch (e: Exception) {
            return "Tive um problema com o serviço gratuito."
        }
    }

    /**
     * Projeto de Roblox grande, sem chave, pelo mesmo serviço gratuito. Devolve null se falhar.
     * A qualidade é menor que a da Claude e o código pode ter erros. O pedido vai para o serviço de terceiros.
     */
    fun codeRoblox(request: String): String? = try {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", ClaudeClient.ROBLOX_SYSTEM))
            .put(JSONObject().put("role", "user").put("content", request))
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 180000; doOutput = true
            setRequestProperty("content-type", "application/json")
        }
        conn.outputStream.use { it.write(JSONObject().put("messages", messages).toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()
        val r = if (code in 200..299) parse(raw) else ""
        if (r.contains("```") && r.length > 200) r else null
    } catch (e: Exception) { null }

    /** A resposta normalmente é texto puro, mas aceita também o formato JSON de chat. */
    private fun parse(raw: String): String {
        val t = raw.trim()
        if (t.startsWith("{")) {
            try {
                val o = JSONObject(t)
                val c = o.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                if (!c.isNullOrBlank()) return c.trim()
                val d = o.optString("content")
                if (d.isNotBlank()) return d.trim()
            } catch (e: Exception) {
                // não era JSON: usa o texto como veio
            }
        }
        return t
    }
}
