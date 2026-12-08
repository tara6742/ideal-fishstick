package com.nova.assistente

import android.content.SharedPreferences
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import java.util.Random

/**
 * Cérebro próprio da Nova: roda 100% no celular, sem internet, sem chave e sem terceiros.
 * Entende frases comuns, faz contas e conversões, responde dezenas de assuntos e APRENDE o que você ensinar.
 * answer() devolve null quando não sabe.
 */
class NovaBrain(
    private val prefs: SharedPreferences,
    private val assistantName: () -> String
) {
    private val rnd = Random()
    private var pendingRiddle: List<String>? = null
    private var lastReply: String? = null
    private val lastPick = HashMap<Int, Int>()

    private val capitals: Map<String, Pair<String, String>> by lazy {
        val m = LinkedHashMap<String, Pair<String, String>>()
        for (line in NovaKnowledge.CAPITALS) {
            val p = line.split("|")
            if (p.size == 2) m[norm(p[0])] = Pair(p[0].trim(), p[1].trim())
        }
        m
    }

    private val allIntents: List<Intent> by lazy { NovaIntents.ALL + NovaMore.ALL + NovaWorld.INTENTS + NovaExtra.INTENTS + NovaFun.INTENTS + NovaMarvel.CATCH_ALL }

    @Synchronized
    fun answer(raw: String): String? {
        val reply = try {
            compute(raw.trim())
        } catch (e: Exception) {
            null
        }
        if (reply != null) lastReply = reply
        return reply
    }

    /** Resposta para quando nenhuma parte da Nova soube responder. */
    fun unknown(): String = pick(UNKNOWN)

    // ------------------------------------------------------------------
    // Fluxo principal
    // ------------------------------------------------------------------

    private fun compute(raw: String): String? {
        val n0 = norm(raw)
        if (n0.isEmpty()) return null

        // tira o nome da assistente do começo ou do fim ("oi nova", "nova que horas")
        var n = n0
        val me = norm(assistantName())
        if (me.isNotEmpty()) {
            if (n.startsWith("$me ")) n = n.removePrefix("$me ")
            if (n.endsWith(" $me")) n = n.removeSuffix(" $me")
            if (n.isEmpty()) return fill("Estou aqui{vc}! Pode falar.")
        }
        n = n.removePrefix("ei ").removePrefix("hey ").ifEmpty { n }

        // 1. segurança
        if (CRISIS.containsMatchIn(n)) {
            return "Sinto muito que você esteja passando por isso. Você não está sozinho. " +
                "Fale agora com o CVV, no 188, é gratuito e funciona 24 horas, ou procure alguém de confiança. " +
                "Se estiver em perigo, ligue 192 ou 190."
        }

        // 2. ensinar
        teach(raw, n)?.let { return it }

        // 3. charada em andamento
        riddleTurn(n)?.let { return it }

        // 4. o que o usuário ensinou
        taughtLookup(n)?.let { return it }

        // 5. memória sobre o usuário
        memory(raw, n)?.let { return it }

        // 6. utilidades
        utilities(raw, n)?.let { return it }

        // 7. contas e conversões
        val calc = calcText(raw)
        math(calc)?.let { return it }
        convert(calc)?.let { return it }

        // 8. capitais e tradução
        capital(n)?.let { return it }
        translate(n)?.let { return it }

        // 9. datas
        daysUntil(n)?.let { return it }

        // 10. assuntos
        NovaHq.answer(n)?.let { return fill(it) }
        NovaMarvel.specific(n)?.let { return fill(it) }
        NovaMarvel.answer(n)?.let { return it }
        for (intent in allIntents) {
            if (intent.pattern.containsMatchIn(n)) return fill(pick(intent.answers))
        }
        NovaWorld.answer(n)?.let { return it }
        return null
    }

    // ------------------------------------------------------------------
    // Aprender
    // ------------------------------------------------------------------

    private val TEACH1 = Regex(
        "quando (?:eu )?(?:disser|falar|perguntar|digo|falo|perguntarem)\\s+(.+?),?\\s+(?:voc[eê] |tu )?(?:responda|responde|diga|fale|fala|diz|respondes)(?: que| assim:?)?\\s+(.+)",
        RegexOption.IGNORE_CASE
    )
    private val TEACH2 = Regex(
        "aprenda (?:que )?(.+?)\\s+(é|eh|são|sao|significa|quer dizer)\\s+(.+)",
        RegexOption.IGNORE_CASE
    )

    private fun taughtMap(): JSONObject =
        try { JSONObject(prefs.getString("taught", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    private fun saveTaught(o: JSONObject) {
        prefs.edit().putString("taught", o.toString()).apply()
    }

    private fun teach(raw: String, n: String): String? {
        if (Regex("\\besque(ca|cer) (tudo|o que eu (te )?ensinei|tudo o que (eu )?(te )?ensinei)\\b").containsMatchIn(n)) {
            saveTaught(JSONObject())
            return "Pronto, esqueci tudo o que você me ensinou."
        }
        if (Regex("\\b(o que (voce )?aprendeu|o que eu te ensinei|o que voce sabe de mim|quantas coisas (voce )?aprendeu)\\b").containsMatchIn(n)) {
            val t = taughtMap()
            if (t.length() == 0) return "Você ainda não me ensinou nada. Diga, por exemplo: quando eu disser bom dia amigo, responda oi chefe."
            val keys = ArrayList<String>()
            val it = t.keys()
            while (it.hasNext() && keys.size < 5) keys.add(it.next())
            return "Aprendi ${t.length()} coisa" + (if (t.length() > 1) "s" else "") + " com você. Por exemplo: " + keys.joinToString("; ") + "."
        }

        val m1 = TEACH1.find(raw)
        if (m1 != null) {
            val trigger = norm(m1.groupValues[1])
            val reply = m1.groupValues[2].trim().trimEnd('.', '!', '?')
            if (trigger.length < 2 || reply.isEmpty()) return "Não entendi direito. Diga: quando eu disser tal coisa, responda tal coisa."
            return store(trigger, reply, m1.groupValues[1].trim())
        }
        val m2 = TEACH2.find(raw)
        if (m2 != null) {
            val subject = m2.groupValues[1].trim()
            val key = norm(subject)
            val reply = m2.groupValues[3].trim().trimEnd('.', '!', '?')
            if (key.length < 2 || reply.isEmpty()) return null
            return store(key, "$subject ${m2.groupValues[2].lowercase()} $reply", subject)
        }
        return null
    }

    private fun store(key: String, reply: String, shown: String): String {
        val t = taughtMap()
        if (t.length() >= 300 && !t.has(key)) return "Minha memória de aprendizados está cheia. Peça para eu esquecer tudo e comece de novo."
        t.put(key, reply.take(400))
        saveTaught(t)
        return "Aprendido! Quando você falar $shown, eu respondo: ${reply.take(120)}."
    }

    private fun core(n: String): String =
        n.replace(Regex("^(o que e|o que sao|quem e|quem foi|qual e|quais sao|me fale sobre|fale sobre|me diga|o que significa|o que quer dizer|voce sabe) "), "")

    private fun taughtLookup(n: String): String? {
        val t = taughtMap()
        if (t.length() == 0) return null
        val c = core(n)
        var best: String? = null
        var bestScore = 0.0
        val it = t.keys()
        val words = n.split(" ").toSet()
        while (it.hasNext()) {
            val k = it.next()
            if (k == n || k == c) return fill(t.getString(k))
            val kw = k.split(" ").toSet()
            if (k.length >= 6 && Regex("\\b" + Regex.escape(k) + "\\b").containsMatchIn(n)) {
                if (1.0 > bestScore) { bestScore = 1.0; best = k }
            } else if (kw.size >= 2) {
                val inter = kw.intersect(words).size.toDouble()
                val uni = kw.union(words).size.toDouble()
                val score = inter / uni
                if (score >= 0.75 && score > bestScore) { bestScore = score; best = k }
            }
        }
        return best?.let { fill(t.getString(it)) }
    }

    // ------------------------------------------------------------------
    // Memória sobre o usuário
    // ------------------------------------------------------------------

    private val NAME_SET = Regex("(?:meu nome (?:é|e)|me chamo|pode me chamar de|meu apelido (?:é|e))\\s+([\\p{L}]+)", RegexOption.IGNORE_CASE)

    private fun memory(raw: String, n: String): String? {
        val m = NAME_SET.find(raw)
        if (m != null) {
            val name = m.groupValues[1].replaceFirstChar { it.uppercase() }
            prefs.edit().putString("user_name", name).apply()
            return "Prazer, $name! Vou lembrar do seu nome."
        }
        if (Regex("\\b(qual (e )?(o )?meu nome|como eu me chamo|voce sabe meu nome|sabe quem sou eu|quem sou eu)\\b").containsMatchIn(n)) {
            val u = userName()
            return if (u.isEmpty()) "Ainda não sei. Diga: meu nome é, e o seu nome." else "Você é $u!"
        }
        Regex("(?:eu moro em|moro em|minha cidade (?:é|e))\\s+([\\p{L} ]+)", RegexOption.IGNORE_CASE).find(raw)?.let {
            val city = it.groupValues[1].trim().trimEnd('.', '!', '?')
            if (city.isNotEmpty()) {
                prefs.edit().putString("user_city", city).apply()
                return "Anotado, você mora em $city. Agora posso dizer a previsão do tempo de lá."
            }
        }
        if (Regex("\\b(esqueca meu nome|apague meu nome)\\b").containsMatchIn(n)) {
            prefs.edit().remove("user_name").apply()
            return "Pronto, esqueci seu nome."
        }
        return null
    }

    private fun userName(): String = prefs.getString("user_name", "").orEmpty()

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private fun utilities(raw: String, n: String): String? {
        if (Regex("^(repita|repete|fale de novo|fala de novo|diga de novo|pode repetir|repete isso|nao entendi|como assim)$").containsMatchIn(n)) {
            return lastReply ?: "Ainda não falei nada para repetir."
        }
        Regex("^(?:repita|repete)\\s+(.+)", RegexOption.IGNORE_CASE).find(raw)?.let { return it.groupValues[1].trim() }

        Regex("^(?:soletre|soletra)\\s+(.+)", RegexOption.IGNORE_CASE).find(raw)?.let {
            val letters = it.groupValues[1].filter { c -> c.isLetter() }.uppercase()
            if (letters.isEmpty()) return null
            return letters.toList().joinToString(", ")
        }
        Regex("(?:fale|diga|escreva)\\s+(.+?)\\s+(?:de tr[aá]s (?:pra|para) frente|ao contr[aá]rio)", RegexOption.IGNORE_CASE).find(raw)?.let {
            return it.groupValues[1].trim().reversed()
        }
        Regex("quantas letras (?:tem|tem a palavra|possui)\\s+(.+)", RegexOption.IGNORE_CASE).find(raw)?.let {
            val w = it.groupValues[1].trim().trimEnd('?', '.', '!')
            val c = w.count { ch -> ch.isLetter() }
            return "A palavra $w tem $c letras."
        }

        Regex("tabuada (?:do|de|da) (\\d{1,3})").find(n)?.let {
            val k = it.groupValues[1].toInt()
            return "Tabuada do $k: " + (1..10).joinToString("; ") { i -> "$k vezes $i é ${k * i}" } + "."
        }
        Regex("\\bconte ate (\\d{1,3})\\b").find(n)?.let {
            val k = it.groupValues[1].toInt().coerceIn(1, 30)
            return (1..k).joinToString(", ")
        }
        if (Regex("\\b(jogar|jogue|role|rolar|rode|lance|lancar) (um |o )?dado\\b").containsMatchIn(n)) {
            val sides = Regex("(\\d+) lados").find(n)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(2, 1000) ?: 6
            return "Rolei o dado de $sides lados e saiu ${rnd.nextInt(sides) + 1}."
        }
        if (Regex("\\b(cara ou coroa|jogar (uma )?moeda|joga (uma )?moeda|lance (uma )?moeda)\\b").containsMatchIn(n)) {
            return if (rnd.nextBoolean()) "Deu cara." else "Deu coroa."
        }
        if (Regex("\\b(numero aleatorio|sorteie um numero|sortear um numero|escolha um numero|sorteio de numero)\\b").containsMatchIn(n)) {
            val r = Regex("(?:entre|de) (\\d+) (?:e|a|ate) (\\d+)").find(n)
            var a = r?.groupValues?.get(1)?.toIntOrNull() ?: 1
            var b = r?.groupValues?.get(2)?.toIntOrNull() ?: 10
            if (a > b) { val t = a; a = b; b = t }
            return "Sorteei o número ${a + rnd.nextInt(b - a + 1)}."
        }
        Regex("(?:escolha|escolhe|decida|sorteie)(?: entre| um desses:?)? (.+?) ou (.+)", RegexOption.IGNORE_CASE).find(raw)?.let {
            val a = it.groupValues[1].trim()
            val b = it.groupValues[2].trim().trimEnd('?', '.', '!')
            if (a.isNotEmpty() && b.isNotEmpty()) return "Eu escolho " + (if (rnd.nextBoolean()) a else b) + "."
        }
        Regex("quantos anos tem (?:quem|uma pessoa que) nasceu em (\\d{4})").find(n)?.let {
            val y = it.groupValues[1].toInt()
            val now = LocalDate.now().year
            if (y in 1900..now) return "Quem nasceu em $y tem ${now - y - 1} ou ${now - y} anos, dependendo se já fez aniversário este ano."
        }

        // quiz
        if (Regex("\\b(quiz|me faca uma pergunta|me pergunte alguma coisa|jogo de perguntas|perguntas e respostas|vamos jogar|me teste|quiz da marvel)\\b").containsMatchIn(n)) {
            val pool = if (Regex("\\b(marvel|vingadores|herois|heroi)\\b").containsMatchIn(n)) NovaMarvel.QUIZ else (NovaMore.QUIZ + NovaWorld.QUIZ)
            val p = pool[rnd.nextInt(pool.size)].split("#")
            pendingRiddle = listOf(p[0], p[1], p[2])
            return "Pergunta: " + p[0] + " Diga sua resposta, ou desisto."
        }

        // símbolo químico
        Regex("simbolo (?:quimico )?(?:do|da|de) ([a-z]+)").find(n)?.let { m ->
            for (e in NovaMore.ELEMENTS) {
                val p = e.split("|")
                if (p[0] == m.groupValues[1]) return "O símbolo do elemento ${p[2]} é ${p[1]}."
            }
        }

        // números romanos
        Regex("(?:numero romano|em romano|algarismo romano)(?: de| do| para)? (\\d{1,4})|(\\d{1,4}) em (?:numero )?romano").find(n)?.let { m ->
            val v = (m.groupValues[1].ifEmpty { m.groupValues[2] }).toInt()
            if (v in 1..3999) return "$v em números romanos é ${roman(v)}."
        }

        // signo
        Regex("signo.*?(\\d{1,2}) de ([a-z]+)|(\\d{1,2}) de ([a-z]+).*signo").find(n)?.let { m ->
            val day = (m.groupValues[1].ifEmpty { m.groupValues[3] }).toIntOrNull()
            val month = NovaMore.MONTHS[m.groupValues[2].ifEmpty { m.groupValues[4] }]
            if (day != null && month != null && day in 1..31) {
                var name = NovaMore.SIGNS[0].third
                for (s in NovaMore.SIGNS) {
                    if (month > s.first || (month == s.first && day >= s.second)) name = s.third
                }
                return "Quem nasce em $day de ${m.groupValues[2].ifEmpty { m.groupValues[4] }} é do signo de $name."
            }
        }

        // charada
        if (Regex("\\b(charada|charadas|adivinha|adivinhacao|enigma)\\b").containsMatchIn(n)) {
            val line = NovaKnowledge.RIDDLES[rnd.nextInt(NovaKnowledge.RIDDLES.size)]
            val p = line.split("|")
            pendingRiddle = p
            return p[0] + " Pode chutar, ou diga desisto."
        }
        return null
    }

    private fun roman(v: Int): String {
        val vals = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
        val syms = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
        var x = v
        val sb = StringBuilder()
        for (i in vals.indices) {
            while (x >= vals[i]) { sb.append(syms[i]); x -= vals[i] }
        }
        return sb.toString()
    }

    private fun riddleTurn(n: String): String? {
        val r = pendingRiddle ?: return null
        if (Regex("\\b(desisto|nao sei|qual (e )?a resposta|me diz|me conta|revela)\\b").containsMatchIn(n)) {
            pendingRiddle = null
            return "A resposta é: " + r[1]
        }
        if (Regex("\\b(" + r[2] + ")\\b").containsMatchIn(n)) {
            pendingRiddle = null
            return "Acertou! " + r[1] + " Quer outra charada?"
        }
        if (Regex("\\b(tchau|obrigad[oa]|chega|para|cancela|outra coisa|deixa pra la|ok)\\b").containsMatchIn(n)) {
            pendingRiddle = null
            return null
        }
        if (n.split(" ").size <= 4) {
            return "Não foi essa. Tente de novo ou diga desisto."
        }
        pendingRiddle = null
        return null
    }

    // ------------------------------------------------------------------
    // Contas
    // ------------------------------------------------------------------

    /** Texto para cálculo: minúsculo, sem acento, vírgula decimal virando ponto. */
    private fun calcText(raw: String): String =
        stripAccents(raw.lowercase()).replace(Regex("(\\d),(\\d)"), "$1.$2")

    private val NUM = mapOf(
        "zero" to 0, "um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "tres" to 3, "quatro" to 4, "cinco" to 5,
        "seis" to 6, "sete" to 7, "oito" to 8, "nove" to 9, "dez" to 10, "onze" to 11, "doze" to 12,
        "treze" to 13, "quatorze" to 14, "catorze" to 14, "quinze" to 15, "dezesseis" to 16, "dezessete" to 17,
        "dezoito" to 18, "dezenove" to 19, "vinte" to 20, "trinta" to 30, "quarenta" to 40, "cinquenta" to 50,
        "sessenta" to 60, "setenta" to 70, "oitenta" to 80, "noventa" to 90, "cem" to 100
    )

    private fun wordsToDigits(src: String): String {
        val tens = "vinte|trinta|quarenta|cinquenta|sessenta|setenta|oitenta|noventa"
        val units = "um|uma|dois|duas|tres|quatro|cinco|seis|sete|oito|nove"
        var s = Regex("\\b($tens) e ($units)\\b").replace(src) { m ->
            ((NUM[m.groupValues[1]] ?: 0) + (NUM[m.groupValues[2]] ?: 0)).toString()
        }
        s = Regex("\\b(" + NUM.keys.joinToString("|") + ")\\b").replace(s) { m -> (NUM[m.value] ?: 0).toString() }
        return s
    }

    private val NUMBER = "(\\d+(?:\\.\\d+)?)"
    private val MATH_WORDS = Regex("\\b(mais|menos|vezes|dividido|multiplicado|raiz|dobro|triplo|metade|quadrado|cubo|quanto|calcul\\w*|resultado|soma|porcento)\\b|%")

    private fun math(text: String): String? {
        val trigger = MATH_WORDS.containsMatchIn(text)
        var s = if (trigger) wordsToDigits(text) else text

        Regex("raiz quadrada de $NUMBER").find(s)?.let {
            val v = it.groupValues[1].toDouble()
            return "A raiz quadrada de ${fmt(v)} é ${fmt(Math.sqrt(v))}."
        }
        Regex("(dobro|triplo|metade) de $NUMBER").find(s)?.let {
            val v = it.groupValues[2].toDouble()
            val r = when (it.groupValues[1]) { "dobro" -> v * 2; "triplo" -> v * 3; else -> v / 2 }
            return "O ${it.groupValues[1]} de ${fmt(v)} é ${fmt(r)}."
        }
        Regex("(?:$NUMBER ao quadrado|quadrado de $NUMBER)").find(s)?.let {
            val v = (it.groupValues[1].ifEmpty { it.groupValues[2] }).toDouble()
            return "${fmt(v)} ao quadrado é ${fmt(v * v)}."
        }
        Regex("(?:$NUMBER ao cubo|cubo de $NUMBER)").find(s)?.let {
            val v = (it.groupValues[1].ifEmpty { it.groupValues[2] }).toDouble()
            return "${fmt(v)} ao cubo é ${fmt(v * v * v)}."
        }
        Regex("$NUMBER\\s*(?:%|por cento|porcento)\\s*de\\s*$NUMBER").find(s)?.let {
            val p = it.groupValues[1].toDouble()
            val v = it.groupValues[2].toDouble()
            return "${fmt(p)} por cento de ${fmt(v)} é ${fmt(v * p / 100.0)}."
        }

        s = s.replace("multiplicado por", " * ").replace("dividido por", " / ").replace("vezes", " * ")
            .replace(Regex("\\bmais\\b"), " + ").replace(Regex("\\bmenos\\b"), " - ")
            .replace(Regex("(\\d)\\s*x\\s*(\\d)"), "$1*$2")
        val expr = Regex("$NUMBER(?:\\s*[-+*/]\\s*$NUMBER)+").find(s) ?: return null
        val onlyExpr = s.replace(Regex("[^0-9+*/.-]"), "").length == expr.value.replace(" ", "").length
        if (!trigger && !onlyExpr) return null
        return try {
            val v = Parser(expr.value).parse()
            "O resultado é ${fmt(v)}."
        } catch (e: ArithmeticException) {
            "Não dá para dividir por zero."
        } catch (e: Exception) {
            null
        }
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun parse(): Double {
            val v = expr()
            skip()
            if (i != s.length) throw IllegalArgumentException()
            return v
        }
        private fun skip() { while (i < s.length && s[i] == ' ') i++ }
        private fun expr(): Double {
            var v = term()
            var go = true
            while (go) {
                skip()
                if (i < s.length && (s[i] == '+' || s[i] == '-')) {
                    val c = s[i++]
                    val t = term()
                    v = if (c == '+') v + t else v - t
                } else go = false
            }
            return v
        }
        private fun term(): Double {
            var v = factor()
            var go = true
            while (go) {
                skip()
                if (i < s.length && (s[i] == '*' || s[i] == '/')) {
                    val c = s[i++]
                    val t = factor()
                    if (c == '/') {
                        if (t == 0.0) throw ArithmeticException()
                        v /= t
                    } else v *= t
                } else go = false
            }
            return v
        }
        private fun factor(): Double {
            skip()
            if (i < s.length && s[i] == '-') { i++; return -factor() }
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (st == i) throw IllegalArgumentException()
            return s.substring(st, i).toDouble()
        }
    }

    private fun fmt(d: Double): String {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return d.toLong().toString()
        val t = String.format(Locale.US, "%.4f", d).trimEnd('0').trimEnd('.')
        return t.replace('.', ',')
    }

    // ------------------------------------------------------------------
    // Conversões
    // ------------------------------------------------------------------

    private class U(val cat: String, val f: Double)

    private val UNITS = mapOf(
        "quilometro" to U("len", 1000.0), "km" to U("len", 1000.0), "metro" to U("len", 1.0),
        "centimetro" to U("len", 0.01), "milimetro" to U("len", 0.001), "milha" to U("len", 1609.344),
        "quilo" to U("mass", 1000.0), "kg" to U("mass", 1000.0), "quilograma" to U("mass", 1000.0),
        "grama" to U("mass", 1.0), "tonelada" to U("mass", 1_000_000.0),
        "litro" to U("vol", 1000.0), "mililitro" to U("vol", 1.0), "ml" to U("vol", 1.0),
        "hora" to U("time", 3600.0), "minuto" to U("time", 60.0), "segundo" to U("time", 1.0),
        "dia" to U("time", 86400.0), "semana" to U("time", 604800.0)
    )
    private val UNIT_RE =
        "(quilometros?|km|metros?|centimetros?|milimetros?|milhas?|quilogramas?|quilos?|kg|gramas?|toneladas?|litros?|mililitros?|ml|horas?|minutos?|segundos?|dias?|semanas?)"

    private fun unit(word: String): U? {
        val w = if (word.length > 3 && word.endsWith("s")) word.dropLast(1) else word
        return UNITS[w] ?: UNITS[word]
    }

    private fun convert(s: String): String? {
        Regex("(-?\\d+(?:\\.\\d+)?) ?(?:graus? ?)?(celsius|fahrenheit)?.*?\\b(?:em|para|pra) (celsius|fahrenheit)\\b").find(s)?.let {
            val v = it.groupValues[1].toDouble()
            val to = it.groupValues[3]
            val from = it.groupValues[2].ifEmpty { if (to == "celsius") "fahrenheit" else "celsius" }
            if (from != to) {
                val r = if (from == "celsius") v * 9 / 5 + 32 else (v - 32) * 5 / 9
                return "${fmt(v)} graus $from são ${fmt(r)} graus $to."
            }
        }
        Regex("$NUMBER ?\\b$UNIT_RE\\b (?:em|para|pra|equivalem a|valem|sao quantos|dao quantos) \\b$UNIT_RE\\b").find(s)?.let {
            val v = it.groupValues[1].toDouble()
            val a = unit(it.groupValues[2])
            val b = unit(it.groupValues[3])
            if (a != null && b != null && a.cat == b.cat) {
                return "${fmt(v)} ${it.groupValues[2]} equivalem a ${fmt(v * a.f / b.f)} ${it.groupValues[3]}."
            }
        }
        Regex("quantos? \\b$UNIT_RE\\b (?:tem|ha|existem|cabem|tem em|ha em) (?:em )?(?:um|uma|1) \\b$UNIT_RE\\b").find(s)?.let {
            val a = unit(it.groupValues[1])
            val b = unit(it.groupValues[2])
            if (a != null && b != null && a.cat == b.cat) {
                return "Em ${it.groupValues[2]} há ${fmt(b.f / a.f)} ${it.groupValues[1]}."
            }
        }
        return null
    }

    // ------------------------------------------------------------------
    // Capitais, tradução e datas
    // ------------------------------------------------------------------

    private fun capital(n: String): String? {
        val m = Regex("\\bcapital (?:do |da |de |dos |das |d )?(?:estado |pais )?(?:do |da |de )?([a-z ]+)$").find(n) ?: return null
        val q = m.groupValues[1].trim()
        capitals[q]?.let { return "A capital de ${it.first} é ${it.second}." }
        var best: Pair<String, String>? = null
        var bestLen = 0
        for ((k, v) in capitals) {
            if (k.length > bestLen && Regex("\\b" + Regex.escape(k) + "\\b").containsMatchIn(q)) { best = v; bestLen = k.length }
        }
        return best?.let { "A capital de ${it.first} é ${it.second}." }
    }

    private fun translate(n: String): String? {
        val toEn = Regex("(?:como (?:se )?(?:diz|fala|escreve)|traduza|traduz|traducao de) (.+?) (?:em|para o|pro) (ingles|espanhol)").find(n)
        if (toEn != null) {
            val q = toEn.groupValues[1].trim()
            val col = if (toEn.groupValues[2] == "ingles") 1 else 2
            for (line in NovaKnowledge.WORDS) {
                val p = line.split("|")
                if (p.size == 3 && norm(p[0]) == q) {
                    return "Em " + (if (col == 1) "inglês" else "espanhol") + ": ${p[col]}."
                }
            }
            return "Essa palavra ainda não está no meu dicionário."
        }
        val toPt = Regex("(?:o que (?:significa|quer dizer)|qual (?:e )?o significado de) (.+?) em (?:portugues|ingles|espanhol)").find(n)
        if (toPt != null) {
            val q = toPt.groupValues[1].trim()
            for (line in NovaKnowledge.WORDS) {
                val p = line.split("|")
                if (p.size == 3 && (norm(p[1]) == q || norm(p[2]) == q)) return "${p[1]} significa ${p[0]}."
            }
            return "Essa palavra ainda não está no meu dicionário."
        }
        return null
    }

    private fun daysUntil(n: String): String? {
        val m = Regex("\\b(?:quantos dias|quanto tempo)(?: ainda)? (?:faltam|falta) (?:para|pra|pro) (?:o )?(natal|ano novo)\\b").find(n) ?: return null
        val today = LocalDate.now()
        var target = if (m.groupValues[1] == "natal") LocalDate.of(today.year, 12, 25) else LocalDate.of(today.year + 1, 1, 1)
        if (m.groupValues[1] == "natal" && today.isAfter(target)) target = target.plusYears(1)
        val d = ChronoUnit.DAYS.between(today, target)
        val nome = if (m.groupValues[1] == "natal") "o Natal" else "o Ano Novo"
        return when (d) {
            0L -> "É hoje! Feliz ${if (m.groupValues[1] == "natal") "Natal" else "Ano Novo"}!"
            1L -> "Falta 1 dia para $nome."
            else -> "Faltam $d dias para $nome."
        }
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    private fun fill(t: String): String {
        val u = userName()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val sau = when { hour < 12 -> "Bom dia"; hour < 18 -> "Boa tarde"; else -> "Boa noite" }
        return t.replace("{nome}", assistantName())
            .replace("{vc}", if (u.isEmpty()) "" else ", $u")
            .replace("{saudacao}", sau)
    }

    private fun pick(list: List<String>): String {
        if (list.size <= 1) return list.firstOrNull() ?: ""
        val key = System.identityHashCode(list)
        var k = rnd.nextInt(list.size)
        if (lastPick[key] == k) k = (k + 1) % list.size
        lastPick[key] = k
        return list[k]
    }

    companion object {
        private val CRISIS = Regex(
            "\\b(quero morrer|vou me matar|quero me matar|me matar|suicidio|suicidar|acabar com (a )?minha vida|tirar (a )?minha vida|" +
                "nao quero mais viver|nao aguento mais viver|quero sumir pra sempre|pensando em morrer|pensando em me matar)\\b"
        )

        val UNKNOWN = listOf(
            "Ainda não sei responder isso. Você pode me ensinar: diga, quando eu disser tal coisa, responda tal coisa.",
            "Essa eu não sei. Posso contar uma piada, fazer uma conta, dizer uma capital ou aprender com você.",
            "Não tenho essa resposta ainda. Se quiser, me ensine dizendo: aprenda que tal coisa é tal coisa."
        )

        fun stripAccents(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

        fun norm(s: String): String =
            stripAccents(s.lowercase())
                .replace(Regex("[^a-z0-9 ]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
    }
}
