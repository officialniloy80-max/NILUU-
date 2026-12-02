package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NiloyAviatorApp
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.BackendConfig
import com.example.data.model.ConnectionStatus
import com.example.data.model.DataSource
import com.example.data.model.IntegrityEvent
import com.example.data.model.RoundRecord
import com.example.overlay.FloatingOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatusBannerMessage(
    val text: String,
    val isError: Boolean = false
)

class AnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NiloyAviatorApp
    private val repository = app.repository

    val rounds: StateFlow<List<RoundRecord>> = repository.roundsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val integrityEvents: StateFlow<List<IntegrityEvent>> = repository.integrityEventsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val analytics: StateFlow<AnalyticsSnapshot> = repository.analyticsSnapshot
    val connectionStatus: StateFlow<ConnectionStatus> = repository.connectionStatus
    val backendConfig: StateFlow<BackendConfig> = repository.configFlow
    val overlayActive: StateFlow<Boolean> = repository.overlayActive

    private val _bannerMessage = MutableStateFlow<StatusBannerMessage?>(null)
    val bannerMessage: StateFlow<StatusBannerMessage?> = _bannerMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun connectLiveStream() {
        repository.connectWebSocket()
        _bannerMessage.value = StatusBannerMessage("Connecting to ${backendConfig.value.websocketUrl}...")
    }

    fun disconnectLiveStream() {
        repository.disconnectWebSocket()
        _bannerMessage.value = StatusBannerMessage("Live WebSocket stream disconnected.")
    }

    fun testBackendConnection() {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.testBackendHealth()
            _isSyncing.value = false
            result.onSuccess { health ->
                _bannerMessage.value = StatusBannerMessage(
                    "FastAPI connected (${health.status.uppercase()} • ${health.roundsStored} rounds on server)"
                )
            }.onFailure { err ->
                _bannerMessage.value = StatusBannerMessage(
                    "Backend unreachable: ${err.message ?: "Check FastAPI URL & server status"}",
                    isError = true
                )
            }
        }
    }

    fun syncRoundsFromBackend() {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.syncFromBackend(backendConfig.value.analysisWindowSize)
            _isSyncing.value = false
            result.onSuccess { count ->
                _bannerMessage.value = StatusBannerMessage("Synced $count new validated rounds from FastAPI.")
            }.onFailure { err ->
                _bannerMessage.value = StatusBannerMessage(
                    "Sync error: ${err.message ?: "Unable to fetch rounds"}",
                    isError = true
                )
            }
        }
    }

    fun recordManualRound(multiplierText: String, pushToBackend: Boolean = true) {
        val cleaned = multiplierText.trim().replace("x", "", ignoreCase = true)
        val parsed = cleaned.toDoubleOrNull()
        if (parsed == null) {
            _bannerMessage.value = StatusBannerMessage(
                "Enter a valid numeric multiplier (e.g. 2.45).",
                isError = true
            )
            return
        }
        viewModelScope.launch {
            val accepted = repository.recordObservedRound(
                multiplier = parsed,
                source = DataSource.MANUAL,
                pushToBackend = pushToBackend
            )
            if (accepted) {
                _bannerMessage.value = StatusBannerMessage("Recorded observed round ${String.format("%.2fx", parsed)}.")
            } else {
                _bannerMessage.value = StatusBannerMessage(
                    "Round rejected by Data Integrity Validator (check range >= 1.00x).",
                    isError = true
                )
            }
        }
    }

    fun ingestWebReaderMultipliers(values: List<Double>, pushToBackend: Boolean = false) {
        if (values.isEmpty()) return
        viewModelScope.launch {
            val added = repository.ingestWebReaderMultipliers(values, pushToBackend = pushToBackend)
            if (added > 0) {
                _bannerMessage.value = StatusBannerMessage("Imported $added public round(s) from Web Reader.")
            }
        }
    }

    fun saveBackendConfig(
        baseUrl: String,
        websocketUrl: String,
        apiToken: String,
        targetWebsiteUrl: String,
        windowSize: Int,
        overlayOpacity: Float,
        strictPrivacyMode: Boolean
    ) {
        viewModelScope.launch {
            repository.updateBackendConfig(
                baseUrl = baseUrl,
                websocketUrl = websocketUrl,
                apiToken = apiToken,
                targetWebsiteUrl = targetWebsiteUrl,
                windowSize = windowSize,
                overlayOpacity = overlayOpacity,
                strictPrivacyMode = strictPrivacyMode
            )
            _bannerMessage.value = StatusBannerMessage("Configuration saved.")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _bannerMessage.value = StatusBannerMessage("Local round history cleared.")
        }
    }

    fun clearIntegrityEvents() {
        viewModelScope.launch {
            repository.clearIntegrityEvents()
            _bannerMessage.value = StatusBannerMessage("Integrity audit log cleared.")
        }
    }

    fun hasOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(app)
    }

    fun startFloatingOverlay(): Boolean {
        if (!Settings.canDrawOverlays(app)) {
            _bannerMessage.value = StatusBannerMessage(
                "Grant 'Display over other apps' permission to launch NILOY AVIATOR BOT overlay.",
                isError = true
            )
            return false
        }
        val intent = Intent(app, FloatingOverlayService::class.java).apply {
            action = FloatingOverlayService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            app.startForegroundService(intent)
        } else {
            app.startService(intent)
        }
        _bannerMessage.value = StatusBannerMessage("NILOY AVIATOR BOT floating overlay started.")
        return true
    }

    fun stopFloatingOverlay() {
        val intent = Intent(app, FloatingOverlayService::class.java).apply {
            action = FloatingOverlayService.ACTION_STOP
        }
        app.startService(intent)
        _bannerMessage.value = StatusBannerMessage("Floating overlay stopped.")
    }

    fun buildCsvExport(): String {
        val header = "round_id,multiplier,timestamp_ms,source,integrity_status"
        val rows = rounds.value.joinToString("\n") { r ->
            "${r.roundId},${r.multiplier},${r.timestampMs},${r.source},${r.integrityStatus}"
        }
        return "$header\n$rows"
    }
}
