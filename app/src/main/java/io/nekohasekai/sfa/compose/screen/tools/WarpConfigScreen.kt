package io.nekohasekai.sfa.compose.screen.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    var endpoint by remember { mutableStateOf(WarpRegistration.defaultEndpoint()) }
    var port by remember { mutableStateOf(WarpRegistration.defaultPort()) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showResetConfirmation by remember { mutableStateOf(false) }

    fun createAccount(forceNew: Boolean) {
        if (isSaving) return
        isSaving = true
        errorMessage = null
        scope.launch {
            try {
                val profileId = withContext(Dispatchers.IO) {
                    WarpRegistration.createAccount(endpoint, port, forceNew)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cloudflare WARP") },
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
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("UDP port") },
                singleLine = true,
                enabled = !isSaving,
            )
            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                onClick = { createAccount(false) },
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
                OutlinedButton(
                    onClick = { showResetConfirmation = true },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("حذف حساب ذخیره‌شده و ساخت دوباره")
                }
            }
            Text(
                text = "این گزینه اطلاعات حساب و کلیدهای ذخیره‌شده روی همین گوشی را پاک می‌کند و ثبت‌نام تازه می‌فرستد؛ حذف دستگاه قبلی از حساب سمت Cloudflare انجام نمی‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "ثبت‌نام از API غیررسمی و مستندنشدۀ عمومی Cloudflare استفاده می‌کند؛ پذیرش درخواست و اتصال از شبکه شما تأیید نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("حذف حساب ذخیره‌شده؟") },
            text = {
                Text("کلیدها و اطلاعات فعلی فقط از این گوشی پاک می‌شوند. دستگاه قبلی در حساب Cloudflare حذف نخواهد شد.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmation = false
                        createAccount(true)
                    },
                ) {
                    Text("حذف و ساخت دوباره")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}
