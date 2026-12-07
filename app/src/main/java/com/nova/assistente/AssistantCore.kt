package com.nova.assistente

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Resultado de "o que é isso na tela": o que falar e, se for o caso, o que pesquisar no navegador. */
class ScreenResult(val text: String, val query: String?)

/** Resultado de um olhar do modo observar. */
class WatchResult(val subject: String, val text: String)

/**
 * Cérebro de respostas usado pela bolha flutuante (mesma ordem do app principal):
 * Claude (se houver chave) > cérebro próprio > internet pública > IA do celular > IA gratuita (se ligada).
 * Também responde "o que é isso na tela". Chamar sempre fora da thread principal.
 */
class AssistantCore(private val prefs: SharedPreferences) {

    private fun name(): String = (prefs.getString("assistant_name", "Nova") ?: "Nova").ifBlank { "Nova" }

    private fun persona(): String {
        val p = prefs.getString("personality", "").orEmpty().trim()
        return "Seu nome é ${name()}." + (if (p.isNotEmpty()) " Personalidade e estilo: $p" else "")
    }

    private val brain = NovaBrain(prefs) { name() }
    private val web = NovaWeb()
    private val local = LocalAi()
    private val free = FreeAi()
    private val claude = ClaudeClient(
        { prefs.getString("api_key", "") ?: "" },
        { persona() },
        { prefs.getBoolean("websearch", true) }
    )

    fun ask(text: String): String {
        val key = prefs.getString("api_key", "").orEmpty().trim()
        if (key.isNotEmpty()) return claude.ask(text)

        brain.answer(text)?.let { return it }

        if (prefs.getBoolean("web_free", true)) {
            val w = web.answer(text, prefs.getString("user_city", "").orEmpty())
            if (w != null) return w
        }

        val l = local.ask(text, persona())
        if (l != LocalAi.UNSUPPORTED) return l

        if (!prefs.getBoolean("free_ai", false)) return brain.unknown()
        return free.ask(text, persona())
    }

    // ------------------------------------------------------------------
    // "O que é isso na tela?"
    // ------------------------------------------------------------------

    /**
     * Olha a tela e descobre o que é. [setBubble] esconde e mostra a bolha para ela não sair na captura.
     * Com chave da Claude, a captura vai para a Claude (visão). Sem chave, usa o reconhecimento de objetos
     * do próprio celular e pesquisa o resultado na Wikipédia, ou abre a pesquisa na internet.
     */
    fun askScreen(setBubble: (Boolean) -> Unit): ScreenResult {
        val svc = NovaAccessibilityService.instance
            ?: return ScreenResult(
                "Para olhar a tela, ative o controle do celular da Nova, em Ajustes, Acessibilidade.", null
            )

        val parts = svc.screenParts()
        setBubble(false)
        try { Thread.sleep(300) } catch (e: InterruptedException) { }
        val bmp = grab(svc)
        setBubble(true)

        val key = prefs.getString("api_key", "").orEmpty().trim()
        if (key.isNotEmpty() && bmp != null) {
            val reply = claude.describeImage(
                encode(bmp),
                "Esta é uma captura da tela do meu celular. Diga, em português e em no máximo quatro frases curtas, " +
                    "o que é isso que estou vendo ou o que aparece de principal. Se for um objeto, bicho, planta, " +
                    "lugar ou assunto, explique o que é. Não identifique pessoas pelo rosto."
            )
            return ScreenResult(reply, null)
        }

        if (bmp == null && parts.isEmpty()) {
            return ScreenResult(
                "Não consegui ver a tela. O app pode bloquear capturas, ou desligue e ligue de novo a acessibilidade da Nova.",
                null
            )
        }

        val labels = if (bmp != null) labels(bmp) else emptyList()
        val usable = labels.filter { it.lowercase() !in STOP && it.lowercase() !in PERSON }
        val personish = labels.any { it.lowercase() in PERSON }

        val subject: String
        val intro: String
        if (usable.isNotEmpty()) {
            val pt = EN_PT[usable[0].lowercase()] ?: usable[0]
            subject = pt
            intro = "Pelo que vejo na imagem, parece ser: $pt."
        } else {
            val cand = parts.firstOrNull { candidate(it) }
            if (cand == null) {
                return ScreenResult(
                    when {
                        personish -> "Vejo uma pessoa na imagem, mas eu não identifico pessoas."
                        parts.isNotEmpty() -> "Na tela aparece: " + parts.take(5).joinToString(". ").take(250)
                        else -> "Não consegui identificar o que é."
                    }, null
                )
            }
            subject = cand
            intro = "Na tela aparece: $cand."
        }

        val w = if (prefs.getBoolean("web_free", true)) {
            web.answer("o que é $subject", prefs.getString("user_city", "").orEmpty())
        } else null
        if (w != null && BAD.none { w.startsWith(it) }) return ScreenResult("$intro $w", null)
        return ScreenResult("$intro Não achei na Wikipédia, então abri a pesquisa na internet.", subject)
    }

    /**
     * Analisa uma foto enviada pelo usuário. Com chave da Claude, a foto vai para a Claude (visão).
     * Sem chave: reconhecimento de objetos e de texto do próprio celular, depois Marvel e Wikipédia.
     */
    fun analyzeImage(bmp: Bitmap): ScreenResult {
        val key = prefs.getString("api_key", "").orEmpty().trim()
        if (key.isNotEmpty()) {
            val reply = claude.describeImage(
                encode(bmp),
                "Esta é uma foto que enviei. Diga, em português e em no máximo cinco frases curtas, o que aparece nela. " +
                    "Se for capa ou página de HQ, personagem de ficção, brinquedo, objeto, bicho, planta, comida ou lugar, " +
                    "explique o que é. Se tiver texto, leia o principal. Não identifique pessoas reais pelo rosto."
            )
            return ScreenResult(reply, null)
        }

        val labels = labels(bmp)
        val usable = labels.filter { it.lowercase() !in STOP && it.lowercase() !in PERSON }
        val personish = labels.any { it.lowercase() in PERSON }
        val lines = ocr(bmp).lines().map { it.trim() }.filter { candidate(it) }

        val out = StringBuilder()
        var subject: String? = null
        if (usable.isNotEmpty()) {
            val names = usable.take(3).map { EN_PT[it.lowercase()] ?: it }
            out.append("Pelo que vejo na foto: ").append(names.joinToString(", ")).append(". ")
            subject = names[0]
        } else if (personish) {
            out.append("Vejo uma pessoa na foto, mas eu não identifico pessoas. ")
        }

        if (lines.isNotEmpty()) {
            out.append("Texto na foto: ").append(lines.take(6).joinToString(". ").take(250)).append(". ")
            for (l in lines.take(6)) {
                val m = NovaMarvel.answer("o que e " + NovaBrain.norm(l))
                if (m != null) return ScreenResult(out.append(m).toString().trim(), null)
            }
            if (subject == null) subject = lines[0]
        }

        if (subject == null) {
            val t = out.toString().trim()
            return ScreenResult(if (t.isEmpty()) "Não consegui identificar o que tem na foto." else t, null)
        }

        val w = if (prefs.getBoolean("web_free", true)) {
            web.answer("o que é $subject", prefs.getString("user_city", "").orEmpty())
        } else null
        if (w != null && BAD.none { w.startsWith(it) }) return ScreenResult(out.append(w).toString().trim(), null)
        return ScreenResult(out.append("Não achei na Wikipédia, então abri a pesquisa na internet.").toString().trim(), subject)
    }

    /** "O que está escrito na tela?": lê o texto da tela (reconhecimento de texto do próprio celular). */
    fun readScreenText(setBubble: (Boolean) -> Unit): String {
        val svc = NovaAccessibilityService.instance
            ?: return "Para ler a tela, ative o controle do celular da Nova, em Ajustes, Acessibilidade."
        val parts = svc.screenParts()
        setBubble(false)
        try { Thread.sleep(300) } catch (e: InterruptedException) { }
        val bmp = grab(svc)
        setBubble(true)
        val ocr = if (bmp != null) ocr(bmp) else ""
        val nodes = parts.joinToString(". ")
        val text = (if (ocr.length > nodes.length) ocr else nodes).replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return "Não achei texto na tela."
        return "Na tela está escrito: " + text.take(450)
    }

    /** Um olhar rápido para o modo observar. Devolve o assunto principal ou null. Não esconde a bolha. */
    fun watchTick(explain: Boolean): WatchResult? {
        val svc = NovaAccessibilityService.instance ?: return null
        val bmp = grab(svc) ?: return null
        val usable = labels(bmp).filter { it.lowercase() !in STOP && it.lowercase() !in PERSON }
        if (usable.isEmpty()) return null
        val subject = EN_PT[usable[0].lowercase()] ?: usable[0]
        var text = "Agora vejo: $subject."
        if (explain && prefs.getBoolean("web_free", true)) {
            val w = web.answer("o que é $subject", prefs.getString("user_city", "").orEmpty())
            if (w != null && BAD.none { w.startsWith(it) }) text += " " + shorten(w)
        }
        return WatchResult(subject, text)
    }

    private fun shorten(s: String): String {
        if (s.length <= 220) return s
        val cut = s.take(220)
        val i = cut.lastIndexOf(". ")
        return if (i > 60) cut.take(i + 1) else cut
    }

    private fun ocr(bmp: Bitmap): String = try {
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val res = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0)), 10, TimeUnit.SECONDS)
        rec.close()
        res.text
    } catch (e: Throwable) {
        ""
    }

    private fun grab(svc: NovaAccessibilityService): Bitmap? {
        val latch = CountDownLatch(1)
        var out: Bitmap? = null
        svc.screenshot { b ->
            out = b
            latch.countDown()
        }
        latch.await(5, TimeUnit.SECONDS)
        return out
    }

    private fun encode(bmp: Bitmap): String {
        val max = 1280f
        val scale = Math.min(1f, max / Math.max(bmp.width, bmp.height).toFloat())
        val w = Math.max(1, (bmp.width * scale).toInt())
        val h = Math.max(1, (bmp.height * scale).toInt())
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, w, h, true) else bmp
        val bos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, bos)
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    /** Rótulos de objetos reconhecidos na imagem (em inglês), do mais provável ao menos. */
    private fun labels(bmp: Bitmap): List<String> = try {
        val labeler = ImageLabeling.getClient(
            ImageLabelerOptions.Builder().setConfidenceThreshold(0.65f).build()
        )
        val res = Tasks.await(labeler.process(InputImage.fromBitmap(bmp, 0)), 10, TimeUnit.SECONDS)
        labeler.close()
        res.sortedByDescending { it.confidence }.map { it.text }
    } catch (e: Throwable) {
        emptyList()
    }

    private fun candidate(s: String): Boolean {
        val t = s.trim()
        if (t.length < 4 || t.length > 70) return false
        if (t.count { it.isLetter() } < 4) return false
        return NovaBrain.norm(t) !in UI_WORDS
    }

    companion object {
        private val BAD = listOf("Não encontrei", "Há vários", "Não consegui", "Tive um problema")

        private val UI_WORDS = setOf(
            "voltar", "pesquisar", "menu", "inicio", "configuracoes", "enviar", "curtir", "comentar", "compartilhar",
            "seguir", "cancelar", "salvar", "ver mais", "buscar", "notificacoes", "mensagem", "mensagens", "perfil",
            "adicionar", "fechar", "continuar", "entrar", "sair", "ajustes", "mais opcoes", "digite uma mensagem"
        )

        private val STOP = setOf(
            "text", "font", "screenshot", "document", "gadget", "rectangle", "electronic device", "technology",
            "mobile phone", "display device", "pattern", "material property", "number", "line", "paper", "website",
            "multimedia", "software", "communication device", "handwriting", "electric blue", "web page", "parallel",
            "circle", "symmetry", "art", "graphics", "logo", "brand", "sky", "colorfulness", "magenta", "azure",
            "purple", "violet", "aqua", "black", "white", "red", "blue", "yellow", "orange", "green", "pink", "grey",
            "gray", "darkness", "space", "event", "fun", "recreation", "leisure", "tints and shades", "icon", "square",
            "triangle", "screen", "monitor", "output device", "computer", "netbook", "laptop", "tablet computer",
            "telephony", "smartphone", "portable communications device", "mobile device", "cellular network", "ui",
            "user interface", "operating system", "application software", "multimedia software", "interaction"
        )

        private val PERSON = setOf(
            "person", "face", "smile", "hair", "skin", "facial expression", "selfie", "head", "forehead", "eyebrow",
            "nose", "chin", "cheek", "hand", "finger", "human", "people", "crowd", "beard", "eyelash", "lip", "jaw",
            "neck", "shoulder", "arm", "leg", "hairstyle", "fashion", "gesture", "tooth", "ear", "eye", "child",
            "baby", "toddler", "girl", "boy", "man", "woman", "gentleman", "lady", "photo shoot", "portrait"
        )

        private val EN_PT = mapOf(
            "dog" to "cachorro", "cat" to "gato", "food" to "comida", "pizza" to "pizza", "car" to "carro",
            "flower" to "flor", "tree" to "árvore", "bird" to "pássaro", "horse" to "cavalo", "building" to "prédio",
            "beach" to "praia", "mountain" to "montanha", "fruit" to "fruta", "cake" to "bolo", "coffee" to "café",
            "bicycle" to "bicicleta", "airplane" to "avião", "boat" to "barco", "shoe" to "sapato",
            "clothing" to "roupa", "watch" to "relógio", "guitar" to "violão", "book" to "livro",
            "insect" to "inseto", "fish" to "peixe", "rabbit" to "coelho", "elephant" to "elefante", "lion" to "leão",
            "tiger" to "tigre", "bear" to "urso", "monkey" to "macaco", "cow" to "vaca", "sheep" to "ovelha",
            "pig" to "porco", "snake" to "cobra", "spider" to "aranha", "butterfly" to "borboleta", "bridge" to "ponte",
            "castle" to "castelo", "city" to "cidade", "road" to "estrada", "river" to "rio", "lake" to "lago",
            "sunset" to "pôr do sol", "moon" to "lua", "star" to "estrela", "cloud" to "nuvem", "snow" to "neve",
            "toy" to "brinquedo", "burger" to "hambúrguer", "hamburger" to "hambúrguer", "salad" to "salada",
            "bread" to "pão", "egg" to "ovo", "chocolate" to "chocolate", "ice cream" to "sorvete", "pasta" to "macarrão",
            "rice" to "arroz", "vegetable" to "legume", "banana" to "banana", "apple" to "maçã", "strawberry" to "morango",
            "tomato" to "tomate", "potato" to "batata", "motorcycle" to "motocicleta", "truck" to "caminhão",
            "bus" to "ônibus", "train" to "trem", "helicopter" to "helicóptero", "robot" to "robô",
            "statue" to "estátua", "painting" to "pintura", "dress" to "vestido", "hat" to "chapéu",
            "glasses" to "óculos", "ball" to "bola", "football" to "futebol", "basketball" to "basquete",
            "tennis" to "tênis", "plant" to "planta", "leaf" to "folha", "cup" to "xícara", "bottle" to "garrafa",
            "furniture" to "móvel", "chair" to "cadeira", "table" to "mesa", "sofa" to "sofá", "bed" to "cama",
            "house" to "casa", "bike" to "bicicleta", "pet" to "animal de estimação", "animal" to "animal",
            "wildlife" to "vida selvagem", "mammal" to "mamífero", "reptile" to "réptil", "turtle" to "tartaruga",
            "shark" to "tubarão", "whale" to "baleia", "dolphin" to "golfinho", "parrot" to "papagaio",
            "owl" to "coruja", "eagle" to "águia", "penguin" to "pinguim", "frog" to "sapo", "deer" to "veado",
            "wolf" to "lobo", "fox" to "raposa", "squirrel" to "esquilo", "rose" to "rosa", "sunflower" to "girassol",
            "cactus" to "cacto", "mushroom" to "cogumelo", "forest" to "floresta", "desert" to "deserto",
            "waterfall" to "cachoeira", "volcano" to "vulcão", "island" to "ilha", "bridge" to "ponte",
            "tower" to "torre", "church" to "igreja", "stadium" to "estádio", "airport" to "aeroporto",
            "guitar" to "violão", "piano" to "piano", "drum" to "bateria", "camera" to "câmera",
            "headphones" to "fones de ouvido", "television" to "televisão", "refrigerator" to "geladeira",
            "sushi" to "sushi", "sandwich" to "sanduíche", "soup" to "sopa", "meat" to "carne", "pancake" to "panqueca",
            "cookie" to "biscoito", "candy" to "doce", "juice" to "suco", "wine" to "vinho", "beer" to "cerveja"
        )
    }
}
