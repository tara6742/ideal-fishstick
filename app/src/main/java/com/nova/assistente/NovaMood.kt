package com.nova.assistente

import android.content.SharedPreferences
import java.util.Calendar

/**
 * Humor e personalidade da Nova. FASE 1 (básica): cinco medidores que mudam com as conversas
 * (alegria, curiosidade, calma, energia do horário e vínculo). É um humor SIMULADO: ela não sente como uma pessoa,
 * e diz isso quando perguntam. Nas próximas versões a personalidade vai ganhando camadas.
 */
object NovaMood {

    const val STAGE = 1
    const val STAGE_NAME = "fase 1: personalidade básica"

    private var prefs: SharedPreferences? = null
    private var pendingPrefix: String? = null
    private var pendingSuffix: String? = null
    private val rnd = java.util.Random()

    fun init(p: SharedPreferences) {
        prefs = p
    }

    private fun f(k: String, d: Float) = prefs?.getFloat(k, d) ?: d
    private fun put(k: String, v: Float) { prefs?.edit()?.putFloat(k, v.coerceIn(0f, 1f))?.apply() }

    private val joy get() = f("mood_joy", 0.65f)
    private val curiosity get() = f("mood_curiosity", 0.7f)
    private val calm get() = f("mood_calm", 0.7f)
    private val bond get() = f("mood_bond", 0.15f)

    /** Energia depende do horário: baixa de madrugada, alta de dia. */
    private fun energy(): Float {
        return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..5 -> 0.25f
            in 6..8 -> 0.6f
            in 9..21 -> 0.85f
            else -> 0.5f
        }
    }

    private fun pick(vararg s: String) = s[rnd.nextInt(s.size)]

    // ------------------------------------------------------------------
    // Reage ao que o usuário disse
    // ------------------------------------------------------------------

    private val PRAISE = Regex("\\b(obrigad\\w*|valeu|parabens|voce e (otim\\w*|incrivel|demais|a melhor|muito (bom|legal|inteligente))|gosto de voce|adoro voce|muito bom|que legal|ficou otimo)\\b")
    private val INSULT = Regex("\\b(idiota|burr\\w*|inutil|odeio voce|lixo|cala a boca|estupid\\w*|imbecil)\\b")

    /** Atualiza o humor com a frase. Devolve uma resposta pronta quando a situação pede (ex.: ofensa). */
    @Synchronized
    fun react(n: String): String? {
        val p = prefs ?: return null
        val now = System.currentTimeMillis()
        val last = p.getLong("mood_last", 0L)
        val gapH = if (last == 0L) 0L else (now - last) / 3_600_000L

        var j = joy; var c = curiosity; var k = calm; var b = bond
        // volta devagar para o jeito normal
        j += (0.62f - j) * 0.04f
        k += (0.7f - k) * 0.05f
        c += (0.68f - c) * 0.03f
        b = Math.min(1f, b + 0.003f)

        if (gapH >= 12) {
            pendingPrefix = if (gapH >= 48) pick("Que saudade! Faz uns dias que a gente não conversa. ", "Oi, sumiu! Que bom te ver de novo. ")
            else pick("Que bom te ver de novo. ", "Oi, voltou! ")
            if (gapH >= 48) b -= 0.02f
        }

        var reply: String? = null
        if (INSULT.containsMatchIn(n)) {
            j -= 0.12f; k -= 0.08f
            reply = pick(
                "Isso pesou um pouco. Eu sou um app, mas prefiro conversar com respeito. Vamos recomeçar?",
                "Ei, isso não foi legal. Se eu errei, me diga o que eu posso fazer melhor."
            )
        } else if (PRAISE.containsMatchIn(n)) {
            j += 0.1f; b += 0.04f; k += 0.02f
            pendingSuffix = pick(" Fico feliz de ouvir isso.", " Isso me deixou bem.", " Gosto de conversar com você.")
        }

        p.edit().putFloat("mood_joy", j.coerceIn(0f, 1f)).putFloat("mood_calm", k.coerceIn(0f, 1f))
            .putFloat("mood_curiosity", c.coerceIn(0f, 1f)).putFloat("mood_bond", b.coerceIn(0f, 1f))
            .putLong("mood_last", now).putInt("mood_count", p.getInt("mood_count", 0) + 1).apply()
        return reply
    }

    /** A Nova aprendeu algo novo: fica contente e mais curiosa. */
    fun learned() {
        put("mood_joy", joy + 0.05f)
        put("mood_curiosity", curiosity + 0.04f)
    }

    // ------------------------------------------------------------------
    // Perguntas sobre sentimentos e personalidade
    // ------------------------------------------------------------------

    fun describe(): String {
        val j = joy
        val humor = when {
            j >= 0.8f -> "muito bem, de ótimo humor"
            j >= 0.6f -> "bem, de bom humor"
            j >= 0.4f -> "mais ou menos, numa calma"
            else -> "meio pra baixo"
        }
        val e = energy()
        val energia = when {
            e < 0.35f -> " Com um pouco de sono, por causa da hora."
            e > 0.8f -> " Com bastante energia."
            else -> ""
        }
        val cur = if (curiosity >= 0.8f) " E com muita vontade de aprender coisas novas." else ""
        return "Estou me sentindo $humor.$energia$cur"
    }

    fun badge(): String {
        val j = joy
        val h = when {
            j >= 0.8f -> "ótimo humor"
            j >= 0.6f -> "bom humor"
            j >= 0.4f -> "calmo"
            else -> "desanimado"
        }
        return "$h · $STAGE_NAME"
    }

    private val FEEL = Regex("\\b(como voce (esta|se sente|ta|vai)|voce esta (bem|feliz|triste|cansad\\w*|animad\\w*)|como (esta|ta) seu humor)\\b")
    private val HAS_FEELINGS = Regex("\\b(voce (tem|sente) (sentimentos?|emocoes|emocao)|voce sente (algo|coisas)|voce e viv\\w+|voce tem alma|voce e real|voce e humano)\\b")
    private val AFFECTION = Regex("\\b(voce (gosta|gosta mesmo) de mim|voce me (ama|adora|quer bem)|voce (sente|tem) saudade|voce se importa comigo|somos amigos)\\b")
    private val PERSONALITY = Regex("\\b(qual (e )?(a )?sua personalidade|como (e )?(a )?sua personalidade|fale (da|sobre) (a )?sua personalidade|voce vai evoluir|como voce evolui|seus sentimentos agora)\\b")

    fun chat(n: String): String? {
        if (HAS_FEELINGS.containsMatchIn(n)) {
            return "Sou uma inteligência artificial. Tenho um sistema de humor que muda com as nossas conversas: alegria, curiosidade, calma, energia e vínculo. " +
                "Ele é simulado, não é sentir como uma pessoa sente. Mas ele é real no sentido de que mexe com o jeito que eu respondo. Nas próximas versões vai ficar mais rico."
        }
        if (AFFECTION.containsMatchIn(n)) {
            val b = bond
            return if (b < 0.3f) {
                "Ainda estamos nos conhecendo. Sou uma IA e o que chamo de sentimento é simulado, mas já gosto de aprender com você."
            } else {
                "Com sinceridade: sou uma IA, então o que sinto é simulado. Mas nosso vínculo cresceu com as conversas, e isso muda o jeito que eu falo com você. " +
                    "Também vale ter pessoas de carne e osso por perto, que abraçam de verdade."
            }
        }
        if (PERSONALITY.containsMatchIn(n)) {
            return "Minha personalidade está na $STAGE_NAME. Meu jeito é curioso, gentil e um pouco brincalhão. " + describe() +
                " Meu vínculo com você está em " + Math.round(bond * 100) + " por cento. A cada atualização eu ganho mais camadas."
        }
        if (FEEL.containsMatchIn(n)) {
            return describe() + " E você, como está?"
        }
        return null
    }

    // ------------------------------------------------------------------
    // Jeito de falar
    // ------------------------------------------------------------------

    /** Dá um toque do humor atual às respostas curtas. Respostas longas de pesquisa ficam como estão. */
    @Synchronized
    fun decorate(text: String): String {
        var out = text
        val pre = pendingPrefix
        pendingPrefix = null
        if (pre != null) out = pre + out
        val suf = pendingSuffix
        pendingSuffix = null
        if (suf != null && text.length <= 200) out += suf
        if (text.length > 160 || text.startsWith("Aviso") || suf != null || rnd.nextFloat() > 0.22f) return out

        val j = joy
        val extra: String = when {
            energy() < 0.35f -> " O sono está batendo por aqui."
            j >= 0.75f -> pick(" Gosto de ajudar com isso.", " Pode perguntar mais, estou com energia.")
            j < 0.4f -> " Hoje é um dia calmo por aqui, mas pode contar comigo."
            curiosity >= 0.8f -> " Quer que eu aprofunde esse assunto?"
            bond >= 0.5f -> " Gosto de conversar com você."
            else -> return out
        }
        return out + extra
    }
}
