package io.nekohasekai.sfa.compose.screen.tools

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.nekohasekai.sfa.Application
import org.json.JSONObject
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore

/**
 * WARP credentials and the sing-box profile are encrypted at rest.
 * The profile is decrypted only in memory immediately before libbox starts.
 */
object WarpAccountStore {
    const val PROFILE_PATH = "warp-secure://account"
    const val ENDPOINT_SCHEMA_VERSION = 5
    const val CANONICAL_ENDPOINT = "8.39.204.7"
    const val CANONICAL_PORT = 7152

    private const val PREFS = "warp_secure_store"
    private const val PAYLOAD = "encrypted_payload"
    private const val KEY_ALIAS = "vantis_warp_store_aes_gcm_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12

    fun hasAccount(): Boolean =
        Application.application.getSharedPreferences(PREFS, 0).contains(PAYLOAD)

    @Synchronized
    fun save(payload: JSONObject) {
        val encrypted = encrypt(payload.toString().toByteArray(Charsets.UTF_8))
        val stored = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(
            Application.application.getSharedPreferences(PREFS, 0)
                .edit()
                .putString(PAYLOAD, stored)
                .commit(),
        )
    }

    /**
     * Builds a WG Tunnel-compatible text export from the existing encrypted WARP account.
     * The private key is returned only to the caller and is never logged or persisted here.
     */
    @Synchronized
    fun buildWireGuardExportConfig(): String {
        val payload = loadPayload()
        val privateKey = payload.getString("private_key")
        val profile = JSONObject(payload.getString("profile"))
        val wireGuard = profile.getJSONArray("endpoints").getJSONObject(0)

        require(wireGuard.optString("type") == "wireguard") { "WARP WireGuard profile unavailable" }
        require(wireGuard.getString("private_key") == privateKey) { "WARP key mismatch" }

        val addressesJson = wireGuard.getJSONArray("address")
        val addresses = (0 until addressesJson.length())
            .map { addressesJson.getString(it).trim() }
            .filter { it.isNotEmpty() }
        require(addresses.isNotEmpty()) { "WARP addresses unavailable" }

        val dnsJson = profile.getJSONObject("dns").getJSONArray("servers")
        val dnsServers = (0 until dnsJson.length())
            .mapNotNull { dnsJson.getJSONObject(it).optString("server").trim().takeIf(String::isNotEmpty) }
            .distinct()
        require(dnsServers.isNotEmpty()) { "WARP DNS unavailable" }

        val peer = wireGuard.getJSONArray("peers").getJSONObject(0)
        val publicKey = peer.getString("public_key")
        val endpointHost = peer.getString("address")
        val endpointPort = peer.getInt("port")
        require(publicKey.isNotBlank() && endpointHost.isNotBlank() && endpointPort in 1..65535) {
            "WARP peer unavailable"
        }
        val formattedEndpoint = if (endpointHost.contains(':') && !endpointHost.startsWith("[")) {
            "[$endpointHost]:$endpointPort"
        } else {
            "$endpointHost:$endpointPort"
        }
        val mtu = wireGuard.optInt("mtu", 1280)
        require(mtu in 576..9000) { "WARP MTU invalid" }

        // WG Tunnel's published config parser does not expose Cloudflare's reserved/client_id bytes.
        return buildString {
            appendLine("[Interface]")
            appendLine("PrivateKey = $privateKey")
            appendLine("Address = ${addresses.joinToString(", ")}")
            appendLine("DNS = ${dnsServers.joinToString(", ")}")
            appendLine("MTU = $mtu")
            appendLine("Jc = 4")
            appendLine("Jmin = 40")
            appendLine("Jmax = 70")
            appendLine("S1 = 0")
            appendLine("S2 = 0")
            appendLine("H1 = 1")
            appendLine("H2 = 2")
            appendLine("H3 = 3")
            appendLine("H4 = 4")
            appendLine()
            appendLine("[Peer]")
            appendLine("PublicKey = $publicKey")
            appendLine("Endpoint = $formattedEndpoint")
            appendLine("AllowedIPs = 0.0.0.0/0, ::/0")
        }.trimEnd()
    }

    @Synchronized
    fun loadProfileConfig(): String {
        ensureCanonicalEndpoint()
        return loadPayload().getString("profile")
    }

    /**
     * Migrate legacy account payloads when the profile is actually consumed by libbox,
     * not only when the settings screen happens to open. Schema v5 deliberately replaces the previous canonical endpoint and port
     * for existing accounts.
     */
    @Synchronized
    private fun ensureCanonicalEndpoint() {
        if (!hasAccount()) return
        val payload = loadPayload()
        if (payload.optInt("endpoint_schema_version", 0) < ENDPOINT_SCHEMA_VERSION) {
            updateProfileEndpoint(CANONICAL_ENDPOINT, CANONICAL_PORT)
        }
    }

    /** Load the saved endpoint, migrating older payloads from the profile itself. */
    @Synchronized
    fun loadEndpoint(defaultAddress: String, defaultPort: Int): Pair<String, Int> {
        if (!hasAccount()) return defaultAddress to defaultPort
        ensureCanonicalEndpoint()
        val payload = loadPayload()
        val savedAddress = payload.optString("endpoint")
        val savedPort = payload.optInt("endpoint_port", 0)
        if (savedAddress.isNotBlank() && savedPort in 1..65535) {
            return savedAddress to savedPort
        }
        val peer = runCatching {
            JSONObject(payload.getString("profile"))
                .getJSONArray("endpoints")
                .getJSONObject(0)
                .getJSONArray("peers")
                .getJSONObject(0)
        }.getOrNull()
        val profileAddress = peer?.optString("address").orEmpty()
        val profilePort = peer?.optInt("port", 0) ?: 0
        return if (profileAddress.isNotBlank() && profilePort in 1..65535) {
            profileAddress to profilePort
        } else {
            defaultAddress to defaultPort
        }
    }

    @Synchronized
    fun updateProfileEndpoint(endpoint: String, port: Int) {
        require(endpoint.isNotBlank() && port in 1..65535)
        val payload = loadPayload()
        val profile = JSONObject(payload.getString("profile"))
        val endpoints = profile.getJSONArray("endpoints")
        val peers = endpoints.getJSONObject(0).getJSONArray("peers")
        require(peers.length() > 0) { "WARP peer missing" }
        peers.getJSONObject(0)
            .put("address", endpoint)
            .put("port", port)
        payload.put("endpoint", endpoint)
            .put("endpoint_port", port)
            .put("endpoint_schema_version", ENDPOINT_SCHEMA_VERSION)
            .put("profile", profile.toString(2))
        save(payload)
    }

    @Synchronized
    private fun loadPayload(): JSONObject {
        try {
            val stored = Application.application.getSharedPreferences(PREFS, 0)
                .getString(PAYLOAD, null) ?: error("missing")
            val decoded = Base64.decode(stored, Base64.NO_WRAP)
            val plain = decrypt(decoded)
            return JSONObject(String(plain, Charsets.UTF_8))
        } catch (_: Exception) {
            throw IllegalStateException("WARP profile is unavailable")
        }
    }

    @Synchronized
    fun clear() {
        Application.application.getSharedPreferences(PREFS, 0).edit().remove(PAYLOAD).commit()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plain)
        return cipher.iv + encrypted
    }

    private fun decrypt(stored: ByteArray): ByteArray {
        require(stored.size > IV_LENGTH)
        val iv = stored.copyOfRange(0, IV_LENGTH)
        val ciphertext = stored.copyOfRange(IV_LENGTH, stored.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
