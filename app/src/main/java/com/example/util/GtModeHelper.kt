package com.example.util

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import com.example.model.DevicePerformanceTelemetry
import kotlin.math.roundToInt

object GtModeHelper {

    fun readDeviceTelemetry(context: Context): DevicePerformanceTelemetry {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)

        val currentHz = display?.mode?.refreshRate?.roundToInt() ?: 60
        val supportedModes = display?.supportedModes?.toList().orEmpty()
        val maxHz = supportedModes.maxOfOrNull { it.refreshRate.roundToInt() } ?: currentHz
        val supports120 = maxHz >= 115

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val totalMb = memInfo.totalMem / (1024L * 1024L)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode ?: false
        val (thermalLabel, throttling) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "COOL" to false
                PowerManager.THERMAL_STATUS_LIGHT -> "OPTIMAL" to false
                PowerManager.THERMAL_STATUS_MODERATE -> "WARM" to false
                PowerManager.THERMAL_STATUS_SEVERE,
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "THROTTLING" to true
                else -> "COOL" to false
            }
        } else {
            "COOL" to false
        }

        return DevicePerformanceTelemetry(
            currentRefreshHz = currentHz,
            maxSupportedHz = maxHz,
            supports120Hz = supports120,
            availableRamMb = availMb,
            totalRamMb = totalMb,
            thermalLabel = thermalLabel,
            isThermalThrottling = throttling,
            isPowerSaveMode = isPowerSave
        )
    }

    fun applyWindowRefreshPreference(activity: Activity, enableGt120Hz: Boolean) {
        val window = activity.window ?: return
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        } ?: return

        val attrs = window.attributes
        if (enableGt120Hz) {
            val bestMode = display.supportedModes
                .filter { it.physicalWidth == display.mode.physicalWidth && it.physicalHeight == display.mode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: display.supportedModes.maxByOrNull { it.refreshRate }

            if (bestMode != null) {
                attrs.preferredDisplayModeId = bestMode.modeId
            }
            attrs.preferredRefreshRate = 120f
        } else {
            attrs.preferredDisplayModeId = 0
            attrs.preferredRefreshRate = 0f
        }
        window.attributes = attrs
    }

    fun openDisplaySettings(context: Context) {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBatterySaverSettings(context: Context) {
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
