package io.nekohasekai.sfa.compose.screen.tools

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WarpEndpointCandidate(
    val address: String,
    val port: Int,
)

data class WarpEndpointScanResult(
    val address: String,
    val port: Int,
    val status: String,
    val detail: String,
)

data class WarpEndpointScanState(
    val isScanning: Boolean = false,
    val currentIndex: Int = 0,
    val total: Int = 28,
    val results: List<WarpEndpointScanResult> = emptyList(),
    val message: String? = null,
    val selected: WarpEndpointCandidate? = null,
)

object WarpEndpointScanner {
    private val _state = MutableStateFlow(WarpEndpointScanState())
    val state: StateFlow<WarpEndpointScanState> = _state.asStateFlow()

    // One representative address per /24, not an exhaustive scan of every host.
    // 162.159.192.0/24 is documented for consumer WARP. Other ranges have
    // mixed Cloudflare One/community evidence and are not all verified as
    // consumer WireGuard ingress ranges.
    val candidates: List<WarpEndpointCandidate> = listOf(
        "162.159.192.1",
        "162.159.193.1",
        "162.159.195.1",
        "188.114.96.1",
        "188.114.97.1",
        "188.114.98.1",
        "188.114.99.1",
    ).flatMap { address ->
        listOf(2408, 500, 1701, 4500).map { port ->
            WarpEndpointCandidate(address, port)
        }
    }

    @Volatile
    private var handshakeSignal: CompletableDeferred<Unit>? = null

    @Volatile
    private var scanCandidates: List<WarpEndpointCandidate> = candidates

    fun requestStart(firstCandidate: WarpEndpointCandidate? = null) {
        handshakeSignal = null
        scanCandidates = (listOfNotNull(firstCandidate) + candidates)
            .distinctBy { "${it.address}:${it.port}" }
        // A new scan replaces the previous report. Keeping every historical
        // result caused the Compose screen to retain an unbounded list.
        _state.value = WarpEndpointScanState(
            isScanning = true,
            currentIndex = 0,
            total = scanCandidates.size,
            results = emptyList(),
            message = "آماده‌سازی اسکن endpointها",
            selected = null,
        )
    }

    fun candidatesForScan(): List<WarpEndpointCandidate> = scanCandidates

    fun prioritizeCandidate(candidate: WarpEndpointCandidate) {
        scanCandidates = (listOf(candidate) + scanCandidates)
            .distinctBy { "${it.address}:${it.port}" }
        _state.value = _state.value.copy(total = scanCandidates.size)
    }

    fun beginAttempt(index: Int, candidate: WarpEndpointCandidate): CompletableDeferred<Unit> {
        val signal = CompletableDeferred<Unit>()
        handshakeSignal = signal
        _state.value = _state.value.copy(
            currentIndex = index + 1,
            message = "بررسی ${candidate.address}:${candidate.port}",
        )
        return signal
    }

    fun onDebugMessage(message: String) {
        if (message.contains("received handshake response", ignoreCase = true) ||
            message.contains("handshake response received", ignoreCase = true)) {
            handshakeSignal?.complete(Unit)
        }
    }

    fun record(candidate: WarpEndpointCandidate, status: String, detail: String) {
        _state.value = _state.value.copy(
            results = (_state.value.results + WarpEndpointScanResult(
                candidate.address,
                candidate.port,
                status,
                detail,
            )).takeLast(32),
        )
    }

    fun finishSuccess(candidate: WarpEndpointCandidate) {
        handshakeSignal = null
        _state.value = _state.value.copy(
            isScanning = false,
            message = "Endpoint سالم پیدا شد: ${candidate.address}:${candidate.port}",
            selected = candidate,
        )
    }

    fun finishNoEndpoint() {
        handshakeSignal = null
        _state.value = _state.value.copy(
            isScanning = false,
            message = "هیچ endpoint پاسخ نداد",
        )
    }

    fun fail(message: String) {
        handshakeSignal = null
        _state.value = _state.value.copy(
            isScanning = false,
            message = message,
        )
    }
}
