package io.nekohasekai.sfa.compose.screen.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.OutlinedCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import io.nekohasekai.libbox.checkConfig
import io.nekohasekai.sfa.database.Profile
import io.nekohasekai.sfa.database.ProfileManager
import io.nekohasekai.sfa.database.TypedProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarpConfigScreen(
    onNavigateBack: () -> Unit,
    onProfileCreated: (Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var configText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WARP") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "WARP",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "متن کامل فایل WireGuard با بخش‌های [Interface] و [Peer] را وارد کنید. کانفیگ به پروفایل محلی تبدیل می‌شود؛ موتور sing-box تغییر نمی‌کند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = configText,
                onValueChange = {
                    configText = it
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                label = { Text("متن کانفیگ WireGuard") },
                placeholder = { Text("[Interface]\\nPrivateKey = ...\\nAddress = ...\\nDNS = 1.1.1.1\\n\\n[Peer]\\nPublicKey = ...\\nAllowedIPs = 0.0.0.0/0, ::/0\\nEndpoint = host:2408") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                    imeAction = ImeAction.Default,
                ),
                minLines = 12,
                maxLines = 20,
                isError = errorMessage != null,
            )

            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Button(
                onClick = {
                    if (!isSaving) {
                        isSaving = true
                        errorMessage = null
                        scope.launch {
                            try {
                                val profileId = withContext(Dispatchers.IO) {
                                    val json = wireGuardConfToSingBox(configText)
                                    checkConfig(json)
                                    val profileId = ProfileManager.nextFileID()
                                    val configDirectory = File(context.filesDir, "configs").also { it.mkdirs() }
                                    val configFile = File(configDirectory, "$profileId.json")
                                    configFile.writeText(json)
                                    val typed = TypedProfile().apply {
                                        type = TypedProfile.Type.Local
                                        path = configFile.path
                                    }
                                    val profile = Profile(
                                        name = "WARP",
                                        typed = typed,
                                        userOrder = ProfileManager.nextOrder(),
                                    )
                                    try {
                                        ProfileManager.create(profile, andSelect = true)
                                    } catch (error: Exception) {
                                        configFile.delete()
                                        throw error
                                    }
                                    profile.id
                                }
                                onProfileCreated(profileId)
                            } catch (error: Exception) {
                                errorMessage = error.message ?: "کانفیگ WireGuard معتبر نیست."
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                },
                enabled = configText.isNotBlank() && !isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("ذخیره و انتخاب پروفایل")
                }
            }

            Text(
                text = "کلید خصوصی فقط در فضای داخلی VANTIS ذخیره می‌شود و به هیچ سرویس خارجی ارسال نمی‌شود. پس از ذخیره، از صفحه اصلی اتصال را شروع کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun wireGuardConfToSingBox(source: String): String {
    require(!source.contains("@") || !source.substringBefore("@").contains("%")) {
        "این ورودی لینک اشتراک WARP است، نه فایل WireGuard استاندارد. پارامترهای اختصاصی آن مانند noise و wpayloadsize در موتور فعلی قابل تبدیل تضمین‌شده نیستند؛ فایل کامل .conf را وارد کنید."
    }

    data class Section(val name: String, val values: MutableMap<String, String> = linkedMapOf())

    val sections = mutableListOf<Section>()
    var current: Section? = null
    source.lineSequence().forEachIndexed { index, rawLine ->
        val line = rawLine.substringBefore("#").substringBefore(";").trim()
        if (line.isEmpty()) return@forEachIndexed
        if (line.startsWith("[") && line.endsWith("]")) {
            val name = line.substring(1, line.length - 1).trim().lowercase()
            if (name != "interface" && name != "peer") {
                throw IllegalArgumentException("Unsupported section at line ${index + 1}: $name")
            }
            current = Section(name)
            sections += current!!
            return@forEachIndexed
        }
        val section = current ?: throw IllegalArgumentException("Missing section at line ${index + 1}")
        val separator = line.indexOf('=')
        if (separator <= 0) throw IllegalArgumentException("Invalid entry at line ${index + 1}")
        val key = line.substring(0, separator).trim().lowercase()
        val value = line.substring(separator + 1).trim()
        if (value.isEmpty()) throw IllegalArgumentException("Empty value for $key at line ${index + 1}")
        if (section.values.put(key, value) != null) {
            throw IllegalArgumentException("Duplicate $key in [${section.name}]")
        }
    }

    val interfaces = sections.filter { it.name == "interface" }
    val peers = sections.filter { it.name == "peer" }
    require(interfaces.size == 1) { "Exactly one [Interface] section is required" }
    require(peers.isNotEmpty()) { "At least one [Peer] section is required" }

    val iface = interfaces.single().values
    val privateKey = iface["privatekey"] ?: error("Interface PrivateKey is required")
    val addresses = splitValues(iface["address"] ?: error("Interface Address is required"))
    require(addresses.isNotEmpty()) { "Interface Address is empty" }

    val endpointPeers = JSONArray()
    peers.forEachIndexed { index, peer ->
        val peerValues = peer.values
        val publicKey = peerValues["publickey"] ?: error("Peer ${index + 1}: PublicKey is required")
        val allowedIps = splitValues(peerValues["allowedips"] ?: error("Peer ${index + 1}: AllowedIPs is required"))
        val endpoint = peerValues["endpoint"] ?: error("Peer ${index + 1}: Endpoint is required")
        val (host, port) = parseEndpoint(endpoint)
        val jsonPeer = JSONObject()
            .put("address", host)
            .put("port", port)
            .put("public_key", publicKey)
            .put("allowed_ips", JSONArray(allowedIps))
        peerValues["presharedkey"]?.let { jsonPeer.put("pre_shared_key", it) }
        peerValues["persistentkeepalive"]?.let {
            jsonPeer.put("persistent_keepalive_interval", it.toIntOrNull()
                ?: error("Invalid PersistentKeepalive in peer ${index + 1}"))
        }
        peerValues["reserved"]?.let { raw ->
            val reserved = splitValues(raw).map { it.toIntOrNull() ?: error("Invalid Reserved byte") }
            require(reserved.size == 3 && reserved.all { it in 0..255 }) {
                "Reserved must contain exactly three bytes (0-255)"
            }
            jsonPeer.put("reserved", JSONArray(reserved))
        }
        endpointPeers.put(jsonPeer)
    }

    val endpoint = JSONObject()
        .put("type", "wireguard")
        .put("tag", "warp-wg")
        .put("system", false)
        .put("address", JSONArray(addresses))
        .put("private_key", privateKey)
        .put("peers", endpointPeers)

    iface["mtu"]?.let {
        endpoint.put("mtu", it.toIntOrNull() ?: error("Invalid Interface MTU"))
    }

    val root = JSONObject()
        .put("log", JSONObject().put("level", "warn"))
        .put("endpoints", JSONArray().put(endpoint))
        .put("route", JSONObject().put("final", "warp-wg"))

    iface["dns"]?.let { rawDns ->
        val dnsAddresses = splitValues(rawDns)
        require(dnsAddresses.isNotEmpty()) { "Interface DNS is empty" }
        val dnsServers = JSONArray()
        dnsAddresses.forEachIndexed { index, address ->
            val parsedDns = when {
                address.equals("local", ignoreCase = true) -> JSONObject()
                    .put("tag", "warp-dns-${index + 1}")
                    .put("type", "local")
                address.contains(":") && !address.startsWith("[") -> JSONObject()
                    .put("tag", "warp-dns-${index + 1}")
                    .put("type", "udp")
                    .put("server", address)
                else -> JSONObject()
                    .put("tag", "warp-dns-${index + 1}")
                    .put("type", "udp")
                    .put("server", address)
            }
            parsedDns.put("detour", "warp-wg")
            dnsServers.put(parsedDns)
        }
        root.put(
            "dns",
            JSONObject()
                .put("servers", dnsServers)
                .put("final", "warp-dns-1"),
        )
    }

    return root.toString(2)
}

private fun splitValues(value: String): List<String> =
    value.split(',').map { it.trim() }.filter { it.isNotEmpty() }

private fun parseEndpoint(value: String): Pair<String, Int> {
    val host: String
    val portText: String
    if (value.startsWith("[")) {
        val closing = value.indexOf(']')
        require(closing > 1 && value.getOrNull(closing + 1) == ':') { "Invalid IPv6 endpoint: $value" }
        host = value.substring(1, closing)
        portText = value.substring(closing + 2)
    } else {
        val separator = value.lastIndexOf(':')
        require(separator > 0) { "Invalid endpoint: $value" }
        host = value.substring(0, separator)
        portText = value.substring(separator + 1)
    }
    val port = portText.toIntOrNull()
    require(port != null && port in 1..65535) { "Invalid endpoint port: $value" }
    return host to port
}
