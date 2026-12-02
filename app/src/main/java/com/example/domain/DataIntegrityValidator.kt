package com.example.domain

import com.example.data.model.DataSource
import com.example.data.model.IncomingRoundPayload
import com.example.data.model.IntegrityEvent
import com.example.data.model.IntegrityStatus
import com.example.data.model.RoundRecord
import kotlin.math.roundToLong

sealed class ValidationResult {
    data class Accepted(
        val record: RoundRecord,
        val warningEvent: IntegrityEvent? = null
    ) : ValidationResult()

    data class Rejected(
        val event: IntegrityEvent
    ) : ValidationResult()
}

object DataIntegrityValidator {

    private const val MIN_VALID_MULTIPLIER = 1.00
    private const val MAX_REASONABLE_MULTIPLIER = 1_000_000.0
    private const val MAX_FUTURE_DRIFT_MS = 5 * 60 * 1000L
    private const val LARGE_TIME_GAP_MS = 30 * 60 * 1000L

    fun validate(
        payload: IncomingRoundPayload,
        source: DataSource,
        existingRoundIds: Set<String>,
        latestTimestampMs: Long?,
        nowMs: Long = System.currentTimeMillis(),
        rawPayload: String = ""
    ): ValidationResult {
        val roundId = payload.roundId?.trim().orEmpty()
        if (roundId.isEmpty()) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = null,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.MISSING_FIELD.name,
                    reason = "Missing or blank round_id in incoming payload.",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        val mult = payload.multiplier
        if (mult == null) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = roundId,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.MISSING_FIELD.name,
                    reason = "Missing multiplier field for round $roundId.",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        if (mult.isNaN() || mult.isInfinite()) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = roundId,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.INVALID_NUMBER.name,
                    reason = "Non-finite multiplier value ($mult) detected.",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        if (mult < MIN_VALID_MULTIPLIER || mult > MAX_REASONABLE_MULTIPLIER) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = roundId,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.OUT_OF_RANGE.name,
                    reason = "Multiplier ${mult}x outside valid bounds [1.00x .. 1,000,000x].",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        if (existingRoundIds.contains(roundId)) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = roundId,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.DUPLICATE.name,
                    reason = "Duplicate round_id ($roundId) ignored to preserve statistical accuracy.",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        val timestamp = payload.timestampMs ?: nowMs
        if (timestamp <= 0L || timestamp > nowMs + MAX_FUTURE_DRIFT_MS) {
            return ValidationResult.Rejected(
                IntegrityEvent(
                    roundId = roundId,
                    rawPayload = rawPayload.ifEmpty { payload.toString() },
                    status = IntegrityStatus.TIMESTAMP_GAP.name,
                    reason = "Invalid or future timestamp ($timestamp) detected.",
                    source = source.name,
                    detectedAtMs = nowMs
                )
            )
        }

        val normalizedMult = (mult * 100.0).roundToLong() / 100.0
        var status = IntegrityStatus.VALID
        var warning: IntegrityEvent? = null

        if (latestTimestampMs != null && timestamp - latestTimestampMs > LARGE_TIME_GAP_MS) {
            status = IntegrityStatus.TIMESTAMP_GAP
            warning = IntegrityEvent(
                roundId = roundId,
                rawPayload = rawPayload.ifEmpty { payload.toString() },
                status = IntegrityStatus.TIMESTAMP_GAP.name,
                reason = "Detected >30m feed gap since previous stored round; intermediate rounds may be missing.",
                source = source.name,
                detectedAtMs = nowMs
            )
        }

        val record = RoundRecord(
            roundId = roundId,
            multiplier = normalizedMult,
            timestampMs = timestamp,
            source = source.name,
            integrityStatus = status.name
        )
        return ValidationResult.Accepted(record = record, warningEvent = warning)
    }
}
