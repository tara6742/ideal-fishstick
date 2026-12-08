package com.nova.assistente

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.text.Normalizer

/**
 * É o que permite à Nova "mexer" no celular: voltar, ir ao início, abrir notificações,
 * clicar em botões pelo nome, rolar, digitar e ler a tela. Só age quando você pede por voz.
 */
class NovaAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: NovaAccessibilityService? = null

        fun norm(s: String): String =
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .trim()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun global(action: Int): Boolean = performGlobalAction(action)

    private fun walk(node: AccessibilityNodeInfo?, depth: Int = 0, visit: (AccessibilityNodeInfo) -> Unit) {
        if (node == null || depth > 60) return
        visit(node)
        for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1, visit)
    }

    /** Clica no elemento da tela cujo texto (ou descrição) bate com [query]. */
    fun clickByText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val q = norm(query)
        var exact: AccessibilityNodeInfo? = null
        var partial: AccessibilityNodeInfo? = null
        walk(root) { node ->
            if (node.isVisibleToUser) {
                val labels = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                    .map { norm(it) }
                if (labels.any { it == q }) {
                    if (exact == null) exact = node
                } else if (labels.any { it.contains(q) }) {
                    if (partial == null) partial = node
                }
            }
        }
        val target = exact ?: partial ?: return false
        return clickNodeOrParent(target)
    }

    private fun clickNodeOrParent(start: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = start
        var hops = 0
        while (cur != null && hops < 8) {
            if (cur.isClickable && cur.isEnabled) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            hops++
        }
        return false
    }

    /** Digita no campo de texto em foco (ou no primeiro campo editável visível). */
    fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        var found: AccessibilityNodeInfo? =
            root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }
        if (found == null) {
            walk(root) { if (found == null && it.isEditable && it.isVisibleToUser) found = it }
        }
        val field = found ?: return false
        val current = if (field.isShowingHintText) "" else field.text?.toString().orEmpty()
        val newText = if (current.isEmpty()) text else "$current $text"
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scroll(forward: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        var best: AccessibilityNodeInfo? = null
        walk(root) { if (best == null && it.isScrollable && it.isVisibleToUser) best = it }
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return best?.performAction(action) ?: false
    }

    /** Junta os textos visíveis na tela (ignora campos de senha). */
    fun readScreen(): String {
        val root = rootInActiveWindow ?: return ""
        val parts = LinkedHashSet<String>()
        walk(root) { node ->
            if (node.isVisibleToUser && !node.isPassword) {
                val s = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
                if (s.isNotEmpty()) parts.add(s)
            }
        }
        return parts.joinToString(". ").take(600)
    }

    /** Textos visíveis na tela, um por item (ignora campos de senha). */
    fun screenParts(): List<String> {
        val root = rootInActiveWindow ?: return emptyList()
        val parts = LinkedHashSet<String>()
        walk(root) { node ->
            if (node.isVisibleToUser && !node.isPassword) {
                val s = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
                if (s.isNotEmpty()) parts.add(s)
            }
        }
        return parts.take(40)
    }

    /** Pacote do app que está na frente agora. */
    fun frontPackage(): String? = rootInActiveWindow?.packageName?.toString()

    /** Todos os textos visíveis na tela (sem campos de senha nem campos de digitação), para a Nova estudar. */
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

    /** Rola a tela para baixo (só rola, não clica em nada). Devolve falso se não tem o que rolar. */
    fun scrollDown(): Boolean {
        val root = rootInActiveWindow ?: return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { node ->
            if (target == null && node.isScrollable && node.isVisibleToUser) target = node
        }
        return target?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) ?: false
    }

    private val SEARCHY = Regex("search|pesquis|busca|procur")

    private fun isSearchy(node: AccessibilityNodeInfo): Boolean {
        val s = listOfNotNull(
            node.viewIdResourceName, node.hintText?.toString(), node.contentDescription?.toString(), node.text?.toString()
        ).joinToString(" ").lowercase()
        return SEARCHY.containsMatchIn(s)
    }

    /** Campo de busca visível: um campo de texto com cara de busca, nunca de senha. */
    private fun findSearchField(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        var found: AccessibilityNodeInfo? = null
        walk(root) { n ->
            if (found == null && n.isEditable && n.isVisibleToUser && !n.isPassword && isSearchy(n)) found = n
        }
        return found
    }

    /** Toca no botão ou ícone de busca (só o de busca) para abrir o campo. */
    private fun clickSearchButton(): Boolean {
        val root = rootInActiveWindow ?: return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { n ->
            if (target == null && !n.isEditable && n.isVisibleToUser && isSearchy(n)) {
                var c: AccessibilityNodeInfo? = n
                var depth = 0
                while (c != null && !c.isClickable && depth < 4) { c = c.parent; depth++ }
                if (c != null && c.isClickable) target = c
            }
        }
        return target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    /**
     * Escreve [term] no campo de busca do app que está na frente e envia a busca. Só mexe em campo de busca,
     * nunca em senha. Devolve falso se não achou onde pesquisar.
     */
    fun searchInFrontApp(term: String): Boolean {
        var field = findSearchField()
        if (field == null) {
            if (!clickSearchButton()) return false
            Thread.sleep(1500)
            field = findSearchField()
            if (field == null) {
                // depois de abrir a busca, aceita o único campo de texto que apareceu (sem senha)
                val root = rootInActiveWindow ?: return false
                val fields = ArrayList<AccessibilityNodeInfo>()
                walk(root) { n -> if (n.isEditable && n.isVisibleToUser && !n.isPassword) fields.add(n) }
                field = if (fields.size == 1) fields[0] else null
            }
        }
        val f = field ?: return false
        f.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        f.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        val args = android.os.Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, term)
        if (!f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return false
        Thread.sleep(800)
        var sent = false
        if (Build.VERSION.SDK_INT >= 30) {
            sent = f.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        }
        if (!sent) sent = clickSearchButton()
        return sent
    }

    /** Tira uma captura da tela (Android 11 ou mais novo). Devolve null se não conseguir. */
    fun screenshot(callback: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT < 30) {
            callback(null)
            return
        }
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val bmp = try {
                        val hw = screenshot.hardwareBuffer
                        val b = Bitmap.wrapHardwareBuffer(hw, screenshot.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                        hw.close()
                        b
                    } catch (e: Exception) {
                        null
                    }
                    callback(bmp)
                }

                override fun onFailure(errorCode: Int) {
                    callback(null)
                }
            })
        } catch (e: Exception) {
            callback(null)
        }
    }
}
