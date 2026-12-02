package com.example.domain

import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.FrequencyBucket
import com.example.data.model.HistoricalTrend
import com.example.data.model.IntegrityEvent
import com.example.data.model.IntegrityStatus
import com.example.data.model.RoundRecord
import com.example.data.model.SampleConfidence
import kotlin.math.pow
import kotlin.math.sqrt

object AnalyticsEngine {

    fun compute(
        roundsDesc: List<RoundRecord>,
        integrityEvents: List<IntegrityEvent>,
        targetWindowSize: Int = 100
    ): AnalyticsSnapshot {
        val windowRounds = roundsDesc.take(targetWindowSize.coerceAtLeast(10))
        val total = roundsDesc.size
        val validCount = roundsDesc.count { it.integrityStatus == IntegrityStatus.VALID.name }
        val flaggedCount = integrityEvents.size

        val totalEvaluated = (total + flaggedCount).coerceAtLeast(1)
        val qualityPct = if (total == 0 && flaggedCount == 0) {
            100f
        } else {
            ((validCount.toFloat() / totalEvaluated.toFloat()) * 100f).coerceIn(0f, 100f)
        }

        val progress = (windowRounds.size.toFloat() / targetWindowSize.toFloat()).coerceIn(0f, 1f)

        val confidence = when {
            windowRounds.size < 10 -> SampleConfidence.INSUFFICIENT
            windowRounds.size < 30 -> SampleConfidence.LOW
            windowRounds.size < 100 -> SampleConfidence.MODERATE
            qualityPct >= 85f -> SampleConfidence.HIGH
            else -> SampleConfidence.MODERATE
        }

        if (windowRounds.isEmpty()) {
            return AnalyticsSnapshot(
                totalRounds = 0,
                validRounds = 0,
                flaggedEvents = flaggedCount,
                targetWindowSize = targetWindowSize,
                analysisProgress = 0f,
                dataQualityPercent = qualityPct,
                sampleConfidence = SampleConfidence.INSUFFICIENT,
                buckets = emptyBuckets(),
                recentMultipliers = emptyList()
            )
        }

        val values = windowRounds.map { it.multiplier }
        val sorted = values.sorted()
        val mean = values.average()
        val median = if (sorted.size % 2 == 0) {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        } else {
            sorted[sorted.size / 2]
        }
        val minVal = sorted.first()
        val maxVal = sorted.last()
        val variance = values.sumOf { (it - mean).pow(2) } / values.size
        val stdDev = sqrt(variance)

        val sma10 = values.take(10).average()
        val chronological10 = values.take(10).reversed()
        val alpha = 2.0 / (10.0 + 1.0)
        var ema = chronological10.first()
        for (i in 1 until chronological10.size) {
            ema = alpha * chronological10[i] + (1.0 - alpha) * ema
        }

        val lowCount = values.count { it < 2.0 }
        val medCount = values.count { it >= 2.0 && it < 10.0 }
        val highCount = values.count { it >= 10.0 }
        val n = values.size.toFloat()

        // Streaks (roundsDesc is newest-first)
        var currentLowStreak = 0
        for (v in values) {
            if (v < 2.0) currentLowStreak++ else break
        }
        var currentHighStreak = 0
        for (v in values) {
            if (v >= 2.0) currentHighStreak++ else break
        }
        var maxLowStreak = 0
        var runningLow = 0
        for (v in values.reversed()) {
            if (v < 2.0) {
                runningLow++
                if (runningLow > maxLowStreak) maxLowStreak = runningLow
            } else {
                runningLow = 0
            }
        }

        val trend = when {
            values.size < 5 -> HistoricalTrend.BALANCED
            sma10 > mean * 1.12 -> HistoricalTrend.ELEVATED
            sma10 < mean * 0.88 -> HistoricalTrend.COOLING
            else -> HistoricalTrend.BALANCED
        }

        val b1 = values.count { it < 1.50 }
        val b2 = values.count { it >= 1.50 && it < 2.00 }
        val b3 = values.count { it >= 2.00 && it < 5.00 }
        val b4 = values.count { it >= 5.00 && it < 10.00 }
        val b5 = values.count { it >= 10.00 }

        val buckets = listOf(
            FrequencyBucket("<1.50x", b1, (b1 / n) * 100f),
            FrequencyBucket("1.50-1.99x", b2, (b2 / n) * 100f),
            FrequencyBucket("2.00-4.99x", b3, (b3 / n) * 100f),
            FrequencyBucket("5.00-9.99x", b4, (b4 / n) * 100f),
            FrequencyBucket("10.00x+", b5, (b5 / n) * 100f)
        )

        return AnalyticsSnapshot(
            totalRounds = total,
            validRounds = validCount,
            flaggedEvents = flaggedCount,
            targetWindowSize = targetWindowSize,
            analysisProgress = progress,
            dataQualityPercent = qualityPct,
            sampleConfidence = confidence,
            latestMultiplier = values.firstOrNull(),
            meanMultiplier = mean,
            medianMultiplier = median,
            minMultiplier = minVal,
            maxMultiplier = maxVal,
            stdDeviation = stdDev,
            sma10 = sma10,
            ema10 = ema,
            lowUnder2xCount = lowCount,
            lowUnder2xPct = (lowCount / n) * 100f,
            med2to10xCount = medCount,
            med2to10xPct = (medCount / n) * 100f,
            high10xPlusCount = highCount,
            high10xPlusPct = (highCount / n) * 100f,
            currentLowStreak = currentLowStreak,
            maxLowStreak = maxLowStreak,
            currentHighStreak = currentHighStreak,
            historicalTrend = trend,
            buckets = buckets,
            recentMultipliers = windowRounds.take(40)
        )
    }

    private fun emptyBuckets(): List<FrequencyBucket> = listOf(
        FrequencyBucket("<1.50x", 0, 0f),
        FrequencyBucket("1.50-1.99x", 0, 0f),
        FrequencyBucket("2.00-4.99x", 0, 0f),
        FrequencyBucket("5.00-9.99x", 0, 0f),
        FrequencyBucket("10.00x+", 0, 0f)
    )
}
