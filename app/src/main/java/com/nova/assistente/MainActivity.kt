package com.nova.assistente

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.HorizontalScrollView
import android.widget.Toast
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.app.SearchManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.inputmethod.EditorInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private val bg = Color.parseColor("#05080F")
    private val cyan = Color.parseColor("#00E5FF")
    private val dim = Color.parseColor("#7A8CA3")
    private val soft = Color.parseColor("#CFE8F0")

    private lateinit var prefs: SharedPreferences
    private lateinit var orb: OrbView
    private lateinit var titleView: TextView

    private fun assistantName(): String =
        (prefs.getString("assistant_name", "Nova") ?: "Nova").ifBlank { "Nova" }
    private lateinit var statusView: TextView
    private lateinit var logBox: LinearLayout
    private lateinit var moodView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var speaker: Speaker
    private lateinit var commands: CommandProcessor
    private lateinit var claude: ClaudeClient
    private val localAi = LocalAi()
    private val freeAi = FreeAi()
    private lateinit var brain: NovaBrain
    private val novaWeb = NovaWeb()
    private val chat by lazy { NovaChat(prefs, brain, novaWeb, localAi, freeAi) { personaText() } }

    private fun personaText(): String {
        val p = prefs.getString("personality", "").orEmpty().trim()
        return "Seu nome é ${assistantName()}." + (if (p.isNotEmpty()) " Personalidade e estilo: $p" else "") + " " + NovaJarvis.contextLine(prefs)
    }

    /** Com chave da API usa a Claude; sem chave usa a IA embutida do celular, se ele tiver. */
    private fun askBrain(text: String): String {
        val key = NovaVault.get(prefs, "api_key").orEmpty().trim()
        if (key.isNotEmpty()) return claude.ask(text)

        // Sem chave: cérebro próprio, o que já aprendeu, internet pública, IA do celular (ver NovaChat).
        return chat.ask(text)
    }

    private var recognizer: SpeechRecognizer? = null
    private var state = OrbView.State.IDLE
    private var resumed = false
    private var continuous = false
    private val handler = Handler(Looper.getMainLooper())
    private val log = ArrayDeque<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NovaKb.init(this)
        prefs = getSharedPreferences("nova", MODE_PRIVATE)
        NovaMood.init(prefs)
        brain = NovaBrain(prefs) { assistantName() }
        continuous = prefs.getBoolean("continuous", false)
        commands = CommandProcessor(this)
        claude = ClaudeClient(
            { NovaVault.get(prefs, "api_key") ?: "" },
            {
                val p = prefs.getString("personality", "").orEmpty().trim()
                "Seu nome é ${assistantName()}." + (if (p.isNotEmpty()) " Personalidade e estilo: $p" else "")
            },
            { prefs.getBoolean("websearch", true) }
        )
        NovaChatBridge.sayFn = { msg -> runOnUiThread { if (!isDestroyed) say(msg) } }
        commands.onAsync = { msg -> runOnUiThread { if (!isDestroyed) say(msg) } }
        commands.onCode = { req -> runOnUiThread { if (!isDestroyed) coding(req) } }

        setContentView(buildUi())
        setState(OrbView.State.IDLE)

        val firstLaunch = savedInstanceState == null
        speaker = Speaker(this) {
            runOnUiThread {
                if (firstLaunch && !isFinishing) {
                    say("Olá! Eu sou ${assistantName()}. Toque no círculo e fale comigo.")
                }
            }
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ensurePermissions()
        }
        NovaAgenda.rescheduleAll(this)
        NovaLog.init(this)
        NovaOnDevice.init(this)
        NovaTopics.init(this)
        if (NovaStudioLink.enabled(this)) NovaStudioLink.start(this)
        handleExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        Thread { try { NovaAgenda.syncCalendar(this) } catch (e: Exception) { } }.start()
        if (prefs.getString("link_role", "") == "host" && !LinkService.running) {
            try { LinkService.start(this) } catch (e: Exception) { }
        }
        if (continuous && state == OrbView.State.IDLE) {
            handler.postDelayed({
                if (resumed && continuous && state == OrbView.State.IDLE) startListening()
            }, 500)
        }
    }

    override fun onPause() {
        resumed = false
        if (state == OrbView.State.LISTENING) {
            recognizer?.cancel()
            setState(OrbView.State.IDLE)
        }
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        speaker.shutdown()
        super.onDestroy()
    }

    // ------------------------------------------------------------------
    // Interface
    // ------------------------------------------------------------------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0B1A2E"), bg, Color.parseColor("#061A22"))
            )
            setPadding(dp(18), dp(36), dp(18), dp(16))
        }

        titleView = TextView(this).apply {
            text = assistantName().uppercase()
            setTextColor(cyan)
            textSize = 26f
            letterSpacing = 0.5f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }

        moodView = TextView(this).apply {
            setTextColor(dim)
            textSize = 12f
            gravity = Gravity.CENTER
            text = NovaMood.badge()
            setPadding(dp(12), dp(3), dp(12), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#0F2230"))
            }
        }

        statusView = TextView(this).apply {
            setTextColor(soft)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        orb = OrbView(this)
        orb.setOnClickListener { onOrbTapped() }

        logBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        logScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(logBox)
        }

        val contSwitch = Switch(this).apply {
            text = "Contínuo"
            setTextColor(dim)
            isChecked = continuous
            setOnCheckedChangeListener { _, on -> onContinuousChanged(on) }
        }
        val settingsBtn = pill("Ajustes") { showSettings() }
        val photoBtn = pill("Foto") { pickPhoto() }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
            addView(contSwitch, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(photoBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(8) })
            addView(settingsBtn)
        }

        // campo para escrever, quando não dá para falar
        val input = EditText(this).apply {
            hint = "Escreva para a Nova…"
            setHintTextColor(dim)
            setTextColor(soft)
            textSize = 15f
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.parseColor("#0F1B26"))
                setStroke(dp(1), Color.parseColor("#1F3A4D"))
            }
        }
        fun sendTyped() {
            val t = input.text.toString().trim()
            if (t.isEmpty()) return
            input.setText("")
            if (state == OrbView.State.SPEAKING) speaker.stop()
            if (state == OrbView.State.LISTENING) recognizer?.cancel()
            process(t)
        }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEND) { sendTyped(); true } else false
        }
        val sendBtn = pill("Enviar") { sendTyped() }
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
            addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) })
            addView(sendBtn)
        }

        root.addView(titleView)
        root.addView(moodView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        root.addView(statusView)
        root.addView(orb, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(logScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190)))
        root.addView(inputRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return root
    }

    /** Botão arredondado com contorno azul. */
    private fun pill(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(cyan)
        textSize = 14f
        minHeight = 0
        minimumHeight = dp(40)
        setPadding(dp(18), dp(6), dp(18), dp(6))
        background = GradientDrawable().apply {
            cornerRadius = dp(22).toFloat()
            setColor(Color.parseColor("#0F2230"))
            setStroke(dp(1), cyan)
        }
        setOnClickListener { onClick() }
    }

    /** Balão de conversa: o seu à direita, o da Nova à esquerda. */
    private fun bubble(who: String, text: String): View {
        val mine = who == "Você"
        val tv = TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(if (mine) Color.parseColor("#001018") else soft)
            setPadding(dp(14), dp(9), dp(14), dp(9))
            maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(if (mine) Color.parseColor("#7FE9F7") else Color.parseColor("#14222F"))
                if (!mine) setStroke(dp(1), Color.parseColor("#1F3A4D"))
            }
        }
        tv.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = if (mine) Gravity.END else Gravity.START
            topMargin = dp(6)
        }
        return tv
    }

    private fun setState(s: OrbView.State) {
        state = s
        orb.state = s
        statusView.text = when (s) {
            OrbView.State.IDLE -> "Toque no círculo e fale"
            OrbView.State.LISTENING -> "Ouvindo…"
            OrbView.State.THINKING -> "Pensando…"
            OrbView.State.SPEAKING -> "Falando… (toque para calar)"
        }
    }

    private fun addLog(who: String, text: String) {
        logBox.addView(bubble(who, text))
        while (logBox.childCount > 14) logBox.removeViewAt(0)
        moodView.text = NovaMood.badge()
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun onOrbTapped() {
        when (state) {
            OrbView.State.SPEAKING -> {
                speaker.stop()
                setState(OrbView.State.IDLE)
            }
            OrbView.State.LISTENING -> recognizer?.stopListening()
            OrbView.State.THINKING -> {}
            OrbView.State.IDLE -> startListening()
        }
    }

    private fun onContinuousChanged(on: Boolean) {
        continuous = on
        prefs.edit().putBoolean("continuous", on).apply()
        if (on) {
            if (state == OrbView.State.IDLE && resumed) startListening()
        } else if (state == OrbView.State.LISTENING) {
            recognizer?.cancel()
            setState(OrbView.State.IDLE)
        }
    }

    private fun showSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
        }
        val keyInput = EditText(this).apply {
            hint = "Chave da API da Claude (opcional)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine()
            setText(NovaVault.get(prefs, "api_key"))
        }
        val nameInput = EditText(this).apply {
            hint = "Nome da assistente (padrão: Nova)"
            setSingleLine()
            setText(prefs.getString("assistant_name", "Nova"))
        }
        val personaInput = EditText(this).apply {
            hint = "Personalidade. Ex.: você é um chef italiano animado e fala com carinho."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
            setText(prefs.getString("personality", ""))
        }
        val webFreeSwitch = Switch(this).apply {
            text = "Sem chave: buscar na Wikipédia e previsão do tempo"
            isChecked = prefs.getBoolean("web_free", true)
        }
        val freeSwitch = Switch(this).apply {
            text = "Se eu não souber: perguntar a uma IA gratuita de terceiros"
            isChecked = prefs.getBoolean("free_ai", false)
        }
        val webSwitch = Switch(this).apply {
            text = "Pesquisar na internet quando precisar"
            isChecked = prefs.getBoolean("websearch", true)
        }
        val auto = Switch(this).apply {
            text = "Enviar mensagens do WhatsApp sem confirmar"
            isChecked = prefs.getBoolean("autosend", false)
        }
        val accState = TextView(this).apply {
            text = if (NovaAccessibilityService.instance != null) {
                "Acessibilidade: ativa"
            } else {
                "Acessibilidade: desativada"
            }
            setPadding(0, dp(12), 0, 0)
        }
        val accBtn = Button(this).apply {
            text = "Ativar controle do celular"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val permBtn = Button(this).apply {
            text = "Conceder permissões"
            setOnClickListener { ensurePermissions() }
        }
        val bubbleBtn = Button(this).apply {
            text = if (OverlayService.running) "Desligar bolha sobre outros apps" else "Ligar bolha sobre outros apps"
            setOnClickListener { toggleBubble() }
        }
        val exploreBtn = Button(this).apply {
            text = "Apps para a Nova explorar"
            setOnClickListener { showExploreDialog() }
        }
        val agendaBtn = Button(this).apply {
            text = "Agenda e lembretes (secretária)"
            setOnClickListener { showAgendaDialog() }
        }
        val homeBtn = Button(this).apply {
            text = "Casa e nuvem (Home Assistant, gatilhos)"
            setOnClickListener { showHomeDialog() }
        }
        val printerBtn = Button(this).apply {
            text = "Impressora 3D (Klipper/Moonraker ou OctoPrint)"
            setOnClickListener { showPrinterDialog() }
        }
        val studioBtn = Button(this).apply {
            text = "Roblox Studio no PC (ponte automática)"
            setOnClickListener { showStudioDialog() }
        }
        val clickerBtn = Button(this).apply {
            text = "Autoclicker e macros (Minecraft e outros jogos)"
            setOnClickListener { showClickerDialog() }
        }
        val aiBtn = Button(this).apply {
            text = "IA no celular (conversar sem chave e sem internet)"
            setOnClickListener { showOnDeviceDialog() }
        }
        val lookBtn = Button(this).apply {
            text = "Aparência da Nova (bola, personagens, meus sprites)"
            setOnClickListener {
                SpriteUi.showLook(this@MainActivity, { slot -> pickSpriteImage(slot) }, { Toast.makeText(this@MainActivity, "Aparência atualizada.", Toast.LENGTH_SHORT).show() })
            }
        }
        val moodBtn = Button(this).apply {
            text = "Sentimentos da Nova"
            setOnClickListener { showMoodDialog() }
        }
        val linkBtn = Button(this).apply {
            text = "Vincular celulares"
            setOnClickListener { showLinkDialog() }
        }
        val moreBtn = Button(this).apply {
            text = "Recursos (agenda, casa, impressora, jogos, IA, aparência…)"
            setOnClickListener {
                val itens = listOf<Pair<String, () -> Unit>>(
                    "Agenda e lembretes" to { agendaBtn.performClick() },
                    "Casa e nuvem (Home Assistant)" to { homeBtn.performClick() },
                    "Impressora 3D" to { printerBtn.performClick() },
                    "Roblox Studio no PC" to { studioBtn.performClick() },
                    "Autoclicker e macros" to { clickerBtn.performClick() },
                    "IA no celular (sem chave)" to { aiBtn.performClick() },
                    "Aparência (bola e personagens)" to { lookBtn.performClick() },
                    "Humor e personalidade" to { moodBtn.performClick() },
                    "Explorar apps" to { exploreBtn.performClick() },
                    "Controlar outro celular" to { linkBtn.performClick() },
                    "Chamar por voz: Ei Nova (liga e desliga)" to { toggleHotword() },
                    "Evitar que o Android feche a Nova" to { pedirBateria() },
                    "Relatório de problemas" to { showReportDialog() }
                )
                AlertDialog.Builder(this@MainActivity, android.R.style.Theme_Material_Dialog_Alert).setTitle("Recursos")
                    .setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() }
                    .setNegativeButton("Fechar", null).show()
            }
        }
        box.addView(moreBtn)
        box.addView(keyInput)
        box.addView(nameInput)
        box.addView(personaInput)
        box.addView(webFreeSwitch)
        box.addView(freeSwitch)
        box.addView(webSwitch)
        box.addView(auto)
        box.addView(accState)
        box.addView(accBtn)
        box.addView(permBtn)
        box.addView(bubbleBtn)

        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Ajustes da Nova")
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Salvar") { _, _ ->
                NovaVault.put(prefs, "api_key", keyInput.text.toString())
                prefs.edit()
                    .putBoolean("autosend", auto.isChecked)
                    .putString("assistant_name", nameInput.text.toString().trim().ifEmpty { "Nova" })
                    .putString("personality", personaInput.text.toString().trim())
                    .putBoolean("websearch", webSwitch.isChecked)
                    .putBoolean("free_ai", freeSwitch.isChecked)
                    .putBoolean("web_free", webFreeSwitch.isChecked)
                    .apply()
                titleView.text = assistantName().uppercase()
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    /** Liga ou desliga a bolha flutuante da Nova, que fica sobre os outros apps. */
    private fun toggleBubble() {
        if (OverlayService.running) {
            OverlayService.stop(this)
            Toast.makeText(this, "Bolha desligada.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Ative a opção para a Nova aparecer sobre outros apps, depois volte e toque de novo.",
                Toast.LENGTH_LONG
            ).show()
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:$packageName"))
            )
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ensurePermissions()
            Toast.makeText(this, "Conceda o microfone e toque de novo.", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 21)
        }
        try {
            OverlayService.start(this)
            Toast.makeText(this, "Bolha ligada. Toque nela para falar e segure para fechar.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Não consegui ligar a bolha neste celular.", Toast.LENGTH_LONG).show()
        }
    }

    private fun ensurePermissions() {
        val all = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
        )
        if (Build.VERSION.SDK_INT >= 31) all.add(Manifest.permission.BLUETOOTH_CONNECT)
        val wanted = all.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isNotEmpty()) requestPermissions(wanted.toTypedArray(), 10)
    }

    // ------------------------------------------------------------------
    // Voz: ouvir -> entender -> executar/conversar -> falar
    // ------------------------------------------------------------------

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!partial.isNullOrBlank() && state == OrbView.State.LISTENING) statusView.text = partial
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            if (text.isEmpty()) onNothingHeard() else process(text)
        }

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> onNothingHeard()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    setState(OrbView.State.IDLE)
                    ensurePermissions()
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    recognizer?.cancel()
                    setState(OrbView.State.IDLE)
                }
                else -> {
                    setState(OrbView.State.IDLE)
                    statusView.text = "Não consegui ouvir (erro $error). Verifique a internet."
                }
            }
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusView.text = "Reconhecimento de voz indisponível neste aparelho."
            return
        }
        speaker.stop()
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        setState(OrbView.State.LISTENING)
        r.startListening(intent)
    }

    private fun onNothingHeard() {
        setState(OrbView.State.IDLE)
        if (continuous && resumed) {
            handler.postDelayed({
                if (continuous && resumed && state == OrbView.State.IDLE) startListening()
            }, 300)
        }
    }

    private fun process(text: String) {
        addLog("Você", text)
        setState(OrbView.State.THINKING)

        if (NovaExplore.handle(this, prefs, text) { msg -> runOnUiThread { if (!isDestroyed) say(msg) } }) return

        NovaLink.matchRemote(text)?.let { (type, cmd) ->
            statusView.text = "Falando com o outro celular…"
            Thread {
                val r = try { NovaLink.send(prefs, type, cmd) } catch (e: Exception) { "Não consegui falar com o outro celular." }
                runOnUiThread { if (!isDestroyed) say(r) }
            }.start()
            return
        }

        val local = try {
            commands.handle(text)
        } catch (e: Exception) {
            "Tive um problema ao executar isso."
        }
        if (local == CommandProcessor.ASYNC) return // a resposta chega depois, por onAsync/onCode
        if (local != null) {
            say(local)
            return
        }

        Thread {
            val reply = try {
                askBrain(text)
            } catch (e: Exception) {
                "Não consegui falar com a Claude agora. Verifique sua internet."
            }
            runOnUiThread { if (!isDestroyed) say(reply) }
        }.start()
    }

    // ------------------------------------------------------------------
    // Programar: pede o código para a Claude, mostra na tela e, se for HTML, vira mini app
    // ------------------------------------------------------------------

    private fun coding(request: String) {
        setState(OrbView.State.THINKING)
        statusView.text = "Programando…"
        Thread {
            val hasKey = NovaVault.get(prefs, "api_key").orEmpty().trim().isNotEmpty()
            val rob = NovaRoblox.matches(NovaBrain.norm(request))
            val n0 = NovaBrain.norm(request)
            val reply = if (NovaRoblox.isPlugin(n0)) {
                OfflineCoder.generate(request) ?: "Não consegui montar o plugin."
            } else if (rob && !hasKey && (NovaRoblox.isComplex(n0) || !NovaRoblox.hasTemplate(n0))) {
                FreeAi().codeRoblox(request) ?: OfflineCoder.generate(request) ?: OfflineCoder.unavailable()
            } else if (!hasKey || OfflineCoder.isImage(NovaBrain.norm(request))) {
                OfflineCoder.generate(request) ?: OfflineCoder.unavailable()
            } else try {
                if (rob) claude.codeRoblox(request) else claude.code(request)
            } catch (e: Exception) {
                OfflineCoder.generate(request) ?: "Não consegui programar agora."
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                val block = extractCode(reply)
                if (rob && block != null) {
                    if (NovaStudioLink.enabled(this)) NovaStudioLink.offer(reply)
                    say("Pronto, o projeto de Roblox está na tela. Toque em Copiar. Sem a chave, a IA gratuita pode errar: se der erro, peça de novo.")
                    showCode("lua", reply)
                } else if (block == null) {
                    say(reply.take(300))
                } else {
                    say("Pronto, o código está na tela.")
                    showCode(block.first, block.second)
                }
            }
        }.start()
    }

    private fun extractCode(reply: String): Pair<String, String>? {
        val m = Regex("```([a-zA-Z0-9+#]*)\\s*\\n([\\s\\S]*?)```").find(reply) ?: return null
        return m.groupValues[1].lowercase() to m.groupValues[2].trimEnd()
    }

    private fun isHtml(lang: String, code: String): Boolean =
        lang == "html" || code.contains("<html", ignoreCase = true) ||
            code.trimStart().startsWith("<!doctype html", ignoreCase = true)

    private fun showCode(lang: String, code: String) {
        val tv = TextView(this).apply {
            text = code
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setTextIsSelectable(true)
        }
        val h = HorizontalScrollView(this).apply { addView(tv) }
        val sv = ScrollView(this).apply { addView(h) }

        val b = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Código da Nova")
            .setView(sv)
            .setNeutralButton("Copiar") { _, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("código", code))
                Toast.makeText(this, "Código copiado", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Compartilhar") { _, _ ->
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, code)
                startActivity(Intent.createChooser(send, "Compartilhar código"))
            }
        if (isHtml(lang, code)) {
            b.setPositiveButton("Transformar em app") { _, _ -> makeApp(code) }
        } else {
            b.setPositiveButton("Fechar", null)
        }
        b.show()
    }

    private fun makeApp(html: String) {
        val title = Regex("<title>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)?.trim().orEmpty()
            .ifEmpty { "app " + System.currentTimeMillis() / 1000 }
        val input = EditText(this).apply {
            setText(title)
            setSingleLine()
        }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Nome do app")
            .setView(input)
            .setPositiveButton("Salvar e abrir") { _, _ ->
                val saved = MiniApps.save(this, input.text.toString(), html)
                startActivity(Intent(this, MiniAppActivity::class.java).putExtra("name", saved))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // ------------------------------------------------------------------
    // Apps que a Nova pode explorar para aprender
    // ------------------------------------------------------------------

    private fun showHomeDialog() {
        val p = getSharedPreferences("nova", MODE_PRIVATE)
        val lay = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(40, 20, 40, 0) }
        val url = android.widget.EditText(this).apply { hint = "Endereço do Home Assistant (ex.: http://192.168.0.10:8123)"; setText(p.getString("home_url", "")); inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI }
        val tok = android.widget.EditText(this).apply { hint = "Token de acesso (fica só neste celular)"; setText(NovaVault.get(p, "home_token")); inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val hooks = android.widget.EditText(this).apply { hint = "Gatilhos na nuvem, um por linha: nome=https://link"; setText(p.getString("home_hooks", "")); minLines = 3; inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        lay.addView(url); lay.addView(tok); lay.addView(hooks)
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Casa e nuvem")
            .setMessage("No Home Assistant: seu perfil > Segurança > Tokens de acesso de longa duração. Gatilhos: links de IFTTT, Make, Zapier ou webhooks do Home Assistant.")
            .setView(lay)
            .setPositiveButton("Salvar e conectar") { _, _ ->
                NovaVault.put(p, "home_token", tok.text.toString())
                p.edit().putString("home_url", url.text.toString().trim())
                    .putString("home_hooks", hooks.text.toString()).remove("home_ents").apply()
                Thread {
                    val r = if (NovaHome.configured(this)) NovaHome.refresh(this) else "Salvo. Falta o endereço ou o token para a casa."
                    runOnUiThread { Toast.makeText(this, r, Toast.LENGTH_LONG).show() }
                }.start()
            }
            .setNegativeButton("Fechar", null).show()
    }

    private fun showPrinterDialog() {
        val p = getSharedPreferences("nova", MODE_PRIVATE)
        val lay = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(40, 20, 40, 0) }
        val url = android.widget.EditText(this).apply { hint = "Endereço (ex.: http://192.168.0.20 ou :7125 no Moonraker)"; setText(p.getString("printer_url", "")); inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI }
        val key = android.widget.EditText(this).apply { hint = "Chave de API (OctoPrint; no Moonraker deixe vazio)"; setText(NovaVault.get(p, "printer_key")); inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val octo = android.widget.CheckBox(this).apply { text = "É OctoPrint (senão: Klipper/Moonraker, Mainsail, Fluidd)"; isChecked = p.getString("printer_type", "moonraker") == "octoprint" }
        lay.addView(url); lay.addView(key); lay.addView(octo)
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Impressora 3D")
            .setMessage("O celular precisa estar na mesma rede da impressora. Diga depois: status da impressora, pausar a impressão, preaquecer para PLA, arquivos da impressora.")
            .setView(lay)
            .setPositiveButton("Salvar") { _, _ ->
                NovaVault.put(p, "printer_key", key.text.toString())
                p.edit().putString("printer_url", url.text.toString().trim())
                    .putString("printer_type", if (octo.isChecked) "octoprint" else "moonraker").apply()
                Toast.makeText(this, "Salvo. Peça: status da impressora.", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Fechar", null).show()
    }

    private fun showStudioDialog() {
        val on = NovaStudioLink.enabled(this)
        val ip = NovaStudioLink.ip() ?: "(sem Wi-Fi)"
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Roblox Studio no PC")
            .setMessage("Celular e PC na mesma rede Wi-Fi, com o Nova aberto ou a bolinha ativa.\n\nEndereço: $ip\nPorta: 8765\nCódigo: ${NovaStudioLink.code(this)}\n\nNo Studio, abra o plugin Nova Importador, digite o endereço e o código e toque em Ligar. Use só em rede de confiança. Agora está: ${if (on) "LIGADO" else "desligado"}.")
            .setPositiveButton(if (on) "Desligar" else "Ligar") { _, _ -> NovaStudioLink.setEnabled(this, !on); Toast.makeText(this, if (on) "Desligado" else "Ligado", Toast.LENGTH_SHORT).show() }
            .setNegativeButton("Fechar", null).show()
    }

    private fun showClickerDialog() {
        val lay = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(40, 20, 40, 0) }
        val iv = android.widget.EditText(this).apply { hint = "Intervalo entre cliques (milissegundos, ex.: 500)"; setText("500"); inputType = InputType.TYPE_CLASS_NUMBER }
        val times = android.widget.EditText(this).apply { hint = "Quantas vezes (0 = até parar)"; setText("0"); inputType = InputType.TYPE_CLASS_NUMBER }
        val clear = Button(this).apply { text = "Apagar pontos gravados"; setOnClickListener { NovaClicker.clearFromUi(this@MainActivity); Toast.makeText(this@MainActivity, "Apagado", Toast.LENGTH_SHORT).show() } }
        lay.addView(iv); lay.addView(times); lay.addView(clear)
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Autoclicker")
            .setMessage("1) Toque em Gravar e, em 6 segundos, abra o jogo e toque (ou arraste) onde quer agir. Repita para vários pontos.\n2) Toque em Iniciar: em 5 segundos ele começa. Para parar, toque no botão vermelho PARAR.\nPrecisa da acessibilidade ligada. Não funciona no Brawl Stars (a Supercell proíbe e bane) nem em apps de banco ou mensagens. Em servidores de Minecraft, veja se as regras permitem.")
            .setPositiveButton("Iniciar") { _, _ ->
                val r = NovaClicker.startFromUi(this, (iv.text.toString().toLongOrNull() ?: 500L), times.text.toString().toIntOrNull() ?: 0)
                Toast.makeText(this, r, Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("Gravar toque") { _, _ -> Toast.makeText(this, NovaClicker.recordFromUi(this), Toast.LENGTH_LONG).show() }
            .setNegativeButton("Fechar", null).show()
    }

    private fun showOnDeviceDialog() {
        val has = NovaOnDevice.available(this)
        val msg = "Uma IA pequena que roda dentro do celular, sem chave e sem internet depois de instalada. É bem mais fraca que a Claude: conversa simples sim; fatos, contas e programação, pouco.\n\n" +
            "Baixe no Wi-Fi e deixe o app aberto até terminar:\n• Pequeno: 547 MB, mais rápido, mais fraco\n• Médio: 1,6 GB, melhor, usa muita memória\n\n" +
            "Agora: " + (if (has) "instalado (${NovaOnDevice.sizeMb(this)} MB)" else "nenhum modelo") + "."
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("IA no celular").setMessage(msg)
            .setPositiveButton("Baixar pequeno") { _, _ -> downloadModel(NovaOnDevice.URL_05) }
            .setNeutralButton("Baixar médio") { _, _ -> downloadModel(NovaOnDevice.URL_15) }
            .setNegativeButton(if (has) "Remover" else "Escolher arquivo") { _, _ ->
                if (has) { NovaOnDevice.remove(this); Toast.makeText(this, "Modelo removido.", Toast.LENGTH_SHORT).show() }
                else startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }, 7712)
            }.show()
    }

    private fun downloadModel(url: String) {
        val cancel = java.util.concurrent.atomic.AtomicBoolean(false)
        val lay = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(50, 30, 50, 10) }
        val pb = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        val tv = TextView(this).apply { text = "Começando..."; setTextColor(android.graphics.Color.WHITE) }
        lay.addView(pb); lay.addView(tv)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val dlg = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Baixando a IA").setView(lay).setCancelable(false)
            .setNegativeButton("Pausar") { _, _ -> cancel.set(true) }.show()
        Thread {
            val r = NovaOnDevice.download(this, url, cancel) { p -> runOnUiThread { pb.progress = p; tv.text = "$p%  (deixe o app aberto)" } }
            runOnUiThread {
                try { dlg.dismiss() } catch (e: Exception) { }
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                Toast.makeText(this, r, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun pedirBateria() {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "Já está liberado: o Android não deve fechar a Nova para economizar bateria.", Toast.LENGTH_LONG).show()
        } else try {
            startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun toggleHotword() {
        val p = getSharedPreferences("nova", MODE_PRIVATE)
        val on = !p.getBoolean("hotword", false)
        if (on && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Conceda o microfone primeiro.", Toast.LENGTH_LONG).show()
            return
        }
        p.edit().putBoolean("hotword", on).apply()
        try { startService(Intent(this, OverlayService::class.java).setAction(OverlayService.ACTION_HOTWORD)) } catch (e: Exception) { }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Ei Nova")
            .setMessage(if (on) "Ligado. Com a bolha ativa, diga: ei Nova, e o que quer. Atenção: usa o microfone e a bateria o tempo todo, o reconhecedor de voz do Google pode enviar o áudio para a internet, e pode dar um som curto a cada ciclo. Se não tiver a bolha ligada, ative-a primeiro. Para desligar, use este mesmo item."
                else "Desligado. A Nova só escuta quando você toca.")
            .setPositiveButton("OK", null).show()
    }

    private fun showReportDialog() {
        val txt = NovaLog.report(this)
        val tv = TextView(this).apply { text = txt; typeface = Typeface.MONOSPACE; textSize = 11f; setPadding(dp(14), dp(8), dp(14), dp(8)); setTextIsSelectable(true) }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Relatório de problemas")
            .setView(ScrollView(this).apply { addView(tv) })
            .setPositiveButton("Copiar") { _, _ ->
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("relatório", txt))
                Toast.makeText(this, "Copiado. Cole na conversa com a Claude.", Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("Limpar") { _, _ -> NovaLog.clear(); Toast.makeText(this, "Limpo.", Toast.LENGTH_SHORT).show() }
            .setNegativeButton("Fechar", null).show()
    }

    private fun showAgendaDialog() {
        val items = NovaAgenda.upcoming(this)
        val fmt = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale("pt", "BR"))
        val labels = items.map { fmt.format(java.util.Date(it.time)) + "  " + it.title + (if (it.repeat == "daily") " (todo dia)" else if (it.repeat == "weekly") " (toda semana)" else "") }
        val msg = if (items.isEmpty()) "Nada marcado. Peça por voz ou digitando: me lembre de pagar a luz amanhã às 9, marque dentista sexta às 14h, mande mensagem para a Maria amanhã às 8 dizendo bom dia. Toque num item para apagar."
        else "Toque num item para apagar. Para criar, fale ou digite: me lembre de ... amanhã às 9."
        val b = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Agenda e lembretes")
        if (items.isEmpty()) b.setMessage(msg) else b.setItems(labels.toTypedArray()) { _, i ->
            NovaAgenda.remove(this, items[i].id)
            Toast.makeText(this, "Apagado.", Toast.LENGTH_SHORT).show()
        }
        b.setPositiveButton("Fechar", null)
        b.setNeutralButton("Ligar à agenda do celular") { _, _ ->
            if (NovaAgenda.calendarGranted(this)) Toast.makeText(this, "Já está ligada.", Toast.LENGTH_SHORT).show()
            else requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR), 31)
        }
        b.show()
    }

    private fun handleExtras(i: Intent?) {
        if (i != null && (i.getBooleanExtra("listen", false) || i.action == Intent.ACTION_ASSIST)) {
            i.removeExtra("listen")
            handler.postDelayed({ if (!isDestroyed && state == OrbView.State.IDLE) startListening() }, 700)
        }
        val name = i?.getStringExtra("wa_name") ?: return
        val text = i.getStringExtra("wa_text").orEmpty()
        i.removeExtra("wa_name")
        handler.postDelayed({ if (!isDestroyed) process("mande uma mensagem para $name dizendo $text") }, 1200)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExtras(intent)
    }

    private fun showMoodDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }
        fun title(t: String) = TextView(this).apply {
            text = t; textSize = 15f; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(14), 0, dp(4))
        }
        fun slider(v: Float, on: (Float) -> Unit) = SeekBar(this).apply {
            max = 100; progress = Math.round(v * 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) on(p / 100f) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        box.addView(TextView(this).apply {
            text = "As emoções da Nova são simuladas: mudam o jeito dela responder, mas ela é uma IA. Tudo aqui é opcional."
            textSize = 13f
        })
        box.addView(Switch(this).apply {
            text = "Sentimentos ligados"; isChecked = NovaMood.isOn()
            setOnCheckedChangeListener { _, c -> NovaMood.setOn(c); moodView.text = NovaMood.badge() }
        })
        box.addView(Switch(this).apply {
            text = "Permitir emoções negativas (sempre leves)"; isChecked = NovaMood.negOn()
            setOnCheckedChangeListener { _, c -> NovaMood.setNeg(c); moodView.text = NovaMood.badge() }
        })
        box.addView(title("Emoções: ligar/desligar e jeito natural dela"))
        for (e in NovaMood.EMOS) {
            box.addView(Switch(this).apply {
                text = e.label; isChecked = NovaMood.emoOn(e.id)
                setOnCheckedChangeListener { _, c -> NovaMood.setEmoOn(e.id, c); moodView.text = NovaMood.badge() }
            })
            box.addView(slider(NovaMood.baseOf(e.id)) { NovaMood.setBase(e.id, it); moodView.text = NovaMood.badge() })
        }
        box.addView(title("Personalidade"))
        for (t in NovaMood.TRAITS) {
            box.addView(TextView(this).apply { text = t.label; textSize = 13f })
            box.addView(slider(NovaMood.trait(t.id)) { NovaMood.setTrait(t.id, it) })
        }
        val sv = ScrollView(this).apply { addView(box) }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Sentimentos da Nova")
            .setView(sv)
            .setPositiveButton("Fechar") { _, _ -> moodView.text = NovaMood.badge() }
            .setNeutralButton("Restaurar padrão") { _, _ ->
                NovaMood.resetAll(); moodView.text = NovaMood.badge()
                Toast.makeText(this, "Emoções e personalidade restauradas.", Toast.LENGTH_LONG).show()
            }
            .show()
    }

    private fun showExploreDialog() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)
            .map { Pair(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.first != packageName && !NovaExplore.isBlocked(it.first, it.second) }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        if (apps.isEmpty()) {
            Toast.makeText(this, "Não achei apps para listar.", Toast.LENGTH_LONG).show()
            return
        }
        val chosen = NovaExplore.selected(prefs).toMutableSet()
        val names = apps.map { it.second }.toTypedArray()
        val checked = BooleanArray(apps.size) { apps[it].first in chosen }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Escolha os apps")
            .setMultiChoiceItems(names, checked) { _, i, on ->
                if (on) chosen.add(apps[i].first) else chosen.remove(apps[i].first)
            }
            .setPositiveButton("Salvar") { _, _ ->
                prefs.edit().putStringSet("explore_apps", HashSet(chosen)).apply()
                Toast.makeText(
                    this,
                    "Salvo. Diga: explorar os apps selecionados. A Nova só lê e rola a tela, não clica em nada. Bancos, mensagens, e-mail e senhas ficam fora da lista.",
                    Toast.LENGTH_LONG
                ).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // ------------------------------------------------------------------
    // Vincular dois celulares (um controla o outro)
    // ------------------------------------------------------------------

    private fun showLinkDialog() {
        val role = prefs.getString("link_role", "").orEmpty()
        val code = prefs.getString("link_code", "").orEmpty()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }
        fun label(t: String) = TextView(this).apply {
            text = t
            textSize = 15f
            setPadding(0, dp(6), 0, dp(6))
        }
        lateinit var dialog: AlertDialog
        fun reopen() {
            dialog.dismiss()
            showLinkDialog()
        }
        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t
            setOnClickListener { onClick() }
        }

        when (role) {
            "host" -> {
                box.addView(label(
                    "Este celular pode ser controlado por outro com a Nova.\n\nCódigo secreto:\n\n$code\n\n" +
                        "No outro celular, abra Ajustes, Vincular celulares, Controlar outro celular, e digite esse código. " +
                        "Quem tiver o código controla este aparelho, então não mostre a ninguém. " +
                        "Ligações, mensagens, pagamentos e apagar coisas nunca são feitos de longe. " +
                        "Uma notificação fica sempre visível, com o botão Desvincular. " +
                        "Para abrir apps de longe, deixe ligada a bolha sobre outros apps."
                ))
                box.addView(button("Desvincular") {
                    prefs.edit().remove("link_role").remove("link_code").apply()
                    LinkService.stop(this)
                    Toast.makeText(this, "Desvinculado.", Toast.LENGTH_SHORT).show()
                    reopen()
                })
            }
            "controller" -> {
                box.addView(label("Este celular controla o outro. Código: $code"))
                val cmd = EditText(this).apply { hint = "Comando, ex.: abrir o YouTube" }
                val result = label("")
                fun run(type: String, text: String) {
                    result.text = "Enviando…"
                    Thread {
                        val r = try { NovaLink.send(prefs, type, text) } catch (e: Exception) { "Não consegui falar com o outro celular." }
                        runOnUiThread { result.text = r }
                    }.start()
                }
                box.addView(cmd)
                box.addView(button("Enviar comando") { run("cmd", cmd.text.toString()) })
                box.addView(button("Achar o outro celular (tocar alarme)") { run("ring", "") })
                box.addView(button("Parar o alarme") { run("stopring", "") })
                box.addView(button("Ver o texto da tela dele") { run("screen", "") })
                box.addView(button("Testar conexão") { run("ping", "") })
                box.addView(result)
                box.addView(label("Por voz: diga, por exemplo, no outro celular, abrir o YouTube."))
                box.addView(button("Desvincular") {
                    prefs.edit().remove("link_role").remove("link_code").apply()
                    Toast.makeText(this, "Desvinculado.", Toast.LENGTH_SHORT).show()
                    reopen()
                })
            }
            else -> {
                box.addView(label(
                    "Ligue dois celulares com a Nova para um controlar o outro. Funciona pela internet, sem chave. " +
                        "Escolha o papel deste celular:"
                ))
                box.addView(button("Este celular será controlado") {
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 5)
                    }
                    prefs.edit().putString("link_role", "host").putString("link_code", NovaLink.newCode()).apply()
                    LinkService.start(this)
                    reopen()
                })
                box.addView(button("Controlar outro celular") {
                    val input = EditText(this).apply { hint = "Código do outro celular" }
                    AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                        .setTitle("Digite o código")
                        .setView(input)
                        .setPositiveButton("Vincular") { _, _ ->
                            val c = input.text.toString()
                            if (!NovaLink.valid(c)) {
                                Toast.makeText(this, "Código inválido. São 20 letras e números.", Toast.LENGTH_LONG).show()
                            } else {
                                val clean = NovaLink.clean(c).chunked(5).joinToString("-")
                                prefs.edit().putString("link_role", "controller").putString("link_code", clean).apply()
                                showLinkDialog()
                            }
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                })
            }
        }

        dialog = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Vincular celulares")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("Fechar", null)
            .show()
    }

    // ------------------------------------------------------------------
    // Enviar foto para a Nova analisar
    // ------------------------------------------------------------------

    private val pickImageCode = 4711

    private fun pickPhoto() {
        try {
            val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(Intent.createChooser(i, "Escolha a foto"), pickImageCode)
        } catch (e: Exception) {
            say("Não consegui abrir a galeria.")
        }
    }

    private var spriteSlot: String? = null

    private fun pickSpriteImage(slot: String) {
        spriteSlot = slot
        try {
            val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(Intent.createChooser(i, "Escolha a imagem do sprite"), 7711)
        } catch (e: Exception) {
            Toast.makeText(this, "Não consegui abrir a galeria.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7712) {
            val uri = data?.data
            if (resultCode == RESULT_OK && uri != null) {
                Toast.makeText(this, "Copiando o modelo, aguarde...", Toast.LENGTH_LONG).show()
                Thread {
                    val r = NovaOnDevice.importModel(this, uri)
                    runOnUiThread { Toast.makeText(this, r, Toast.LENGTH_LONG).show() }
                }.start()
            }
            return
        }
        if (requestCode == 7711) {
            val slot = spriteSlot
            val uri = data?.data
            if (resultCode == RESULT_OK && slot != null && uri != null) {
                val bmp = try { loadBitmap(uri) } catch (e: Throwable) { null }
                if (bmp == null) {
                    Toast.makeText(this, "Não consegui abrir essa imagem.", Toast.LENGTH_LONG).show()
                } else {
                    val side = Math.min(160, Math.max(bmp.width, bmp.height))
                    val sc = side.toFloat() / Math.max(bmp.width, bmp.height)
                    val w = Math.max(1, (bmp.width * sc).toInt()); val h = Math.max(1, (bmp.height * sc).toInt())
                    NovaSprites.saveCustom(slot, Bitmap.createScaledBitmap(bmp, w, h, true))
                    Toast.makeText(this, "Imagem salva neste desenho. Toque em Usar meus sprites.", Toast.LENGTH_LONG).show()
                }
            }
            return
        }
        if (requestCode == pickImageCode && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null) analyzePhoto(uri) else say("Não recebi a foto.")
        }
    }

    private fun analyzePhoto(uri: Uri) {
        setState(OrbView.State.THINKING)
        statusView.text = "Olhando a foto…"
        addLog("Você", "[enviou uma foto]")
        Thread {
            val res = try {
                val bmp = loadBitmap(uri)
                if (bmp == null) ScreenResult("Não consegui abrir essa foto.", null)
                else AssistantCore(prefs).analyzeImage(bmp)
            } catch (e: Throwable) {
                ScreenResult("Não consegui analisar a foto agora.", null)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                say(res.text)
                res.query?.let { openSearch(it) }
            }
        }.start()
    }

    /** Abre a foto reduzida (para não gastar memória) e já girada do jeito certo. */
    private fun loadBitmap(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val degrees = try {
            contentResolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) {
            0f
        }
        if (degrees == 0f) return bmp
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees) }, true)
    }

    private fun openSearch(q: String) {
        try {
            startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
            } catch (e2: Exception) {
                // sem navegador: só a fala
            }
        }
    }

    private fun say(text: String) {
        recognizer?.cancel()
        addLog("Nova", text)
        setState(OrbView.State.SPEAKING)
        speaker.speak(text) {
            handler.post {
                if (state == OrbView.State.SPEAKING) {
                    setState(OrbView.State.IDLE)
                    if (continuous && resumed) {
                        handler.postDelayed({
                            if (continuous && resumed && state == OrbView.State.IDLE) startListening()
                        }, 400)
                    }
                }
            }
        }
    }
}
