package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AnalyzerRequest
import com.example.model.GhostHudSettings
import com.example.model.ReticleColorOption
import com.example.model.ReticleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ghostDataStore by preferencesDataStore(name = "ghost_hud_prefs")

class GhostPreferencesRepository(private val context: Context) {
    private object Keys {
        val RETICLE_STYLE = stringPreferencesKey("reticle_style")
        val COLOR_OPTION = stringPreferencesKey("color_option")
        val OPACITY = floatPreferencesKey("overlay_opacity")
        val SHOW_QUICK_SENS = booleanPreferencesKey("show_quick_sens")
        val SHOW_RECOIL_PULSE = booleanPreferencesKey("show_recoil_pulse")
        val OVERLAY_RUNNING = booleanPreferencesKey("overlay_running")
        val GT_MODE_ENABLED = booleanPreferencesKey("gt_mode_enabled")
        val LIVE_VISION_ACTIVE = booleanPreferencesKey("live_vision_active")
        val LIVE_SCAN_STATUS = stringPreferencesKey("live_scan_status")
        val GRIP_STYLE = stringPreferencesKey("req_grip")
        val GYRO_MODE = stringPreferencesKey("req_gyro")
        val FPS_TIER = stringPreferencesKey("req_fps")
        val PLAYSTYLE = stringPreferencesKey("req_playstyle")
        val WEAPON_FOCUS = stringPreferencesKey("req_weapon")
    }

    val gtModeEnabledFlow: Flow<Boolean> = context.ghostDataStore.data.map { prefs ->
        prefs[Keys.GT_MODE_ENABLED] ?: false
    }

    val liveVisionActiveFlow: Flow<Boolean> = context.ghostDataStore.data.map { prefs ->
        prefs[Keys.LIVE_VISION_ACTIVE] ?: false
    }

    val liveScanStatusFlow: Flow<String> = context.ghostDataStore.data.map { prefs ->
        prefs[Keys.LIVE_SCAN_STATUS] ?: ""
    }

    val settingsFlow: Flow<GhostHudSettings> = context.ghostDataStore.data.map { prefs ->
        val style = prefs[Keys.RETICLE_STYLE]?.let {
            runCatching { ReticleStyle.valueOf(it) }.getOrNull()
        } ?: ReticleStyle.TACTICAL_CROSS

        val color = prefs[Keys.COLOR_OPTION]?.let {
            runCatching { ReticleColorOption.valueOf(it) }.getOrNull()
        } ?: ReticleColorOption.CYAN

        GhostHudSettings(
            reticleStyle = style,
            colorOption = color,
            opacity = prefs[Keys.OPACITY] ?: 0.72f,
            showQuickSens = prefs[Keys.SHOW_QUICK_SENS] ?: true,
            showRecoilPulse = prefs[Keys.SHOW_RECOIL_PULSE] ?: true,
            isOverlayRunning = prefs[Keys.OVERLAY_RUNNING] ?: false
        )
    }

    suspend fun saveAnalyzerRequest(req: AnalyzerRequest) {
        context.ghostDataStore.edit {
            it[Keys.GRIP_STYLE] = req.gripStyle
            it[Keys.GYRO_MODE] = req.gyroMode
            it[Keys.FPS_TIER] = req.fpsTier
            it[Keys.PLAYSTYLE] = req.playstyle
            it[Keys.WEAPON_FOCUS] = req.weaponFocus
        }
    }

    suspend fun getSavedAnalyzerRequest(): AnalyzerRequest {
        val prefs = context.ghostDataStore.data.first()
        val gtOn = prefs[Keys.GT_MODE_ENABLED] ?: false
        return AnalyzerRequest(
            gripStyle = prefs[Keys.GRIP_STYLE] ?: "4-Finger Claw",
            gyroMode = prefs[Keys.GYRO_MODE] ?: "Always On",
            fpsTier = if (gtOn) "120 FPS" else (prefs[Keys.FPS_TIER] ?: "90 FPS"),
            playstyle = prefs[Keys.PLAYSTYLE] ?: "Laser Spray",
            weaponFocus = prefs[Keys.WEAPON_FOCUS] ?: "M416 + 4x",
            notes = "Live in-game BGMI screen capture"
        )
    }

    suspend fun updateReticleStyle(style: ReticleStyle) {
        context.ghostDataStore.edit { it[Keys.RETICLE_STYLE] = style.name }
    }

    suspend fun updateColorOption(color: ReticleColorOption) {
        context.ghostDataStore.edit { it[Keys.COLOR_OPTION] = color.name }
    }

    suspend fun updateOpacity(opacity: Float) {
        context.ghostDataStore.edit { it[Keys.OPACITY] = opacity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun updateShowQuickSens(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.SHOW_QUICK_SENS] = enabled }
    }

    suspend fun updateShowRecoilPulse(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.SHOW_RECOIL_PULSE] = enabled }
    }

    suspend fun setOverlayRunning(running: Boolean) {
        context.ghostDataStore.edit { it[Keys.OVERLAY_RUNNING] = running }
    }

    suspend fun setGtModeEnabled(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.GT_MODE_ENABLED] = enabled }
    }

    suspend fun setLiveVisionActive(active: Boolean) {
        context.ghostDataStore.edit { it[Keys.LIVE_VISION_ACTIVE] = active }
    }

    suspend fun setLiveScanStatus(status: String) {
        context.ghostDataStore.edit { it[Keys.LIVE_SCAN_STATUS] = status }
    }
}
