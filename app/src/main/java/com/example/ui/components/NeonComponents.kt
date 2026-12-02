package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ConnectionStatus
import com.example.data.model.FrequencyBucket
import com.example.data.model.RoundRecord
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.ln

fun multiplierTierColor(multiplier: Double): Color = when {
    multiplier >= 10.0 -> NeonGreen
    multiplier >= 2.0 -> NeonBlue
    else -> NeonCrimson
}

@Composable
fun ConnectionStatusPill(
    status: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    val targetColor = when (status) {
        is ConnectionStatus.Connected -> NeonGreen
        is ConnectionStatus.Connecting -> NeonBlue
        is ConnectionStatus.Disconnected -> TextSecondary
        is ConnectionStatus.Error -> NeonCrimson
    }
    val pillColor by animateColorAsState(targetValue = targetColor, label = "statusColor")

    val detail = when (status) {
        is ConnectionStatus.Connected -> status.latencyMs?.let { "CONNECTED • ${it}ms" } ?: "CONNECTED"
        is ConnectionStatus.Connecting -> "CONNECTING..."
        is ConnectionStatus.Disconnected -> "DISCONNECTED"
        is ConnectionStatus.Error -> "ERROR"
    }

    Row(
        modifier = modifier
            .testTag("connection_status_pill")
            .clip(RoundedCornerShape(20.dp))
            .background(pillColor.copy(alpha = 0.14f))
            .border(1.dp, pillColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(pillColor)
        )
        Text(
            text = detail,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = pillColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NonPredictionDisclaimerCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NeonBlueContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Statistical disclaimer",
                tint = NeonBlue,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "INDEPENDENT PROBABILITY NOTICE",
                    fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = NeonBlue
                )
                Text(
                    text = stringResource(R.string.disclaimer_non_prediction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun PrivacyNoticeBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NeonGreenContainer.copy(alpha = 0.4f),
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonGreen.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = "Privacy safeguard",
                tint = NeonGreen,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.privacy_charter_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun NeonMetricCard(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = ObsidianCard,
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MultiplierChip(
    multiplier: Double,
    modifier: Modifier = Modifier
) {
    val color = multiplierTierColor(multiplier)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = String.format("%.2fx", multiplier),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = color
        )
    }
}

@Composable
fun MultiplierTrajectoryCanvas(
    roundsDesc: List<RoundRecord>,
    sma10: Double,
    modifier: Modifier = Modifier
) {
    val chronological = remember(roundsDesc) { roundsDesc.take(30).reversed() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "HISTORICAL MULTIPLIER TELEMETRY",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Log-scaled trajectory of recent ${chronological.size} observed rounds",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                if (sma10 > 0.0) {
                    Text(
                        text = "SMA10 ${String.format("%.2fx", sma10)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = NeonBlue
                    )
                }
            }

            if (chronological.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Connect FastAPI WebSocket, Web Reader, or log 2+ rounds to render trajectory.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack.copy(alpha = 0.85f))
                        .padding(12.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        if (width <= 0f || height <= 0f) return@Canvas

                        // Log scaling maps 1.0x .. max(15x, maxMult) smoothly
                        val maxMult = chronological.maxOf { it.multiplier }.coerceAtLeast(12.0)
                        val maxLog = ln(maxMult + 1.0)
                        val minLog = ln(2.0) // ln(1.0 + 1.0)

                        fun yFor(m: Double): Float {
                            val norm = ((ln(m.coerceAtLeast(1.0) + 1.0) - minLog) / (maxLog - minLog).coerceAtLeast(0.01))
                                .toFloat()
                                .coerceIn(0f, 1f)
                            return height - (norm * (height - 16f) + 8f)
                        }

                        // Subtle horizontal grid lines
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            val gy = height * frac
                            drawLine(
                                color = ObsidianBorder.copy(alpha = 0.6f),
                                start = Offset(0f, gy),
                                end = Offset(width, gy),
                                strokeWidth = 1f
                            )
                        }

                        // 2.00x threshold line
                        val y2x = yFor(2.0)
                        drawLine(
                            color = NeonAmber.copy(alpha = 0.45f),
                            start = Offset(0f, y2x),
                            end = Offset(width, y2x),
                            strokeWidth = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        )

                        // SMA10 dashed line
                        if (sma10 >= 1.0) {
                            val ySma = yFor(sma10)
                            drawLine(
                                color = NeonBlue.copy(alpha = 0.65f),
                                start = Offset(0f, ySma),
                                end = Offset(width, ySma),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                            )
                        }

                        val stepX = width / (chronological.size - 1).coerceAtLeast(1)
                        val linePath = Path()
                        val fillPath = Path()

                        chronological.forEachIndexed { idx, record ->
                            val x = idx * stepX
                            val y = yFor(record.multiplier)
                            if (idx == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            if (idx == chronological.lastIndex) {
                                fillPath.lineTo(x, height)
                                fillPath.close()
                            }
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    NeonGreen.copy(alpha = 0.28f),
                                    NeonBlue.copy(alpha = 0.06f),
                                    Color.Transparent
                                )
                            )
                        )

                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(listOf(NeonBlue, NeonGreen)),
                            style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        chronological.forEachIndexed { idx, record ->
                            val x = idx * stepX
                            val y = yFor(record.multiplier)
                            val dotColor = multiplierTierColor(record.multiplier)
                            drawCircle(
                                color = ObsidianBlack,
                                radius = 5.5f,
                                center = Offset(x, y)
                            )
                            drawCircle(
                                color = dotColor,
                                radius = 3.5f,
                                center = Offset(x, y)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LegendDot(color = NeonCrimson, label = "< 2.00x")
                    LegendDot(color = NeonBlue, label = "2.00x - 9.99x")
                    LegendDot(color = NeonGreen, label = "10.00x+")
                    LegendDot(color = NeonAmber, label = "2x Ref")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
}

@Composable
fun FrequencyDistributionPanel(
    buckets: List<FrequencyBucket>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MULTIPLIER FREQUENCY DISTRIBUTION",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )

            val maxPct = (buckets.maxOfOrNull { it.percentage } ?: 100f).coerceAtLeast(10f)
            buckets.forEachIndexed { idx, bucket ->
                val barColor = when (idx) {
                    0 -> NeonCrimson
                    1 -> NeonAmber
                    2 -> NeonBlue
                    3 -> NeonBlue
                    else -> NeonGreen
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = bucket.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "${bucket.count} (${String.format("%.1f", bucket.percentage)}%)",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = barColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(ObsidianElevated)
                    ) {
                        val fraction = (bucket.percentage / maxPct).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(barColor.copy(alpha = 0.7f), barColor)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ManualRoundDialog(
    onDismiss: () -> Unit,
    onSubmit: (multiplierText: String, pushToBackend: Boolean) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var pushToBackend by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Log Observed Public Round",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Enter a publicly observed multiplier (>= 1.00x) to record in local history and run integrity checks.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Multiplier (e.g. 2.48)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_multiplier_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedLabelColor = NeonGreen,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = pushToBackend,
                        onCheckedChange = { pushToBackend = it },
                        colors = CheckboxDefaults.colors(checkedColor = NeonGreen, checkmarkColor = ObsidianBlack)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Also submit to configured FastAPI server",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(input, pushToBackend) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                modifier = Modifier.testTag("manual_round_submit_button")
            ) {
                Text("Record Round", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
