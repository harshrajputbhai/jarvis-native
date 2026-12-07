package com.jarvis.os2022

import android.content.Context
import android.util.Base64
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object FullOsKernel_CryptoVoiceGuard {
    private const val GUARD_PREF = "jarvis_2022_owner_voice_guard"

    private fun vaultDir(ctx: Context): File {
        val d = File(PowerOsEngine.localWorkspaceDir(ctx), "crypto_vault")
        if (!d.exists()) d.mkdirs()
        return d
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }

    fun vaultLock(ctx: Context, label: String, passphrase: String, plainText: String): String {
        val cleanLabel = label.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        if (cleanLabel.isEmpty() || passphrase.isEmpty() || plainText.isEmpty()) {
            return "Usage: vault lock <label> | <passphrase> | <secret_or_text>"
        }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val outFile = File(vaultDir(ctx), "$cleanLabel.gcm")
        val payload = listOf(
            Base64.encodeToString(salt, Base64.NO_WRAP),
            Base64.encodeToString(iv, Base64.NO_WRAP),
            Base64.encodeToString(encBytes, Base64.NO_WRAP)
        ).joinToString(":")
        outFile.writeText(payload, Charsets.UTF_8)
        FullOsKernelDenseCore.walAppend(ctx, "AES256_GCM_LOCK label=$cleanLabel")
        return "[AES-256-GCM Vault Locked] label=$cleanLabel -> ${outFile.absolutePath}"
    }

    fun vaultUnlock(ctx: Context, label: String, passphrase: String): String {
        val cleanLabel = label.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        val f = File(vaultDir(ctx), "$cleanLabel.gcm")
        if (!f.exists()) return "[AES-256-GCM Vault] Sealed entry '$cleanLabel' not found."
        val parts = runCatching { f.readText(Charsets.UTF_8).trim().split(":") }.getOrDefault(emptyList())
        if (parts.size != 3) return "[AES-256-GCM Vault] Corrupted payload format."
        return try {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val encBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(encBytes), Charsets.UTF_8)
            "[AES-256-GCM Decrypted:$cleanLabel] $plain"
        } catch (e: Exception) {
            FullOsKernelDenseCore.walAppend(ctx, "AES256_GCM_AUTH_FAIL label=$cleanLabel")
            "[AES-256-GCM Access Denied] Invalid passphrase or tampered ciphertext (${e.message})."
        }
    }

    fun vaultList(ctx: Context): String {
        val files = vaultDir(ctx).listFiles()?.filter { it.isFile && it.name.endsWith(".gcm") } ?: emptyList()
        if (files.isEmpty()) return "[AES-256-GCM Vault] Empty (use: vault lock <label> | <pass> | <text>)."
        return "[AES-256-GCM Vault Entries (${files.size})]\n" +
            files.sortedBy { it.name }.joinToString("\n") { "${it.name.removeSuffix(".gcm")} (${it.length()} B)" }
    }

    fun voiceGuardSetPhrase(ctx: Context, phrase: String): String {
        val p = phrase.trim()
        if (p.length < 3) return "Usage: voice set_phrase <owner_passphrase_min_3_chars>"
        val hash = FullOsKernel.sha256Hex("jarvis_owner_voice:$p")
        ctx.getSharedPreferences(GUARD_PREF, Context.MODE_PRIVATE).edit()
            .putString("phrase_hash", hash)
            .putString("guard_enabled", "1")
            .putString("unlocked_session", "1")
            .apply()
        return "[Owner Voice/Command Lock Armed] Passphrase hash registered & guard=ON."
    }

    fun voiceGuardToggle(ctx: Context, mode: String): String {
        val on = mode.trim().lowercase() in listOf("on", "1", "true", "arm", "lock")
        ctx.getSharedPreferences(GUARD_PREF, Context.MODE_PRIVATE).edit()
            .putString("guard_enabled", if (on) "1" else "0")
            .putString("unlocked_session", if (on) "0" else "1")
            .apply()
        return if (on) {
            "[Voice Guard LOCKED] Unauthorized touch/command blocked until 'voice verify <phrase>'."
        } else {
            "[Voice Guard UNLOCKED] Guard set to OFF."
        }
    }

    fun voiceGuardVerify(ctx: Context, phrase: String): String {
        val sp = ctx.getSharedPreferences(GUARD_PREF, Context.MODE_PRIVATE)
        val expected = sp.getString("phrase_hash", "") ?: ""
        if (expected.isEmpty()) return "[Voice Guard] No phrase set yet (use: voice set_phrase <phrase>)."
        val actual = FullOsKernel.sha256Hex("jarvis_owner_voice:${phrase.trim()}")
        return if (actual == expected) {
            sp.edit().putString("unlocked_session", "1").apply()
            "[Voice Guard VERIFIED — OWNER AUTHORIZED] Full access granted."
        } else {
            FullOsKernelDenseCore.walAppend(ctx, "VOICE_GUARD_UNAUTHORIZED_ATTEMPT")
            "[Voice Guard REJECTED!] Unauthorized voice/input attempt logged."
        }
    }

    fun isGuardBlocking(ctx: Context, lowCmd: String): Boolean {
        if (lowCmd.startsWith("voice ")) return false
        val sp = ctx.getSharedPreferences(GUARD_PREF, Context.MODE_PRIVATE)
        val enabled = sp.getString("guard_enabled", "0") == "1"
        val unlocked = sp.getString("unlocked_session", "1") == "1"
        return enabled && !unlocked
    }
}
