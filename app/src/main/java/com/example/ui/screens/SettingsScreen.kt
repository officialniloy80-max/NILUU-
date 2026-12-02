package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.BackendConfig
import com.example.data.model.ConnectionStatus
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.NonPredictionDisclaimerCard
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    config: BackendConfig,
    connectionStatus: ConnectionStatus,
    overlayActive: Boolean,
    isSyncing: Boolean,
    onSaveConfig: (String, String, String, String, Int, Float, Boolean) -> Unit,
    onTestHealth: () -> Unit,
    onConnectWebSocket: () -> Unit,
    onDisconnectWebSocket: () -> Unit,
    onStartOverlay: () -> Boolean,
    onStopOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var baseUrl by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
    var wsUrl by remember(config.websocketUrl) { mutableStateOf(config.websocketUrl) }
    var apiToken by remember(config.apiToken) { mutableStateOf(config.apiToken) }
    var targetWebsite by remember(config.targetWebsiteUrl) { mutableStateOf(config.targetWebsiteUrl) }
    var windowSizeText by remember(config.analysisWindowSize) { mutableStateOf(config.analysisWindowSize.toString()) }
    var overlayOpacity by remember(config.overlayOpacity) { mutableFloatStateOf(config.overlayOpacity) }
    var strictPrivacy by remember(config.strictPrivacyMode) { mutableStateOf(config.strictPrivacyMode) }
    var showToken by remember { mutableStateOf(false) }

    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        overlayGranted = Settings.canDrawOverlays(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onStartOverlay()
    }

    LaunchedEffect(Unit) {
        overlayGranted = Settings.canDrawOverlays(context)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = ObsidianBorder,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BACKEND & OVERLAY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Python FastAPI REST/WebSocket & Floating Window HUD",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    ConnectionStatusPill(status = connectionStatus)
                }
            }

            // Floating Overlay Control Card
            item {
                Surface(
                    color = ObsidianCard,
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = "Floating overlay",
                                    tint = NeonBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "NILOY AVIATOR BOT OVERLAY",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = if (overlayGranted) "PERMISSION OK" else "NEEDS PERMISSION",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = if (overlayGranted) NeonGreen else NeonAmber
                            )
                        }

                        Text(
                            text = "Displays live connection status, historical multiplier stats, analysis progress, and data quality indicator over other apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Overlay Opacity", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = "${(overlayOpacity * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonBlue,
                                    fontSize = 12.sp
                                )
                            }
                            Slider(
                                value = overlayOpacity,
                                onValueChange = { overlayOpacity = it },
                                valueRange = 0.6f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonGreen,
                                    activeTrackColor = NeonGreen,
                                    inactiveTrackColor = ObsidianBorder
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!overlayGranted) {
                                Button(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        overlayPermissionLauncher.launch(intent)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = ObsidianBlack),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("grant_overlay_permission_button")
                                ) {
                                    Text("Grant Floating Permission", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (overlayActive) {
                                            onStopOverlay()
                                        } else {
                                            onSaveConfig(
                                                baseUrl,
                                                wsUrl,
                                                apiToken,
                                                targetWebsite,
                                                windowSizeText.toIntOrNull() ?: 100,
                                                overlayOpacity,
                                                strictPrivacy
                                            )
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                ) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onStartOverlay()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (overlayActive) NeonCrimson else NeonGreen,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_overlay_toggle_button")
                                ) {
                                    Text(
                                        text = if (overlayActive) "Stop Floating HUD" else "Launch Floating HUD",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FastAPI Backend Connection Card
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = "FastAPI server",
                                tint = NeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "PYTHON FASTAPI BACKEND",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        val isTls = baseUrl.startsWith("https://") && wsUrl.startsWith("wss://")
                        Text(
                            text = if (isTls) "Encrypted HTTPS/WSS transport configured."
                            else "Using local/cleartext HTTP/WS. Use HTTPS & WSS for remote servers.",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (isTls) NeonGreen else NeonAmber
                        )

                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("REST Base URL (e.g. https://api.example.com)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backend_url_input")
                        )

                        OutlinedTextField(
                            value = wsUrl,
                            onValueChange = { wsUrl = it },
                            label = { Text("WebSocket URL (e.g. wss://api.example.com/ws/live)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("websocket_url_input")
                        )

                        OutlinedTextField(
                            value = apiToken,
                            onValueChange = { apiToken = it },
                            label = { Text("API Bearer Token / X-API-Key (Optional)") },
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle token visibility",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Token",
                                    tint = NeonBlue
                                )
                            },
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_token_input")
                        )

                        OutlinedTextField(
                            value = targetWebsite,
                            onValueChange = { targetWebsite = it },
                            label = { Text("Authorized Public Target Website URL") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = windowSizeText,
                            onValueChange = { windowSizeText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Rolling Analysis Window Size (20–1000 rounds)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveConfig(
                                        baseUrl,
                                        wsUrl,
                                        apiToken,
                                        targetWebsite,
                                        windowSizeText.toIntOrNull() ?: 100,
                                        overlayOpacity,
                                        strictPrivacy
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_config_button")
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "Save", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    onSaveConfig(
                                        baseUrl,
                                        wsUrl,
                                        apiToken,
                                        targetWebsite,
                                        windowSizeText.toIntOrNull() ?: 100,
                                        overlayOpacity,
                                        strictPrivacy
                                    )
                                    onTestHealth()
                                },
                                enabled = !isSyncing,
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_health_button")
                            ) {
                                Text("Test Health", color = NeonBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        val isWsActive = connectionStatus is ConnectionStatus.Connected ||
                            connectionStatus is ConnectionStatus.Connecting
                        OutlinedButton(
                            onClick = {
                                onSaveConfig(
                                    baseUrl,
                                    wsUrl,
                                    apiToken,
                                    targetWebsite,
                                    windowSizeText.toIntOrNull() ?: 100,
                                    overlayOpacity,
                                    strictPrivacy
                                )
                                if (isWsActive) onDisconnectWebSocket() else onConnectWebSocket()
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isWsActive) NeonCrimson else NeonGreen
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_ws_connect_button")
                        ) {
                            Text(
                                text = if (isWsActive) "Disconnect WebSocket Stream" else "Connect WebSocket Live Feed",
                                color = if (isWsActive) NeonCrimson else NeonGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Privacy & Security Charter
            item {
                Surface(
                    color = ObsidianCard,
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Security,
                                    contentDescription = "Privacy strict mode",
                                    tint = NeonGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Strict Public-Data Privacy Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Switch(
                                checked = strictPrivacy,
                                onCheckedChange = { strictPrivacy = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = NeonGreen
                                )
                            )
                        }
                        Text(
                            text = "Disables third-party WebView cookies and DOM storage, redacts Authorization headers in HTTP logs, and blocks any collection of credentials or private APIs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                PrivacyNoticeBanner()
            }

            item {
                NonPredictionDisclaimerCard()
            }
        }
    }
}
