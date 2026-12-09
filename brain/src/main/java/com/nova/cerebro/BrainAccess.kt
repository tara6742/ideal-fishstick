package com.nova.cerebro

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * LÊ e ROLA a tela dos apps que você escolheu. Não digita e ignora senhas e campos de digitação.
 * Só no modo "vídeos" ele toca em coisas, e apenas dentro do YouTube: no vídeo escolhido, em "mais" e em "transcrição".
 */
class BrainAccess : AccessibilityService() {

    companion object {
        @Volatile
        var instance: BrainAccess? = null
    }

    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun walk(node: AccessibilityNodeInfo?, depth: Int = 0, visit: (AccessibilityNodeInfo) -> Unit) {
        if (node == null || depth > 40) return
        visit(node)
        for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1, visit)
    }

    fun frontPackage(): String? = rootInActiveWindow?.packageName?.toString()

    fun visibleLines(): List<String> {
        val root = rootInActiveWindow ?: return emptyList()
        val parts = LinkedHashSet<String>()
        walk(root) { node ->
            if (node.isVisibleToUser && !node.isPassword && !node.isEditable) {
                val s = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
                if (s.isNotEmpty() && parts.size < 400) parts.add(s)
            }
        }
        return parts.toList()
    }

    private val YT = "com.google.android.youtube"

    /** Descrições dos vídeos que aparecem na lista de resultados do YouTube (sem anúncios, shorts e listas). */
    fun videoResults(): List<String> {
        val root = rootInActiveWindow ?: return emptyList()
        if (root.packageName?.toString() != YT) return emptyList()
        val out = LinkedHashSet<String>()
        walk(root) { n ->
            if (n.isVisibleToUser && !n.isPassword && !n.isEditable) {
                val d = n.contentDescription?.toString()?.trim().orEmpty()
                val l = d.lowercase()
                val video = l.contains("play video") || l.contains("reproduzir vídeo") || l.contains("reproduzir video")
                val bad = l.contains("short") || l.contains("anúncio") || l.contains("anuncio") || l.contains("sponsored") ||
                    l.contains("patrocinado") || l.contains("playlist") || l.contains("mix")
                if (d.length > 25 && video && !bad) out.add(d)
            }
        }
        return out.toList()
    }

    private fun clickNode(n: AccessibilityNodeInfo): Boolean {
        var x: AccessibilityNodeInfo? = n
        for (i in 0 until 7) {
            if (x == null) return false
            if (x.isClickable) return x.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            x = x.parent
        }
        return false
    }

    /** Toca no vídeo da lista cuja descrição é exatamente esta. Só no YouTube. */
    fun clickDescription(desc: String): Boolean {
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != YT) return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { n ->
            if (target == null && n.isVisibleToUser && !n.isPassword && !n.isEditable && n.contentDescription?.toString()?.trim() == desc) target = n
        }
        return target?.let { clickNode(it) } ?: false
    }

    /** Toca num botão curto do YouTube (ex.: "mais", "mostrar transcrição"). Textos longos (comentários) são ignorados. */
    fun clickYoutube(match: (String) -> Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != YT) return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { n ->
            if (target == null && n.isVisibleToUser && !n.isPassword && !n.isEditable) {
                val s = (n.text ?: n.contentDescription)?.toString()?.trim()?.lowercase().orEmpty()
                if (s.isNotEmpty() && s.length <= 40 && match(s)) target = n
            }
        }
        return target?.let { clickNode(it) } ?: false
    }

    fun home() { performGlobalAction(GLOBAL_ACTION_HOME) }

    /** Captura de tela (Android 11 ou mais novo). Devolve null se não conseguir. */
    fun screenshot(callback: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT < 30) { callback(null); return }
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val bmp = try {
                        val hw = screenshot.hardwareBuffer
                        val b = Bitmap.wrapHardwareBuffer(hw, screenshot.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                        hw.close()
                        b
                    } catch (e: Exception) { null }
                    callback(bmp)
                }
                override fun onFailure(errorCode: Int) { callback(null) }
            })
        } catch (e: Exception) { callback(null) }
    }

    fun scrollDown(): Boolean {
        val root = rootInActiveWindow ?: return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { node -> if (target == null && node.isScrollable && node.isVisibleToUser) target = node }
        return target?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) ?: false
    }
}
