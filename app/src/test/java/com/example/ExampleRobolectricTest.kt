package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSource
import com.example.data.model.IncomingRoundPayload
import com.example.data.model.IntegrityEvent
import com.example.data.model.IntegrityStatus
import com.example.data.model.RoundRecord
import com.example.data.model.SampleConfidence
import com.example.domain.AnalyticsEngine
import com.example.domain.DataIntegrityValidator
import com.example.domain.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Niloy Aviator Analyzer", appName)
    }

    @Test
    fun `validator rejects invalid and duplicate rounds`() {
        val missingId = DataIntegrityValidator.validate(
            payload = IncomingRoundPayload(roundId = "", multiplier = 2.5),
            source = DataSource.WEBSOCKET,
            existingRoundIds = emptySet(),
            latestTimestampMs = null
        )
        assertTrue(missingId is ValidationResult.Rejected)

        val underOne = DataIntegrityValidator.validate(
            payload = IncomingRoundPayload(roundId = "R1", multiplier = 0.85),
            source = DataSource.WEBSOCKET,
            existingRoundIds = emptySet(),
            latestTimestampMs = null
        )
        assertTrue(underOne is ValidationResult.Rejected)
        assertEquals(IntegrityStatus.OUT_OF_RANGE.name, (underOne as ValidationResult.Rejected).event.status)

        val duplicate = DataIntegrityValidator.validate(
            payload = IncomingRoundPayload(roundId = "R1", multiplier = 2.10),
            source = DataSource.REST_API,
            existingRoundIds = setOf("R1"),
            latestTimestampMs = null
        )
        assertTrue(duplicate is ValidationResult.Rejected)
        assertEquals(IntegrityStatus.DUPLICATE.name, (duplicate as ValidationResult.Rejected).event.status)
    }

    @Test
    fun `analytics engine calculates distributions and streaks accurately`() {
        val rounds = listOf(
            RoundRecord(roundId = "R5", multiplier = 1.20, timestampMs = 5000),
            RoundRecord(roundId = "R4", multiplier = 1.50, timestampMs = 4000),
            RoundRecord(roundId = "R3", multiplier = 12.00, timestampMs = 3000),
            RoundRecord(roundId = "R2", multiplier = 3.00, timestampMs = 2000),
            RoundRecord(roundId = "R1", multiplier = 1.80, timestampMs = 1000)
        )
        val snapshot = AnalyticsEngine.compute(
            roundsDesc = rounds,
            integrityEvents = listOf(
                IntegrityEvent(
                    roundId = "BAD",
                    rawPayload = "{}",
                    status = IntegrityStatus.MISSING_FIELD.name,
                    reason = "test",
                    source = "WS"
                )
            ),
            targetWindowSize = 100
        )

        assertEquals(5, snapshot.totalRounds)
        assertEquals(3, snapshot.lowUnder2xCount)
        assertEquals(1, snapshot.med2to10xCount)
        assertEquals(1, snapshot.high10xPlusCount)
        assertEquals(2, snapshot.currentLowStreak)
        assertEquals(SampleConfidence.INSUFFICIENT, snapshot.sampleConfidence)
        assertEquals(3.90, snapshot.meanMultiplier, 0.01)
    }
}
