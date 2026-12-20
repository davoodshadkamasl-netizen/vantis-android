package io.nekohasekai.sfa.bg

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.MutableLiveData
import io.nekohasekai.libbox.CommandServer
import io.nekohasekai.libbox.CommandServerHandler
import io.nekohasekai.libbox.Notification
import io.nekohasekai.libbox.OverrideOptions
import io.nekohasekai.libbox.NetworkQualityDefaultConfigURL
import io.nekohasekai.libbox.NetworkQualityProgress
import io.nekohasekai.libbox.NetworkQualityResult
import io.nekohasekai.libbox.NetworkQualityTestHandler
import io.nekohasekai.libbox.newStandaloneCommandClient
import io.nekohasekai.libbox.PlatformInterface
import io.nekohasekai.libbox.SystemProxyStatus
import io.nekohasekai.libbox.checkConfig
import io.nekohasekai.libbox.newCommandServer
import io.nekohasekai.sfa.Application
import io.nekohasekai.sfa.R
import io.nekohasekai.sfa.compose.MainActivity
import io.nekohasekai.sfa.compose.screen.tools.WarpAccountStore
import io.nekohasekai.sfa.compose.screen.tools.WarpEndpointScanner
import io.nekohasekai.sfa.constant.Action
import io.nekohasekai.sfa.constant.Alert
import io.nekohasekai.sfa.constant.Status
import io.nekohasekai.sfa.database.Profile
import io.nekohasekai.sfa.database.ProfileManager
import io.nekohasekai.sfa.database.Settings
import io.nekohasekai.sfa.ktx.hasPermission
import io.nekohasekai.sfa.utils.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicReference

class BoxService(private val service: Service, private val platformInterface: PlatformInterface) : CommandServerHandler {
    companion object {
        private const val PROFILE_UPDATE_INTERVAL = 15L * 60 * 1000 // 15 minutes in milliseconds
        private const val TAG = "BoxService"

        @OptIn(DelicateCoroutinesApi::class)
        fun start() = GlobalScope.launch(Dispatchers.Main.immediate) {
            Settings.dataStore.initialize()
            withContext(Dispatchers.IO) {
                Settings.rebuildServiceMode()
            }
            val intent = Intent(Application.application, Settings.serviceClass())
            ContextCompat.startForegroundService(Application.application, intent)
        }

        fun stop() {
            Application.application.sendBroadcast(
                Intent(Action.SERVICE_CLOSE).setPackage(
                    Application.application.packageName,
                ),
            )
        }
    }

    var fileDescriptor: ParcelFileDescriptor? = null

    private val status = MutableLiveData(Status.Stopped)
    private val binder = ServiceBinder(status)
    private val notification = ServiceNotification(status, service)
    private val commandServerLock = Any()
    private var commandServer: CommandServer? = null
    private val idleModeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var idleModeUpdates: Channel<Boolean>? = null
    private var idleModeJob: Job? = null
    private var warpEndpointScanJob: Job? = null

    private var receiverRegistered = false
    private val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Action.SERVICE_CLOSE -> {
                        stopService()
                    }

                    PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            serviceUpdateIdleMode()
                        }
                    }
                }
            }
        }

    private fun startCommandServer() {
        AppLanguage.applyCoreLocale(service)
        val commandServer = checkNotNull(newCommandServer(this, platformInterface))
        try {
            commandServer.start()
        } catch (e: Throwable) {
            commandServer.use { it.goClose() }
            throw e
        }
        val updates = Channel<Boolean>(Channel.UNLIMITED)
        val job = idleModeScope.launch {
            for (idle in updates) {
                if (idle) {
                    commandServer.pause()
                } else {
                    commandServer.wake()
                }
            }
        }
        synchronized(commandServerLock) {
            this.commandServer = commandServer
            idleModeUpdates = updates
            idleModeJob = job
        }
    }

    private var lastProfileName = ""

    private suspend fun startService() {
        try {
            val selectedProfileId = Settings.selectedProfile
            if (selectedProfileId == -1L) {
                stopAndAlert(Alert.EmptyConfiguration)
                return
            }

            val profile = ProfileManager.get(selectedProfileId)
            if (profile == null) {
                stopAndAlert(Alert.EmptyConfiguration)
                return
            }

            val content = readProfileContent(profile)
            if (content.isBlank()) {
                stopAndAlert(Alert.EmptyConfiguration)
                return
            }

            lastProfileName = profile.name
            withContext(Dispatchers.Main) {
                notification.show(lastProfileName, R.string.status_starting)
            }

            DefaultNetworkMonitor.start()

            val server = commandServer ?: return
            try {
                server.startOrReloadService(content, overrideOptions())
            } catch (e: Exception) {
                stopAndAlert(Alert.CreateService, e.message)
                return
            }

            if (server.needWIFIState()) {
                val wifiPermission =
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        android.Manifest.permission.ACCESS_FINE_LOCATION
                    } else {
                        android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    }
                if (!service.hasPermission(wifiPermission)) {
                    stopAndAlert(Alert.RequestLocationPermission)
                    return
                }
            }

            status.postValue(Status.Started)
            withContext(Dispatchers.Main) {
                notification.show(lastProfileName, R.string.status_started)
            }
            notification.start()
        } catch (e: Exception) {
            stopAndAlert(Alert.StartService, e.message)
            return
        }
    }

    override fun serviceStop() {
        notification.close()
        status.postValue(Status.Starting)
        val pfd = fileDescriptor
        if (pfd != null) {
            pfd.close()
            fileDescriptor = null
        }
        commandServer?.let(::closeService)
    }

    override fun serviceReload() {
        runBlocking {
            serviceReload0()
        }
    }

    suspend fun serviceReload0() {
        val selectedProfileId = Settings.selectedProfile
        if (selectedProfileId == -1L) {
            stopAndAlert(Alert.EmptyConfiguration)
            return
        }

        val profile = ProfileManager.get(selectedProfileId)
        if (profile == null) {
            stopAndAlert(Alert.EmptyConfiguration)
            return
        }

        val content = readProfileContent(profile)
        if (content.isBlank()) {
            stopAndAlert(Alert.EmptyConfiguration)
            return
        }
        lastProfileName = profile.name
        val server = commandServer ?: return
        try {
            server.startOrReloadService(content, overrideOptions())
        } catch (e: Exception) {
            stopAndAlert(Alert.CreateService, e.message)
            return
        }

        if (server.needWIFIState()) {
            val wifiPermission =
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                } else {
                    android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
                }
            if (!service.hasPermission(wifiPermission)) {
                stopAndAlert(Alert.RequestLocationPermission)
                return
            }
        }
    }


    fun startWarpEndpointScan(): Boolean {
        if (status.value != Status.Started) {
            WarpEndpointScanner.fail("برای اسکن، ابتدا سرویس WARP را متصل و فعال نگه دار.")
            return false
        }
        val server = commandServer
        if (server == null) {
            WarpEndpointScanner.fail("سرویس موتور آماده نیست؛ اتصال WARP را دوباره شروع کن.")
            return false
        }
        if (warpEndpointScanJob?.isActive == true) return true

        warpEndpointScanJob = idleModeScope.launch {
            val profile = ProfileManager.get(Settings.selectedProfile)
            if (profile?.typed?.path != WarpAccountStore.PROFILE_PATH) {
                WarpEndpointScanner.fail("پروفایل WARP انتخاب‌شده نیست.")
                return@launch
            }

            val originalPeer = runCatching {
                JSONObject(WarpAccountStore.loadProfileConfig())
                    .getJSONArray("endpoints")
                    .getJSONObject(0)
                    .getJSONArray("peers")
                    .getJSONObject(0)
            }.getOrElse {
                WarpEndpointScanner.fail("پروفایل WARP قابل خواندن نیست.")
                return@launch
            }
            val originalAddress = originalPeer.optString("address")
            val originalPort = originalPeer.optInt("port", 2408)
            var found: io.nekohasekai.sfa.compose.screen.tools.WarpEndpointCandidate? = null

            try {
                for ((index, candidate) in WarpEndpointScanner.candidates.withIndex()) {
                    val handshakeSignal = WarpEndpointScanner.beginAttempt(index, candidate)
                    try {
                        WarpAccountStore.updateProfileEndpoint(candidate.address, candidate.port)
                        val candidateConfig = WarpAccountStore.loadProfileConfig()
                        checkConfig(candidateConfig)
                        server.startOrReloadService(candidateConfig, overrideOptions())

                        // Reuse sing-box's own network-quality probe through the active default route.
                        // The WARP profile routes that traffic to warp-wg; this avoids app-level VPN
                        // inclusion rules. The handshake log event is the success signal.
                        val probeOutcome = AtomicReference<String?>(null)
                        val probe = async(Dispatchers.IO) {
                            checkNotNull(newStandaloneCommandClient()).use { client ->
                                client.startNetworkQualityTest(
                                    NetworkQualityDefaultConfigURL,
                                    "",
                                    true,
                                    30,
                                    false,
                                    object : NetworkQualityTestHandler {
                                        override fun onProgress(progress: NetworkQualityProgress) = Unit
                                        override fun onResult(result: NetworkQualityResult) = Unit
                                        override fun onError(message: String) = Unit
                                    },
                                )
                            }
                        }
                        val probeResult = runCatching { probe.await() }
                        val handshakeReceived = withTimeoutOrNull(4_000) {
                            handshakeSignal.await()
                            true
                        } ?: false
                        probeResult.getOrNull()?.use { it.goClose() }

                        if (handshakeReceived) {
                            WarpEndpointScanner.record(candidate, "کار کرد", "پاسخ handshake دریافت شد")
                            found = candidate
                            break
                        }

                        val probeError = probeResult.exceptionOrNull()
                        when {
                            probeError != null ->
                                WarpEndpointScanner.record(candidate, "خطا", probeError.javaClass.simpleName)
                            probeOutcome.get() == "error" ->
                                WarpEndpointScanner.record(candidate, "خطا", "تست داخلی Network Quality خطا داد")
                            probeOutcome.get() == "completed" ->
                                WarpEndpointScanner.record(candidate, "خطا", "تست شبکه تمام شد اما handshake ثبت نشد")
                            else ->
                                WarpEndpointScanner.record(candidate, "کار نکرد", "timeout؛ پاسخ handshake دریافت نشد")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        WarpEndpointScanner.record(candidate, "خطا", e.javaClass.simpleName)
                    }
                }
            } catch (e: CancellationException) {
                val restored = withContext(NonCancellable) {
                    runCatching {
                        WarpAccountStore.updateProfileEndpoint(originalAddress, originalPort)
                        server.startOrReloadService(WarpAccountStore.loadProfileConfig(), overrideOptions())
                    }.isSuccess
                }
                WarpEndpointScanner.fail(
                    if (restored) "اسکن لغو شد؛ endpoint قبلی بازگردانده شد."
                    else "اسکن لغو شد و بازگردانی endpoint قبلی ناموفق بود.",
                )
                throw e
            }

            if (found != null) {
                WarpEndpointScanner.finishSuccess(found!!)
            } else {
                try {
                    WarpAccountStore.updateProfileEndpoint(originalAddress, originalPort)
                    server.startOrReloadService(WarpAccountStore.loadProfileConfig(), overrideOptions())
                    WarpEndpointScanner.finishNoEndpoint()
                } catch (_: Exception) {
                    WarpEndpointScanner.fail("هیچ endpoint پاسخ نداد؛ بازگردانی پروفایل قبلی با خطا مواجه شد.")
                }
            }
        }
        return true
    }

    private fun readProfileContent(profile: Profile): String =
        if (profile.typed.path == WarpAccountStore.PROFILE_PATH) {
            WarpAccountStore.loadProfileConfig().also(::logWarpProfile)
        } else {
            File(profile.typed.path).readText()
        }

    /** Logs non-secret WARP fields; writeDebugMessage redacts IP literals by design. */
    private fun logWarpProfile(content: String) {
        runCatching {
            val root = JSONObject(content)
            val endpoint = root.getJSONArray("endpoints").getJSONObject(0)
            val peer = endpoint.getJSONArray("peers").getJSONObject(0)
            Log.d(
                TAG,
                "WARP effective profile: peer=${peer.optString("address")}:${peer.optInt("port")} " +
                    "reserved=${peer.optJSONArray("reserved") ?: "missing"} " +
                    "mtu=${endpoint.optInt("mtu")} " +
                    "local_addresses=${endpoint.optJSONArray("address") ?: "missing"} " +
                    "allowed_ips=${peer.optJSONArray("allowed_ips") ?: "missing"} " +
                    "private_key=<masked> public_key=<masked>",
            )
        }.onFailure {
            Log.w(TAG, "WARP effective profile diagnostics unavailable")
        }
    }

    private fun overrideOptions(): OverrideOptions =
        OverrideOptions(false, emptyList(), emptyList())

    override fun getSystemProxyStatus(): SystemProxyStatus =
        SystemProxyStatus(available = false, enabled = false)

    override fun setSystemProxyEnabled(enabled: Boolean) {
        // System HTTP proxy support is disabled in this application.
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun serviceUpdateIdleMode() {
        idleModeUpdates?.trySend(Application.powerManager.isDeviceIdleMode)
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun stopService() {
        if (status.value != Status.Started) return
        status.value = Status.Stopping
        if (receiverRegistered) {
            service.unregisterReceiver(receiver)
            receiverRegistered = false
        }
        notification.close()
        GlobalScope.launch(Dispatchers.IO) {
            val pfd = fileDescriptor
            if (pfd != null) {
                pfd.close()
                fileDescriptor = null
            }
            DefaultNetworkMonitor.stop()
            closeCommandServer()
            Settings.startedByUser = false
            Settings.dataStore.flush()
            withContext(Dispatchers.Main) {
                status.value = Status.Stopped
                service.stopSelf()
            }
        }
    }

    private suspend fun closeCommandServer() {
        val updates: Channel<Boolean>?
        val job: Job?
        val server: CommandServer?
        synchronized(commandServerLock) {
            updates = idleModeUpdates
            idleModeUpdates = null
            job = idleModeJob
            idleModeJob = null
            server = commandServer
            commandServer = null
        }
        updates?.cancel()
        job?.cancelAndJoin()
        if (server != null) {
            closeService(server)
            server.use {
                it.goClose()
            }
        }
    }

    private fun closeService(server: CommandServer) {
        runCatching {
            server.closeService()
        }.onFailure {
            server.setError("android: close service: ${it.message}")
        }
    }

    private suspend fun stopAndAlert(type: Alert, message: String? = null) {
        Settings.startedByUser = false
        Settings.dataStore.flush()
        val pfd = fileDescriptor
        if (pfd != null) {
            pfd.close()
            fileDescriptor = null
        }
        DefaultNetworkMonitor.stop()
        closeCommandServer()
        withContext(Dispatchers.Main) {
            if (receiverRegistered) {
                service.unregisterReceiver(receiver)
                receiverRegistered = false
            }
            notification.close()
            binder.broadcast { callback ->
                callback.onServiceAlert(type.ordinal, message)
            }
            status.value = Status.Stopped
            service.stopSelf()
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    @Suppress("SameReturnValue")
    internal fun onStartCommand(): Int {
        if (status.value != Status.Stopped) return Service.START_NOT_STICKY
        status.value = Status.Starting
        notification.show(lastProfileName, R.string.status_starting)

        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                service,
                receiver,
                IntentFilter().apply {
                    addAction(Action.SERVICE_CLOSE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
                    }
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }

        GlobalScope.launch(Dispatchers.IO) {
            Settings.startedByUser = true
            try {
                Application.application.setupLibbox()
                startCommandServer()
            } catch (e: Exception) {
                stopAndAlert(Alert.StartCommandServer, e.message)
                return@launch
            }
            startService()
        }
        return Service.START_NOT_STICKY
    }

    internal fun onBind(): IBinder = binder

    internal fun onDestroy() {
        val updates = synchronized(commandServerLock) {
            idleModeUpdates.also { idleModeUpdates = null }
        }
        updates?.cancel()
        idleModeScope.cancel()
        binder.close()
    }

    internal fun onRevoke() {
        stopService()
    }

    internal fun sendNotification(notification: Notification) {
        val channel = "notification-${notification.typeID}"
        val builder =
            NotificationCompat.Builder(service, channel).setShowWhen(false)
                .setContentTitle(notification.title).setContentText(notification.body)
                .setOnlyAlertOnce(true).setSmallIcon(R.drawable.ic_notification_vantis)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true)
        if (notification.subtitle.isNotBlank()) {
            builder.setContentInfo(notification.subtitle)
        }
        if (notification.openURL.isNotBlank()) {
            builder.setContentIntent(
                PendingIntent.getActivity(
                    service,
                    0,
                    Intent(
                        service,
                        MainActivity::class.java,
                    ).apply {
                        setAction(Action.OPEN_URL).setData(Uri.parse(notification.openURL))
                        setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    },
                    ServiceNotification.flags,
                ),
            )
        }
        GlobalScope.launch(Dispatchers.Main) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Application.notification.createNotificationChannel(
                    NotificationChannel(
                        channel,
                        notification.typeName,
                        NotificationManager.IMPORTANCE_HIGH,
                    ),
                )
            }
            Application.notification.notify(notification.identifier, notification.typeID, builder.build())
        }
    }

    internal fun cancelNotification(identifier: String, typeID: Int) {
        GlobalScope.launch(Dispatchers.Main) {
            Application.notification.cancel(identifier, typeID)
        }
    }

    override fun triggerNativeCrash() {
        Thread {
            Thread.sleep(200)
            throw RuntimeException("debug native crash")
        }.start()
    }

    override fun writeDebugMessage(message: String) {
        val safeMessage = message
            .replace(Regex("peer\\([^)]*\\)"), "peer(<redacted>)")
            .replace(Regex("(?<![A-Za-z0-9])(?:\\d{1,3}\\.){3}\\d{1,3}(?![A-Za-z0-9])"), "<ip-redacted>")
            .replace(Regex("(?i)(?<![A-F0-9:])(?:[A-F0-9]{1,4}:){2,7}[A-F0-9]{0,4}(?![A-F0-9:])"), "<ip-redacted>")
        WarpEndpointScanner.onDebugMessage(safeMessage)
        Log.d("sing-box", safeMessage)
    }

    override fun connectSSHAgent(): Int = -1
}
