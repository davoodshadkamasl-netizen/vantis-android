package io.nekohasekai.sfa.bg

import android.annotation.SuppressLint
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.system.OsConstants
import android.util.Log
import io.nekohasekai.libbox.AutoRedirectHandlerRef
import io.nekohasekai.libbox.AutoRedirectSession
import io.nekohasekai.libbox.BridgeOptions
import io.nekohasekai.libbox.BridgeSession
import io.nekohasekai.libbox.ConnectionOwner
import io.nekohasekai.libbox.InterfaceTypeCellular
import io.nekohasekai.libbox.InterfaceTypeEthernet
import io.nekohasekai.libbox.InterfaceTypeOther
import io.nekohasekai.libbox.InterfaceTypeWIFI
import io.nekohasekai.libbox.InterfaceUpdateListenerRef
import io.nekohasekai.libbox.LocalDNSTransport
import io.nekohasekai.libbox.NeighborUpdateListenerRef
import io.nekohasekai.libbox.PlatformInterface
import io.nekohasekai.libbox.PlatformUser
import io.nekohasekai.libbox.ShellSession
import io.nekohasekai.libbox.ShellSessionRef
import io.nekohasekai.libbox.TunOptions
import io.nekohasekai.libbox.WIFIState
import io.nekohasekai.libbox.openNativePipeSession
import io.nekohasekai.libbox.openNativeShellSession
import io.nekohasekai.sfa.Application
import io.nekohasekai.sfa.vendor.PackageQueryManager
import java.io.File
import java.net.Inet6Address
import java.net.InetSocketAddress
import java.net.InterfaceAddress
import java.net.NetworkInterface
import java.security.KeyStore
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import io.nekohasekai.libbox.NetworkInterface as LibboxNetworkInterface
import io.nekohasekai.libbox.findConnectionOwner as libboxFindConnectionOwner

interface PlatformInterfaceWrapper : PlatformInterface {
    override fun usePlatformAutoDetectInterfaceControl(): Boolean = true

    override fun autoDetectInterfaceControl(fd: Int) {
    }

    override fun openTun(options: TunOptions): Int {
        error("android: tun inbound requires VPN service")
    }

    override fun findConnectionOwner(
        ipProtocol: Int,
        sourceAddress: String,
        sourcePort: Int,
        destinationAddress: String,
        destinationPort: Int,
    ): ConnectionOwner {
        try {
            val uid =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val uid =
                        Application.connectivity.getConnectionOwnerUid(
                            ipProtocol,
                            InetSocketAddress(sourceAddress, sourcePort),
                            InetSocketAddress(destinationAddress, destinationPort),
                        )
                    if (uid == Process.INVALID_UID) error("android: connection owner not found")
                    uid
                } else {
                    libboxFindConnectionOwner(
                        ipProtocol,
                        sourceAddress,
                        sourcePort,
                        destinationAddress,
                        destinationPort,
                    ).userId
                }
            val packages = PackageQueryManager.getPackagesForUid(uid)
            return ConnectionOwner(
                userId = uid,
                userName = packages.firstOrNull() ?: "",
                processPath = "",
                processPaths = emptyList(),
                androidPackageNames = packages,
            )
        } catch (e: Exception) {
            Log.e("PlatformInterface", "findConnectionOwner", e)
            e.printStackTrace(System.err)
            throw e
        }
    }

    override fun startDefaultInterfaceMonitor(listener: InterfaceUpdateListenerRef?) {
        DefaultNetworkMonitor.setListener(listener)
    }

    override fun closeDefaultInterfaceMonitor(listener: InterfaceUpdateListenerRef?) {
        DefaultNetworkMonitor.setListener(null)
        listener?.close()
    }

    override fun getInterfaces(): List<LibboxNetworkInterface> {
        val networks = Application.connectivity.allNetworks
        val networkInterfaces = NetworkInterface.getNetworkInterfaces().toList()
        val interfaces = mutableListOf<LibboxNetworkInterface>()
        for (network in networks) {
            val linkProperties = Application.connectivity.getLinkProperties(network) ?: continue
            val networkCapabilities =
                Application.connectivity.getNetworkCapabilities(network) ?: continue
            val name = linkProperties.interfaceName ?: continue
            val networkInterface =
                networkInterfaces.find { it.name == name } ?: continue
            val dnsServer = linkProperties.dnsServers.mapNotNull { it.hostAddress }
            val dnsSearchDomain =
                linkProperties.domains
                    ?.split(Regex("""[,\s]+"""))
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
            val gateway =
                linkProperties.routes
                    .filter { it.destination.prefixLength == 0 }
                    .mapNotNull { it.gateway }
                    .filterNot { it.isAnyLocalAddress }
                    .mapNotNull { it.hostAddress }
            val type =
                when {
                    networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> InterfaceTypeWIFI
                    networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> InterfaceTypeCellular
                    networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> InterfaceTypeEthernet
                    else -> InterfaceTypeOther
                }
            var mtu = 0
            runCatching {
                mtu = networkInterface.mtu
            }.onFailure {
                Log.e(
                    "PlatformInterface",
                    "failed to get mtu for interface $name",
                    it,
                )
            }
            val addresses = networkInterface.interfaceAddresses.map { it.toPrefix() }
            var dumpFlags = 0
            if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                dumpFlags = OsConstants.IFF_UP or OsConstants.IFF_RUNNING
            }
            if (networkInterface.isLoopback) {
                dumpFlags = dumpFlags or OsConstants.IFF_LOOPBACK
            }
            if (networkInterface.isPointToPoint) {
                dumpFlags = dumpFlags or OsConstants.IFF_POINTOPOINT
            }
            if (networkInterface.supportsMulticast()) {
                dumpFlags = dumpFlags or OsConstants.IFF_MULTICAST
            }
            val metered =
                !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            interfaces.add(
                LibboxNetworkInterface(
                    index = networkInterface.index,
                    mtu = mtu,
                    name = name,
                    addresses = addresses,
                    flags = dumpFlags,
                    type = type,
                    dnsServer = dnsServer,
                    dnsSearchDomain = dnsSearchDomain,
                    gateway = gateway,
                    metered = metered,
                ),
            )
        }
        return interfaces
    }

    override fun underNetworkExtension(): Boolean = false

    override fun underAppStore(): Boolean = false

    override fun includeAllNetworks(): Boolean = false

    override fun clearDNSCache() {
    }

    override fun readWIFIState(): WIFIState {
        @Suppress("DEPRECATION")
        val wifiInfo =
            Application.wifiManager.connectionInfo ?: return WIFIState("", "")
        var ssid = wifiInfo.ssid ?: ""
        if (ssid == "<unknown ssid>") {
            return WIFIState("", "")
        }
        if (ssid.startsWith("\"") && ssid.endsWith("\"")) {
            ssid = ssid.substring(1, ssid.length - 1)
        }
        return WIFIState(ssid, wifiInfo.bssid ?: "")
    }

    override fun localDNSTransport(): LocalDNSTransport? = LocalResolver

    override fun startNeighborMonitor(listener: NeighborUpdateListenerRef?) {
        listener?.close()
    }

    override fun usePlatformShell(): Boolean = false

    override fun checkPlatformShell() {
        error("android: platform shell requires root access")
    }

    override fun openShellSession(
        user: PlatformUser,
        command: String,
        environ: List<String>,
        term: String,
        rows: Int,
        cols: Int,
    ): ShellSession {
        if (user.uid != Process.myUid()) {
            error("android: shell sessions for other users require root access")
        }
        val resolved = ResolvedUser(user.username, user.uid, user.gid, user.homeDir)
        val shell = UserResolver.findShell(resolved)
        val shellEnv = buildBasicEnvironment(environ.toTypedArray(), shell, resolved.homeDir, term)
        val args = if (command.isEmpty()) listOf("-" + File(shell).name) else listOf(File(shell).name, "-c", command)
        val nativeSession = checkNotNull(
            if (term.isEmpty()) {
                openNativePipeSession(shell, resolved.homeDir, args, shellEnv.toList(), -1, -1, emptyList())
            } else {
                openNativeShellSession(shell, resolved.homeDir, args, shellEnv.toList(), term, rows, cols, -1, -1, emptyList())
            },
        )
        return NativeShellSessionWrapper(nativeSession)
    }

    override fun readSystemSSHHostKey(): String {
        error("not supported")
    }

    override fun lookupSFTPServer(): String = error("android: SFTP lookup requires root access")

    override fun tailscaleHostname(): String = Settings.Global.getString(
        Application.application.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() }
        ?: "${Build.MANUFACTURER} ${Build.MODEL}"

    override fun usePlatformBridge(): Boolean = false

    override fun createBridge(options: BridgeOptions): BridgeSession =
        error("android: platform bridge requires root access")

    override fun usePlatformAutoRedirect(): Boolean = false

    override fun createAutoRedirect(options: ByteArray, handler: AutoRedirectHandlerRef?): AutoRedirectSession =
        error("android: auto-redirect requires root access")

    override fun lookupUser(username: String): PlatformUser {
        val resolved = UserResolver.resolve(username, PackageQueryManager::getApplicationInfo)
        return PlatformUser(
            username = resolved.packageName,
            uid = resolved.uid,
            gid = resolved.gid,
            homeDir = resolved.homeDir,
            shell = "",
            groups = emptyList(),
        )
    }

    override fun registerMyInterface(name: String) {
    }

    override fun closeNeighborMonitor(listener: NeighborUpdateListenerRef?) {
        listener?.close()
    }

    private class NativeShellSessionWrapper(
        private val session: ShellSessionRef,
    ) : ShellSession {
        override fun masterFD(): Int = session.masterFD()

        override fun resize(rows: Int, cols: Int) {
            session.resize(rows, cols)
        }

        override fun signal(signal: Int) {
            session.signal(signal)
        }

        override fun waitExit(): Int = session.waitExit()

        override fun close() {
            session.use { it.goClose() }
        }
    }

    private fun buildBasicEnvironment(
        sshEnv: Array<out String>?,
        shell: String,
        home: String,
        term: String?,
    ): Array<String> {
        val env = mutableMapOf<String, String>()
        sshEnv?.forEach { entry ->
            val index = entry.indexOf('=')
            if (index > 0) env[entry.substring(0, index)] = entry.substring(index + 1)
        }
        env["HOME"] = home
        env["PATH"] = "/system/bin:/system/xbin:/vendor/bin"
        env["SHELL"] = shell
        env["TMPDIR"] = "/data/local/tmp"
        if (!term.isNullOrEmpty()) env["TERM"] = term
        val names = arrayOf(
            "ANDROID_ASSETS", "ANDROID_DATA", "ANDROID_ROOT", "ANDROID_STORAGE",
            "EXTERNAL_STORAGE", "ASEC_MOUNTPOINT", "LOOP_MOUNTPOINT",
            "ANDROID_RUNTIME_ROOT", "ANDROID_ART_ROOT", "ANDROID_I18N_ROOT",
            "ANDROID_TZDATA_ROOT", "BOOTCLASSPATH", "DEX2OATBOOTCLASSPATH",
            "SYSTEMSERVERCLASSPATH",
        )
        names.forEach { name -> System.getenv(name)?.let { env[name] = it } }
        return env.map { (key, value) -> "$key=$value" }.toTypedArray()
    }

    private fun InterfaceAddress.toPrefix(): String = if (address is Inet6Address) {
        "${Inet6Address.getByAddress(address.address).hostAddress}/$networkPrefixLength"
    } else {
        "${address.hostAddress}/$networkPrefixLength"
    }

    private val NetworkInterface.flags: Int
        @SuppressLint("SoonBlockedPrivateApi")
        get() {
            val getFlagsMethod = NetworkInterface::class.java.getDeclaredMethod("getFlags")
            return getFlagsMethod.invoke(this) as Int
        }
}
