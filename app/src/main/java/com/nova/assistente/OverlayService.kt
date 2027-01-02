package com.nova.assistente

import android.Manifest
import android.app.Notification
import android.app.SearchManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.net.Uri
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.text.InputType
import android.widget.TextView

/**
 * Bolha flutuante da Nova: fica sobre os outros apps. Toque para falar, arraste para mover,
 * segure para fechar. Precisa da permissão "Exibir sobre outros apps".
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "com.nova.assistente.STOP_BUBBLE"
        const val ACTION_HOTWORD = "com.nova.assistente.HOTWORD"
        private const val CHANNEL = "nova_bubble"
        private const val NOTIF_ID = 77

        private val SCREEN_Q = Regex(
            "\\b(o que e (isso|isto|aquilo)|que e isso|que (coisa|objeto|animal|planta|fruta|comida|lugar|bicho|flor) e (essa|esse|isso|isto|aquele|aquela)|" +
                "o que (tem|aparece|ha) aqui|me explic\\w+ isso|explique isso|identifique isso|pesquis\\w+ isso|o que significa isso|o que e essa (coisa|imagem|foto)|o que e esse (objeto|bicho))\\b"
        )

        private val WATCH_OFF = Regex(
            "\\b(para|pare|parar|chega|encerr\\w+|desativ\\w+)\\b.*\\b(observ\\w+|acompanh\\w+|monitor\\w+)\\b"
        )
        private val WATCH_ON = Regex(
            "\\b(observ\\w+|acompanh\\w+|monitor\\w+)\\b.*\\b(tela)\\b|\\btela em tempo real\\b"
        )
        private val READ_Q = Regex(
            "\\b(le|leia|ler)\\b.*\\b(tela|aqui)\\b|\\bo que (esta|ta) escrito\\b|\\btexto da tela\\b"
        )

        private const val WATCH_EVERY_MS = 6000L
        private const val WATCH_MAX_MS = 5 * 60 * 1000L

        @Volatile
        var running = false

        fun start(ctx: Context) {
            val i = Intent(ctx, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, OverlayService::class.java))
        }
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var wm: WindowManager
    private lateinit var core: AssistantCore
    private lateinit var commands: CommandProcessor
    private lateinit var speaker: Speaker
    private var root: LinearLayout? = null
    private lateinit var orb: OrbView
    private lateinit var label: TextView
    private var typing: View? = null
    private lateinit var lp: WindowManager.LayoutParams
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var alive = true
    private var hotword: NovaHotword? = null
    private val main = Handler(Looper.getMainLooper())
    private val hideLabel = Runnable {
        if (!listening) {
            label.visibility = View.GONE
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        NovaOnDevice.init(this)
        NovaTopics.init(this)
        if (NovaStudioLink.enabled(this)) NovaStudioLink.start(this)
        super.onCreate()
        prefs = getSharedPreferences("nova", MODE_PRIVATE)
        NovaKb.init(this)
        core = AssistantCore(prefs)
        commands = CommandProcessor(this)
        commands.onAsync = { msg -> main.post { if (alive) say(msg) } }
        commands.onCode = { main.post { if (alive) say("Para programar, abra o aplicativo da Nova.") } }
        speaker = Speaker(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_HOTWORD && running) {
            updateHotword()
            return START_NOT_STICKY
        }
        if (!startAsForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (root == null) addBubble()
        running = true
        updateHotword()
        return START_NOT_STICKY
    }

    private fun startAsForeground(): Boolean {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Bolha da Nova", NotificationManager.IMPORTANCE_LOW))
        }
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openPi = PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val name = (prefs.getString("assistant_name", "Nova") ?: "Nova").ifBlank { "Nova" }
        val action = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), "Fechar", stopPi
        ).build()
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("$name está ativa")
            .setContentText("Toque na bolha para falar. Toque aqui para abrir o app.")
            .setContentIntent(openPi)
            .addAction(action)
            .setOngoing(true)
            .build()
        return try {
            if (Build.VERSION.SDK_INT >= 30) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, n)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // ------------------------------------------------------------------
    // Bolha
    // ------------------------------------------------------------------

    private fun addBubble() {
        val d = resources.displayMetrics.density
        val size = (64 * d).toInt()

        orb = OrbView(this)
        label = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            maxWidth = (240 * d).toInt()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6102030"))
                cornerRadius = 16 * d
            }
            visibility = View.GONE
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(label, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() })
            addView(orb, LinearLayout.LayoutParams(size, size))
            addView(TextView(this@OverlayService).apply {
                text = "⌨"
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#E6102030"))
                    cornerRadius = 16 * d
                }
                setOnClickListener { showTyping() }
            }, LinearLayout.LayoutParams((40 * d).toInt(), (32 * d).toInt()).apply { topMargin = (6 * d).toInt() })
        }

        lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("bubble_x", (16 * d).toInt())
            y = prefs.getInt("bubble_y", (200 * d).toInt())
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        var downTime = 0L
        box.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    downTime = e.eventTime
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (Math.abs(dx) > 10 * d || Math.abs(dy) > 10 * d) moved = true
                    if (moved) {
                        lp.x = (startX + dx).toInt()
                        lp.y = (startY + dy).toInt()
                        try { wm.updateViewLayout(box, lp) } catch (ex: Exception) { }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        prefs.edit().putInt("bubble_x", lp.x).putInt("bubble_y", lp.y).apply()
                    } else if (e.eventTime - downTime > 800) {
                        stopSelf()
                    } else {
                        onTap()
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(box, lp)
            root = box
        } catch (e: Exception) {
            stopSelf()
        }
    }

    /** Barra para digitar comandos por cima de qualquer app. */
    private fun showTyping() {
        if (typing != null) { hideTyping(); return }
        val d = resources.displayMetrics.density
        val input = EditText(this).apply {
            hint = "Digite um comando ou pergunta…"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#99FFFFFF"))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
            setSingleLine()
        }
        fun send() {
            val t = input.text.toString().trim()
            if (t.isEmpty()) return
            hideTyping()
            speaker.stop()
            process(t)
            hideLater()
        }
        input.setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_SEND) { send(); true } else false }
        val btn = Button(this).apply { text = "Enviar"; setOnClickListener { send() } }
        val close = Button(this).apply { text = "X"; setOnClickListener { hideTyping() } }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * d).toInt(), (8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt())
            background = GradientDrawable().apply { setColor(Color.parseColor("#F0102030")) }
            addView(input, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(btn)
            addView(close)
        }
        val tlp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            0,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        }
        try {
            wm.addView(bar, tlp)
            typing = bar
            input.requestFocus()
            main.postDelayed({
                try { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT) } catch (e: Exception) { }
            }, 250)
        } catch (e: Exception) {
            typing = null
            show("Não consegui abrir a barra de digitar.")
            hideLater()
        }
    }

    private fun hideTyping() {
        typing?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        typing = null
    }

    private fun onTap() {
        if (listening) {
            recognizer?.stopListening()
            return
        }
        speaker.stop()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            show("Abra a Nova e conceda o microfone.")
            hideLater()
            return
        }
        startListening()
    }

    /** Liga ou desliga o "Ei Nova" conforme a opcao salva. */
    private fun updateHotword() {
        val want = prefs.getBoolean("hotword", false) &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!want) { hotword?.stop(); hotword = null; return }
        if (hotword == null) {
            hotword = NovaHotword(this, { alive && !listening && !talking }) { rest ->
                if (!alive) return@NovaHotword
                speaker.stop()
                if (rest.length >= 2) process(rest) else startListening()
            }
        }
        hotword?.start()
    }

    private fun startListening() {
        hotword?.interrupt()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            show("O reconhecimento de voz não está disponível.")
            hideLater()
            return
        }
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onError(error: Int) {
                listening = false
                orb.state = OrbView.State.IDLE
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    show("Não ouvi. Toque e fale.")
                } else {
                    show("Não consegui ouvir agora.")
                }
                hideLater()
            }

            override fun onResults(results: Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (text.isEmpty()) {
                    orb.state = OrbView.State.IDLE
                    show("Não ouvi. Toque e fale.")
                    hideLater()
                } else {
                    process(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (t.isNotEmpty()) show(t)
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        listening = true
        orb.state = OrbView.State.LISTENING
        show("Ouvindo…")
        r.startListening(i)
    }

    private fun process(text: String) {
        show("Você: $text")
        orb.state = OrbView.State.THINKING

        if (NovaExplore.handle(this, prefs, text) { msg -> main.post { if (alive) say(msg) } }) return

        NovaLink.matchRemote(text)?.let { (type, cmd) ->
            Thread {
                val r = try { NovaLink.send(prefs, type, cmd) } catch (e: Exception) { "Não consegui falar com o outro celular." }
                main.post { if (alive) say(r) }
            }.start()
            return
        }

        val n = NovaBrain.norm(text)
        if (Regex("\\b(fechar|fecha|esconder|esconde|desativar|desativa|sumir|some)\\b.*\\bbolha\\b").containsMatchIn(n)) {
            say("Fechando a bolha.")
            main.postDelayed({ stopSelf() }, 2000)
            return
        }

        Regex("^(ligar|ativar|ative|liga|desligar|desativar|desative|desliga) (?:a )?(?:escuta|chamar por voz|chamada por voz|ei nova|palavra de ativacao)(?: por nova)?$").find(n)?.let {
            val on = !it.groupValues[1].startsWith("des")
            prefs.edit().putBoolean("hotword", on).apply()
            updateHotword()
            say(if (on) "Ligado. Diga: ei Nova, e o que quer. Isso usa o microfone e a bateria o tempo todo, e o reconhecedor de voz do Google pode enviar o áudio para a internet. Para desligar, diga: desligar ei Nova."
                else "Desligado. Só escuto quando você toca na bolha.")
            return
        }

        if (WATCH_OFF.containsMatchIn(n)) {
            if (watching) stopWatch("Parei de observar a tela.") else say("Eu não estava observando.")
            return
        }
        if (WATCH_ON.containsMatchIn(n)) {
            startWatch(n.contains("explic"))
            return
        }
        if (READ_Q.containsMatchIn(n)) {
            readScreen()
            return
        }
        if (SCREEN_Q.containsMatchIn(n)) {
            askScreen()
            return
        }

        val local = try {
            commands.handle(text)
        } catch (e: Exception) {
            "Tive um problema ao executar isso."
        }
        if (local == CommandProcessor.ASYNC) return
        if (local != null) {
            say(local)
            return
        }
        Thread {
            val reply = try {
                core.ask(text)
            } catch (e: Exception) {
                "Não consegui responder agora."
            }
            main.post { if (alive) say(reply) }
        }.start()
    }

    /** "O que é isso na tela?": olha a tela, descobre e, se precisar, pesquisa na internet. */
    private fun askScreen() {
        show("Olhando a tela…")
        orb.state = OrbView.State.THINKING
        Thread {
            val res = try {
                core.askScreen { visible ->
                    main.post { root?.visibility = if (visible) View.VISIBLE else View.INVISIBLE }
                }
            } catch (e: Exception) {
                ScreenResult("Não consegui olhar a tela agora.", null)
            }
            main.post {
                if (alive) {
                    say(res.text)
                    res.query?.let { openSearch(it) }
                }
            }
        }.start()
    }

    /** "Leia a tela": lê em voz alta o texto que aparece. */
    private fun readScreen() {
        show("Lendo a tela…")
        orb.state = OrbView.State.THINKING
        Thread {
            val text = try {
                core.readScreenText { visible ->
                    main.post { root?.visibility = if (visible) View.VISIBLE else View.INVISIBLE }
                }
            } catch (e: Exception) {
                "Não consegui ler a tela agora."
            }
            main.post { if (alive) say(text) }
        }.start()
    }

    // ------------------------------------------------------------------
    // Modo observar: olha a tela de tempos em tempos e avisa quando o assunto muda
    // ------------------------------------------------------------------

    private var watching = false
    private var watchExplain = false
    private var watchEnd = 0L
    private var lastSubject = ""
    private var pendingSubject = ""
    private var tickRunning = false
    private var talking = false

    private fun startWatch(explain: Boolean) {
        if (NovaAccessibilityService.instance == null) {
            say("Para observar a tela, ative o controle do celular da Nova, em Ajustes, Acessibilidade.")
            return
        }
        watching = true
        watchExplain = explain
        lastSubject = ""
        pendingSubject = ""
        watchEnd = System.currentTimeMillis() + WATCH_MAX_MS
        say("Certo, vou observar a tela por até cinco minutos e avisar quando mudar. Diga parar de observar quando quiser.")
        main.postDelayed({ watchTick() }, 8000)
    }

    private fun stopWatch(msg: String) {
        watching = false
        main.removeCallbacks(watchRunner)
        say(msg)
    }

    private val watchRunner = Runnable { watchTick() }

    private fun watchTick() {
        if (!alive || !watching) return
        if (System.currentTimeMillis() > watchEnd) {
            stopWatch("Parei de observar a tela para poupar bateria. Peça de novo se quiser.")
            return
        }
        if (listening || talking || tickRunning) {
            main.postDelayed(watchRunner, 2000)
            return
        }
        tickRunning = true
        Thread {
            val r = try { core.watchTick(watchExplain) } catch (e: Throwable) { null }
            main.post {
                tickRunning = false
                if (alive && watching) {
                    if (r == null) {
                        // nada reconhecido agora: segue observando
                    } else if (r.subject == lastSubject) {
                        pendingSubject = ""
                    } else if (r.subject == pendingSubject) {
                        lastSubject = r.subject
                        pendingSubject = ""
                        say(r.text)
                    } else {
                        pendingSubject = r.subject
                    }
                    main.postDelayed(watchRunner, WATCH_EVERY_MS)
                }
            }
        }.start()
    }

    private fun openSearch(q: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            try {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e2: Exception) {
                // sem navegador: só a fala
            }
        }
    }

    private fun say(text: String) {
        hotword?.interrupt()
        show(text)
        orb.state = OrbView.State.SPEAKING
        talking = true
        speaker.speak(text) {
            main.post {
                talking = false
                if (alive) {
                    orb.state = OrbView.State.IDLE
                    hideLater()
                }
            }
        }
    }

    private fun show(text: String) {
        main.removeCallbacks(hideLabel)
        label.text = text
        label.visibility = View.VISIBLE
    }

    private fun hideLater() {
        main.removeCallbacks(hideLabel)
        main.postDelayed(hideLabel, 6000)
    }

    override fun onDestroy() {
        alive = false
        watching = false
        running = false
        main.removeCallbacksAndMessages(null)
        try { recognizer?.destroy() } catch (e: Exception) { }
        hotword?.stop()
        try { speaker.shutdown() } catch (e: Exception) { }
        hideTyping()
        root?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        root = null
        super.onDestroy()
    }
}
