package com.nova.assistente

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Roda um mini app (HTML) criado pela Nova. O app enxerga o objeto NovaBT:
 *   NovaBT.paired()       -> JSON com os nomes dos aparelhos pareados
 *   NovaBT.connected()    -> JSON com os aparelhos de áudio conectados agora
 *   NovaBT.refresh()      -> atualiza a lista e chama window.onNovaBluetooth()
 *   NovaBT.media("play" | "pause" | "next" | "prev")
 *   NovaBT.hasPermission()
 */
class MiniAppActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var bt: BluetoothHelper
    private var cached = "[]"

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bt = BluetoothHelper(this)

        val html = MiniApps.read(this, intent.getStringExtra("name").orEmpty())
        if (html == null) {
            finish()
            return
        }

        if (Build.VERSION.SDK_INT >= 31 && !bt.hasPermission()) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 20)
        }

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(Bridge(), "NovaBT")
        setContentView(web)
        web.loadDataWithBaseURL("https://nova.local/", html, "text/html", "utf-8", null)
        refreshBluetooth()
    }

    private fun refreshBluetooth() {
        bt.connected { list ->
            cached = BluetoothHelper.toJson(list)
            web.evaluateJavascript("window.onNovaBluetooth && window.onNovaBluetooth()", null)
        }
    }

    inner class Bridge {
        @JavascriptInterface
        fun paired(): String = BluetoothHelper.toJson(bt.paired())

        @JavascriptInterface
        fun connected(): String = cached

        @JavascriptInterface
        fun hasPermission(): Boolean = bt.hasPermission()

        @JavascriptInterface
        fun refresh() {
            runOnUiThread { refreshBluetooth() }
        }

        @JavascriptInterface
        fun media(action: String): Boolean = bt.media(action)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (::web.isInitialized) refreshBluetooth()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
