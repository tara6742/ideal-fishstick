package com.nova.cerebro

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.net.URLEncoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Aprende com vídeos do YouTube sobre as palavras selecionadas. Ele NÃO ouve o vídeo. O que ele faz:
 *  1) tira algumas capturas da área do vídeo enquanto toca e reconhece objetos e texto na imagem (no próprio celular);
 *  2) lê o título e a descrição que aparecem na tela;
 *  3) abre a transcrição do vídeo (se o vídeo tiver) e lê o texto.
 * Só toca em: o vídeo escolhido, "mais" (descrição) e "transcrição", e só dentro do YouTube.
 */
object VideoStudy {

    private const val YT = "com.google.android.youtube"
    private const val MAX_PER_WORD = 30
    private const val FRAMES = 6
    private val PLAY = Regex(" - (play video|reproduzir v[ií]deo)$", RegexOption.IGNORE_CASE)
    private val AD_LINE = Regex("^(an[uú]ncio|ad|patrocinado|sponsored)\\b.{0,30}$", RegexOption.IGNORE_CASE)

    /** Nomes que o reconhecimento de imagem devolve em inglês, em português. Os que não estão aqui ficam em inglês. */
    private val LABELS_PT = mapOf(
        "Person" to "pessoa", "Face" to "rosto", "Smile" to "sorriso", "Hair" to "cabelo", "Hand" to "mão", "Arm" to "braço",
        "Leg" to "perna", "Muscle" to "músculo", "Skin" to "pele", "Beard" to "barba", "Glasses" to "óculos", "Hat" to "chapéu",
        "Clothing" to "roupa", "Shoe" to "sapato", "Dress" to "vestido", "Jeans" to "jeans", "T-shirt" to "camiseta",
        "Fashion" to "moda", "Child" to "criança", "Baby" to "bebê", "Crowd" to "multidão", "Team" to "equipe",
        "Dog" to "cachorro", "Cat" to "gato", "Bird" to "pássaro", "Fish" to "peixe", "Horse" to "cavalo", "Cattle" to "gado",
        "Insect" to "inseto", "Butterfly" to "borboleta", "Pet" to "animal de estimação", "Animal" to "animal", "Reptile" to "réptil",
        "Plant" to "planta", "Tree" to "árvore", "Flower" to "flor", "Grass" to "grama", "Leaf" to "folha", "Forest" to "floresta",
        "Garden" to "jardim", "Sky" to "céu", "Cloud" to "nuvem", "Sun" to "sol", "Sunset" to "pôr do sol", "Moon" to "lua",
        "Water" to "água", "Sea" to "mar", "Ocean" to "oceano", "Beach" to "praia", "River" to "rio", "Lake" to "lago",
        "Mountain" to "montanha", "Snow" to "neve", "Fire" to "fogo", "Rock" to "rocha", "Sand" to "areia", "Landscape" to "paisagem",
        "Car" to "carro", "Vehicle" to "veículo", "Truck" to "caminhão", "Bus" to "ônibus", "Bicycle" to "bicicleta",
        "Motorcycle" to "moto", "Boat" to "barco", "Ship" to "navio", "Airplane" to "avião", "Aircraft" to "aeronave", "Train" to "trem",
        "Wheel" to "roda", "Tire" to "pneu", "Road" to "estrada", "Street" to "rua", "Bridge" to "ponte",
        "Building" to "prédio", "House" to "casa", "City" to "cidade", "Tower" to "torre", "Skyscraper" to "arranha-céu",
        "Window" to "janela", "Door" to "porta", "Room" to "sala", "Furniture" to "móvel", "Table" to "mesa", "Chair" to "cadeira",
        "Couch" to "sofá", "Bed" to "cama", "Kitchen" to "cozinha", "Floor" to "chão", "Wall" to "parede",
        "Food" to "comida", "Fruit" to "fruta", "Vegetable" to "legume", "Cake" to "bolo", "Pizza" to "pizza", "Drink" to "bebida",
        "Coffee" to "café", "Meal" to "refeição", "Dish" to "prato", "Cuisine" to "culinária",
        "Computer" to "computador", "Laptop" to "notebook", "Mobile phone" to "celular", "Television" to "televisão",
        "Screen" to "tela", "Electronics" to "eletrônicos", "Gadget" to "aparelho", "Technology" to "tecnologia", "Machine" to "máquina",
        "Tool" to "ferramenta", "Robot" to "robô", "Text" to "texto", "Font" to "fonte de texto", "Logo" to "logotipo",
        "Musical instrument" to "instrumento musical", "Guitar" to "violão", "Piano" to "piano", "Microphone" to "microfone",
        "Concert" to "show", "Stage" to "palco", "Party" to "festa", "Event" to "evento", "Toy" to "brinquedo", "Ball" to "bola",
        "Sport" to "esporte", "Football" to "futebol", "Basketball" to "basquete", "Swimming" to "natação", "Running" to "corrida",
        "Art" to "arte", "Painting" to "pintura", "Drawing" to "desenho", "Cartoon" to "desenho animado", "Illustration" to "ilustração",
        "Design" to "design", "Graphics" to "gráficos", "Space" to "espaço", "Planet" to "planeta", "Star" to "estrela",
        "Book" to "livro", "Paper" to "papel", "Map" to "mapa", "Money" to "dinheiro", "Smoke" to "fumaça", "Light" to "luz"
    )
    private val STAMP = Regex("^\\d{1,2}(:\\d{2}){1,2}\\s*")
    private val ONLY_TIME = Regex("^\\d{1,2}(:\\d{2}){1,2}$")
    private val MORE = setOf("...mais", "…mais", "mais", "...more", "…more", "more", "mostrar mais", "show more")

    private fun titleOf(desc: String) = desc.substringBefore(" - ").trim()

    fun run(ctx: Context, words: List<String>) {
        val svc = BrainAccess.instance
        if (svc == null) { Status.line = "Ative a acessibilidade do Nova Cérebro primeiro (botão na tela)."; return }
        if (ctx.packageManager.getLaunchIntentForPackage(YT) == null) { Status.line = "O YouTube não está instalado."; return }
        if (words.isEmpty()) { Status.line = "Escreva as palavras selecionadas primeiro."; return }
        val db = BrainDb.get(ctx)
        val cap = StudyService.prefs(ctx).getInt("cap_mb", 200) * 1_000_000L
        val start = db.passages()
        val count = HashMap<String, Int>()
        val done = HashSet<String>()
        var videos = 0
        var sinceTrain = 0
        var limit = false
        try {
            while (!Status.stop && !limit && done.size < words.size) {
                for (w in words) {
                    if (Status.stop) break
                    if (w in done) continue
                    if (db.bytes() >= cap) { limit = true; break }
                    if ((count[w] ?: 0) >= MAX_PER_WORD) { done.add(w); continue }
                    Status.line = "Vídeos: \"$w\" ($videos vídeos, ${db.passages() - start} trechos novos). Não mexa no celular."
                    val n = studyOne(ctx, svc, db, w)
                    if (n < 0) { done.add(w); continue }
                    count[w] = (count[w] ?: 0) + 1
                    videos++
                    sinceTrain += n
                }
                if (!Status.stop && !limit && !Status.multi && sinceTrain >= 200) {
                    Neural.train(ctx, db, 60_000, { Status.line = it }, { Status.stop })
                    sinceTrain = 0
                }
            }
        } finally {
            svc.home()
        }
        val novos = db.passages() - start
        Status.line = when {
            limit -> "Cheguei no limite de tamanho. Estudei $videos vídeos, $novos trechos novos."
            Status.stop -> "Parei. Estudei $videos vídeos, $novos trechos novos."
            videos == 0 -> "Não consegui abrir vídeos. Deixe a tela desbloqueada, entre no YouTube uma vez e tente de novo."
            else -> "Acabaram os vídeos novos dessas palavras: $videos estudados, $novos trechos novos."
        }
    }

    /** Estuda um vídeo novo da palavra. Devolve quantos trechos entraram, ou -1 se não achou vídeo novo. */
    private fun studyOne(ctx: Context, svc: BrainAccess, db: BrainDb, w: String): Int {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + URLEncoder.encode(w, "UTF-8")))
            .setPackage(YT).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        try { ctx.startActivity(i) } catch (e: Exception) { return -1 }
        if (!waitFront(svc)) return -1
        Thread.sleep(4000)

        var pick: String? = null
        for (s in 0..8) {
            if (Status.stop) return 0
            pick = svc.videoResults().firstOrNull { !db.hasPage("Vídeo: " + titleOf(it)) }
            if (pick != null) break
            if (!svc.scrollDown()) break
            Thread.sleep(1500)
        }
        val chosen = pick ?: return -1
        val title = titleOf(chosen)
        if (!svc.clickDescription(chosen)) return -1
        if (!waitFront(svc)) return -1
        Thread.sleep(5000)

        // 1) olhar o vídeo: capturas da área do player, espaçadas, sem analisar cena parada de novo
        skipAds(svc)
        val labels = LinkedHashSet<String>()
        val onScreen = LinkedHashSet<String>()
        var lastHash = 0L
        var haveHash = false
        for (f in 0 until FRAMES) {
            if (Status.stop || svc.frontPackage() != YT) break
            val bmp = grab(svc)
            if (bmp != null) {
                val cut = playerArea(bmp)
                val h = hash(cut)
                if (!haveHash || java.lang.Long.bitCount(h xor lastHash) >= 6) {
                    labels.addAll(labels(cut).map { LABELS_PT[it] ?: it })
                    onScreen.addAll(ocr(cut))
                }
                lastHash = h
                haveHash = true
                if (cut !== bmp) cut.recycle()
                bmp.recycle()
            }
            if (f < FRAMES - 1) Thread.sleep(10_000)
        }

        // 2) título e descrição
        val page = LinkedHashSet<String>()
        page.add(chosen.replace(PLAY, "").trim())   // título, duração, canal, visualizações e data, como aparecem na lista
        page.addAll(svc.visibleLines())
        svc.clickYoutube { it in MORE }
        Thread.sleep(1500)
        page.addAll(svc.visibleLines())

        // 3) transcrição
        val transcript = LinkedHashSet<String>()
        if (!Status.stop && svc.clickYoutube { it.contains("transcrição") || it.contains("transcricao") || it.contains("transcript") }) {
            Thread.sleep(2500)
            var still = 0
            val tEnd = System.currentTimeMillis() + 90_000
            for (k in 0 until 40) {
                if (Status.stop || svc.frontPackage() != YT || System.currentTimeMillis() > tEnd) break
                val before = transcript.size
                for (raw in svc.visibleLines()) {
                    val l = raw.replace(STAMP, "").trim()
                    if (l.length >= 12 && !ONLY_TIME.matches(raw.trim())) transcript.add(l)
                }
                if (transcript.size == before) still++ else still = 0
                if (still >= 2) break
                if (!svc.scrollDown()) break
                Thread.sleep(1500)
            }
        }

        val out = ArrayList<String>()
        out.addAll(chunk("Vídeo sobre $w: " + page.filter { it.length >= 30 }.joinToString(" ")))
        if (labels.isNotEmpty() || onScreen.isNotEmpty()) {
            val a = if (labels.isNotEmpty()) "objetos vistos (alguns nomes podem estar em inglês): " + labels.take(15).joinToString(", ") + ". " else ""
            val b = if (onScreen.isNotEmpty()) "texto que apareceu na imagem: " + onScreen.joinToString(" ") else ""
            out.addAll(chunk("Cena do vídeo $title. $a$b"))
        }
        if (transcript.isNotEmpty()) out.addAll(chunk("Transcrição do vídeo $title: " + transcript.joinToString(" ")))
        Thread.sleep(500)
        // sempre registra o vídeo, para não repetir
        return db.addPassages("Vídeo: $title", "video", out)
    }

    /** Se o vídeo começa com anúncio, toca em "Pular anúncio" quando aparece e espera acabar (no máximo 35 s). */
    private fun skipAds(svc: BrainAccess) {
        var waited = 0
        while (waited < 35_000 && !Status.stop && svc.frontPackage() == YT) {
            val lines = svc.visibleLines()
            val ad = lines.any { AD_LINE.matches(it.trim()) || it.lowercase().contains("pular anúncio") || it.lowercase().contains("skip ad") }
            if (!ad) return
            svc.clickYoutube { it.contains("pular anúncio") || it.contains("pular anuncio") || it.contains("skip ad") || it == "pular" || it == "skip" }
            Thread.sleep(2000)
            waited += 2000
        }
    }

    /** Assinatura de 64 bits da imagem (8x8 em tons de cinza): duas capturas parecidas dão assinaturas parecidas. */
    private fun hash(b: Bitmap): Long {
        val s = Bitmap.createScaledBitmap(b, 8, 8, true)
        val g = IntArray(64)
        var sum = 0
        for (i in 0 until 64) {
            val p = s.getPixel(i % 8, i / 8)
            val v = (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10
            g[i] = v
            sum += v
        }
        val avg = sum / 64
        var h = 0L
        for (i in 0 until 64) if (g[i] > avg) h = h or (1L shl i)
        if (s !== b) s.recycle()
        return h
    }

    private fun waitFront(svc: BrainAccess): Boolean {
        var waited = 0
        while (svc.frontPackage() != YT && waited < 12000) { Thread.sleep(500); waited += 500 }
        return svc.frontPackage() == YT
    }

    /** Parte de cima da tela, onde fica o vídeo (celular em pé). Em tela cheia deitada, usa a imagem toda. */
    private fun playerArea(b: Bitmap): Bitmap {
        if (b.width >= b.height) return b
        val y0 = (b.height * 0.03f).toInt()
        val h = Math.min(b.height - y0, (b.width * 9f / 16f).toInt() + y0)
        return try { Bitmap.createBitmap(b, 0, y0, b.width, Math.max(1, h)) } catch (e: Exception) { b }
    }

    private fun grab(svc: BrainAccess): Bitmap? {
        val latch = CountDownLatch(1)
        var out: Bitmap? = null
        svc.screenshot { b -> out = b; latch.countDown() }
        latch.await(5, TimeUnit.SECONDS)
        return out
    }

    private fun ocr(bmp: Bitmap): List<String> = try {
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val res = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0)), 10, TimeUnit.SECONDS)
        rec.close()
        res.text.split('\n').map { it.trim() }.filter { it.length >= 4 && it.count { c -> c.isLetter() } >= 4 && !ONLY_TIME.matches(it) }
    } catch (e: Throwable) { emptyList() }

    private fun labels(bmp: Bitmap): List<String> = try {
        val labeler = ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.65f).build())
        val res = Tasks.await(labeler.process(InputImage.fromBitmap(bmp, 0)), 10, TimeUnit.SECONDS)
        labeler.close()
        res.sortedByDescending { it.confidence }.map { it.text }
    } catch (e: Throwable) { emptyList() }

    /** Corta o texto em trechos de ~650 letras, nos espaços. */
    private fun chunk(text: String, max: Int = 650): List<String> {
        val out = ArrayList<String>()
        var s = text.trim()
        while (s.length > max) {
            var cut = s.lastIndexOf(' ', max)
            if (cut < max / 2) cut = max
            out.add(s.substring(0, cut).trim())
            s = s.substring(cut).trim()
        }
        if (s.isNotEmpty()) out.add(s)
        return out
    }
}
