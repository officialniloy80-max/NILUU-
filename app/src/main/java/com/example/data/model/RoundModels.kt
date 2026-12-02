package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class DataSource(val label: String) {
    WEBSOCKET("WS"),
    REST_API("REST"),
    WEB_READER("WEB"),
    MANUAL("MANUAL")
}

enum class IntegrityStatus(val label: String, val isHealthy: Boolean) {
    VALID("Valid", true),
    MISSING_FIELD("Missing Field", false),
    INVALID_NUMBER("Invalid Number", false),
    OUT_OF_RANGE("Out of Range", false),
    DUPLICATE("Duplicate Round", false),
    TIMESTAMP_GAP("Time Anomaly", false)
}

sealed class ConnectionStatus {
    data object Disconnected : ConnectionStatus()
    data class Connecting(val endpoint: String) : ConnectionStatus()
    data class Connected(val endpoint: String, val latencyMs: Long? = null, val lastMessageAt: Long = System.currentTimeMillis()) : ConnectionStatus()
    data class Error(val message: String, val endpoint: String? = null) : ConnectionStatus()

    val shortLabel: String
        get() = when (this) {
            is Connected -> "CONNECTED"
            is Connecting -> "CONNECTING"
            is Disconnected -> "DISCONNECTED"
            is Error -> "ERROR"
        }
}

@Entity(
    tableName = "round_records",
    indices = [Index(value = ["roundId"], unique = true)]
)
data class RoundRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: String,
    val multiplier: Double,
    val timestampMs: Long,
    val source: String = DataSource.WEBSOCKET.name,
    val integrityStatus: String = IntegrityStatus.VALID.name,
    val notes: String = ""
)

@Entity(tableName = "integrity_events")
data class IntegrityEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: String?,
    val rawPayload: String,
    val status: String,
    val reason: String,
    val source: String,
    val detectedAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class IncomingRoundPayload(
    @Json(name = "round_id") val roundId: String? = null,
    @Json(name = "multiplier") val multiplier: Double? = null,
    @Json(name = "timestamp_ms") val timestampMs: Long? = null,
    @Json(name = "source") val source: String? = null
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String = "ok",
    @Json(name = "service") val service: String = "",
    @Json(name = "version") val version: String = "",
    @Json(name = "rounds_stored") val roundsStored: Int = 0
)

@JsonClass(generateAdapter = true)
data class RoundsListResponse(
    @Json(name = "rounds") val rounds: List<IncomingRoundPayload> = emptyList(),
    @Json(name = "count") val count: Int = 0
)

@JsonClass(generateAdapter = true)
data class RoundSubmitRequest(
    @Json(name = "round_id") val roundId: String,
    @Json(name = "multiplier") val multiplier: Double,
    @Json(name = "timestamp_ms") val timestampMs: Long,
    @Json(name = "source") val source: String
)

enum class SampleConfidence(val label: String, val description: String) {
    INSUFFICIENT("Insufficient", "Need at least 10 valid rounds for baseline descriptive statistics."),
    LOW("Low Sample", "Early descriptive signal (<30 rounds). High variance expected."),
    MODERATE("Moderate Sample", "Representative rolling window (30–99 rounds)."),
    HIGH("High Sample", "Robust historical window (100+ rounds) with strong data integrity.")
}

enum class HistoricalTrend(val label: String) {
    COOLING("Below Rolling Avg"),
    BALANCED("Near Rolling Avg"),
    ELEVATED("Above Rolling Avg")
}

data class FrequencyBucket(
    val label: String,
    val count: Int,
    val percentage: Float
)

data class AnalyticsSnapshot(
    val totalRounds: Int = 0,
    val validRounds: Int = 0,
    val flaggedEvents: Int = 0,
    val targetWindowSize: Int = 100,
    val analysisProgress: Float = 0f,
    val dataQualityPercent: Float = 100f,
    val sampleConfidence: SampleConfidence = SampleConfidence.INSUFFICIENT,
    val latestMultiplier: Double? = null,
    val meanMultiplier: Double = 0.0,
    val medianMultiplier: Double = 0.0,
    val minMultiplier: Double = 0.0,
    val maxMultiplier: Double = 0.0,
    val stdDeviation: Double = 0.0,
    val sma10: Double = 0.0,
    val ema10: Double = 0.0,
    val lowUnder2xCount: Int = 0,
    val lowUnder2xPct: Float = 0f,
    val med2to10xCount: Int = 0,
    val med2to10xPct: Float = 0f,
    val high10xPlusCount: Int = 0,
    val high10xPlusPct: Float = 0f,
    val currentLowStreak: Int = 0,
    val maxLowStreak: Int = 0,
    val currentHighStreak: Int = 0,
    val historicalTrend: HistoricalTrend = HistoricalTrend.BALANCED,
    val buckets: List<FrequencyBucket> = emptyList(),
    val recentMultipliers: List<RoundRecord> = emptyList()
)

data class BackendConfig(
    val baseUrl: String = "http://10.0.2.2:8000",
    val websocketUrl: String = "ws://10.0.2.2:8000/ws/live",
    val apiToken: String = "",
    val targetWebsiteUrl: String = "https://6uyhgljk.com/game/action/41172",
    val analysisWindowSize: Int = 100,
    val overlayOpacity: Float = 0.94f,
    val strictPrivacyMode: Boolean = true
)
