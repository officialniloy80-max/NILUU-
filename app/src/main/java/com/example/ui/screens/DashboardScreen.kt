package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.ConnectionStatus
import com.example.data.model.RoundRecord
import com.example.data.model.SampleConfidence
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.ManualRoundDialog
import com.example.ui.components.MultiplierChip
import com.example.ui.components.MultiplierTrajectoryCanvas
import com.example.ui.components.NeonMetricCard
import com.example.ui.components.NonPredictionDisclaimerCard
import com.example.ui.components.multiplierTierColor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    snapshot: AnalyticsSnapshot,
    rounds: List<RoundRecord>,
    connectionStatus: ConnectionStatus,
    overlayActive: Boolean,
    isSyncing: Boolean,
    onConnectStream: () -> Unit,
    onDisconnectStream: () -> Unit,
    onSyncRest: () -> Unit,
    onToggleOverlay: () -> Unit,
    onRecordManualRound: (String, Boolean) -> Unit,
    onNavigateToWebReader: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showManualDialog by remember { mutableStateOf(false) }

    if (showManualDialog) {
        ManualRoundDialog(
            onDismiss = { showManualDialog = false },
            onSubmit = { value, push ->
                onRecordManualRound(value, push)
                showManualDialog = false
            }
        )
    }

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Telemetry Banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(NeonGreen.copy(alpha = 0.55f), NeonBlue.copy(alpha = 0.55f)))
                    ),
                    color = ObsidianCard
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_telemetry_banner),
                            contentDescription = "Niloy Aviator live telemetry radar banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            alpha = 0.5f
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBlack.copy(alpha = 0.55f),
                                            ObsidianBlack.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NILOY AVIATOR BOT",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = NeonGreen
                                    )
                                    Text(
                                        text = "Real-Time Public Telemetry & Integrity HUD",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                ConnectionStatusPill(status = connectionStatus)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "LATEST OBSERVED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    val latest = snapshot.latestMultiplier
                                    Text(
                                        text = latest?.let { String.format("%.2fx", it) } ?: "--",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 34.sp,
                                        color = latest?.let { multiplierTierColor(it) } ?: TextPrimary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val isConnectedOrConnecting =
                                        connectionStatus is ConnectionStatus.Connected ||
                                            connectionStatus is ConnectionStatus.Connecting
                                    Button(
                                        onClick = if (isConnectedOrConnecting) onDisconnectStream else onConnectStream,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isConnectedOrConnecting) NeonCrimson else NeonGreen,
                                            contentColor = ObsidianBlack
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("ws_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isConnectedOrConnecting) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = if (isConnectedOrConnecting) "Disconnect live stream" else "Connect live stream",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isConnectedOrConnecting) "Stop WS" else "Live WS",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onSyncRest,
                                        enabled = !isSyncing,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("rest_sync_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Sync REST API",
                                            tint = NeonBlue,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Connection error detail if any
            if (connectionStatus is ConnectionStatus.Error) {
                item {
                    Surface(
                        color = NeonCrimson.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Stream Error: ${connectionStatus.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Quick Actions Row (Floating Overlay + Web Reader + Manual Log)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onToggleOverlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (overlayActive) NeonBlue else ObsidianElevated,
                            contentColor = if (overlayActive) ObsidianBlack else NeonBlue
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, NeonBlue.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
                            .testTag("overlay_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Toggle floating overlay",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (overlayActive) "Overlay ON" else "Overlay HUD",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToWebReader,
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonGreen.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_web_reader_button")
                    ) {
                        Text(
                            text = "Web Reader",
                            color = NeonGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_manual_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Log observed round",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Recent Multipliers Ribbon
            item {
                Surface(
                    color = ObsidianCard,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "INCOMING ROUND STREAM",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${rounds.size} saved",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = NeonBlue
                            )
                        }
                        if (rounds.isEmpty()) {
                            Text(
                                text = "No historical rounds recorded yet. Connect your FastAPI server, open the authorized Web Reader, or tap + to record an observed round.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(rounds.take(20), key = { it.id }) { round ->
                                    MultiplierChip(multiplier = round.multiplier)
                                }
                            }
                        }
                    }
                }
            }

            // Trajectory Chart
            item {
                MultiplierTrajectoryCanvas(
                    roundsDesc = rounds,
                    sma10 = snapshot.sma10
                )
            }

            // Key Telemetry Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonMetricCard(
                            label = "Mean / Median",
                            value = if (snapshot.totalRounds > 0) String.format("%.2fx", snapshot.meanMultiplier) else "--",
                            subtitle = if (snapshot.totalRounds > 0) "Med: ${String.format("%.2fx", snapshot.medianMultiplier)}" else "No samples",
                            accentColor = NeonBlue,
                            icon = Icons.Outlined.Analytics,
                            modifier = Modifier.weight(1f)
                        )
                        NeonMetricCard(
                            label = "Low (<2.00x)",
                            value = "${snapshot.lowUnder2xPct.roundToInt()}%",
                            subtitle = "Streak: ${snapshot.currentLowStreak} (Max ${snapshot.maxLowStreak})",
                            accentColor = NeonCrimson,
                            icon = Icons.Outlined.Speed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonMetricCard(
                            label = "High (10.00x+)",
                            value = "${snapshot.high10xPlusPct.roundToInt()}%",
                            subtitle = "${snapshot.high10xPlusCount} rounds • Max ${String.format("%.1fx", snapshot.maxMultiplier)}",
                            accentColor = NeonGreen,
                            icon = Icons.Outlined.Bolt,
                            modifier = Modifier.weight(1f)
                        )
                        NeonMetricCard(
                            label = "Rolling EMA10",
                            value = if (snapshot.totalRounds > 0) String.format("%.2fx", snapshot.ema10) else "--",
                            subtitle = snapshot.historicalTrend.label,
                            accentColor = NeonAmber,
                            icon = Icons.Outlined.Timeline,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Analysis Progress + Data Quality & Sample Confidence Card
            item {
                Surface(
                    color = ObsidianCard,
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ANALYSIS PROGRESS & DATA INTEGRITY",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${snapshot.totalRounds.coerceAtMost(snapshot.targetWindowSize)} / ${snapshot.targetWindowSize}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = NeonBlue
                            )
                        }

                        LinearProgressIndicator(
                            progress = { snapshot.analysisProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = NeonGreen,
                            trackColor = ObsidianElevated
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val qualityColor = when {
                                snapshot.dataQualityPercent >= 90f -> NeonGreen
                                snapshot.dataQualityPercent >= 70f -> NeonAmber
                                else -> NeonCrimson
                            }
                            Surface(
                                color = ObsidianElevated,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = "Data quality",
                                        tint = qualityColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "DATA QUALITY",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = "${snapshot.dataQualityPercent.roundToInt()}% (${snapshot.flaggedEvents} alerts)",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = qualityColor
                                        )
                                    }
                                }
                            }

                            val confColor = when (snapshot.sampleConfidence) {
                                SampleConfidence.HIGH -> NeonGreen
                                SampleConfidence.MODERATE -> NeonBlue
                                SampleConfidence.LOW -> NeonAmber
                                SampleConfidence.INSUFFICIENT -> TextSecondary
                            }
                            Surface(
                                color = ObsidianElevated,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Sample confidence",
                                        tint = confColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "SAMPLE CONFIDENCE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = snapshot.sampleConfidence.label.uppercase(),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = confColor
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = snapshot.sampleConfidence.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Mandatory Non-Prediction Scientific Disclaimer
            item {
                NonPredictionDisclaimerCard()
            }
        }
    }
}
