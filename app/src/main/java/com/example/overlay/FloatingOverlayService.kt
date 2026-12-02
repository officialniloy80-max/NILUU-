package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.NiloyAviatorApp
import com.example.R
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.ConnectionStatus
import com.example.data.model.SampleConfidence
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NiloyAviatorTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

class FloatingOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        private const val CHANNEL_ID = "niloy_aviator_overlay_channel"
        private const val NOTIFICATION_ID = 41172
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val lifecycleOwner = OverlayLifecycleOwner()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        lifecycleOwner.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        showOverlayIfNeeded()
        (application as NiloyAviatorApp).repository.setOverlayActive(true)
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .addAction(0, "Stop HUD", stopPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlayIfNeeded() {
        if (overlayView != null) return

        val app = application as NiloyAviatorApp
        val repo = app.repository

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 140
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                NiloyAviatorTheme {
                    val snapshot by repo.analyticsSnapshot.collectAsState()
                    val status by repo.connectionStatus.collectAsState()
                    val config by repo.configFlow.collectAsState()

                    FloatingOverlayHud(
                        snapshot = snapshot,
                        connectionStatus = status,
                        opacity = config.overlayOpacity,
                        onDrag = { dx, dy ->
                            params.x += dx.roundToInt()
                            params.y += dy.roundToInt()
                            overlayView?.let { v ->
                                runCatching { windowManager.updateViewLayout(v, params) }
                            }
                        },
                        onOpenApp = {
                            val launch = Intent(this@FloatingOverlayService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            startActivity(launch)
                        },
                        onClose = {
                            stopSelf()
                        }
                    )
                }
            }
        }

        lifecycleOwner.onStart()
        lifecycleOwner.onResume()
        windowManager.addView(composeView, params)
        overlayView = composeView
    }

    override fun onDestroy() {
        (application as NiloyAviatorApp).repository.setOverlayActive(false)
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        lifecycleOwner.onPause()
        lifecycleOwner.onStop()
        lifecycleOwner.onDestroy()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}

private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    fun onCreate() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStart() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    fun onResume() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onPause() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
}

@Composable
private fun FloatingOverlayHud(
    snapshot: AnalyticsSnapshot,
    connectionStatus: ConnectionStatus,
    opacity: Float,
    onDrag: (Float, Float) -> Unit,
    onOpenApp: () -> Unit,
    onClose: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    val statusColor = when (connectionStatus) {
        is ConnectionStatus.Connected -> NeonGreen
        is ConnectionStatus.Connecting -> NeonBlue
        is ConnectionStatus.Disconnected -> TextSecondary
        is ConnectionStatus.Error -> NeonCrimson
    }

    val neonBorderBrush = Brush.linearGradient(
        colors = listOf(NeonGreen.copy(alpha = 0.85f), NeonBlue.copy(alpha = 0.85f))
    )

    val containerColor = ObsidianBlack.copy(alpha = opacity.coerceIn(0.6f, 0.98f))

    if (!expanded) {
        // Minimized Neon Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(containerColor)
                .border(1.5.dp, neonBorderBrush, RoundedCornerShape(24.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                }
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = "NILOY BOT",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = NeonGreen
            )
            Text(
                text = snapshot.latestMultiplier?.let { String.format("%.2fx", it) } ?: "--",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = NeonBlue
            )
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = "Expand overlay",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .width(276.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.5.dp, neonBorderBrush, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: App Name + Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = "Telemetry active",
                    tint = NeonGreen,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "NILOY AVIATOR BOT",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenApp,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = "Open full analyzer",
                        tint = NeonBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = { expanded = false },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandLess,
                        contentDescription = "Minimize overlay",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close overlay",
                        tint = NeonCrimson,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Live Data Status Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianCard.copy(alpha = 0.9f))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = connectionStatus.shortLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = statusColor
                )
            }
            Text(
                text = "N=${snapshot.totalRounds}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = NeonBlue
            )
        }

        // Recent 5 Multipliers Ribbon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val recent = snapshot.recentMultipliers.take(5)
            if (recent.isEmpty()) {
                Text(
                    text = "Awaiting public round stream...",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextMuted
                )
            } else {
                recent.forEach { round ->
                    val tierColor = when {
                        round.multiplier >= 10.0 -> NeonGreen
                        round.multiplier >= 2.0 -> NeonBlue
                        else -> NeonCrimson
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(tierColor.copy(alpha = 0.14f))
                            .border(0.8.dp, tierColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format("%.2fx", round.multiplier),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = tierColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Historical Statistics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OverlayStatCell(
                label = "AVG",
                value = if (snapshot.totalRounds > 0) String.format("%.2fx", snapshot.meanMultiplier) else "--",
                accent = NeonBlue,
                modifier = Modifier.weight(1f)
            )
            OverlayStatCell(
                label = "LOW <2x",
                value = "${snapshot.lowUnder2xPct.roundToInt()}%",
                accent = NeonCrimson,
                modifier = Modifier.weight(1f)
            )
            OverlayStatCell(
                label = "HIGH 10x+",
                value = "${snapshot.high10xPlusPct.roundToInt()}%",
                accent = NeonGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // Analysis Progress
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ANALYSIS PROGRESS",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 9.sp,
                    color = TextSecondary
                )
                Text(
                    text = "${snapshot.totalRounds.coerceAtMost(snapshot.targetWindowSize)}/${snapshot.targetWindowSize}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = NeonBlue
                )
            }
            LinearProgressIndicator(
                progress = { snapshot.analysisProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonGreen,
                trackColor = Color(0xFF1A2535)
            )
        }

        // Confidence and Data Quality Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val qualityColor = when {
                snapshot.dataQualityPercent >= 90f -> NeonGreen
                snapshot.dataQualityPercent >= 70f -> NeonAmber
                else -> NeonCrimson
            }
            val confidenceColor = when (snapshot.sampleConfidence) {
                SampleConfidence.HIGH -> NeonGreen
                SampleConfidence.MODERATE -> NeonBlue
                SampleConfidence.LOW -> NeonAmber
                SampleConfidence.INSUFFICIENT -> TextMuted
            }

            Column {
                Text(
                    text = "DATA QUALITY",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 9.sp,
                    color = TextMuted
                )
                Text(
                    text = "${snapshot.dataQualityPercent.roundToInt()}% INTEGRITY",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = qualityColor
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "SAMPLE CONFIDENCE",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 9.sp,
                    color = TextMuted
                )
                Text(
                    text = snapshot.sampleConfidence.label.uppercase(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = confidenceColor
                )
            }
        }

        // Mandatory Non-Prediction Notice
        Text(
            text = "Historical stats only • Multipliers cannot be predicted",
            fontFamily = SpaceGroteskFamily,
            fontSize = 9.sp,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverlayStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianCard.copy(alpha = 0.85f))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontSize = 8.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = accent
        )
    }
}
