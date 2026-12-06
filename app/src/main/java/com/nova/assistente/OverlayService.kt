package com.nova.assistente

import android.Manifest
import android.app.Notification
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
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Bolha flutuante da Nova: fica sobre os outros apps. Toque para falar, arraste para mover,
 * segure para fechar. Precisa da permissão "Exibir sobre outros apps".
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "com.nova.assistente.STOP_BUBBLE"
        private const val CHANNEL = "nova_bubble"
        private const val NOTIF_ID = 77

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
    private lateinit var lp: WindowManager.LayoutParams
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var alive = true
    private val main = Handler(Looper.getMainLooper())
    private val hideLabel = Runnable {
        if (!listening) {
            label.visibility = View.GONE
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("nova", MODE_PRIVATE)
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

    private fun startListening() {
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

        val n = NovaBrain.norm(text)
        if (Regex("\\b(fechar|fecha|esconder|esconde|desativar|desativa|sumir|some)\\b.*\\bbolha\\b").containsMatchIn(n)) {
            say("Fechando a bolha.")
            main.postDelayed({ stopSelf() }, 2000)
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

    private fun say(text: String) {
        show(text)
        orb.state = OrbView.State.SPEAKING
        speaker.speak(text) {
            main.post {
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
        running = false
        main.removeCallbacksAndMessages(null)
        try { recognizer?.destroy() } catch (e: Exception) { }
        try { speaker.shutdown() } catch (e: Exception) { }
        root?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        root = null
        super.onDestroy()
    }
}
