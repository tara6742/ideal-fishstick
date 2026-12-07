package com.nova.assistente

import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Vínculo entre dois celulares com a Nova, sem chave de API e sem cadastro.
 *
 * Como funciona: um celular mostra um código secreto (100 bits). O outro digita o código.
 * Os dois derivam do código o nome de dois "canais" e uma chave AES-256. As mensagens trafegam
 * pelo serviço público ntfy.sh (só um quadro de avisos), sempre criptografadas com AES-GCM.
 * Sem o código ninguém consegue ler nem enviar comandos. O código nunca é enviado.
 */
object NovaLink {

    private const val SERVER = "https://ntfy.sh"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val MAX_AGE_MS = 5 * 60 * 1000L

    private val rnd = SecureRandom()

    fun newCode(): String {
        val sb = StringBuilder()
        repeat(20) { sb.append(ALPHABET[rnd.nextInt(ALPHABET.length)]) }
        return sb.chunked(5).joinToString("-")
    }

    fun clean(code: String) = code.uppercase().filter { it in ALPHABET }

    fun valid(code: String) = clean(code).length == 20

    class Keys(code: String) {
        val topicCmd: String
        val topicRsp: String
        val key: SecretKeySpec

        init {
            val c = clean(code)
            topicCmd = "nova" + hex(hash("cmd", c)).take(40)
            topicRsp = "nova" + hex(hash("rsp", c)).take(40)
            key = SecretKeySpec(hash("key", c), "AES")
        }
    }

    private fun hash(label: String, code: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(("nova-link:$label:$code").toByteArray(Charsets.UTF_8))

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    fun randomId(): String {
        val b = ByteArray(8)
        rnd.nextBytes(b)
        return hex(b)
    }

    // ---- criptografia ----

    fun encrypt(keys: Keys, json: JSONObject): String {
        val iv = ByteArray(12)
        rnd.nextBytes(iv)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, keys.key, GCMParameterSpec(128, iv))
        val ct = c.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ct, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    fun decrypt(keys: Keys, payload: String): JSONObject? = try {
        val raw = Base64.decode(payload.trim(), Base64.URL_SAFE or Base64.NO_PADDING)
        if (raw.size < 13) null
        else {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, keys.key, GCMParameterSpec(128, raw.copyOfRange(0, 12)))
            JSONObject(String(c.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8))
        }
    } catch (e: Exception) {
        null
    }

    // ---- rede (ntfy) ----

    fun publish(topic: String, payload: String): Boolean {
        val conn = URL("$SERVER/$topic").openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } catch (e: IOException) {
            false
        } finally {
            conn.disconnect()
        }
    }

    /** Lê mensagens já publicadas (sem ficar conectado). Devolve pares (texto, hora em segundos). */
    fun poll(topic: String, sinceSec: Long): List<Pair<String, Long>> {
        val conn = URL("$SERVER/$topic/json?poll=1&since=$sinceSec").openConnection() as HttpURLConnection
        val out = ArrayList<Pair<String, Long>>()
        try {
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            if (conn.responseCode !in 200..299) return out
            conn.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (l in lines) parseLine(l)?.let { out.add(it) }
            }
        } catch (e: IOException) {
            // sem internet: devolve o que tiver
        } finally {
            conn.disconnect()
        }
        return out
    }

    /** Fica conectado e chama [onMessage] a cada mensagem nova, até [alive] virar falso ou a conexão cair. */
    fun stream(topic: String, sinceSec: Long, alive: () -> Boolean, onLine: () -> Unit, onMessage: (String, Long) -> Unit) {
        val conn = URL("$SERVER/$topic/json?since=$sinceSec").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 130000
            if (conn.responseCode !in 200..299) return
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                while (alive()) {
                    val l = r.readLine() ?: break
                    onLine()
                    parseLine(l)?.let { onMessage(it.first, it.second) }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseLine(line: String): Pair<String, Long>? = try {
        val o = JSONObject(line)
        if (o.optString("event") == "message") Pair(o.optString("message"), o.optLong("time")) else null
    } catch (e: Exception) {
        null
    }

    // ---- lado de quem controla ----

    /** Frases como "no outro celular, abrir o YouTube". Devolve (tipo, texto) ou null. */
    fun matchRemote(raw: String): Pair<String, String>? {
        val t = raw.trim().trimEnd('.', '!', '?')
        val n = NovaBrain.norm(t)
        if (Regex("\\b(parar|pare|para|desligar|desliga|desligue)\\b.*\\b(alarme|toque|som)\\b.*\\boutro (celular|telefone|aparelho)\\b").containsMatchIn(n)) return Pair("stopring", "")
        if (Regex("\\b(achar|encontrar|localizar|procurar|tocar|toca|toque|fazer tocar)\\b.*\\boutro (celular|telefone|aparelho)\\b").containsMatchIn(n)) return Pair("ring", "")
        if (Regex("\\b(ver|olhar|ler|leia|mostrar|mostre)\\b.*\\btela (do|no) outro (celular|telefone|aparelho)\\b").containsMatchIn(n)) return Pair("screen", "")
        val m = Regex("^(?:no|do|pro|para o|pelo) (?:meu )?outro (?:celular|telefone|nova|aparelho)[,:]?\\s+(.+)$", RegexOption.IGNORE_CASE).find(t)
        if (m != null) return Pair("cmd", m.groupValues[1].trim())
        return null
    }

    /** Envia ao outro celular e espera a resposta (até ~25 s). Chamar fora da thread principal. */
    fun send(prefs: SharedPreferences, type: String, text: String): String {
        if (prefs.getString("link_role", "") != "controller") {
            return "Este celular não está vinculado como controle. Em Ajustes, toque em Vincular celulares."
        }
        val code = prefs.getString("link_code", "").orEmpty()
        if (!valid(code)) return "O código de vínculo está inválido. Vincule de novo."
        val keys = Keys(code)
        val id = randomId()
        val t0 = System.currentTimeMillis()
        val msg = JSONObject().put("t", t0).put("id", id).put("type", type).put("text", text.take(500))
        if (!publish(keys.topicCmd, encrypt(keys, msg))) {
            return "Não consegui enviar. Verifique a internet deste celular."
        }
        val since = t0 / 1000 - 5
        repeat(10) {
            try { Thread.sleep(2500) } catch (e: InterruptedException) { return "Interrompido." }
            for ((payload, _) in poll(keys.topicRsp, since)) {
                val o = decrypt(keys, payload) ?: continue
                if (o.optString("ref") == id) return o.optString("text", "Feito.")
            }
        }
        return "O outro celular não respondeu. Veja se ele está ligado, com internet e com a Nova vinculada ligada."
    }
}
