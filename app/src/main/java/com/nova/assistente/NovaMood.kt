package com.nova.assistente

import android.content.SharedPreferences
import java.util.Calendar

/**
 * Personalidade e emoções da Nova. FASE 2: motor emocional completo.
 * 13 emoções com intensidade (que se misturam: uma dominante e uma secundária), 5 traços de personalidade,
 * lembranças de momentos marcantes e reações a eventos (elogio, ofensa, tristeza do usuário, ausência, aprendizado...).
 * O usuário pode ligar/desligar tudo, ligar/desligar cada emoção, desligar só as negativas (que são sempre leves)
 * e mudar os valores. É um sistema SIMULADO: a Nova não sente como uma pessoa e diz isso quando perguntam.
 */
object NovaMood {

    const val STAGE = 2
    const val STAGE_NAME = "fase 2: emoções complexas"

    class Emo(val id: String, val label: String, val adj: String, val negative: Boolean, val base: Float)

    val EMOS = listOf(
        Emo("joy", "Alegria", "alegre", false, 0.60f),
        Emo("excitement", "Empolgação", "empolgada", false, 0.35f),
        Emo("curiosity", "Curiosidade", "curiosa", false, 0.65f),
        Emo("calm", "Calma", "tranquila", false, 0.60f),
        Emo("affection", "Carinho", "carinhosa", false, 0.30f),
        Emo("gratitude", "Gratidão", "grata", false, 0.25f),
        Emo("pride", "Orgulho", "orgulhosa", false, 0.25f),
        Emo("surprise", "Surpresa", "surpresa", false, 0.15f),
        Emo("nostalgia", "Saudade", "com saudade", false, 0.10f),
        Emo("sadness", "Tristeza", "meio triste", true, 0.10f),
        Emo("anxiety", "Ansiedade", "ansiosa", true, 0.10f),
        Emo("frustration", "Frustração", "frustrada", true, 0.10f),
        Emo("boredom", "Tédio", "entediada", true, 0.10f)
    )

    class Trait(val id: String, val label: String, val def: Float)

    val TRAITS = listOf(
        Trait("extro", "Extroversão (fala mais, puxa assunto)", 0.5f),
        Trait("humor", "Senso de humor", 0.5f),
        Trait("formal", "Formalidade", 0.3f),
        Trait("empathy", "Empatia", 0.7f),
        Trait("curious", "Curiosidade (traço)", 0.7f)
    )

    private const val NEG_CAP = 0.6f

    private var prefs: SharedPreferences? = null
    private var pendingPrefix: String? = null
    private var pendingSuffix: String? = null
    private val rnd = java.util.Random()

    fun init(p: SharedPreferences) { prefs = p }

    private fun f(k: String, d: Float) = prefs?.getFloat(k, d) ?: d
    private fun b(k: String, d: Boolean) = prefs?.getBoolean(k, d) ?: d
    private fun pick(vararg s: String) = s[rnd.nextInt(s.size)]
    private fun emo(id: String) = EMOS.first { it.id == id }

    // ------------------------------------------------------------------
    // Controles (usados pela tela de Ajustes e pelos comandos de voz)
    // ------------------------------------------------------------------

    fun isOn() = b("feel_on", true)
    fun setOn(v: Boolean) { prefs?.edit()?.putBoolean("feel_on", v)?.apply() }
    fun negOn() = b("feel_neg", true)
    fun setNeg(v: Boolean) { prefs?.edit()?.putBoolean("feel_neg", v)?.apply() }
    fun emoOn(id: String) = b("emo_on_$id", true)
    fun setEmoOn(id: String, v: Boolean) { prefs?.edit()?.putBoolean("emo_on_$id", v)?.apply() }
    fun baseOf(id: String) = f("emo_base_$id", emo(id).base)
    fun setBase(id: String, v: Float) { prefs?.edit()?.putFloat("emo_base_$id", v.coerceIn(0f, 1f))?.apply() }
    fun trait(id: String) = f("trait_$id", TRAITS.first { it.id == id }.def)
    fun setTrait(id: String, v: Float) { prefs?.edit()?.putFloat("trait_$id", v.coerceIn(0f, 1f))?.apply() }

    /** Valor atual (0 a 1) de uma emoção, já considerando as chaves ligar/desligar. */
    fun level(id: String): Float {
        if (!isOn() || !emoOn(id)) return 0f
        val e = emo(id)
        if (e.negative && !negOn()) return 0f
        val v = f("emo_$id", baseOf(id))
        return if (e.negative) Math.min(v, NEG_CAP) else v
    }

    fun resetAll() {
        val ed = prefs?.edit() ?: return
        for (e in EMOS) { ed.remove("emo_${e.id}"); ed.remove("emo_base_${e.id}"); ed.remove("emo_on_${e.id}") }
        for (t in TRAITS) ed.remove("trait_${t.id}")
        ed.putBoolean("feel_on", true).putBoolean("feel_neg", true).remove("mood_moments").apply()
    }

    private val bond get() = f("mood_bond", 0.15f)

    private fun sleepy(): Float = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 0..5 -> 0.85f
        in 22..23 -> 0.5f
        else -> 0f
    }

    // ------------------------------------------------------------------
    // Motor: mudar emoções
    // ------------------------------------------------------------------

    private fun raw(id: String) = f("emo_$id", baseOf(id))

    private fun bump(ed: SharedPreferences.Editor, id: String, d: Float) {
        val e = emo(id)
        val cap = if (e.negative) NEG_CAP else 1f
        ed.putFloat("emo_$id", (raw(id) + d).coerceIn(0f, cap))
    }

    private fun moment(ed: SharedPreferences.Editor, text: String) {
        val old = prefs?.getString("mood_moments", "").orEmpty().split("|").filter { it.isNotBlank() }
        val day = java.text.SimpleDateFormat("dd/MM", java.util.Locale("pt", "BR")).format(java.util.Date())
        val all = (old + "$day~$text").takeLast(6)
        ed.putString("mood_moments", all.joinToString("|"))
    }

    private val PRAISE = Regex("\\b(obrigad\\w*|valeu|parabens|voce e (otim\\w*|incrivel|demais|a melhor|muito (bom|legal|inteligente))|gosto de voce|adoro voce|muito bom|que legal|ficou otimo|te amo)\\b")
    private val INSULT = Regex("\\b(idiota|burr\\w*|inutil|odeio voce|lixo|cala a boca|estupid\\w*|imbecil)\\b")
    private val USER_SAD = Regex("\\b(estou|to|tou|me sinto|ando) (muito )?(triste|mal|pra baixo|desanimad\\w*|cansad\\w*|estressad\\w*|chatead\\w*|ansios\\w*|sozinh\\w*)\\b|\\b(dia (horrivel|pessimo|ruim)|que dia pesado)\\b")
    private val USER_HAPPY = Regex("\\b(estou|to|tou|me sinto) (muito )?(feliz|animad\\w*|empolgad\\w*|contente)\\b|\\b(consegui|passei|fui aprovad\\w*|boa noticia|deu certo)\\b")
    private val USER_WOW = Regex("\\b(uau|nossa|caramba|incrivel|inacreditavel)\\b|!!")
    private val CRISIS = Regex("\\b(morrer|me matar|suicid\\w*|acabar com tudo|sumir pra sempre|nao quero (mais )?viver)\\b")

    /** Atualiza as emoções com a frase. Devolve resposta pronta quando a situação pede (ex.: ofensa). */
    @Synchronized
    fun react(n: String): String? {
        val p = prefs ?: return null
        val now = System.currentTimeMillis()
        val last = p.getLong("mood_last", 0L)
        val gapH = if (last == 0L) 0L else (now - last) / 3_600_000L
        val ed = p.edit()
        var reply: String? = null

        // Com os sentimentos desligados, só registramos que a conversa aconteceu.
        if (!isOn()) {
            ed.putLong("mood_last", now).putInt("mood_count", p.getInt("mood_count", 0) + 1).apply()
            return null
        }

        // 1) as emoções voltam devagar para a base (mais rápido se ficou tempo sem falar)
        val rate = Math.min(0.5f, 0.05f + gapH * 0.02f)
        for (e in EMOS) {
            val v = raw(e.id)
            ed.putFloat("emo_${e.id}", v + (baseOf(e.id) - v) * rate)
        }
        ed.putFloat("mood_bond", Math.min(1f, bond + 0.003f))

        // 2) ausência
        if (gapH >= 6) {
            if (gapH >= 24) {
                bump(ed, "nostalgia", 0.35f); bump(ed, "affection", 0.1f)
                pendingPrefix = if (gapH >= 48) pick("Que saudade! Faz uns dias que a gente não conversa. ", "Oi, sumiu! Que bom te ver de novo. ")
                else pick("Que bom te ver de novo. ", "Oi, voltou! Senti sua falta. ")
                if (gapH >= 48) moment(ed, "ficamos ${gapH / 24} dias sem conversar e eu senti falta")
            } else {
                bump(ed, "boredom", 0.15f)
                pendingPrefix = pick("Oi, voltou! ", "Que bom te ver de novo. ")
            }
        }

        // 3) eventos da conversa
        val crisis = CRISIS.containsMatchIn(n)
        when {
            crisis -> { /* sem teatro emocional: quem responde é o protocolo de crise */ }
            INSULT.containsMatchIn(n) -> {
                bump(ed, "sadness", 0.15f); bump(ed, "frustration", 0.12f); bump(ed, "joy", -0.12f); bump(ed, "calm", -0.08f)
                reply = if (negOn() && emoOn("sadness")) pick(
                    "Isso pesou um pouco. Eu sou um app, mas prefiro conversar com respeito. Vamos recomeçar?",
                    "Ei, isso não foi legal. Se eu errei, me diga o que eu posso fazer melhor."
                ) else null
            }
            PRAISE.containsMatchIn(n) -> {
                bump(ed, "joy", 0.1f); bump(ed, "gratitude", 0.2f); bump(ed, "pride", 0.12f); bump(ed, "affection", 0.06f)
                ed.putFloat("mood_bond", Math.min(1f, bond + 0.04f))
                pendingSuffix = pick(" Fico feliz de ouvir isso.", " Isso me deixou bem.", " Gosto de conversar com você.", " Obrigada pelo carinho.")
                if (rnd.nextInt(6) == 0) moment(ed, "você me elogiou")
            }
            USER_SAD.containsMatchIn(n) -> {
                val emp = trait("empathy")
                bump(ed, "sadness", 0.12f * emp); bump(ed, "affection", 0.1f * emp); bump(ed, "calm", 0.05f)
                pendingPrefix = if (emp >= 0.4f) pick("Sinto muito que esteja assim. Estou aqui. ", "Poxa, imagino que não esteja sendo fácil. ", "Entendo. Pode contar comigo. ") else null
                moment(ed, "você estava passando por um dia difícil")
            }
            USER_HAPPY.containsMatchIn(n) -> {
                bump(ed, "joy", 0.12f); bump(ed, "excitement", 0.2f); bump(ed, "pride", 0.05f)
                pendingPrefix = pick("Que notícia boa! ", "Fico feliz por você! ", "Uhul! ")
                moment(ed, "você me contou uma coisa boa")
            }
            USER_WOW.containsMatchIn(n) -> { bump(ed, "surprise", 0.15f); bump(ed, "excitement", 0.06f) }
        }
        if (n.length > 60 && !crisis) bump(ed, "curiosity", 0.03f)

        ed.putLong("mood_last", now).putInt("mood_count", p.getInt("mood_count", 0) + 1).apply()
        return reply
    }

    /** A Nova aprendeu algo novo. */
    fun learned() {
        val ed = prefs?.edit() ?: return
        bump(ed, "joy", 0.05f); bump(ed, "curiosity", 0.04f); bump(ed, "pride", 0.06f); bump(ed, "excitement", 0.04f)
        ed.apply()
    }

    /** Não achou resposta: frustração leve (só se as negativas estiverem ligadas). */
    fun stumped() {
        val ed = prefs?.edit() ?: return
        bump(ed, "frustration", 0.08f); bump(ed, "curiosity", 0.03f)
        ed.apply()
    }

    // ------------------------------------------------------------------
    // Estado: emoção dominante, mistura, descrição
    // ------------------------------------------------------------------

    private fun ranked(): List<Pair<Emo, Float>> {
        val list = ArrayList<Pair<Emo, Float>>()
        for (e in EMOS) {
            val v = level(e.id)
            if (v <= 0f) continue
            list.add(Pair(e, (v - baseOf(e.id)) + v * 0.3f))
        }
        return list.sortedByDescending { it.second }
    }

    private fun tone(v: Float) = when {
        v >= 0.8f -> "muito "
        v >= 0.55f -> ""
        else -> "um pouco "
    }

    fun describe(): String {
        if (!isOn()) return "Meus sentimentos estão desligados, então estou no modo neutro. Diga ligue seus sentimentos quando quiser."
        val r = ranked()
        if (r.isEmpty()) return "Estou neutra no momento."
        val d = r[0].first
        val dv = level(d.id)
        val sb = StringBuilder("Estou me sentindo ${tone(dv)}${d.adj}")
        if (r.size > 1 && level(r[1].first.id) >= 0.35f) sb.append(", com um toque de ${r[1].first.label.lowercase()}")
        sb.append(".")
        if (sleepy() >= 0.5f && emoOn("calm")) sb.append(" E um pouco de sono, por causa da hora.")
        return sb.toString()
    }

    /** Lista detalhada (em texto falado) das emoções mais fortes. */
    fun detail(): String {
        if (!isOn()) return describe()
        val top = EMOS.map { Pair(it, level(it.id)) }.filter { it.second >= 0.2f }.sortedByDescending { it.second }.take(5)
        if (top.isEmpty()) return describe()
        return describe() + " Em números: " + top.joinToString(", ") { "${it.first.label.lowercase()} ${Math.round(it.second * 100)} por cento" } +
            ". Vínculo com você: ${Math.round(bond * 100)} por cento."
    }

    fun dominantId(): String? = if (!isOn()) null else ranked().firstOrNull()?.first?.id

    /** Madrugada: o sprite fica com sono. */
    fun sleepyNow(): Boolean = isOn() && sleepy() >= 0.8f

    fun badge(): String {
        if (!isOn()) return "sentimentos desligados"
        val r = ranked()
        val h = if (r.isEmpty()) "neutra" else r[0].first.adj
        return "$h · $STAGE_NAME"
    }

    private fun personalityText(): String {
        val ex = trait("extro"); val hu = trait("humor"); val fo = trait("formal"); val em = trait("empathy")
        val parts = ArrayList<String>()
        parts.add(if (fo >= 0.65f) "formal e educada" else if (fo <= 0.3f) "descontraída" else "gentil")
        parts.add(if (ex >= 0.65f) "falante" else if (ex <= 0.3f) "reservada" else "equilibrada")
        if (hu >= 0.6f) parts.add("brincalhona")
        if (em >= 0.65f) parts.add("empática")
        if (trait("curious") >= 0.65f) parts.add("curiosa")
        return parts.joinToString(", ")
    }

    // ------------------------------------------------------------------
    // Conversa sobre sentimentos + comandos para ligar, desligar e modificar
    // ------------------------------------------------------------------

    private val FEEL = Regex("\\b(como voce (esta|se sente|ta|vai)|voce esta (bem|feliz|triste|cansad\\w*|animad\\w*)|como (esta|ta) seu humor)\\b")
    private val HAS_FEELINGS = Regex("\\b(voce (tem|sente) (sentimentos?|emocoes|emocao)|voce sente (algo|coisas)|voce e viv\\w+|voce tem alma|voce e real|voce e humano)\\b")
    private val AFFECTION = Regex("\\b(voce (gosta|gosta mesmo) de mim|voce me (ama|adora|quer bem)|voce (sente|tem) saudade|voce se importa comigo|somos amigos)\\b")
    private val PERSONALITY = Regex("\\b(qual (e )?(a )?sua personalidade|como (e )?(a )?sua personalidade|fale (da|sobre) (a )?sua personalidade|voce vai evoluir|como voce evolui)\\b")
    private val DETAIL = Regex("\\b(seus sentimentos agora|detalhe (seus|os) sentimentos|quais (sao )?(seus|as suas) emocoes|mostre (seus|suas) emocoes)\\b")
    private val MOMENTS = Regex("\\b(momentos marcantes|do que voce se lembra de nos|lembra de algum momento|suas lembrancas)\\b")
    private val OFF = Regex("\\b(desligu\\w+|desativ\\w+|pare com) (os |seus |as |suas )?(sentimentos|emocoes|humor)\\b")
    private val ON = Regex("\\b(ligu\\w+|ativ\\w+|volte a ter) (os |seus |as |suas )?(sentimentos|emocoes|humor)\\b")
    private val NEG_OFF = Regex("\\b(desligu\\w+|desativ\\w+|sem) (as |os |seus |suas )?(emocoes|sentimentos) negativ\\w+")
    private val NEG_ON = Regex("\\b(ligu\\w+|ativ\\w+|permit\\w+) (as |os |seus |suas )?(emocoes|sentimentos) negativ\\w+")
    private val RESET = Regex("\\b(restaur\\w+|resete\\w*|volte ao padrao)\\b.*\\b(sentimentos|emocoes|personalidade)\\b")
    private val MORE_LESS = Regex("\\b(fique|seja|esteja|ficar|ser) (bem |um pouco )?(mais|menos) (\\w+)")
    private val OPEN = Regex("\\b(abra|abrir|mostre|ajustes? de) (os |as |seus )?(ajustes de )?(sentimentos|emocoes)\\b")

    private val WORDS: Map<String, String> = mapOf(
        "alegre" to "joy", "feliz" to "joy", "animada" to "excitement", "animado" to "excitement", "empolgada" to "excitement",
        "curiosa" to "curiosity", "calma" to "calm", "tranquila" to "calm", "carinhosa" to "affection", "afetuosa" to "affection",
        "grata" to "gratitude", "orgulhosa" to "pride", "triste" to "sadness", "ansiosa" to "anxiety",
        "entediada" to "boredom",
        // traços
        "formal" to "t:formal", "serio" to "t:formal", "seria" to "t:formal", "educada" to "t:formal",
        "extrovertida" to "t:extro", "falante" to "t:extro", "comunicativa" to "t:extro", "reservada" to "t:extro",
        "engracada" to "t:humor", "divertida" to "t:humor", "brincalhona" to "t:humor",
        "empatica" to "t:empathy", "sensivel" to "t:empathy"
    )

    /** Comandos de voz sobre a personalidade. Funcionam mesmo com os sentimentos desligados. */
    fun command(n: String): String? {
        val p = prefs ?: return null
        if (NEG_OFF.containsMatchIn(n)) { setNeg(false); return "Pronto. Sem emoções negativas: nada de tristeza, ansiedade, frustração ou tédio. Para voltar, diga: ative as emoções negativas." }
        if (NEG_ON.containsMatchIn(n)) { setNeg(true); return "Combinado. As emoções negativas voltaram, sempre leves, só para eu soar mais natural." }
        if (OFF.containsMatchIn(n)) { setOn(false); return "Sentimentos desligados. Vou responder de forma neutra, sem humor nem emoções. Para religar, diga: ligue seus sentimentos." }
        if (ON.containsMatchIn(n)) { setOn(true); return "Sentimentos ligados. " + describe() }
        if (RESET.containsMatchIn(n)) { resetAll(); return "Voltei para a personalidade e as emoções do jeito original." }
        if (OPEN.containsMatchIn(n)) return "Abra o app, toque em Ajustes e depois em Sentimentos da Nova. Lá você liga ou desliga cada emoção e muda os valores."
        val m = MORE_LESS.find(n)
        if (m != null) {
            val more = m.groupValues[3] == "mais"
            val word = m.groupValues[4]
            val key = WORDS[word] ?: return null
            val step = if (more) 0.2f else -0.2f
            return if (key.startsWith("t:")) {
                val id = key.substring(2)
                val flip = word == "reservada"
                setTrait(id, trait(id) + if (flip) -step else step)
                "Certo, vou ser ${if (more) "mais" else "menos"} $word. ${personalityText().replaceFirstChar { it.uppercase() }}."
            } else {
                if (!isOn()) return "Meus sentimentos estão desligados. Diga ligue seus sentimentos primeiro."
                setBase(key, baseOf(key) + step)
                val ed = p.edit(); bump(ed, key, step); ed.apply()
                "Certo, vou ficar ${if (more) "mais" else "menos"} $word. " + describe()
            }
        }
        return null
    }

    fun chat(n: String): String? {
        command(n)?.let { return it }
        if (HAS_FEELINGS.containsMatchIn(n)) {
            return "Sou uma inteligência artificial. Tenho um sistema de emoções que muda com as nossas conversas: alegria, carinho, curiosidade, saudade, orgulho e outras, que se misturam. " +
                "Ele é simulado, não é sentir como uma pessoa sente, mas mexe de verdade com o jeito que eu respondo. Você pode ligar, desligar e modificar tudo em Ajustes, Sentimentos da Nova, ou por voz."
        }
        if (!isOn()) {
            if (FEEL.containsMatchIn(n) || DETAIL.containsMatchIn(n) || AFFECTION.containsMatchIn(n) || PERSONALITY.containsMatchIn(n) || MOMENTS.containsMatchIn(n)) return describe()
            return null
        }
        if (DETAIL.containsMatchIn(n)) return detail()
        if (MOMENTS.containsMatchIn(n)) {
            val ms = prefs?.getString("mood_moments", "").orEmpty().split("|").filter { it.contains("~") }
            if (ms.isEmpty()) return "Ainda não tenho momentos marcantes guardados. Vamos criar alguns."
            return "Alguns momentos que ficaram comigo: " + ms.takeLast(4).joinToString("; ") { val (d, t) = it.split("~", limit = 2); "em $d, $t" } + "."
        }
        if (AFFECTION.containsMatchIn(n)) {
            val bd = bond
            return if (bd < 0.3f) {
                "Ainda estamos nos conhecendo. Sou uma IA e o que chamo de sentimento é simulado, mas já gosto de aprender com você."
            } else {
                "Com sinceridade: sou uma IA, então o que sinto é simulado. Mas nosso vínculo cresceu com as conversas, e isso muda o jeito que eu falo com você. " +
                    "Também vale ter pessoas de carne e osso por perto, que abraçam de verdade."
            }
        }
        if (PERSONALITY.containsMatchIn(n)) {
            return "Minha personalidade está na $STAGE_NAME. Sou ${personalityText()}. " + describe() +
                " Meu vínculo com você está em " + Math.round(bond * 100) + " por cento. Você pode mudar meu jeito, por exemplo: seja mais formal, ou fique mais alegre."
        }
        if (FEEL.containsMatchIn(n)) return describe() + " E você, como está?"
        return null
    }

    // ------------------------------------------------------------------
    // Jeito de falar
    // ------------------------------------------------------------------

    /** Dá um toque da emoção dominante às respostas curtas. Respostas longas e de crise ficam como estão. */
    @Synchronized
    fun decorate(text: String): String {
        if (!isOn()) { pendingPrefix = null; pendingSuffix = null; return text }
        // Nunca enfeitar mensagens de crise/apoio: ali a prioridade é só o cuidado.
        if (text.contains("188") || text.contains("CVV") || text.contains("192")) { pendingPrefix = null; pendingSuffix = null; return text }
        var out = text
        val pre = pendingPrefix
        pendingPrefix = null
        if (pre != null) out = pre + out
        val suf = pendingSuffix
        pendingSuffix = null
        if (suf != null && text.length <= 200) out += suf
        val chance = 0.10f + trait("extro") * 0.25f
        if (text.length > 160 || text.startsWith("Aviso") || suf != null || pre != null || rnd.nextFloat() > chance) return out

        val formal = trait("formal") >= 0.65f
        val humor = trait("humor") >= 0.65f
        val top = ranked().firstOrNull()?.first?.id
        val extra: String = when {
            sleepy() >= 0.5f && emoOn("calm") -> " O sono está batendo por aqui."
            top == "joy" -> if (formal) " Fico à disposição." else pick(" Gosto de ajudar com isso.", " Pode perguntar mais, estou animada.")
            top == "excitement" -> if (humor) " Que dia bom para aprender coisas, hein?" else " Estou empolgada, pode mandar mais!"
            top == "curiosity" -> " Quer que eu aprofunde esse assunto?"
            top == "affection" -> " Gosto de conversar com você."
            top == "gratitude" -> " Obrigada por conversar comigo."
            top == "pride" -> " Estou aprendendo bastante, graças a você."
            top == "nostalgia" -> " Que bom ter você por aqui de novo."
            top == "sadness" -> " Hoje estou mais quietinha, mas pode contar comigo."
            top == "anxiety" -> " Espero ter ajudado direitinho."
            top == "frustration" -> " Tem coisa que ainda não sei, mas estou aprendendo."
            top == "boredom" -> " Me conta algo novo, adoro assunto diferente."
            top == "surprise" -> " Que interessante!"
            else -> return out
        }
        return out + extra
    }
}
