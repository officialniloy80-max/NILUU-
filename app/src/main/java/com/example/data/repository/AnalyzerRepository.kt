package com.example.data.repository

import com.example.data.local.RoundDao
import com.example.data.local.SettingsStore
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.BackendConfig
import com.example.data.model.ConnectionStatus
import com.example.data.model.DataSource
import com.example.data.model.HealthResponse
import com.example.data.model.IncomingRoundPayload
import com.example.data.model.IntegrityEvent
import com.example.data.model.IntegrityStatus
import com.example.data.model.RoundRecord
import com.example.data.model.RoundSubmitRequest
import com.example.data.network.LiveWebSocketClient
import com.example.data.network.NetworkClientFactory
import com.example.domain.AnalyticsEngine
import com.example.domain.DataIntegrityValidator
import com.example.domain.ValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AnalyzerRepository(
    private val roundDao: RoundDao,
    private val settingsStore: SettingsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val roundsFlow: Flow<List<RoundRecord>> = roundDao.observeAllRounds()
    val integrityEventsFlow: Flow<List<IntegrityEvent>> = roundDao.observeIntegrityEvents()
    val configFlow: StateFlow<BackendConfig> = settingsStore.configFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = BackendConfig()
    )

    private val _overlayActive = MutableStateFlow(false)
    val overlayActive: StateFlow<Boolean> = _overlayActive.asStateFlow()

    private val _restStatus = MutableStateFlow<ConnectionStatus?>(null)

    private val webSocketClient = LiveWebSocketClient(
        onRoundReceived = { payload, raw ->
            scope.launch {
                val src = when (payload.source?.uppercase()) {
                    "WEB_READER" -> DataSource.WEB_READER
                    "REST_API" -> DataSource.REST_API
                    "MANUAL" -> DataSource.MANUAL
                    else -> DataSource.WEBSOCKET
                }
                ingestPayload(payload, src, raw)
            }
        },
        onMalformedMessage = { raw, reason ->
            scope.launch {
                roundDao.insertIntegrityEvent(
                    IntegrityEvent(
                        roundId = null,
                        rawPayload = raw.take(300),
                        status = IntegrityStatus.INVALID_NUMBER.name,
                        reason = reason,
                        source = DataSource.WEBSOCKET.name
                    )
                )
            }
        }
    )

    val connectionStatus: StateFlow<ConnectionStatus> = combine(
        webSocketClient.connectionStatus,
        _restStatus
    ) { wsStatus, restStatus ->
        when {
            wsStatus is ConnectionStatus.Connected || wsStatus is ConnectionStatus.Connecting -> wsStatus
            wsStatus is ConnectionStatus.Error -> wsStatus
            restStatus != null -> restStatus
            else -> wsStatus
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = ConnectionStatus.Disconnected
    )

    val analyticsSnapshot: StateFlow<AnalyticsSnapshot> = combine(
        roundsFlow,
        integrityEventsFlow,
        configFlow
    ) { rounds, events, config ->
        AnalyticsEngine.compute(
            roundsDesc = rounds,
            integrityEvents = events,
            targetWindowSize = config.analysisWindowSize
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = AnalyticsSnapshot()
    )

    fun setOverlayActive(active: Boolean) {
        _overlayActive.value = active
    }

    fun connectWebSocket() {
        val cfg = configFlow.value
        _restStatus.value = null
        webSocketClient.connect(cfg.websocketUrl, cfg.apiToken)
    }

    fun disconnectWebSocket() {
        _restStatus.value = null
        webSocketClient.disconnect()
        webSocketClient.resetErrorToDisconnected()
    }

    suspend fun testBackendHealth(): Result<HealthResponse> {
        val cfg = settingsStore.configFlow.first()
        _restStatus.value = ConnectionStatus.Connecting(cfg.baseUrl)
        return try {
            val api = NetworkClientFactory.buildFastApiService(cfg.baseUrl, cfg.apiToken)
            val start = System.currentTimeMillis()
            val health = api.getHealth()
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            _restStatus.value = ConnectionStatus.Connected(cfg.baseUrl, latencyMs = latency)
            Result.success(health)
        } catch (e: Exception) {
            val err = e.message ?: "Unable to reach FastAPI backend"
            _restStatus.value = ConnectionStatus.Error(err, cfg.baseUrl)
            Result.failure(e)
        }
    }

    suspend fun syncFromBackend(limit: Int = 100): Result<Int> {
        val cfg = settingsStore.configFlow.first()
        _restStatus.value = ConnectionStatus.Connecting(cfg.baseUrl)
        return try {
            val api = NetworkClientFactory.buildFastApiService(cfg.baseUrl, cfg.apiToken)
            val start = System.currentTimeMillis()
            val response = api.getRounds(limit)
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            var inserted = 0
            response.rounds.forEach { payload ->
                if (ingestPayload(payload, DataSource.REST_API, payload.toString())) {
                    inserted++
                }
            }
            _restStatus.value = ConnectionStatus.Connected(cfg.baseUrl, latencyMs = latency)
            Result.success(inserted)
        } catch (e: Exception) {
            val err = e.message ?: "Backend sync failed"
            _restStatus.value = ConnectionStatus.Error(err, cfg.baseUrl)
            Result.failure(e)
        }
    }

    suspend fun recordObservedRound(
        multiplier: Double,
        roundId: String? = null,
        source: DataSource = DataSource.MANUAL,
        pushToBackend: Boolean = false
    ): Boolean {
        val now = System.currentTimeMillis()
        val resolvedId = roundId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "R-${now}-${(100..999).random()}"
        val payload = IncomingRoundPayload(
            roundId = resolvedId,
            multiplier = multiplier,
            timestampMs = now,
            source = source.name
        )
        val accepted = ingestPayload(payload, source, payload.toString())
        if (accepted && pushToBackend) {
            val cfg = configFlow.value
            runCatching {
                val api = NetworkClientFactory.buildFastApiService(cfg.baseUrl, cfg.apiToken)
                api.submitRound(
                    RoundSubmitRequest(
                        roundId = resolvedId,
                        multiplier = multiplier,
                        timestampMs = now,
                        source = source.name
                    )
                )
            }
        }
        return accepted
    }

    suspend fun ingestWebReaderMultipliers(multipliers: List<Double>, pushToBackend: Boolean = false): Int {
        var added = 0
        val baseTime = System.currentTimeMillis()
        multipliers.forEachIndexed { index, value ->
            // Deterministic hash-like ID per session observation window or unique timestamped ID
            val ts = baseTime - ((multipliers.size - 1 - index) * 1000L)
            val id = "WEB-${ts}-${(value * 100).toInt()}"
            val payload = IncomingRoundPayload(
                roundId = id,
                multiplier = value,
                timestampMs = ts,
                source = DataSource.WEB_READER.name
            )
            if (ingestPayload(payload, DataSource.WEB_READER, "web_dom:$value")) {
                added++
                if (pushToBackend) {
                    val cfg = configFlow.value
                    runCatching {
                        val api = NetworkClientFactory.buildFastApiService(cfg.baseUrl, cfg.apiToken)
                        api.submitRound(
                            RoundSubmitRequest(
                                roundId = id,
                                multiplier = value,
                                timestampMs = ts,
                                source = DataSource.WEB_READER.name
                            )
                        )
                    }
                }
            }
        }
        return added
    }

    private suspend fun ingestPayload(
        payload: IncomingRoundPayload,
        source: DataSource,
        rawPayload: String
    ): Boolean {
        val latest = roundDao.getLatestRound()
        val existingIds = if (payload.roundId != null && roundDao.findByRoundId(payload.roundId.trim()) != null) {
            setOf(payload.roundId.trim())
        } else {
            emptySet()
        }

        return when (val result = DataIntegrityValidator.validate(
            payload = payload,
            source = source,
            existingRoundIds = existingIds,
            latestTimestampMs = latest?.timestampMs,
            rawPayload = rawPayload
        )) {
            is ValidationResult.Accepted -> {
                val rowId = roundDao.insertRound(result.record)
                result.warningEvent?.let { roundDao.insertIntegrityEvent(it) }
                rowId != -1L
            }
            is ValidationResult.Rejected -> {
                roundDao.insertIntegrityEvent(result.event)
                false
            }
        }
    }

    suspend fun updateBackendConfig(
        baseUrl: String,
        websocketUrl: String,
        apiToken: String,
        targetWebsiteUrl: String,
        windowSize: Int,
        overlayOpacity: Float,
        strictPrivacyMode: Boolean
    ) {
        settingsStore.updateBackendConfig(
            baseUrl = baseUrl,
            websocketUrl = websocketUrl,
            apiToken = apiToken,
            targetWebsiteUrl = targetWebsiteUrl,
            windowSize = windowSize,
            overlayOpacity = overlayOpacity,
            strictPrivacyMode = strictPrivacyMode
        )
    }

    suspend fun clearHistory() {
        roundDao.clearAllRounds()
    }

    suspend fun clearIntegrityEvents() {
        roundDao.clearIntegrityEvents()
    }
}
