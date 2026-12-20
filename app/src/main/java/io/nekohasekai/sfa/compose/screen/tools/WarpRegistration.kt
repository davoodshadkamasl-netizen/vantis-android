package io.nekohasekai.sfa.compose.screen.tools

import android.os.Build
import android.util.Base64
import io.nekohasekai.libbox.checkConfig
import io.nekohasekai.sfa.database.Profile
import io.nekohasekai.sfa.database.ProfileManager
import io.nekohasekai.sfa.database.TypedProfile
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.security.KeyPairGenerator
import java.time.Instant
import org.conscrypt.Conscrypt

internal object WarpRegistration {
    private const val REGISTRATION_URL = "https://api.cloudflareclient.com/v0a5641/reg"
    private const val DEFAULT_ENDPOINT = "162.159.192.1"
    private const val DEFAULT_PORT = 2408
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000

    suspend fun createAccount(
        endpointInput: String,
        portInput: String,
        forceNew: Boolean = false,
    ): Long {
        val endpoint = endpointInput.trim()
        val port = portInput.toIntOrNull()
        require(isNumericIp(endpoint)) { "فقط IP" }
        require(port != null && port in 1..65535) { "invalid port" }

        if (forceNew) {
            ProfileManager.list()
                .filter { it.typed.path == WarpAccountStore.PROFILE_PATH }
                .forEach { ProfileManager.delete(it) }
            WarpAccountStore.clear()
        }

        if (!WarpAccountStore.hasAccount()) {
            val keyPair = KeyPairGenerator.getInstance("X25519", Conscrypt.newProvider()).generateKeyPair()
            val privateKeyBytes = keyPair.private.encoded.takeLast(32).toByteArray()
            val publicKeyBytes = keyPair.public.encoded.takeLast(32).toByteArray()
            require(privateKeyBytes.size == 32 && publicKeyBytes.size == 32) { "key generation failed" }

            val privateKey = Base64.encodeToString(privateKeyBytes, Base64.NO_WRAP)
            val publicKey = Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP)
            val registration = register(publicKey)
            val profile = buildProfile(registration, privateKey, endpoint, port)
            checkConfig(profile)

            WarpAccountStore.save(
                JSONObject()
                    .put("device_id", registration.getString("id"))
                    .put("account_id", registration.getJSONObject("account").getString("id"))
                    .put("token", registration.getString("token"))
                    .put("client_id", registration.getJSONObject("config").getString("client_id"))
                    .put("registration_enabled", if (registration.has("enabled")) registration.getBoolean("enabled") else JSONObject.NULL)
                    .put("registration_warp_enabled", if (registration.has("warp_enabled")) registration.getBoolean("warp_enabled") else JSONObject.NULL)
                    .put("private_key", privateKey)
                    .put("public_key", publicKey)
                    .put("profile", profile),
            )
        } else {
            // Always apply the current UI endpoint to the encrypted profile, including profiles
            // created by older builds that still contain a hostname.
            WarpAccountStore.updateProfileEndpoint(endpoint, port)
        }

        val profileConfig = WarpAccountStore.loadProfileConfig()
        checkConfig(profileConfig)
        val typed = TypedProfile().apply {
            type = TypedProfile.Type.Local
            path = WarpAccountStore.PROFILE_PATH
        }
        val profile = Profile(
            name = "Cloudflare WARP",
            typed = typed,
            userOrder = ProfileManager.nextOrder(),
        )
        ProfileManager.create(profile, andSelect = true)
        return profile.id
    }

    internal fun isNumericIp(value: String): Boolean {
        if (value.isEmpty() || value.any { it.isWhitespace() }) return false
        val ipv4 = value.split('.')
        if (ipv4.size == 4 && ipv4.all { part ->
                part.isNotEmpty() && part.length <= 3 && part.all(Char::isDigit) &&
                    (part.length == 1 || part[0] != '0') && part.toIntOrNull()?.let { it in 0..255 } == true
            }
        ) return true
        if (':' !in value || value.any { !(it.isDigit() || it.lowercaseChar() in 'a'..'f' || it == ':' || it == '.') }) {
            return false
        }
        return runCatching { InetAddress.getByName(value).address.size == 16 }.getOrDefault(false)
    }

    private fun register(publicKey: String): JSONObject {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(REGISTRATION_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "Android")
                setRequestProperty("CF-Client-Version", "a-6.38.9-5641")
            }

            val request = JSONObject()
                .put("key", publicKey)
                .put("key_type", "curve25519")
                .put("tunnel_type", "wireguard")
                .put("locale", "en_US")
                .put("model", Build.MODEL.orEmpty())
                .put("os_version", "Android " + Build.VERSION.RELEASE.orEmpty())
                .put("type", "Android")
                .put("tos", Instant.now().toString())
                .put("serial_number", "")
                .put("fcm_token", "")
                .put("install_id", "")

            connection.outputStream.use { output ->
                output.write(request.toString().toByteArray(Charsets.UTF_8))
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("registration rejected")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(body).also(::validateRegistration)
        } catch (_: Exception) {
            throw IllegalStateException("WARP account creation failed")
        } finally {
            connection?.disconnect()
        }
    }

    private fun validateRegistration(response: JSONObject) {
        val config = response.getJSONObject("config")
        val account = response.getJSONObject("account")
        require(response.getString("id").isNotBlank())
        require(response.getString("token").isNotBlank())
        require(account.getString("id").isNotBlank())
        require(config.getString("client_id").isNotBlank())
        val clientId = Base64.decode(config.getString("client_id"), Base64.DEFAULT)
        require(clientId.size >= 3)
        if (response.has("enabled")) require(response.getBoolean("enabled"))
        if (response.has("warp_enabled")) require(response.getBoolean("warp_enabled"))
        val addresses = config.getJSONObject("interface").getJSONObject("addresses")
        require(addresses.optString("v4").isNotBlank() || addresses.optString("v6").isNotBlank())
        require(config.getJSONArray("peers").length() > 0)
        require(config.getJSONArray("peers").getJSONObject(0).getString("public_key").isNotBlank())
    }

    private fun buildProfile(
        registration: JSONObject,
        privateKey: String,
        endpoint: String,
        port: Int,
    ): String {
        val config = registration.getJSONObject("config")
        val addresses = config.getJSONObject("interface").getJSONObject("addresses")
        val interfaceAddresses = JSONArray()
        addresses.optString("v4").takeIf { it.isNotBlank() }?.let {
            interfaceAddresses.put(if (it.contains("/")) it else "$it/32")
        }
        addresses.optString("v6").takeIf { it.isNotBlank() }?.let {
            interfaceAddresses.put(if (it.contains("/")) it else "$it/128")
        }

        val peer = config.getJSONArray("peers").getJSONObject(0)
        val reserved = decodeReserved(config.getString("client_id"))

        val wireGuardPeer = JSONObject()
            .put("address", endpoint)
            .put("port", port)
            .put("public_key", peer.getString("public_key"))
            .put("allowed_ips", JSONArray(listOf("0.0.0.0/0", "::/0")))
            .put("persistent_keepalive_interval", 25)
            .put("reserved", reserved)

        val wireGuardEndpoint = JSONObject()
            .put("type", "wireguard")
            .put("tag", "warp-wg")
            .put("system", false)
            .put("mtu", 1280)
            .put("address", interfaceAddresses)
            .put("private_key", privateKey)
            .put("peers", JSONArray().put(wireGuardPeer))

        val dnsServers = JSONArray()
            .put(JSONObject().put("tag", "warp-dns-v4").put("type", "udp").put("server", "1.1.1.1").put("detour", "warp-wg"))
            .put(JSONObject().put("tag", "warp-dns-v4-secondary").put("type", "udp").put("server", "1.0.0.1").put("detour", "warp-wg"))

        return JSONObject()
            .put("log", JSONObject().put("level", "debug"))
            .put("dns", JSONObject().put("servers", dnsServers).put("final", "warp-dns-v4"))
            .put("endpoints", JSONArray().put(wireGuardEndpoint))
            .put("route", JSONObject().put("final", "warp-wg"))
            .toString(2)
    }

    internal fun decodeReserved(clientId: String): JSONArray {
        val decoded = Base64.decode(clientId, Base64.DEFAULT)
        require(decoded.size >= 3) { "invalid WARP client_id" }
        return JSONArray().apply {
            for (index in 0 until 3) put(decoded[index].toInt() and 0xff)
        }
    }

    fun defaultEndpoint(): String = DEFAULT_ENDPOINT

    fun defaultPort(): String = DEFAULT_PORT.toString()
}
