package io.nekohasekai.sfa.compose.screen.log

import androidx.lifecycle.viewModelScope
import io.nekohasekai.libbox.newStandaloneCommandClient
import io.nekohasekai.libbox.LogEntry
import io.nekohasekai.sfa.constant.Status
import io.nekohasekai.sfa.utils.AppLifecycleObserver
import io.nekohasekai.sfa.utils.CommandClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LogViewModel :
    BaseLogViewModel(),
    CommandClient.Handler {
    companion object {
        private val maxLines = 3000
    }

    private val bufferedLogs = ArrayDeque<LogEntryData>()
    private val commandClient =
        CommandClient(
            scope = viewModelScope,
            connectionType = CommandClient.ConnectionType.Log,
            handler = this,
        )
    private val serviceStatusFlow = MutableStateFlow(Status.Stopped)

    init {
        viewModelScope.launch {
            combine(AppLifecycleObserver.isForeground, serviceStatusFlow) { foreground, status ->
                foreground && status == Status.Started
            }.distinctUntilChanged().collect { shouldConnect ->
                if (shouldConnect) {
                    commandClient.connect()
                } else {
                    commandClient.disconnect()
                }
            }
        }
    }

    private fun processLogEntry(entry: LogEntry): LogEntryData {
        val priority = entry.level
        val level = LogLevel.entries.find { it.priority == priority } ?: LogLevel.Default
        return LogEntryData(logIdGenerator.incrementAndGet(), level, entry.message)
    }

    override fun updateServiceStatus(status: Status) {
        serviceStatusFlow.value = status
        _uiState.update { it.copy(serviceStatus = status) }

        when (status) {
            Status.Stopped, Status.Stopping -> {
                _uiState.update { it.copy(isConnected = false) }
            }

            else -> {}
        }
    }

    override fun onConnected() {
        _uiState.update { it.copy(isConnected = true) }
    }

    override fun onDisconnected() {
        _uiState.update { it.copy(isConnected = false) }
    }

    override fun setDefaultLogLevel(level: Int) {
        val logLevel = LogLevel.entries.find { it.priority == level } ?: error("Unknown log level: $level")
        viewModelScope.launch(Dispatchers.Main) {
            _uiState.update { it.copy(defaultLogLevel = logLevel) }
            updateDisplayedLogs()
        }
    }

    override fun clearLogs() {
        viewModelScope.launch(Dispatchers.Main) {
            allLogs.clear()
            bufferedLogs.clear()
            clearSelection()
            updateDisplayedLogs()
        }
    }

    override fun requestClearLogs() {
        viewModelScope.launch {
            val sent =
                withContext(Dispatchers.IO) {
                    runCatching {
                        checkNotNull(newStandaloneCommandClient()).use { it.clearLogs() }
                    }.isSuccess
                }
            // With the service stopped there is no broadcast to clear the UI,
            // so the local buffer is cleared directly.
            if (!sent) {
                clearLogs()
            }
        }
    }

    override fun appendLogs(message: List<LogEntry>) {
        if (message.isEmpty()) return
        val first = (message.size - maxLines).coerceAtLeast(0)
        val entries = message.subList(first, message.size).map(::processLogEntry)
        viewModelScope.launch(Dispatchers.Main) {
            val state = _uiState.value
            if (state.isPaused) {
                while (bufferedLogs.size + entries.size > maxLines) bufferedLogs.removeFirst()
                bufferedLogs.addAll(entries)
            } else if (appendLogEntries(entries, maxLines) && _autoScrollEnabled.value && !state.isSearchActive) {
                scrollToBottom()
            }
        }
    }

    override fun onPausedChanged(paused: Boolean) {
        if (paused || bufferedLogs.isEmpty()) return
        appendLogEntries(bufferedLogs, maxLines)
        bufferedLogs.clear()
    }

    override fun onCleared() {
        super.onCleared()
        commandClient.disconnect()
    }
}
