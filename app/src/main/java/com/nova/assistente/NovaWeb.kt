package com.nova.assistente

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Acesso à internet da Nova, sem chave e sem cadastro, só com fontes públicas:
 *  - Wikipédia (perguntas do tipo "o que é", "quem foi", "pesquise sobre")
 *  - Open-Meteo (previsão do tempo)
 * Só o assunto da busca (ou a cidade) é enviado. Chamar sempre fora da thread principal.
 */
class NovaWeb {

    private val ASK = Regex(
        "^(?:o que (?:é|e|são|sao|significa|foi|aconteceu em)|quem (?:é|e|foi|era|são|sao)|me (?:fale|diga|conte) sobre|fale sobre|" +
            "explique|pesquise(?: sobre)?|pesquisa(?: sobre)?|procure(?: sobre)?|busque(?: sobre)?|conte-me sobre|" +
            "quando (?:foi|nasceu|morreu|aconteceu)|onde fica|onde (?:é|e)|qual (?:é|e) o significado de|me explique)\\s+(.+)",
        RegexOption.IGNORE_CASE
    )
    private val PERSONAL = Regex("\\b(voc[eê]|eu|meu|minha|meus|minhas|isso|aquilo|tu|nós|nos|seu|sua)\\b", RegexOption.IGNORE_CASE)
    private val WEATHER = Regex(
        "\\b(previs[aã]o|clima|temperatura|vai chover|vai fazer (?:calor|frio)|como (?:est[aá]|ta|tá) o tempo|que tempo faz|faz (?:calor|frio)|est[aá] (?:calor|frio|chovendo))\\b",
        RegexOption.IGNORE_CASE
    )
    private val FILLER = setOf(
        "previsão", "previsao", "do", "da", "de", "tempo", "clima", "temperatura", "em", "para", "pra", "no", "na", "hoje", "agora",
        "amanhã", "amanha", "vai", "chover", "como", "está", "esta", "ta", "tá", "o", "a", "faz", "fazer", "calor", "frio", "que",
        "chovendo", "aí", "ai", "lá", "la", "por", "favor", "quero", "saber", "me", "diga", "diz", "qual", "é", "e", "cidade", "ser"
    )

    /** Assunto do último resultado bom da internet (título da página). Serve de contexto para "fale mais". */
    @Volatile
    var lastTitle: String? = null

    /** Texto completo do último resultado bom (para guardar no que a Nova aprendeu). */
    @Volatile
    var lastText: String? = null

    class Fact(val title: String, val text: String, val source: String)

    private class Ambiguous(val title: String) : Exception()

    private val HOW = Regex(
        "^(?:como funcionam?|para que serve|pra que serve|de onde (?:vem|veio|vêm|vieram)|" +
            "quem (?:inventou|criou|descobriu|fundou|escreveu|pintou|compôs|compos)|por ?que|por quê)\\s+(.+)",
        RegexOption.IGNORE_CASE
    )
    private val COMPARE = Regex(
        "(?:qual (?:é|e) a )?diferen[cç]a entre (.+?) e (.+)|compare (.+?) (?:e|com) (.+)",
        RegexOption.IGNORE_CASE
    )

    /** Devolve null se a frase não é uma pergunta que a internet resolve. */
    fun answer(raw: String, savedCity: String): String? {
        lastTitle = null
        lastText = null
        val text = raw.trim().trimEnd('?', '.', '!')
        return try {
            if (WEATHER.containsMatchIn(text)) return weather(text, savedCity)
            COMPARE.find(text)?.let { m ->
                val g = m.groupValues
                val a = (if (g[1].isNotEmpty()) g[1] else g[3]).trim()
                val b = (if (g[2].isNotEmpty()) g[2] else g[4]).trim()
                if (a.length >= 2 && b.length >= 2 && !PERSONAL.containsMatchIn("$a $b")) return compare(a, b)
            }
            val m = ASK.find(text) ?: HOW.find(text) ?: return null
            val subject = m.groupValues[1].trim()
                .replace(Regex("^(?:o|a|os|as|um|uma)\\s+", RegexOption.IGNORE_CASE), "")
            if (subject.length < 2 || PERSONAL.containsMatchIn(subject) || subject.split(" ").size > 8) return null
            wiki(subject)
        } catch (e: IOException) {
            "Não consegui acessar a internet agora. Verifique a conexão."
        } catch (e: Exception) {
            "Tive um problema ao buscar isso na internet."
        }
    }

    /** "Fale mais": busca uma explicação mais longa sobre o assunto. */
    fun more(subject: String): String {
        lastTitle = null
        lastText = null
        return try {
            wiki(subject, 8, 1000)
        } catch (e: IOException) {
            "Não consegui acessar a internet agora. Verifique a conexão."
        } catch (e: Exception) {
            "Tive um problema ao buscar isso na internet."
        }
    }

    /** "Aprenda sobre X": busca uma explicação boa. Devolve null se não achou ou se estiver sem internet. */
    fun learn(subject: String): Fact? {
        lastTitle = null
        lastText = null
        return try {
            fetch(subject, 6, 800)
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------
    // Wikipédia e DuckDuckGo
    // ------------------------------------------------------------------

    private fun compare(a: String, b: String): String {
        val fa = try { fetch(a, 1, 230) } catch (e: Ambiguous) { null }
        val fb = try { fetch(b, 1, 230) } catch (e: Ambiguous) { null }
        if (fa == null || fb == null) {
            return "Não achei informação suficiente para comparar " + a + " e " + b + ". Pergunte sobre cada um separado."
        }
        lastTitle = fa.title + " e " + fb.title
        lastText = fa.text + " " + fb.text
        return "Comparando: " + fa.title + ": " + fa.text + " Já " + fb.title + ": " + fb.text
    }

    private fun wiki(subject: String, sentences: Int = 2, maxLen: Int = 380): String {
        val f = try {
            fetch(subject, sentences, maxLen)
        } catch (e: Ambiguous) {
            return "Há vários assuntos com o nome " + e.title + " na Wikipédia. Tente ser mais específico."
        } ?: return "Não encontrei nada sobre $subject."
        lastTitle = f.title
        lastText = f.text
        val prefix = if (f.source == "DuckDuckGo") "Segundo o DuckDuckGo" else "Segundo a Wikipédia"
        return "$prefix, sobre ${f.title}: ${f.text}"
    }

    /** Wikipédia primeiro, DuckDuckGo se a Wikipédia não tiver. Null se não achou. */
    private fun fetch(subject: String, sentences: Int, maxLen: Int): Fact? {
        val url = "https://pt.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=" + enc(subject) +
            "&gsrlimit=1&prop=extracts&exintro=1&explaintext=1&exsentences=" + sentences + "&redirects=1&format=json"
        val body = get(url) ?: throw IOException("sem resposta")
        val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
        var title = ""
        var extract = ""
        if (pages != null) {
            var bestIndex = Int.MAX_VALUE
            val keys = pages.keys()
            while (keys.hasNext()) {
                val p = pages.getJSONObject(keys.next())
                val idx = p.optInt("index", 1)
                if (idx < bestIndex) {
                    bestIndex = idx
                    title = p.optString("title")
                    extract = p.optString("extract")
                }
            }
        }
        extract = extract.replace(Regex("\\s*\\([^)]*\\)"), "").replace(Regex("\\s+"), " ").trim()
        if (extract.isNotEmpty()) {
            if (Regex("pode (?:se )?(?:referir|significar)|refere-se a|pode ser:", RegexOption.IGNORE_CASE).containsMatchIn(extract)) {
                throw Ambiguous(title)
            }
            return Fact(title, shorten(extract, maxLen), "Wikipédia")
        }
        return try {
            duck(subject, maxLen)
        } catch (e: IOException) {
            null
        }
    }

    private fun duck(subject: String, maxLen: Int): Fact? {
        val body = get("https://api.duckduckgo.com/?q=" + enc(subject) + "&format=json&no_html=1&skip_disambig=1&t=nova") ?: return null
        val o = JSONObject(body)
        val abs = o.optString("AbstractText").replace(Regex("\\s+"), " ").trim()
        if (abs.isEmpty()) return null
        return Fact(o.optString("Heading", subject).ifBlank { subject }, shorten(abs, maxLen), "DuckDuckGo")
    }

    private fun shorten(text: String, maxLen: Int): String {
        if (text.length <= maxLen) return text
        val cut = text.lastIndexOf('.', maxLen)
        return if (cut > 80) text.substring(0, cut + 1) else text.substring(0, maxLen)
    }

    // ------------------------------------------------------------------
    // Previsão do tempo
    // ------------------------------------------------------------------

    private fun weather(text: String, savedCity: String): String {
        val words = text.split(Regex("[\\s,]+")).filter { it.isNotEmpty() && it.lowercase() !in FILLER }
        val city = if (words.isNotEmpty()) words.joinToString(" ") else savedCity.trim()
        if (city.isEmpty()) {
            return "De qual cidade? Diga, por exemplo: previsão do tempo em Recife. Ou diga: eu moro em, e a sua cidade."
        }

        val geo = get("https://geocoding-api.open-meteo.com/v1/search?name=" + enc(city) + "&count=1&language=pt&format=json")
            ?: return "Não consegui acessar a internet agora. Verifique a conexão."
        val place = JSONObject(geo).optJSONArray("results")?.optJSONObject(0)
            ?: return "Não encontrei a cidade $city."
        val name = place.optString("name", city)
        val lat = place.getDouble("latitude")
        val lon = place.getDouble("longitude")

        val fc = get(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1"
        ) ?: return "Não consegui acessar a previsão agora."
        val o = JSONObject(fc)
        val cur = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")
        val temp = Math.round(cur.getDouble("temperature_2m"))
        val feels = Math.round(cur.getDouble("apparent_temperature"))
        val desc = describe(cur.optInt("weather_code", 0))
        val max = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0))
        val min = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0))
        val rain = daily.optJSONArray("precipitation_probability_max")?.optInt(0, -1) ?: -1

        val sb = StringBuilder("Em $name agora: $temp graus, $desc")
        if (feels != temp) sb.append(", sensação de $feels")
        sb.append(". Hoje a máxima é $max e a mínima $min")
        if (rain >= 0) sb.append(", com $rain por cento de chance de chuva")
        sb.append(".")
        return sb.toString()
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "céu limpo"
        1, 2 -> "poucas nuvens"
        3 -> "nublado"
        45, 48 -> "neblina"
        51, 53, 55, 56, 57 -> "garoa"
        61, 63, 65, 66, 67 -> "chuva"
        71, 73, 75, 77, 85, 86 -> "neve"
        80, 81, 82 -> "pancadas de chuva"
        95 -> "trovoadas"
        96, 99 -> "trovoadas com granizo"
        else -> "tempo variável"
    }

    // ------------------------------------------------------------------

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun get(url: String): String? {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", "NovaAssistente/1.3 (assistente de voz para Android)")
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
