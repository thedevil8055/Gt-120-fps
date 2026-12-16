package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GhostPreferencesRepository
import com.example.data.ai.CoachTurn
import com.example.data.ai.GeminiSensitivityEngine
import com.example.data.local.DrillRecordEntity
import com.example.data.local.GhostSensDatabase
import com.example.data.local.SensitivityEntity
import com.example.model.AnalyzerRequest
import com.example.model.DevicePerformanceTelemetry
import com.example.model.DrillSessionResult
import com.example.model.GhostHudSettings
import com.example.model.ReticleColorOption
import com.example.model.ReticleStyle
import com.example.model.ScopeSensitivity
import com.example.model.SensitivityProfile
import com.example.util.GtModeHelper
import com.example.util.decodeScaledBitmapFromUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GhostSensViewModel"

sealed interface AnalyzerUiState {
    data object Idle : AnalyzerUiState
    data object Loading : AnalyzerUiState
    data class Success(val profile: SensitivityProfile) : AnalyzerUiState
    data class Error(val message: String) : AnalyzerUiState
}

data class CoachChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class GhostSensViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = GhostSensDatabase.getInstance(application).dao()
    private val prefsRepo = GhostPreferencesRepository(application)
    private val aiEngine = GeminiSensitivityEngine()

    val allProfiles: StateFlow<List<SensitivityProfile>> = dao.observeAllProfiles()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeProfile: StateFlow<SensitivityProfile?> = dao.observeActiveProfile()
        .map { it?.toDomain() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val ghostSettings: StateFlow<GhostHudSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GhostHudSettings())

    val gtModeEnabled: StateFlow<Boolean> = prefsRepo.gtModeEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val liveVisionActive: StateFlow<Boolean> = prefsRepo.liveVisionActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val liveScanStatus: StateFlow<String> = prefsRepo.liveScanStatusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    private val _telemetry = MutableStateFlow(GtModeHelper.readDeviceTelemetry(application))
    val telemetry: StateFlow<DevicePerformanceTelemetry> = _telemetry.asStateFlow()

    val recentDrills: StateFlow<List<DrillSessionResult>> = dao.observeRecentDrills()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri: StateFlow<Uri?> = _selectedImageUri.asStateFlow()

    private val _analyzerRequest = MutableStateFlow(
        AnalyzerRequest(
            gripStyle = "4-Finger Claw",
            gyroMode = "Always On",
            fpsTier = "90 FPS",
            playstyle = "Laser Spray",
            weaponFocus = "M416 + 4x",
            notes = ""
        )
    )
    val analyzerRequest: StateFlow<AnalyzerRequest> = _analyzerRequest.asStateFlow()

    private val _analyzerState = MutableStateFlow<AnalyzerUiState>(AnalyzerUiState.Idle)
    val analyzerState: StateFlow<AnalyzerUiState> = _analyzerState.asStateFlow()

    private val _coachMessages = MutableStateFlow(
        listOf(
            CoachChatMessage(
                id = 1L,
                isUser = false,
                text = "Ghost Sensei ready hai! Apni BGMI gameplay ya sensitivity screenshot bhejo, ya recoil, jiggle, aur TDM fights ke baare me kuch bhi pucho."
            )
        )
    )
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _coachError = MutableStateFlow<String?>(null)
    val coachError: StateFlow<String?> = _coachError.asStateFlow()

    private val _isCoachBusy = MutableStateFlow(false)
    val isCoachBusy: StateFlow<Boolean> = _isCoachBusy.asStateFlow()

    fun setScreenshotUri(uri: Uri?) {
        _selectedImageUri.value = uri
    }

    fun updateRequest(transform: (AnalyzerRequest) -> AnalyzerRequest) {
        val updated = transform(_analyzerRequest.value)
        _analyzerRequest.value = updated
        viewModelScope.launch {
            prefsRepo.saveAnalyzerRequest(updated)
        }
    }

    fun analyzeAndGenerateSensitivity() {
        val currentUri = _selectedImageUri.value
        val request = _analyzerRequest.value
        viewModelScope.launch {
            _analyzerState.value = AnalyzerUiState.Loading
            try {
                val bitmap = currentUri?.let {
                    decodeScaledBitmapFromUri(getApplication(), it)
                }
                val generated = aiEngine.generateSensitivityProfile(bitmap, request)
                val insertedId = dao.insertAndActivate(SensitivityEntity.fromDomain(generated))
                _analyzerState.value = AnalyzerUiState.Success(generated.copy(id = insertedId, isActive = true))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sensitivity analysis timed out", e)
                _analyzerState.value = AnalyzerUiState.Error("Analysis timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate BGMI sensitivity", e)
                _analyzerState.value = AnalyzerUiState.Error(
                    e.localizedMessage ?: "Unable to analyze BGMI setup right now."
                )
            }
        }
    }

    fun activateProfile(profileId: Long) {
        viewModelScope.launch {
            dao.setActiveProfile(profileId)
        }
    }

    fun saveProfileEdits(profile: SensitivityProfile) {
        viewModelScope.launch {
            dao.insertProfile(SensitivityEntity.fromDomain(profile))
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            dao.deleteProfile(profileId)
        }
    }

    fun updateReticleStyle(style: ReticleStyle) {
        viewModelScope.launch { prefsRepo.updateReticleStyle(style) }
    }

    fun updateReticleColor(color: ReticleColorOption) {
        viewModelScope.launch { prefsRepo.updateColorOption(color) }
    }

    fun updateOverlayOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.updateOpacity(opacity) }
    }

    fun updateShowQuickSens(show: Boolean) {
        viewModelScope.launch { prefsRepo.updateShowQuickSens(show) }
    }

    fun updateShowRecoilPulse(show: Boolean) {
        viewModelScope.launch { prefsRepo.updateShowRecoilPulse(show) }
    }

    fun refreshTelemetry() {
        _telemetry.value = GtModeHelper.readDeviceTelemetry(getApplication())
    }

    fun toggleGtMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setGtModeEnabled(enabled)
            if (enabled) {
                val updatedReq = _analyzerRequest.value.copy(fpsTier = "120 FPS")
                _analyzerRequest.value = updatedReq
                prefsRepo.saveAnalyzerRequest(updatedReq)
                calibrateActiveProfileFor120Fps()
            }
            refreshTelemetry()
        }
    }

    fun calibrateActiveProfileFor120Fps() {
        viewModelScope.launch {
            val active = dao.getActiveProfileOnce()?.toDomain() ?: return@launch
            if (active.fpsTier == "120 FPS") return@launch
            // 120Hz frame pacing reduces input lag; slightly tighter ADS (+4%) & Gyro (+5%) boosts tracking precision
            val calibrated = active.copy(
                fpsTier = "120 FPS",
                camera = scaleBand(active.camera, 1.04f, maxLimit = 300),
                ads = scaleBand(active.ads, 1.04f, maxLimit = 300),
                gyro = scaleBand(active.gyro, 1.05f, maxLimit = 400),
                adsGyro = scaleBand(active.adsGyro, 1.05f, maxLimit = 400)
            )
            dao.insertProfile(SensitivityEntity.fromDomain(calibrated))
        }
    }

    fun recordDrillSession(
        weaponName: String,
        drillType: String,
        accuracyPercent: Int,
        stabilityScore: Int,
        suggestion: String,
        recommendedDeltaPercent: Int
    ) {
        viewModelScope.launch {
            dao.insertDrill(
                DrillRecordEntity(
                    weaponName = weaponName,
                    drillType = drillType,
                    accuracyPercent = accuracyPercent,
                    stabilityScore = stabilityScore,
                    suggestion = suggestion,
                    timestamp = System.currentTimeMillis()
                )
            )
            if (recommendedDeltaPercent != 0) {
                val active = dao.getActiveProfileOnce()?.toDomain() ?: return@launch
                val factor = 1f + (recommendedDeltaPercent / 100f)
                val tuned = active.copy(
                    ads = scaleBand(active.ads, factor, maxLimit = 300),
                    adsGyro = scaleBand(active.adsGyro, factor, maxLimit = 400)
                )
                dao.insertProfile(SensitivityEntity.fromDomain(tuned))
            }
        }
    }

    private fun scaleBand(band: ScopeSensitivity, factor: Float, maxLimit: Int): ScopeSensitivity {
        fun adj(v: Int) = (v * factor).toInt().coerceIn(5, maxLimit)
        return band.copy(
            redDot = adj(band.redDot),
            scope2x = adj(band.scope2x),
            scope3x = adj(band.scope3x),
            scope4x = adj(band.scope4x),
            scope6x = adj(band.scope6x)
        )
    }

    fun sendCoachMessage(userText: String, attachmentUri: Uri? = null) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _isCoachBusy.value) return

        val priorHistory = _coachMessages.value
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(8)
            .map { CoachTurn(isUser = it.isUser, text = it.text) }

        val userMsg = CoachChatMessage(
            id = System.currentTimeMillis(),
            isUser = true,
            text = trimmed
        )
        val assistantMsgId = userMsg.id + 1L
        _coachError.value = null
        _isCoachBusy.value = true
        _coachMessages.value = _coachMessages.value + userMsg + CoachChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        viewModelScope.launch {
            try {
                val bitmap = attachmentUri?.let {
                    decodeScaledBitmapFromUri(getApplication(), it)
                }
                aiEngine.streamCoachResponse(priorHistory, trimmed, bitmap).collect { partial ->
                    _coachMessages.value = _coachMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = partial) else msg
                    }
                }
                _coachMessages.value = _coachMessages.value.map { msg ->
                    if (msg.id == assistantMsgId) msg.copy(isStreaming = false) else msg
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach stream timed out", e)
                _coachMessages.value = _coachMessages.value.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                _coachError.value = "Ghost Sensei timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach stream failed", e)
                _coachMessages.value = _coachMessages.value.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                _coachError.value = e.localizedMessage ?: "Ghost Sensei couldn't reply right now."
            } finally {
                _isCoachBusy.value = false
            }
        }
    }

    fun clearCoachError() {
        _coachError.value = null
    }
}
