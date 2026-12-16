package com.example.model

data class ScopeSensitivity(
    val tppNoScope: Int,
    val fppNoScope: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope3x: Int,
    val scope4x: Int,
    val scope6x: Int,
    val scope8x: Int
)

data class SensitivityProfile(
    val id: Long = 0L,
    val name: String,
    val gripStyle: String,
    val gyroMode: String,
    val fpsTier: String,
    val playstyle: String,
    val weaponFocus: String,
    val detectedContext: String,
    val proTips: List<String>,
    val camera: ScopeSensitivity,
    val ads: ScopeSensitivity,
    val gyro: ScopeSensitivity,
    val adsGyro: ScopeSensitivity,
    val isActive: Boolean = false,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toClipboardSummary(): String = buildString {
        appendLine("BGMI Sensitivity — $name")
        appendLine("Setup: $gripStyle | Gyro: $gyroMode | $fpsTier | $weaponFocus")
        appendLine()
        appendLine("[CAMERA] TPP:${camera.tppNoScope} FPP:${camera.fppNoScope} RD:${camera.redDot} 2x:${camera.scope2x} 3x:${camera.scope3x} 4x:${camera.scope4x} 6x:${camera.scope6x} 8x:${camera.scope8x}")
        appendLine("[ADS]    TPP:${ads.tppNoScope} FPP:${ads.fppNoScope} RD:${ads.redDot} 2x:${ads.scope2x} 3x:${ads.scope3x} 4x:${ads.scope4x} 6x:${ads.scope6x} 8x:${ads.scope8x}")
        appendLine("[GYRO]   TPP:${gyro.tppNoScope} FPP:${gyro.fppNoScope} RD:${gyro.redDot} 2x:${gyro.scope2x} 3x:${gyro.scope3x} 4x:${gyro.scope4x} 6x:${gyro.scope6x} 8x:${gyro.scope8x}")
        appendLine("[ADS GY] TPP:${adsGyro.tppNoScope} FPP:${adsGyro.fppNoScope} RD:${adsGyro.redDot} 2x:${adsGyro.scope2x} 3x:${adsGyro.scope3x} 4x:${adsGyro.scope4x} 6x:${adsGyro.scope6x} 8x:${adsGyro.scope8x}")
    }
}

data class AnalyzerRequest(
    val gripStyle: String,
    val gyroMode: String,
    val fpsTier: String,
    val playstyle: String,
    val weaponFocus: String,
    val notes: String
)

enum class ReticleStyle(val label: String) {
    PHANTOM_DOT("Phantom Dot"),
    TACTICAL_CROSS("Tactical Cross"),
    DYNAMIC_RING("Dynamic Ring")
}

enum class ReticleColorOption(val label: String, val argb: Long) {
    CYAN("Phantom Cyan", 0xFF00F0FF),
    LIME("Tactical Lime", 0xFFA3FF12),
    AMBER("Solar Amber", 0xFFFFB800),
    CRIMSON("Crimson", 0xFFFF3B5C)
}

data class GhostHudSettings(
    val reticleStyle: ReticleStyle = ReticleStyle.TACTICAL_CROSS,
    val colorOption: ReticleColorOption = ReticleColorOption.CYAN,
    val opacity: Float = 0.72f,
    val showQuickSens: Boolean = true,
    val showRecoilPulse: Boolean = true,
    val isOverlayRunning: Boolean = false
)

data class DrillSessionResult(
    val id: Long = 0L,
    val weaponName: String,
    val drillType: String,
    val accuracyPercent: Int,
    val stabilityScore: Int,
    val suggestion: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DevicePerformanceTelemetry(
    val currentRefreshHz: Int = 60,
    val maxSupportedHz: Int = 60,
    val supports120Hz: Boolean = false,
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val thermalLabel: String = "COOL",
    val isThermalThrottling: Boolean = false,
    val isPowerSaveMode: Boolean = false
)

