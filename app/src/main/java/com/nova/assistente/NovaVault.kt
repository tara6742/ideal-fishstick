package com.nova.assistente

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda segredos (chave da API, token da casa, chave da impressora) criptografados com uma chave do cofre do Android,
 * que não sai do aparelho. Valores antigos em texto simples são convertidos na primeira leitura.
 */
object NovaVault {
    private const val ALIAS = "nova_vault_v1"
    private const val PREFIX = "enc:"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return g.generateKey()
    }

    private fun enc(s: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        return PREFIX + Base64.encodeToString(c.iv + c.doFinal(s.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    private fun dec(s: String): String {
        val b = Base64.decode(s.removePrefix(PREFIX), Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b.copyOfRange(0, 12)))
        return String(c.doFinal(b, 12, b.size - 12), Charsets.UTF_8)
    }

    fun get(p: SharedPreferences, name: String): String {
        val v = p.getString(name, null) ?: return ""
        if (v.isEmpty()) return ""
        if (!v.startsWith(PREFIX)) {
            try { p.edit().putString(name, enc(v)).apply() } catch (e: Throwable) { }
            return v
        }
        return try { dec(v) } catch (e: Throwable) { "" }
    }

    fun put(p: SharedPreferences, name: String, value: String) {
        val v = value.trim()
        val out = if (v.isEmpty()) "" else try { enc(v) } catch (e: Throwable) { v }
        p.edit().putString(name, out).apply()
    }
}
