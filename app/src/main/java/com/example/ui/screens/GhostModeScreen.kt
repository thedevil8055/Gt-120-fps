package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DevicePerformanceTelemetry
import com.example.model.DrillSessionResult
import com.example.model.GhostHudSettings
import com.example.model.ReticleColorOption
import com.example.model.ReticleStyle
import com.example.model.SensitivityProfile
import com.example.ui.components.GhostReticlePreviewBox
import com.example.ui.components.SelectorChipGroup
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.theme.CrimsonRecoil
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalLime
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GhostModeScreen(
    hudSettings: GhostHudSettings,
    gtModeEnabled: Boolean,
    telemetry: DevicePerformanceTelemetry,
    activeProfile: SensitivityProfile?,
    recentDrills: List<DrillSessionResult>,
    hasOverlayPermission: Boolean,
    onToggleGtMode: (Boolean) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onCalibrate120Fps: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onUpdateReticleStyle: (ReticleStyle) -> Unit,
    onUpdateReticleColor: (ReticleColorOption) -> Unit,
    onUpdateOpacity: (Float) -> Unit,
    onUpdateShowQuickSens: (Boolean) -> Unit,
    onToggleOverlayService: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRecordDrill: (weapon: String, drillType: String, accuracy: Int, stability: Int, suggestion: String, deltaPercent: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. GT MODE 120 FPS BOOSTER & TELEMETRY
        TacticalSectionHeader(
            title = "GT Mode • 120 FPS Support",
            subtitle = "Display refresh rate boost, thermal monitor aur 120Hz sensitivity calibration"
        )

        GtModeCard(
            gtModeEnabled = gtModeEnabled,
            telemetry = telemetry,
            activeProfile = activeProfile,
            onToggleGtMode = onToggleGtMode,
            onRefreshTelemetry = onRefreshTelemetry,
            onCalibrate120Fps = onCalibrate120Fps,
            onOpenDisplaySettings = onOpenDisplaySettings
        )

        // 2. FLOATING GHOST HUD OVERLAY
        TacticalSectionHeader(
            title = "Ghost HUD Floating Overlay",
            subtitle = "Game ke upar translucent sensitivity drawer & practice reticle"
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GhostReticlePreviewBox(
                    style = hudSettings.reticleStyle,
                    color = Color(hudSettings.colorOption.argb),
                    opacity = hudSettings.opacity,
                    gt120Hz = gtModeEnabled
                )

                // Reticle Style Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReticleStyle.entries.forEach { style ->
                        val selected = style == hudSettings.reticleStyle
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateReticleStyle(style) }
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Reticle Color Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reticle Color",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReticleColorOption.entries.forEach { option ->
                            val selected = option == hudSettings.colorOption
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(option.argb))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateReticleColor(option) }
                            )
                        }
                    }
                }

                // Opacity Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stealth Opacity",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${(hudSettings.opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = hudSettings.opacity,
                        onValueChange = onUpdateOpacity,
                        valueRange = 0.2f..1.0f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick-Insert Sensitivity Pill",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap pill over BGMI to view & copy active values",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hudSettings.showQuickSens,
                        onCheckedChange = onUpdateShowQuickSens
                    )
                }

                if (!hasOverlayPermission) {
                    OutlinedButton(
                        onClick = onRequestOverlayPermission,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, SolarAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_overlay_permission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Allow Floating Ghost HUD Permission",
                            color = SolarAmber,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Button(
                        onClick = { onToggleOverlayService(!hudSettings.isOverlayRunning) },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hudSettings.isOverlayRunning) CrimsonRecoil else MaterialTheme.colorScheme.primary,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("toggle_ghost_overlay_button")
                    ) {
                        Icon(
                            imageVector = if (hudSettings.isOverlayRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hudSettings.isOverlayRunning) "Stop Ghost Floating HUD" else "Activate Ghost Floating HUD",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // 3. INTERACTIVE GHOST RECOIL & AIM TRAINER
        TacticalSectionHeader(
            title = "Ghost Recoil & Aim Coach",
            subtitle = "Target par reticle rakho aur apna real recoil control & gyro check karo"
        )

        GhostRecoilTrainerCard(
            gtModeEnabled = gtModeEnabled,
            onRecordDrill = onRecordDrill
        )

        if (recentDrills.isNotEmpty()) {
            TacticalSectionHeader(title = "Recent Ghost Drill Scores")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recentDrills.take(4).forEach { drill ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${drill.weaponName} • ${drill.drillType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = drill.suggestion,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${drill.accuracyPercent}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (drill.accuracyPercent >= 75) TacticalLime else PhantomCyan
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GtModeCard(
    gtModeEnabled: Boolean,
    telemetry: DevicePerformanceTelemetry,
    activeProfile: SensitivityProfile?,
    onToggleGtMode: (Boolean) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onCalibrate120Fps: () -> Unit,
    onOpenDisplaySettings: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.5.dp,
            if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = if (gtModeEnabled) {
                            listOf(Color(0xFF152408), MaterialTheme.colorScheme.surface)
                        } else {
                            listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface)
                        }
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (gtModeEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "GT Mode",
                                tint = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (gtModeEnabled) "GT MODE ACTIVE (120 FPS)" else "GT Mode (120 FPS Booster)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (telemetry.supports120Hz) {
                                "Hardware supports up to ${telemetry.maxSupportedHz}Hz refresh rate"
                            } else {
                                "Panel max refresh rate: ${telemetry.maxSupportedHz}Hz"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = gtModeEnabled,
                    onCheckedChange = onToggleGtMode,
                    modifier = Modifier.testTag("gt_mode_switch")
                )
            }

            // Live Hardware Telemetry Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricPill(
                    icon = Icons.Default.Speed,
                    label = "DISPLAY",
                    value = "${telemetry.currentRefreshHz} / ${telemetry.maxSupportedHz} Hz",
                    accent = if (telemetry.currentRefreshHz >= 115) TacticalLime else PhantomCyan,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricPill(
                    icon = Icons.Default.Thermostat,
                    label = "THERMAL",
                    value = telemetry.thermalLabel,
                    accent = if (telemetry.isThermalThrottling) CrimsonRecoil else TacticalLime,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricPill(
                    icon = Icons.Default.Memory,
                    label = "FREE RAM",
                    value = "${(telemetry.availableRamMb / 1024f * 10).roundToInt() / 10f} GB",
                    accent = PhantomCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshTelemetry,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh telemetry", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan", style = MaterialTheme.typography.labelLarge)
                }

                if (gtModeEnabled && activeProfile != null && activeProfile.fpsTier != "120 FPS") {
                    Button(
                        onClick = onCalibrate120Fps,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalLime,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("calibrate_120fps_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tune Sens for 120Hz", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenDisplaySettings,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("open_display_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Display 120Hz Settings", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (gtModeEnabled && telemetry.isPowerSaveMode) {
                Text(
                    text = "Battery Saver ON hai — 120 FPS stable rakhne ke liye Battery Saver off karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolarAmber
                )
            } else if (gtModeEnabled && telemetry.currentRefreshHz < 115 && telemetry.supports120Hz) {
                Text(
                    text = "Screen abhi ${telemetry.currentRefreshHz}Hz par hai. Display Settings me 120Hz select karein for smooth BGMI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PhantomCyan
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
    }
}

@Composable
private fun GhostRecoilTrainerCard(
    gtModeEnabled: Boolean,
    onRecordDrill: (weapon: String, drillType: String, accuracy: Int, stability: Int, suggestion: String, deltaPercent: Int) -> Unit
) {
    val context = LocalContext.current
    var selectedWeapon by remember { mutableStateOf("M416 4x") }
    var useGyroInput by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableIntStateOf(0) }

    var ghostOffsetX by remember { mutableFloatStateOf(0f) }
    var ghostOffsetY by remember { mutableFloatStateOf(0f) }
    var userOffsetX by remember { mutableFloatStateOf(0f) }
    var userOffsetY by remember { mutableFloatStateOf(0f) }

    var totalSamples by remember { mutableIntStateOf(0) }
    var onTargetSamples by remember { mutableIntStateOf(0) }
    var overshootBias by remember { mutableFloatStateOf(0f) }
    var lastSummary by remember { mutableStateOf<String?>(null) }
    var lastDeltaPct by remember { mutableIntStateOf(0) }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val hasGyro = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null }

    DisposableEffect(isRunning, useGyroInput) {
        val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!isRunning || !useGyroInput) return
                // event.values[0] = pitch (tilt down/up), values[1] = roll/yaw depending on orientation
                val dx = -event.values[1] * 6.5f
                val dy = event.values[0] * 6.5f
                userOffsetX = (userOffsetX + dx).coerceIn(-120f, 120f)
                userOffsetY = (userOffsetY + dy).coerceIn(-120f, 120f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (isRunning && useGyroInput && gyroSensor != null) {
            sensorManager.registerListener(listener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    LaunchedEffect(isRunning, selectedWeapon, gtModeEnabled) {
        if (!isRunning) return@LaunchedEffect
        val durationMs = 4500
        val stepMs = if (gtModeEnabled) 16L else 24L
        var t = 0
        totalSamples = 0
        onTargetSamples = 0
        overshootBias = 0f
        userOffsetX = 0f
        userOffsetY = 0f

        val recoilClimb = when (selectedWeapon) {
            "AKM Red Dot" -> 85f
            "Beryl 3x" -> 100f
            else -> 68f
        }
        val swayAmp = when (selectedWeapon) {
            "AKM Red Dot" -> 28f
            "Beryl 3x" -> 34f
            else -> 16f
        }

        while (t < durationMs && isRunning) {
            val progress = t / durationMs.toFloat()
            // Simulated Ghost target drift that player must keep centered by pulling down/countering sway
            ghostOffsetY = -recoilClimb * progress * 0.45f
            ghostOffsetX = sin(progress * 10f) * swayAmp
            val dist = hypot(userOffsetX - ghostOffsetX, userOffsetY - ghostOffsetY)
            totalSamples++
            if (dist <= 38f) {
                onTargetSamples++
            }
            overshootBias += (userOffsetY - ghostOffsetY)
            delay(stepMs)
            t += stepMs.toInt()
            elapsedMs = t
        }

        if (isRunning) {
            isRunning = false
            val accuracy = if (totalSamples > 0) ((onTargetSamples * 100f) / totalSamples).roundToInt() else 0
            val stability = (accuracy + if (gtModeEnabled) 4 else 0).coerceIn(0, 100)
            val avgBias = if (totalSamples > 0) overshootBias / totalSamples else 0f
            val (suggestion, delta) = when {
                accuracy >= 82 -> "Laser control! Sensitivity bilkul balanced hai." to 0
                avgBias > 18f -> "Pull-down thoda zyada (overshoot) hai — ADS/Gyro -5% kam karein." to -5
                avgBias < -18f -> "Recoil upar bhaag raha hai (undershoot) — ADS/Gyro +6% badhayein." to 6
                else -> "Horizontal sway track karein — 3x/4x Gyro practice continue karein." to 0
            }
            lastSummary = "Accuracy $accuracy% • $suggestion"
            lastDeltaPct = delta
            onRecordDrill(
                selectedWeapon,
                if (useGyroInput) "Gyro Spray" else "Touch Spray",
                accuracy,
                stability,
                suggestion,
                delta
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectorChipGroup(
                label = "DRILL WEAPON",
                options = listOf("M416 4x", "AKM Red Dot", "Beryl 3x"),
                selected = selectedWeapon,
                onSelect = { if (!isRunning) selectedWeapon = it },
                testTagPrefix = "drill_weapon"
            )

            if (hasGyro) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Use Real Phone Gyroscope",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = useGyroInput,
                        onCheckedChange = { if (!isRunning) useGyroInput = it }
                    )
                }
            }

            // Interactive Spray Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFF070A0F))
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    .pointerInput(isRunning, useGyroInput) {
                        if (!useGyroInput) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                if (isRunning) {
                                    userOffsetX = (userOffsetX + dragAmount.x * 0.65f).coerceIn(-120f, 120f)
                                    userOffsetY = (userOffsetY + dragAmount.y * 0.65f).coerceIn(-120f, 120f)
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Subtle grid lines
                    drawLine(Color(0xFF162030), Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1f)
                    drawLine(Color(0xFF162030), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1f)

                    // Ghost ideal target ring
                    val ghostPos = Offset(cx + ghostOffsetX, cy + ghostOffsetY)
                    drawCircle(
                        color = PhantomCyan.copy(alpha = 0.22f),
                        radius = 38f,
                        center = ghostPos
                    )
                    drawCircle(
                        color = PhantomCyan,
                        radius = 38f,
                        center = ghostPos,
                        style = Stroke(width = 2.5f)
                    )

                    // Player reticle
                    val playerPos = Offset(cx + userOffsetX, cy + userOffsetY)
                    val onTarget = hypot(userOffsetX - ghostOffsetX, userOffsetY - ghostOffsetY) <= 38f
                    val reticleTint = if (onTarget) TacticalLime else CrimsonRecoil
                    drawCircle(color = reticleTint, radius = 8f, center = playerPos)
                    drawCircle(
                        color = reticleTint,
                        radius = 18f,
                        center = playerPos,
                        style = Stroke(width = 2f)
                    )
                }

                Text(
                    text = if (isRunning) {
                        "KEEP DOT INSIDE CYAN RING (${((4500 - elapsedMs) / 1000f).coerceAtLeast(0f).let { String.format("%.1fs", it) }})"
                    } else {
                        "Tap Start Drill & drag (or tilt Gyro) to track the Ghost Ring"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                )
            }

            Button(
                onClick = {
                    if (isRunning) {
                        isRunning = false
                    } else {
                        lastSummary = null
                        isRunning = true
                    }
                },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) CrimsonRecoil else TacticalLime,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_ghost_drill_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRunning) "Stop Spray Drill" else "Start 4.5s Ghost Spray Drill",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            lastSummary?.let { summary ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PhantomCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lastDeltaPct != 0) "$summary (Active profile auto-adjusted!)" else summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
