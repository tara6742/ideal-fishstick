package com.nova.cerebro

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Só LÊ e ROLA a tela dos apps que você escolheu. Não clica, não digita, ignora senhas e campos de digitação. */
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

    fun scrollDown(): Boolean {
        val root = rootInActiveWindow ?: return false
        var target: AccessibilityNodeInfo? = null
        walk(root) { node -> if (target == null && node.isScrollable && node.isVisibleToUser) target = node }
        return target?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) ?: false
    }
}
