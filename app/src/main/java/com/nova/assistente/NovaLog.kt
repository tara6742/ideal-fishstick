package com.nova.assistente

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro de erros e eventos do app. Fica só no celular; o relatório é copiado por você, se quiser mandar. Nunca inclui chaves. */
object NovaLog {
    @Volatile private var dir: File? = null
    private val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR"))

    fun init(ctx: Context) {
        if (dir != null) return
        dir = ctx.applicationContext.filesDir
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                File(dir, "crash.txt").writeText(fmt.format(Date()) + " thread=" + t.name + "\n" + android.util.Log.getStackTraceString(e).take(6000))
            } catch (x: Throwable) { }
            old?.uncaughtException(t, e)
        }
    }

    @Synchronized
    fun log(tag: String, msg: String) {
        val d = dir ?: return
        try {
            val f = File(d, "nova.log")
            f.appendText(fmt.format(Date()) + " [" + tag + "] " + msg.take(300) + "\n")
            if (f.length() > 60_000) f.writeText(f.readText().takeLast(30_000))
        } catch (e: Throwable) { }
    }

    fun err(tag: String, e: Throwable) = log(tag, e.javaClass.simpleName + ": " + (e.message ?: ""))

    fun clear() { try { File(dir, "nova.log").delete(); File(dir, "crash.txt").delete() } catch (e: Throwable) { } }

    /** Texto do relatório de problemas. Sem chaves, sem tokens, sem o conteúdo das suas conversas. */
    fun report(ctx: Context): String {
        val sb = StringBuilder("RELATÓRIO NOVA\n")
        try {
            val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            sb.append("Versão: ${pi.versionName}\n")
        } catch (e: Throwable) { }
        sb.append("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}\n")
        val p = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)
        sb.append("Acessibilidade: ${if (NovaAccessibilityService.instance != null) "ligada" else "desligada"}\n")
        sb.append("Chave da Claude: ${if (NovaVault.get(p, "api_key").isNotEmpty()) "sim" else "não"}; IA gratuita: ${p.getBoolean("free_ai", false)}; IA no celular: ${NovaOnDevice.sizeMb(ctx)} MB\n")
        sb.append("Cérebro instalado: ${NovaBrainLink.installed()}; ponte do Studio: ${NovaStudioLink.enabled(ctx)}\n")
        val crash = File(ctx.filesDir, "crash.txt")
        if (crash.exists()) sb.append("\nÚLTIMO TRAVAMENTO:\n").append(crash.readText().take(3500)).append("\n")
        val log = File(ctx.filesDir, "nova.log")
        if (log.exists()) sb.append("\nÚLTIMOS EVENTOS:\n").append(log.readText().takeLast(3500))
        return sb.toString()
    }
}
