package com.nova.assistente

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Entende comandos em português e executa no celular.
 * [handle] devolve o texto que a Nova deve falar, ou null se não for um comando
 * (aí a frase vai para a conversa livre com a Claude).
 */
class CommandProcessor(private val ctx: Context) {

    companion object {
        /** handle() devolve isto quando a resposta vem depois (Bluetooth, programação). */
        const val ASYNC = "\u0000async"
    }

    /** A Nova chama isto quando a resposta assíncrona fica pronta. */
    var onAsync: ((String) -> Unit)? = null

    /** A Nova chama isto quando você pede para programar algo. */
    var onCode: ((String) -> Unit)? = null

    private val bt = BluetoothHelper(ctx)

    private val ptBR = Locale("pt", "BR")
    private val main = Handler(Looper.getMainLooper())
    private val prefs get() = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)

    private class Global(val pattern: Regex, val action: Int, val reply: String, val minSdk: Int = 1)

    private val globals = listOf(
        Global(
            Regex("""^(?:voltar|volta|volte)(?: (?:uma |a )?(?:tela|pagina)| (?:pra|para) tras| atras)?$"""),
            AccessibilityService.GLOBAL_ACTION_BACK, "Voltando."
        ),
        Global(
            Regex("""^(?:(?:ir|va|vai|volte|voltar) (?:para|pra) (?:a |o )?)?(?:tela inicial|inicio|home)$"""),
            AccessibilityService.GLOBAL_ACTION_HOME, "Tela inicial."
        ),
        Global(
            Regex("""^(?:(?:abrir|abre|mostrar|mostra) )?(?:os )?(?:apps recentes|aplicativos recentes|recentes|multitarefa)$"""),
            AccessibilityService.GLOBAL_ACTION_RECENTS, "Apps recentes."
        ),
        Global(
            Regex("""^(?:(?:abrir|abre|mostrar|mostra|puxar|puxa|ver) )?(?:as )?notificacoes$"""),
            AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Notificações."
        ),
        Global(
            Regex("""^(?:(?:abrir|abre|mostrar|mostra|puxar|puxa) )?(?:as )?configuracoes rapidas$"""),
            AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Configurações rápidas."
        ),
        Global(
            Regex("""^(?:(?:tirar|tira|tire|capturar|captura|capture|faca|faz|fazer) )?(?:um |uma )?(?:print da tela|print|screenshot|captura de tela|captura)$"""),
            AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, "Captura de tela.", 28
        ),
        Global(
            Regex("""^(?:bloquear|bloqueia|bloqueie|trancar|tranca|tranque)(?: a tela| o celular| a tela do celular)?$"""),
            AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Bloqueando a tela.", 28
        ),
    )

    private val aliases = mapOf(
        "zap" to "whatsapp",
        "zapzap" to "whatsapp",
        "whats" to "whatsapp",
        "insta" to "instagram",
        "face" to "facebook",
        "mapas" to "maps",
    )

    private val help =
        "Eu posso abrir apps, ligar para contatos, mandar mensagem no WhatsApp, criar alarmes e timers, " +
            "traçar rotas, tocar músicas, pesquisar, mexer no volume e na lanterna e dizer a hora. " +
            "Com a acessibilidade ativada, também volto, rolo, clico em botões, digito e leio a tela. " +
            "Controlo a casa pelo Home Assistant (ligue a luz da sala, feche a cortina, ative a cena cinema) e disparo gatilhos na nuvem (dispare NOME). " +
            "Tenho autoclicker e macros de toque para jogos como o Minecraft (gravar toque, autoclicker a cada 2 segundos, segurar 30 segundos). " +
            "Mexo na impressora 3D (status, pausar, pré-aquecer, iniciar com confirmação) e crio scripts de Roblox para o Roblox Studio. " +
            "Também faço: bom dia (resumo do dia com clima), clima, calculadora, converter unidades, timer, alarme, rotinas (crie a rotina manhã: ...), memória (saiba que...), status do sistema e modo banco. " +
            "Sou também sua secretária: diga, me lembre de pagar a luz amanhã às 9, marque dentista sexta às 14h, o que tenho hoje, ou mande mensagem para a Maria amanhã às 8 dizendo bom dia. " +
            "Também programo: peça para criar um app e eu transformo em mini app. " +
            "No Bluetooth, digo o que está conectado e controlo a música. " +
            "Para qualquer outra coisa, é só conversar comigo."

    private val noContacts =
        "Preciso da permissão de contatos. Abra os Ajustes e toque em conceder permissões."

    fun handle(spoken: String): String? {
        val (woke, t) = clean(spoken)
        if (t.isEmpty()) return if (woke) "Pois não?" else null
        val n = stripAccents(t)

        // ---- secretária: lembretes, agenda, mensagens agendadas ----
        NovaAgenda.handle(ctx, t)?.let { return it }

        // ---- v4.0 Jarvis: resumo, clima, rotinas, memória, calculadora, timer, status, modo banco ----
        NovaJarvis.handle(ctx, t, n, { s -> handle(s) }, onAsync)?.let { return it }

        // ---- v4.1 casa e nuvem: Home Assistant e gatilhos (webhooks) ----
        NovaHome.handle(ctx, t, n, onAsync)?.let { return it }

        // ---- v4.2 impressora 3D (Klipper/Moonraker e OctoPrint) ----
        NovaPrinter.handle(ctx, t, n, onAsync)?.let { return it }

        NovaStudioLink.handle(ctx, n)?.let { return it }
        NovaClicker.handle(ctx, n)?.let { return it }
        NovaBot.handle(ctx, n, onAsync)?.let { return it }

        fun find(p: String): MatchResult? = Regex(p).find(n)
        fun has(p: String): Boolean = Regex(p).containsMatchIn(n)
        fun grp(m: MatchResult, i: Int): String {
            val r = m.groups[i]?.range ?: return ""
            return if (t.length == n.length) t.substring(r).trim() else m.groupValues[i].trim()
        }

        // ---- informações simples ----
        if (has("""\b(o que (voce|vc) (faz|sabe fazer|pode fazer)|quais (sao )?(os )?(seus )?comandos|ajuda)\b""")) {
            return help
        }
        if (has("""\bque horas\b|\bhoras sao\b|\bhora certa\b""")) return timeReply()
        if (has("""\bque dia (e )?hoje\b|\bdata de hoje\b|\bque data\b|\bdia da semana\b""")) {
            return "Hoje é " + SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", ptBR).format(Date()) + "."
        }
        if (has("""\bbateria\b""")) return batteryReply()

        // ---- programar (a resposta vem depois, pela Claude) ----
        if ((NovaRoblox.matches(n) && (has("""\b(?:plugin|importador)\b""") || has("""^(?:criar|cria|crie|fazer|faz|faca|gerar|gera|gere|programar|programa|programe|escrever|escreva|me de|me ajuda a fazer|quero)\b"""))) ||
            has("""^(?:programar|programa|programe)\b""") ||
            has("""^(?:criar|cria|crie|escrever|escreve|escreva|fazer|faz|faca|gerar|gera|gere|mostre|me de)\s+(?:em|usando|com)\s+(?:python|kotlin|javascript|js)\b""") ||
            has("""^(?:criar|cria|crie|escrever|escreve|escreva|fazer|faz|faca|gerar|gera|gere)\s+(?:um |uma |o |a )?(?:2048|forca|campo minado|bingo|pomodoro|flashcards?|diario|letreiro|gastos|juros)\b""") ||
            has("""^(?:criar|cria|crie|escrever|escreve|escreva|fazer|faz|faca|gerar|gera|gere|desenvolver|desenvolva)\s+(?:um |uma |o |a )?(?:codigo|script|programa|app|aplicativo|site|pagina|jogo|funcao|calculadora|bot|cronometro|timer|lista|contador|sorteador|conversor|gerador|relogio|tabuada|bloco|lanterna|desenho|quiz|piano|pong|flappy|clicker|paleta|curriculo|imagens?|foto|figura|ilustracao|arte|wallpaper|logo|logotipo)\b""") ||
            has("""^(?:desenhe|desenha|me mostre uma imagem)\s+\S""")
        ) {
            onCode?.invoke(spoken)
            return ASYNC
        }

        // ---- mini apps criados pela Nova ----
        if (has("""^(?:meus (?:mini )?(?:apps|aplicativos)|mini apps)$""")) {
            val l = MiniApps.list(ctx)
            return if (l.isEmpty()) {
                "Você ainda não tem mini apps. Peça, por exemplo: criar um app de calculadora."
            } else {
                "Seus mini apps: " + l.joinToString(", ") + ". Diga abrir e o nome."
            }
        }

        // ---- Bluetooth ----
        if (has("""\bbluetooth\b""") &&
            has("""\b(quais|qual|que|lista\w*|mostr\w*|ver|conectad\w*|pareado\w*|dispositivos)\b""") &&
            !has("""\b(ligar|liga|ligue|desligar|desliga|desligue|ativar|ativa|ative|desativar|desativa|desative)\b""")
        ) {
            if (!bt.hasPermission()) {
                (ctx as? Activity)?.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 11)
                return "Preciso da permissão de Bluetooth. Conceda e peça de novo."
            }
            if (!bt.isOn()) return "O Bluetooth está desligado."
            if (has("""\bpareado\w*""")) {
                val l = bt.paired()
                return if (l.isEmpty()) "Nenhum aparelho pareado." else "Aparelhos pareados: " + l.joinToString(", ") + "."
            }
            bt.connected { l ->
                onAsync?.invoke(
                    if (l.isEmpty()) {
                        "Não há nenhum aparelho de áudio Bluetooth conectado agora."
                    } else {
                        "Conectado no Bluetooth: " + l.joinToString(" e ") + "."
                    }
                )
            }
            return ASYNC
        }
        if (has("""\b(conectar|conecta|conecte)\b""") && has("""\b(bluetooth|fone|fones|caixa|headset|airpods)\b""")) {
            start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            return "Abri o Bluetooth. O Android não deixa apps conectarem fones sozinhos, é só tocar no aparelho na lista."
        }

        // ---- música (vale para fones Bluetooth e para o celular) ----
        val media = when {
            has("""^(?:pausar|pausa|pause|parar)(?: a| o)?(?: musica| som| video| reproducao)?$""") -> "pause" to "Pausado."
            has("""^(?:continuar|continua|continue|retomar|retoma|retome|dar play|da play|play|tocar|toca)(?: a| o)?(?: musica| som)?$""") -> "play" to "Tocando."
            has("""^(?:proxima|proximo|pular|pula|pule|avancar)(?: a| uma| o)?(?: musica| faixa| som)?$""") -> "next" to "Próxima."
            has("""^(?:anterior|musica anterior|faixa anterior|voltar (?:a )?(?:musica|faixa))$""") -> "prev" to "Anterior."
            else -> null
        }
        if (media != null) {
            return if (bt.media(media.first)) media.second else "Não consegui controlar a música."
        }

        // ---- hardware ----
        if (has("""\blanterna\b""")) {
            val off = has("""\b(desliga\w*|apaga\w*|desativa\w*|desativ\w*)\b""")
            return torch(!off)
        }
        if (has("""\bvolume\b""")) volume(n)?.let { return it }

        // ---- alarme e timer ----
        if (has("""\balarme\b|\bme acorda\b|\bme acorde\b|\bdespertador\b""")) return alarm(n)
        if (has("""\btimer\b|\btemporizador\b""")) return timer(n)

        // ---- Wi-Fi / Bluetooth (o Android não deixa apps ligarem direto) ----
        if (has("""\b(wifi|bluetooth)\b""") &&
            has("""\b(ligar|liga|ligue|desligar|desliga|desligue|ativar|ativa|ative|desativar|desativa|desative)\b""")
        ) {
            return if (has("""\bbluetooth\b""")) {
                start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                "Abri o Bluetooth. O Android não deixa apps ligarem isso direto, é só tocar na chave."
            } else {
                val panel = if (Build.VERSION.SDK_INT >= 29) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
                start(panel)
                "Abri o painel de Wi-Fi. O Android não deixa apps ligarem isso direto, é só tocar na chave."
            }
        }

        // ---- controle do sistema (acessibilidade) ----
        globals.firstOrNull { it.pattern.containsMatchIn(n) }?.let { g ->
            val s = svc() ?: return noService()
            if (Build.VERSION.SDK_INT < g.minSdk) return "Isso exige uma versão mais nova do Android."
            return if (s.global(g.action)) g.reply else "Não consegui fazer isso agora."
        }
        if (has("""^(?:rolar|rola|role|descer|desce|desca)(?: a tela| a pagina)?(?: (?:para|pra) baixo)?$""")) {
            return scroll(true)
        }
        if (has("""^(?:(?:rolar|rola|role) (?:a tela |a pagina )?(?:para|pra) cima|subir|sobe|suba)(?: a tela| a pagina)?$""")) {
            return scroll(false)
        }
        if (has("""\b(le|ler|leia) (a )?tela\b|\bo que (tem|esta) na tela\b""")) {
            val s = svc() ?: return noService()
            val txt = s.readScreen()
            return if (txt.isBlank()) "Não consegui ler nada na tela." else txt
        }
        find("""^(?:clicar|clica|clique|apertar|aperta|aperte|pressionar|pressiona|pressione|selecionar|seleciona|selecione|(?:tocar|toca|toque) em)\s+(?:em |no |na |nos |nas |o |a )?(.+)$""")?.let { m ->
            val s = svc() ?: return noService()
            val label = grp(m, 1)
            return if (s.clickByText(label)) "Cliquei em $label." else "Não encontrei $label na tela."
        }
        find("""^(?:digitar|digita|digite)\s+(.+)$""")?.let { m ->
            val s = svc() ?: return noService()
            return if (s.typeText(grp(m, 1))) "Digitado." else "Não achei um campo de texto."
        }

        // ---- comunicação ----
        find("""^(?:mandar|manda|mande|enviar|envia|envie)\s+(?:uma |um )?(?:mensagem|msg|whatsapp|zap|texto)(?: (?:no|pelo|via) (?:whatsapp|zap))? (?:para|pra|pro) (.+?) (?:dizendo|falando|escrevendo|que) (.+)$""")
            ?.let { m -> return sendWhatsApp(grp(m, 1), grp(m, 2)) }
        find("""^(?:ligar|liga|ligue|telefonar|telefone)\s+(?:para |pra |pro )?(.+)$""")
            ?.let { m -> return call(grp(m, 1)) }
        find("""^(?:fazer|faz|faca) (?:uma )?(?:ligacao|chamada) (?:para|pra|pro) (.+)$""")
            ?.let { m -> return call(grp(m, 1)) }

        // ---- mapas ----
        find("""^(?:(?:tracar|traca|abrir|abre) )?(?:rota|navegacao)(?: (?:para|pra|ate|em|a|ao|no|na))? (.+)$""")
            ?.let { m -> return navigate(grp(m, 1)) }
        find("""^(?:navegar|navega|navegue|me leva|me leve|como chegar)(?: (?:para|pra|ate|em|a|ao|no|na))? (.+)$""")
            ?.let { m -> return navigate(grp(m, 1)) }
        find("""^(?:onde fica|mapa de|mostrar no mapa)\s+(.+)$""")
            ?.let { m -> return showOnMap(grp(m, 1)) }

        // ---- pesquisa e música ----
        find("""^(?:pesquis\w*|busc\w*|busqu\w*|procur\w*|google|googlar)(?: no google)?(?: por| sobre| a respeito de)? (.+)$""")
            ?.let { m -> return webSearch(grp(m, 1)) }
        find("""^(?:tocar|toca|toque|ouvir|escutar|ouca)\s+(.+)$""")
            ?.let { m -> return play(grp(m, 1)) }
        find("""^(?:colocar|coloca|coloque|ponha|poe)\s+(?:uma |a |umas )?(?:musica|musicas|som)\s*(.+)$""")
            ?.let { m -> return play(grp(m, 1)) }

        // ---- abrir um site pelo endereço (usa o texto original, que ainda tem os pontos) ----
        Regex("""(?:^|\s)(?:abrir|abre|abra|ir para|va para|vá para|acessar|acesse|navegar para|entrar no|entrar em)\s+(?:o |a )?(?:site |pagina |página )?(?:https?://)?((?:www\.)?[a-z0-9-]+(?:\.[a-z0-9-]+)+)(/\S*)?[\s.!?]*$""")
            .find(spoken.lowercase(ptBR).replace(Regex("\\s+ponto\\s+"), "."))
            ?.let { m ->
                val url = "https://" + m.groupValues[1] + m.groupValues[2]
                return if (start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
                    "Abrindo ${m.groupValues[1]}."
                } else {
                    "Não consegui abrir o site."
                }
            }

        // ---- abrir app (por último, é o mais genérico) ----
        find("""^(?:abrir|abre|abra|iniciar|inicia|inicie|executar|execute|lancar|lanca)\s+(?:o |a |os |as |um |uma )?(?:app |aplicativo )?(?:do |da )?(.+)$""")
            ?.let { m -> return launchApp(grp(m, 1)) }

        return null
    }

    // ------------------------------------------------------------------
    // Respostas simples
    // ------------------------------------------------------------------

    private fun timeReply(): String {
        val c = Calendar.getInstance()
        val h = c.get(Calendar.HOUR_OF_DAY)
        val m = c.get(Calendar.MINUTE)
        val base = when (h) {
            0 -> "É meia-noite"
            1 -> "É uma hora"
            12 -> "É meio-dia"
            else -> "São $h horas"
        }
        return if (m == 0) "$base." else "$base e $m minutos."
    }

    private fun batteryReply(): String {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (pct in 0..100) "A bateria está em $pct por cento." else "Não consegui ler a bateria."
    }

    // ------------------------------------------------------------------
    // Hardware
    // ------------------------------------------------------------------

    private fun torch(on: Boolean): String {
        return try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "Este aparelho não tem lanterna."
            cm.setTorchMode(id, on)
            if (on) "Lanterna ligada." else "Lanterna desligada."
        } catch (e: CameraAccessException) {
            "Não consegui acessar a lanterna agora."
        } catch (e: Exception) {
            "Não consegui mexer na lanterna."
        }
    }

    private fun volume(n: String): String? {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        fun has(p: String) = Regex(p).containsMatchIn(n)
        return when {
            has("""\b(mudo|silenci\w*|zera\w*|zerar)\b""") -> {
                am.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
                "Volume no mudo."
            }
            has("""\b(maximo|total)\b""") -> {
                am.setStreamVolume(stream, am.getStreamMaxVolume(stream), AudioManager.FLAG_SHOW_UI)
                "Volume no máximo."
            }
            has("""\b(diminu\w*|abaix\w*|baix\w*|reduz\w*|menos)\b""") -> {
                repeat(3) {
                    am.adjustStreamVolume(
                        stream, AudioManager.ADJUST_LOWER,
                        if (it == 2) AudioManager.FLAG_SHOW_UI else 0
                    )
                }
                "Volume diminuído."
            }
            has("""\b(aument\w*|sobe|suba|subir|alto|levant\w*)\b""") -> {
                repeat(3) {
                    am.adjustStreamVolume(
                        stream, AudioManager.ADJUST_RAISE,
                        if (it == 2) AudioManager.FLAG_SHOW_UI else 0
                    )
                }
                "Volume aumentado."
            }
            else -> null
        }
    }

    private fun alarm(n: String): String {
        var hour: Int
        var minute = 0
        when {
            Regex("""\bmeio dia\b""").containsMatchIn(n) -> hour = 12
            Regex("""\bmeia noite\b""").containsMatchIn(n) -> hour = 0
            else -> {
                val m = Regex("""(\d{1,2})(?:\s*(?:horas|hora|h|:)\s*(\d{2})?)?(?:\s*e\s*(meia|\d{1,2}))?""").find(n)
                    ?: return "Para que horas? Diga, por exemplo: alarme para as 7 e meia."
                hour = m.groupValues[1].toInt()
                val minText = m.groupValues[2].ifEmpty { m.groupValues[3] }
                minute = if (minText == "meia") 30 else minText.toIntOrNull() ?: 0
            }
        }
        if (Regex("""\bda (tarde|noite)\b""").containsMatchIn(n) && hour < 12) hour += 12
        if (Regex("""\bda manha\b""").containsMatchIn(n) && hour == 12) hour = 0
        if (hour !in 0..23 || minute !in 0..59) return "Não entendi esse horário."

        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "Nova")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        return if (start(i)) {
            "Pronto, alarme para as " + String.format(ptBR, "%d:%02d", hour, minute) + "."
        } else {
            "Não consegui criar o alarme."
        }
    }

    private fun timer(raw: String): String {
        val n = raw
            .replace("meia hora", "30 minutos")
            .replace(Regex("""\b(um|uma)\s+(hora|minuto|segundo)"""), "1 $2")
        var secs = 0
        for (m in Regex("""(\d+)\s*(horas?|h|minutos?|min|segundos?|seg|s)\b""").findAll(n)) {
            val v = m.groupValues[1].toIntOrNull() ?: continue
            val u = m.groupValues[2]
            secs += when {
                u.startsWith("h") -> v * 3600
                u.startsWith("m") -> v * 60
                else -> v
            }
        }
        if (secs <= 0) return "De quanto tempo? Diga, por exemplo: timer de 5 minutos."
        if (secs > 86400) return "O timer máximo é de 24 horas."

        val i = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, secs)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "Nova")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (!start(i)) return "Não consegui criar o timer."

        val parts = mutableListOf<String>()
        if (secs / 3600 > 0) parts.add("${secs / 3600} hora" + if (secs / 3600 > 1) "s" else "")
        if (secs % 3600 / 60 > 0) parts.add("${secs % 3600 / 60} minuto" + if (secs % 3600 / 60 > 1) "s" else "")
        if (secs % 60 > 0) parts.add("${secs % 60} segundo" + if (secs % 60 > 1) "s" else "")
        return "Timer de " + parts.joinToString(" e ") + " iniciado."
    }

    // ------------------------------------------------------------------
    // Acessibilidade
    // ------------------------------------------------------------------

    private fun svc(): NovaAccessibilityService? = NovaAccessibilityService.instance

    private fun noService(): String {
        start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        return "Para isso eu preciso do serviço de acessibilidade. Abri as configurações: procure por Nova e ative."
    }

    private fun scroll(forward: Boolean): String {
        val s = svc() ?: return noService()
        return when {
            !s.scroll(forward) -> "Não achei nada para rolar."
            forward -> "Rolando para baixo."
            else -> "Rolando para cima."
        }
    }

    // ------------------------------------------------------------------
    // Contatos, ligação, WhatsApp
    // ------------------------------------------------------------------

    private fun contactsGranted(): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    private fun looksLikeNumber(s: String) = s.count { it.isDigit() } >= 8

    private fun cleanName(s: String) = s.replace(Regex("""^(?:o|a|ao)\s+"""), "").trim()

    /** Devolve (nome para falar, número). */
    private fun resolveTarget(name: String): Pair<String, String>? {
        if (looksLikeNumber(name)) return name to name.filter { it.isDigit() }
        return findContact(name)
    }

    private fun findContact(name: String): Pair<String, String>? {
        val q = stripAccents(name.lowercase(ptBR)).trim()
        if (q.isEmpty()) return null
        val tokens = q.split(" ").filter { it.isNotEmpty() }
        var best: Pair<String, String>? = null
        var bestScore = 0
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val displayName = c.getString(0) ?: continue
                val number = c.getString(1) ?: continue
                val nd = stripAccents(displayName.lowercase(ptBR))
                val score = when {
                    nd == q -> 4
                    nd.startsWith(q) -> 3
                    tokens.all { nd.contains(it) } -> 2
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    best = displayName to number
                }
            }
        }
        return best
    }

    private fun call(rawName: String): String {
        val name = cleanName(rawName)
        if (!looksLikeNumber(name) && !contactsGranted()) return noContacts
        val (label, number) = resolveTarget(name) ?: return "Não achei $name nos seus contatos."
        val canCall = ctx.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val action = if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val ok = start(Intent(action, Uri.parse("tel:" + Uri.encode(number))))
        return when {
            !ok -> "Não consegui fazer a ligação."
            canCall -> "Ligando para $label."
            else -> "Abri o discador com $label."
        }
    }

    private fun sendWhatsApp(rawName: String, message: String): String {
        val name = cleanName(rawName)
        if (!looksLikeNumber(name) && !contactsGranted()) return noContacts
        val (label, number) = resolveTarget(name) ?: return "Não achei $name nos seus contatos."

        var digits = number.filter { it.isDigit() }.trimStart('0')
        if (digits.length in 10..11) digits = "55$digits"

        val pm = ctx.packageManager
        val pkg = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { pm.getLaunchIntentForPackage(it) != null }
            ?: return "Não encontrei o WhatsApp instalado."

        val uri = Uri.parse("https://wa.me/$digits?text=" + Uri.encode(message))
        if (!start(Intent(Intent.ACTION_VIEW, uri).setPackage(pkg))) return "Não consegui abrir o WhatsApp."

        val auto = prefs.getBoolean("autosend", false)
        return if (auto && svc() != null) {
            main.postDelayed({
                if (svc()?.clickByText("Enviar") != true) {
                    main.postDelayed({ svc()?.clickByText("Enviar") }, 2000)
                }
            }, 2500)
            "Enviando mensagem para $label."
        } else {
            "Mensagem para $label pronta. Toque em enviar para confirmar."
        }
    }

    // ------------------------------------------------------------------
    // Mapas, pesquisa, música, apps
    // ------------------------------------------------------------------

    private fun navigate(dest: String): String {
        val d = cleanName(dest)
        val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(d)))
            .setPackage("com.google.android.apps.maps")
        if (!start(nav) && !start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(d))))) {
            return "Não consegui abrir o mapa."
        }
        return "Traçando a rota para $d."
    }

    private fun showOnMap(place: String): String {
        val p = cleanName(place)
        return if (start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(p))))) {
            "Mostrando $p no mapa."
        } else {
            "Não consegui abrir o mapa."
        }
    }

    private fun webSearch(q: String): String {
        val i = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)
        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))
        if (!start(i) && !start(fallback)) return "Não consegui abrir a pesquisa."
        return "Pesquisando $q."
    }

    private fun play(raw: String): String {
        val q = raw.replace(
            Regex("""^(?:(?:a|uma|umas|as|os|o)\s+)?(?:m[uú]sicas?|can[cç][aã]o|can[cç][oõ]es|som)\s+(?:(?:de|do|da|dos|das)\s+)?"""),
            ""
        ).trim().ifEmpty { raw }
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            .putExtra(SearchManager.QUERY, q)
        val yt = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q)))
        if (!start(i) && !start(yt)) return "Não consegui abrir um app de música."
        return "Tocando $q."
    }

    private fun launchApp(spoken: String): String {
        val q = stripAccents(spoken.lowercase(ptBR)).trim()
        val pm = ctx.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0).map {
            val label = it.loadLabel(pm).toString()
            Triple(it, label, stripAccents(label.lowercase(ptBR)))
        }

        fun pick(name: String) =
            apps.firstOrNull { it.third == name }
                ?: apps.firstOrNull { it.third.startsWith(name) }
                ?: apps.firstOrNull { it.third.contains(name) }

        val hit = aliases[q]?.let { pick(it) }
            ?: pick(q)
            ?: apps.firstOrNull { it.third.length >= 4 && q.contains(it.third) }
            ?: run {
                val mini = MiniApps.find(ctx, spoken)
                if (mini != null) {
                    start(Intent(ctx, MiniAppActivity::class.java).putExtra("name", mini))
                    return "Abrindo o mini app $mini."
                }
                return "Não encontrei um app chamado $spoken."
            }

        val ai = hit.first.activityInfo
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(ai.packageName, ai.name)
            .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return if (start(intent)) "Abrindo ${hit.second}." else "Não consegui abrir ${hit.second}."
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private fun start(i: Intent): Boolean = try {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** Minúsculas, sem pontuação e sem o "Nova," do começo. Devolve (chamou pelo nome?, texto). */
    private fun clean(spoken: String): Pair<Boolean, String> {
        var t = spoken.lowercase(ptBR)
            .replace("wi-fi", "wifi")
            .replace(Regex("[,.!?;]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val nm = (prefs.getString("assistant_name", "Nova") ?: "Nova").lowercase(ptBR).trim().ifEmpty { "nova" }
        val wake = Regex("^(?:(?:ei|hey|oi|ola|olá)\\s+)?" + Regex.escape(nm) + "\\b\\s*")
        val woke = wake.containsMatchIn(t)
        t = t.replace(wake, "").trim()
        return woke to t
    }

    private fun stripAccents(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}
