package com.mplayer.pro.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec

/**
 * [SEC-APK 2D] Identidade criptográfica por instalação via AndroidKeyStore.
 * - Par EC P-256; chave PRIVADA nunca sai do Keystore (non-exportable).
 * - Publica exportada como PEM SPKI p/ enrollment no MaxxControl.
 * - Assina nonce do challenge (SHA256withECDSA).
 * - Compatível com API 21+ (XPLUS_V3 SDK 25 validado fisicamente).
 * Nunca logar material privado — apenas fingerprint curto.
 */
object DeviceIdentityKeystore {

    private const val TAG = "DeviceIdentity"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    // v2b: alias novo — a chave v2 foi gerada sem setDigests e o Keystore do SDK25
    // rejeita "SHA256withECDSA" nela (Incompatible digest). Em bancada DEV, trocar o
    // alias e o caminho de re-enroll com protecao de key replacement (item 15).
    private const val ALIAS = "maxx_device_identity_v2b"

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    /** Garante que o par existe; retorna true se pronto. */
    @Synchronized
    fun ensureKeyPair(): Boolean {
        return try {
            val ks = keyStore()
            if (ks.containsAlias(ALIAS)) return true
            val spec = KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256) // API 23+: exige digest explicito no SDK25
                .setRandomizedEncryptionRequired(false)
                .build()
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
            generator.initialize(spec)
            generator.generateKeyPair()
            Log.d(TAG, "✅ Keypair EC P-256 gerada no Keystore (alias=$ALIAS)")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Falha ao gerar keypair no Keystore", e)
            false
        }
    }

    /** Public key em PEM (SPKI). null se o par não existe. */
    fun publicKeyPem(): String? {
        return try {
            val cert = keyStore().getCertificate(ALIAS) ?: return null
            val der = cert.publicKey.encoded // X.509 SubjectPublicKeyInfo
            val b64 = Base64.encodeToString(der, Base64.NO_WRAP)
            val sb = StringBuilder("-----BEGIN PUBLIC KEY-----\n")
            b64.chunked(64).forEach { sb.append(it).append('\n') }
            sb.append("-----END PUBLIC KEY-----")
            sb.toString()
        } catch (e: Exception) {
            Log.e(TAG, "❌ Falha ao exportar public key", e)
            null
        }
    }

    /** Assina o nonce (hex) com a privada do Keystore. Retorna base64 ou null. */
    fun signNonce(nonceHex: String): String? {
        return try {
            val entry = keyStore().getEntry(ALIAS, null) as? KeyStore.PrivateKeyEntry ?: return null
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initSign(entry.privateKey)
            sig.update(hexToBytes(nonceHex))
            Base64.encodeToString(sig.sign(), Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Falha ao assinar challenge", e)
            null
        }
    }

    /** Fingerprint curto (sha256 do DER da publica, 16 hex) — seguro p/ log. */
    fun publicKeyFingerprint(): String? {
        return try {
            val cert = keyStore().getCertificate(ALIAS) ?: return null
            val der = cert.publicKey.encoded
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(der)
            digest.joinToString("") { "%02x".format(it) }.substring(0, 16)
        } catch (e: Exception) { null }
    }

    private fun hexToBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
