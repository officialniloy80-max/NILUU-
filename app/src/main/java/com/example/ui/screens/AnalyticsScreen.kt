package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.IntegrityEvent
import com.example.ui.components.FrequencyDistributionPanel
import com.example.ui.components.NeonMetricCard
import com.example.ui.components.NonPredictionDisclaimerCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    snapshot: AnalyticsSnapshot,
    integrityEvents: List<IntegrityEvent>,
    onClearIntegrityEvents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ANALYTICS ENGINE & INTEGRITY",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Descriptive frequency distribution, rolling averages, volatility & payload validation audit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item {
                FrequencyDistributionPanel(buckets = snapshot.buckets)
            }

            // Statistical Volatility & Bounds Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonMetricCard(
                            label = "Std Deviation",
                            value = if (snapshot.totalRounds > 0) String.format("%.2f", snapshot.stdDeviation) else "--",
                            subtitle = "Historical dispersion",
                            accentColor = NeonBlue,
                            icon = Icons.Outlined.ShowChart,
                            modifier = Modifier.weight(1f)
                        )
                        NeonMetricCard(
                            label = "Min / Max",
                            value = if (snapshot.totalRounds > 0) String.format("%.2fx", snapshot.maxMultiplier) else "--",
                            subtitle = if (snapshot.totalRounds > 0) "Min: ${String.format("%.2fx", snapshot.minMultiplier)}" else "No samples",
                            accentColor = NeonGreen,
                            icon = Icons.Outlined.ShowChart,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonMetricCard(
                            label = "2x - 9.99x Band",
                            value = "${snapshot.med2to10xPct.roundToInt()}%",
                            subtitle = "${snapshot.med2to10xCount} observed rounds",
                            accentColor = NeonBlue,
                            icon = Icons.Outlined.VerifiedUser,
                            modifier = Modifier.weight(1f)
                        )
                        NeonMetricCard(
                            label = "Integrity Score",
                            value = "${snapshot.dataQualityPercent.roundToInt()}%",
                            subtitle = "${snapshot.validRounds} valid / ${snapshot.flaggedEvents} flagged",
                            accentColor = if (snapshot.dataQualityPercent >= 85f) NeonGreen else NeonAmber,
                            icon = Icons.Outlined.VerifiedUser,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Integrity Audit Log Header
            item {
                Surface(
                    color = ObsidianCard,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReportProblem,
                                contentDescription = "Integrity alerts",
                                tint = if (integrityEvents.isEmpty()) NeonGreen else NeonAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "DATA INTEGRITY AUDIT LOG",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${integrityEvents.size} anomaly / rejection event(s) logged",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (integrityEvents.isNotEmpty()) {
                            IconButton(
                                onClick = onClearIntegrityEvents,
                                modifier = Modifier.testTag("clear_integrity_log_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Clear integrity audit log",
                                    tint = NeonCrimson
                                )
                            }
                        }
                    }
                }
            }

            if (integrityEvents.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All inspected payloads passed schema, range [1.00x..1,000,000x], duplicate, and timestamp integrity checks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(integrityEvents.take(40), key = { it.id }) { event ->
                    Surface(
                        color = ObsidianElevated,
                        shape = MaterialTheme.shapes.small,
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${event.status} • ${event.source}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = NeonAmber
                                )
                                Text(
                                    text = timeFormatter.format(Date(event.detectedAtMs)),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = event.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            item {
                NonPredictionDisclaimerCard()
            }
        }
    }
}
