package io.nekohasekai.sfa.compose.screen.tools

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import io.nekohasekai.sfa.bg.VPNService
import io.nekohasekai.sfa.constant.Action
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarpConfigScreen(
    onNavigateBack: () -> Unit,
    onProfileCreated: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scanState by WarpEndpointScanner.state.collectAsState()
    var endpoint by remember { mutableStateOf(WarpRegistration.defaultEndpoint()) }
    var port by remember { mutableStateOf(WarpRegistration.defaultPort()) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var endpointSavedMessage by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val saved = withContext(Dispatchers.IO) {
            WarpAccountStore.loadEndpoint(
                WarpRegistration.defaultEndpoint(),
                WarpRegistration.defaultPort().toInt(),
            )
        }
        endpoint = saved.first
        port = saved.second.toString()
    }

    LaunchedEffect(scanState.selected) {
        if (scanState.selected != null) {
            // Reload the encrypted setting instead of trusting a stale in-memory scan result.
            val saved = withContext(Dispatchers.IO) {
                WarpAccountStore.loadEndpoint(
                    WarpRegistration.defaultEndpoint(),
                    WarpRegistration.defaultPort().toInt(),
                )
            }
            endpoint = saved.first
            port = saved.second.toString()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cloudflare WARP") },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("بازگشت")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "برای ساخت حساب، کلید خصوصی روی همین گوشی تولید می‌شود و فقط کلید عمومی برای ثبت‌نام ارسال خواهد شد.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = endpoint,
                onValueChange = {
                    endpoint = it
                    errorMessage = null
                    endpointSavedMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("WARP endpoint (IP)") },
                singleLine = true,
                enabled = !isSaving,
            )
            OutlinedTextField(
                value = port,
                onValueChange = {
                    port = it.filter(Char::isDigit).take(5)
                    errorMessage = null
                    endpointSavedMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("UDP port") },
                singleLine = true,
                enabled = !isSaving,
            )
            endpointSavedMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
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
                                    WarpRegistration.createAccount(endpoint, port)
                                }
                                onProfileCreated(profileId)
                            } catch (e: Exception) {
                                errorMessage = if (e.message == "فقط IP") {
                                    "فقط IP عددی مجاز است؛ نام دامنه پذیرفته نمی‌شود."
                                } else {
                                    "ساخت یا به‌روزرسانی پروفایل WARP انجام نشد. پذیرش درخواست یا دسترسی شبکه تأیید نشد."
                                }
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                },
                enabled = !isSaving && endpoint.isNotBlank() && port.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(vertical = 2.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(if (errorMessage == null) "ساخت حساب WARP" else "تلاش دوباره")
                }
            }

            if (WarpAccountStore.hasAccount()) {
                Text(
                    text = "شامل کلید خصوصی است، پس از وارد کردن در WG Tunnel کلیپ‌بورد را پاک کن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = "محدودیت سازگاری: قالب فعلی WG Tunnel فیلد Cloudflare Reserved/client_id را نمی‌پذیرد؛ این سه بایت در خروجی منتقل نمی‌شوند و اتصال واقعی با این خروجی تأیید نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        if (!isExporting) {
                            isExporting = true
                            exportMessage = null
                            scope.launch {
                                try {
                                    val config = withContext(Dispatchers.IO) {
                                        WarpAccountStore.buildWireGuardExportConfig()
                                    }
                                    val clip = ClipData.newPlainText("VANTIS WARP WireGuard config", config)
                                    clip.description.extras = PersistableBundle().apply {
                                        putBoolean(
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                ClipDescription.EXTRA_IS_SENSITIVE
                                            } else {
                                                "android.content.extra.IS_SENSITIVE"
                                            },
                                            true,
                                        )
                                    }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(clip)
                                    exportMessage = "کانفیگ در کلیپ‌بورد قرار گرفت."
                                } catch (_: Exception) {
                                    exportMessage = "ساخت یا کپی خروجی WARP ناموفق بود؛ اطلاعات حساب قابل استفاده نیست."
                                } finally {
                                    isExporting = false
                                }
                            }
                        }
                    },
                    enabled = !isSaving && !isExporting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(vertical = 2.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("خروجی برای WG Tunnel")
                    }
                }
                exportMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it.startsWith("کانفیگ")) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = {
                        val parsedPort = port.toIntOrNull()
                        if (!WarpRegistration.isNumericIp(endpoint.trim()) || parsedPort == null || parsedPort !in 1..65535) {
                            errorMessage = "IP عددی و پورت معتبر وارد کن."
                            endpointSavedMessage = null
                        } else {
                            isSaving = true
                            errorMessage = null
                            endpointSavedMessage = null
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        WarpAccountStore.updateProfileEndpoint(endpoint.trim(), parsedPort)
                                    }
                                    endpointSavedMessage = "endpoint ذخیره شد: ${endpoint.trim()}:$parsedPort"
                                } catch (_: Exception) {
                                    errorMessage = "ذخیره endpoint در حافظه رمزنگاری‌شده ناموفق بود."
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    enabled = !isSaving && !scanState.isScanning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ذخیره‌ی endpoint")
                }
                Button(
                    onClick = {
                        val scanPort = port.toIntOrNull()
                        val savedCandidate = if (
                            WarpRegistration.isNumericIp(endpoint.trim()) &&
                            scanPort != null && scanPort in 1..65535
                        ) {
                            WarpEndpointCandidate(endpoint.trim(), scanPort)
                        } else {
                            null
                        }
                        WarpEndpointScanner.requestStart(savedCandidate)
                        runCatching {
                            ContextCompat.startForegroundService(context,
                                Intent(context, VPNService::class.java)
                                    .setAction(Action.WARP_ENDPOINT_SCAN),
                            )
                        }.onFailure {
                            WarpEndpointScanner.fail("ارسال درخواست اسکن به سرویس VPN ناموفق بود.")
                        }
                    },
                    enabled = !isSaving && !scanState.isScanning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("یافتن endpoint سالم")
                }
                if (scanState.isScanning) {
                    Text("در حال بررسی ${scanState.currentIndex} از ${scanState.total}")
                    CircularProgressIndicator()
                }
                scanState.message?.let {
                    Text(
                        text = it,
                        color = if (scanState.isScanning) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                scanState.results.forEach { result ->
                    Text(
                        text = "${result.address}:${result.port} | ${result.status} | ${result.detail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "ثبت‌نام از API غیررسمی و مستندنشدۀ عمومی Cloudflare استفاده می‌کند؛ پذیرش درخواست و اتصال از شبکه شما تأیید نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
