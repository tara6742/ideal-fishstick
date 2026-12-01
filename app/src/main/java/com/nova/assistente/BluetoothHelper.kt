package com.nova.assistente

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import org.json.JSONArray

/**
 * Bluetooth e controle de mídia. O Android deixa o app LER os aparelhos pareados e conectados
 * e mandar play/pause/próxima, mas não deixa conectar ou desconectar fones sozinho.
 */
@SuppressLint("MissingPermission")
class BluetoothHelper(private val ctx: Context) {

    companion object {
        fun toJson(list: List<String>): String = JSONArray(list).toString()
    }

    private val main = Handler(Looper.getMainLooper())

    private val adapter: BluetoothAdapter?
        get() = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    fun isOn(): Boolean = adapter?.isEnabled == true

    fun paired(): List<String> {
        val a = adapter ?: return emptyList()
        if (!hasPermission()) return emptyList()
        return try {
            a.bondedDevices.map { it.name ?: it.address }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    /** Aparelhos de áudio conectados agora (fones, caixas, carro). Responde na thread principal. */
    fun connected(callback: (List<String>) -> Unit) {
        val a = adapter
        if (a == null || !a.isEnabled || !hasPermission()) {
            callback(emptyList())
            return
        }
        val found = LinkedHashSet<String>()
        var pending = 2
        var finished = false

        fun finish() {
            if (finished) return
            finished = true
            callback(found.toList())
        }

        fun one() {
            pending--
            if (pending <= 0) finish()
        }

        main.postDelayed({ finish() }, 2500)

        for (profile in intArrayOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            val ok = try {
                a.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                        try {
                            proxy.connectedDevices.forEach { found.add(it.name ?: it.address) }
                        } catch (e: SecurityException) {
                            // sem permissão: segue com o que já achou
                        }
                        a.closeProfileProxy(p, proxy)
                        one()
                    }

                    override fun onServiceDisconnected(p: Int) {}
                }, profile)
            } catch (e: SecurityException) {
                false
            }
            if (!ok) one()
        }
    }

    /** "play", "pause", "next" ou "prev": vale para o app de música que estiver tocando. */
    fun media(action: String): Boolean {
        val code = when (action) {
            "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> return false
        }
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        return true
    }
}
