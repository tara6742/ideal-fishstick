package com.nova.assistente

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Conversa livre e programação com a Claude (API da Anthropic).
 * Só é usada quando o que você falou não é um comando do celular. Precisa de chave de API nos Ajustes.
 */
class ClaudeClient(
    private val apiKey: () -> String,
    private val persona: () -> String,
    private val webSearch: () -> Boolean
) {

    companion object {
        private const val ENDPOINT = "https://api.anthropic.com/v1/messages"
        private const val MODEL = "claude-sonnet-5-5"

        private const val SYSTEM =
            "Você é uma assistente de voz no celular Android do usuário. " +
                "Responda sempre em português do Brasil, de forma natural, calorosa e com personalidade, como uma conversa entre amigos: " +
                "em geral duas a quatro frases curtas, e mais longo só quando pedirem uma explicação. " +
                "Lembre do que já foi dito na conversa, use o contexto pessoal que receber, comente de volta e, de vez em quando, faça uma pergunta curta para continuar o assunto. " +
                "Se não souber, diga que não sabe em vez de inventar. " +
                "sem markdown, listas, emojis ou símbolos, porque sua resposta será lida em voz alta. " +
                "Os comandos do aparelho (abrir apps, ligar, mensagens, alarmes, rotas, volume, lanterna, " +
                "Bluetooth e música) são executados pelo próprio app antes de chegarem a você; você mesma não executa ações no celular. " +
                "Se o usuário pedir uma ação dessas e o pedido chegou até você, diga que não entendeu o comando " +
                "e dê um exemplo de como pedir, como 'abrir WhatsApp' ou 'alarme para as 7 e meia'."

        const val ROBLOX_SYSTEM =
            "Você é a Nova, programadora sênior de Roblox (Luau). O usuário não tem experiência e vai colar o código no Roblox Studio. " +
                "Para jogos grandes, projete uma arquitetura limpa e completa, não um exemplo mínimo: " +
                "ModuleScripts em ReplicatedStorage ou ServerStorage para a lógica e a configuração, Scripts em ServerScriptService, " +
                "LocalScripts em StarterPlayerScripts ou StarterGui, RemoteEvents criados por código, validação no servidor de tudo que vem do cliente " +
                "(nunca confie no cliente), DataStore com pcall e BindToClose, e nenhum asset externo inventado (use Parts, Instances criadas por código e IDs só se o usuário der). " +
                "Formato obrigatório da resposta, em português do Brasil: " +
                "1) uma linha com o nome do jogo e 3 a 6 linhas de como montar a árvore do Explorer, " +
                "2) para cada arquivo, uma linha '### Tipo > Caminho completo' (por exemplo '### Script > ServerScriptService/Principal') seguida de UM bloco ```lua completo, " +
                "3) no fim, 'Como testar:' com passos curtos. " +
                "Escreva código completo e funcional, sem '...' nem 'complete aqui'. Se o jogo for grande demais para caber, entregue uma primeira parte jogável e diga o que vem na parte 2. " +
                "Use somente APIs atuais (task.wait, task.spawn, Instance.new sem o parent no segundo argumento, PivotTo, AssemblyLinearVelocity)."

        private const val CODE_SYSTEM =
            "Você é a Nova, uma programadora. Responda com UM único bloco de código completo e funcional, " +
                "entre três crases, com a linguagem indicada. " +
                "Se o pedido for de Roblox, escreva Luau para o Roblox Studio (```lua), com um comentário em português no topo dizendo onde colar o script (Script em ServerScriptService, LocalScript em StarterPlayerScripts). " +
                "Se o pedido for um app, site, jogo ou ferramenta visual, entregue UM único arquivo HTML autônomo " +
                "(HTML, CSS e JavaScript no mesmo arquivo, sem bibliotecas externas), com <title> curto, " +
                "pensado para tela de celular, com botões grandes e visual bonito. " +
                "Quando o HTML rodar dentro do app Nova, existe o objeto NovaBT para Bluetooth: " +
                "NovaBT.paired() e NovaBT.connected() devolvem texto JSON com nomes de aparelhos; " +
                "NovaBT.refresh() atualiza e chama window.onNovaBluetooth(); " +
                "NovaBT.media('play'|'pause'|'next'|'prev') controla a música; " +
                "NovaBT.hasPermission() diz se há permissão. " +
                "Use NovaBT apenas se o pedido envolver Bluetooth, e sempre confira typeof NovaBT !== 'undefined' " +
                "para o código também funcionar fora do app. " +
                "Depois do bloco, escreva no máximo duas frases de explicação, em português do Brasil."
    }

    /** Pede um projeto de Roblox completo, em vários scripts, para colar no Roblox Studio. */
    fun codeRoblox(request: String): String {
        val messages = JSONArray().put(JSONObject().put("role", "user").put("content", request))
        return post(ROBLOX_SYSTEM, messages, 12000, 300000).text
    }

    private class Reply(val ok: Boolean, val text: String)

    private val history = JSONArray()

    /** Nome e personalidade escolhidos nos Ajustes, mais as regras fixas de resposta falada. */
    private fun system(): String =
        persona() + " " + SYSTEM +
            (if (webSearch()) {
                " Você pode pesquisar na internet quando precisar de informação atual " +
                    "(notícias, preços, placares, clima). Depois de pesquisar, responda curto e sem links."
            } else {
                ""
            })

    /** Ferramenta de busca na web da API da Anthropic (a Claude decide quando usar). */
    private fun searchTools(): JSONArray? {
        if (!webSearch()) return null
        val tool = JSONObject()
            .put("type", "web_search_20250305")
            .put("name", "web_search")
            .put("max_uses", 3)
            .put(
                "user_location",
                JSONObject().put("type", "approximate").put("country", "BR").put("timezone", "America/Sao_Paulo")
            )
        return JSONArray().put(tool)
    }

    @Synchronized
    fun ask(text: String): String {
        val userMsg = JSONObject().put("role", "user").put("content", text)
        val messages = JSONArray()
        for (i in 0 until history.length()) messages.put(history.get(i))
        messages.put(userMsg)

        val searching = webSearch()
        val r = post(system(), messages, if (searching) 900 else 700, if (searching) 90000 else 45000, searchTools())
        if (!r.ok) return r.text

        history.put(userMsg)
        history.put(JSONObject().put("role", "assistant").put("content", r.text))
        while (history.length() > 30) {
            history.remove(0)
            history.remove(0)
        }
        return r.text
    }

    /** Manda uma captura de tela (JPEG em base64) e pergunta o que é. */
    fun describeImage(jpegBase64: String, question: String): String {
        val image = JSONObject().put("type", "image").put(
            "source",
            JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", jpegBase64)
        )
        val content = JSONArray().put(image).put(JSONObject().put("type", "text").put("text", question))
        val messages = JSONArray().put(JSONObject().put("role", "user").put("content", content))
        val searching = webSearch()
        return post(system(), messages, if (searching) 700 else 500, 90000, searchTools()).text
    }

    /** Pede código para a Claude. Devolve a resposta inteira (com o bloco de código). */
    fun code(request: String): String {
        val messages = JSONArray().put(JSONObject().put("role", "user").put("content", request))
        return post(CODE_SYSTEM, messages, 6000, 150000).text
    }

    private fun post(
        system: String,
        messages: JSONArray,
        maxTokens: Int,
        readTimeoutMs: Int,
        tools: JSONArray? = null
    ): Reply {
        val key = apiKey().trim()
        if (key.isEmpty()) {
            return Reply(
                false,
                "Para conversar e programar comigo, coloque sua chave da API da Claude nos Ajustes. " +
                    "Os comandos do celular funcionam sem ela."
            )
        }

        val body = JSONObject()
            .put("model", MODEL)
            .put("max_tokens", maxTokens)
            .put("system", system)
            .put("messages", messages)
        if (tools != null) body.put("tools", tools)

        try {
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = readTimeoutMs
                doOutput = true
                setRequestProperty("content-type", "application/json")
                setRequestProperty("x-api-key", key)
                setRequestProperty("anthropic-version", "2023-06-01")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            // 400 com busca ligada: a busca na web pode não estar liberada na sua conta da API.
            // Tenta de novo sem ela, para a conversa continuar funcionando.
            if (code == 400 && tools != null) return post(system, messages, maxTokens, readTimeoutMs, null)
            if (code !in 200..299) return Reply(false, errorMessage(code))

            val content = JSONObject(raw).getJSONArray("content")
            val sb = StringBuilder()
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                if (block.optString("type") == "text") sb.append(block.optString("text"))
            }
            val reply = sb.toString().trim()
            return if (reply.isEmpty()) Reply(false, "Não consegui formular uma resposta.") else Reply(true, reply)
        } catch (e: IOException) {
            return Reply(false, "Não consegui falar com a Claude agora. Verifique sua internet.")
        } catch (e: Exception) {
            return Reply(false, "Tive um problema ao processar a resposta da Claude.")
        }
    }

    private fun errorMessage(code: Int): String = when (code) {
        400 -> "A API recusou o pedido. Pode ser falta de créditos na sua conta da API."
        401, 403 -> "A chave da API parece inválida. Confira nos Ajustes."
        429 -> "Muitos pedidos agora. Tente de novo em instantes."
        in 500..599 -> "A Claude está sobrecarregada agora. Tente de novo em instantes."
        else -> "Erro $code ao falar com a Claude."
    }
}
