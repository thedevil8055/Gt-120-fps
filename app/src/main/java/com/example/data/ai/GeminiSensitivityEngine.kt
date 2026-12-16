package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AnalyzerRequest
import com.example.model.ScopeSensitivity
import com.example.model.SensitivityProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiSensitivityEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class CoachTurn(
    val isUser: Boolean,
    val text: String
)

class GeminiSensitivityEngine {

    private fun scopeSchema(label: String): Schema = Schema.obj(
        properties = mapOf(
            "tppNoScope" to Schema.integer("$label TPP No Scope sensitivity (1-400)"),
            "fppNoScope" to Schema.integer("$label FPP No Scope sensitivity (1-400)"),
            "redDot" to Schema.integer("$label Red Dot / Holo sensitivity (1-400)"),
            "scope2x" to Schema.integer("$label 2x Scope sensitivity (1-400)"),
            "scope3x" to Schema.integer("$label 3x Scope sensitivity (1-400)"),
            "scope4x" to Schema.integer("$label 4x Scope sensitivity (1-400)"),
            "scope6x" to Schema.integer("$label 6x Scope sensitivity (1-400)"),
            "scope8x" to Schema.integer("$label 8x Scope sensitivity (1-400)")
        )
    )

    private val sensitivitySchema: Schema = Schema.obj(
        properties = mapOf(
            "profileName" to Schema.string("Short esports profile name, max 32 chars"),
            "detectedContext" to Schema.string("What was observed in the BGMI screenshot (weapon, scope, HUD, map, or sensitivity layout) or player setup"),
            "proTips" to Schema.array(
                items = Schema.string(),
                description = "3 concise tactical tips tailored to the detected BGMI scene and playstyle"
            ),
            "camera" to scopeSchema("Camera"),
            "ads" to scopeSchema("ADS"),
            "gyro" to scopeSchema("Gyroscope"),
            "adsGyro" to scopeSchema("ADS Gyroscope")
        )
    )

    private val analyzerSystemInstruction = content {
        text(
            "You are GhostSens, an elite BGMI (Battlegrounds Mobile India) esports sensitivity engineer. " +
                "When given a BGMI screenshot (gameplay, training ground, HUD layout, or sensitivity menu) and player hardware/grip specs, " +
                "inspect the visible weapon, optic/scope, engagement distance, or existing sensitivity values and output realistic, pro-grade BGMI sensitivity numbers. " +
                "Valid ranges: Camera & ADS 1..300 (typical TPP 95-160, Red Dot 45-75, 3x 24-45, 4x 16-34, 6x 10-22, 8x 8-16); " +
                "Gyroscope & ADS Gyroscope 1..400 (typical Always-On Gyro TPP 280-400, Red Dot 280-380, 3x 210-290, 4x 170-245, 6x 110-165, 8x 65-110). " +
                "Keep proTips crisp, practical, and focused on fair skill improvement."
        )
    }

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = sensitivitySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = analyzerSystemInstruction
        )

    private val primaryStructuredModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val coachSystemInstruction = content {
        text(
            "You are Ghost Sensei, a helpful, sharp BGMI (Battlegrounds Mobile India) tactical gameplay coach inside GhostSens. " +
                "Help the player improve recoil control, crosshair placement, jiggle movement, TDM close-range fights, rotation, and sensitivity tuning. " +
                "Respond in clear, friendly Hinglish or English matching the user's tone. Keep answers practical and bulleted. " +
                "Never suggest cheats, hacks, configs, or third-party injectors — focus purely on legitimate esports skills, drills, and in-game settings."
        )
    }

    private fun createCoachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction
        )

    private val primaryCoachModel by lazy {
        createCoachModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackCoachModel by lazy {
        createCoachModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateSensitivityProfile(
        screenshot: Bitmap?,
        request: AnalyzerRequest
    ): SensitivityProfile {
        val promptContent = content {
            if (screenshot != null) {
                image(screenshot)
            }
            text(
                buildString {
                    if (screenshot != null) {
                        appendLine("Analyze this BGMI screenshot carefully (weapon, optic, engagement range, HUD, or sensitivity menu) and generate an optimal sensitivity loadout.")
                    } else {
                        appendLine("Generate an optimal BGMI sensitivity loadout based on this player's exact setup:")
                    }
                    appendLine("Grip: ${request.gripStyle}")
                    appendLine("Gyroscope: ${request.gyroMode}")
                    appendLine("Device FPS Tier: ${request.fpsTier}")
                    appendLine("Playstyle: ${request.playstyle}")
                    appendLine("Primary Weapon: ${request.weaponFocus}")
                    if (request.notes.isNotBlank()) {
                        appendLine("Player issue / notes: ${request.notes}")
                    }
                }
            )
        }

        val rawJson = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty sensitivity response.")
        }

        val json = JSONObject(rawJson)
        val tipsArray = json.optJSONArray("proTips")
        val tips = if (tipsArray != null) {
            (0 until tipsArray.length()).mapNotNull { idx ->
                tipsArray.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }

        return SensitivityProfile(
            name = json.optString("profileName", "${request.weaponFocus} Pro Tune"),
            gripStyle = request.gripStyle,
            gyroMode = request.gyroMode,
            fpsTier = request.fpsTier,
            playstyle = request.playstyle,
            weaponFocus = request.weaponFocus,
            detectedContext = json.optString(
                "detectedContext",
                "Calibrated for ${request.weaponFocus} (${request.gripStyle}, ${request.gyroMode})"
            ),
            proTips = tips,
            camera = parseScopeBand(json.getJSONObject("camera"), maxLimit = 300),
            ads = parseScopeBand(json.getJSONObject("ads"), maxLimit = 300),
            gyro = parseScopeBand(json.getJSONObject("gyro"), maxLimit = 400),
            adsGyro = parseScopeBand(json.getJSONObject("adsGyro"), maxLimit = 400),
            isActive = true,
            isPreset = false
        )
    }

    private fun parseScopeBand(obj: JSONObject, maxLimit: Int): ScopeSensitivity = ScopeSensitivity(
        tppNoScope = obj.optInt("tppNoScope", 120).coerceIn(1, maxLimit),
        fppNoScope = obj.optInt("fppNoScope", 110).coerceIn(1, maxLimit),
        redDot = obj.optInt("redDot", 60).coerceIn(1, maxLimit),
        scope2x = obj.optInt("scope2x", 45).coerceIn(1, maxLimit),
        scope3x = obj.optInt("scope3x", 32).coerceIn(1, maxLimit),
        scope4x = obj.optInt("scope4x", 24).coerceIn(1, maxLimit),
        scope6x = obj.optInt("scope6x", 16).coerceIn(1, maxLimit),
        scope8x = obj.optInt("scope8x", 12).coerceIn(1, maxLimit)
    )

    fun streamCoachResponse(
        history: List<CoachTurn>,
        userMessage: String,
        screenshot: Bitmap?
    ): Flow<String> = flow {
        val chatHistory: List<Content> = history.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val outgoing = content {
            if (screenshot != null) {
                image(screenshot)
            }
            text(userMessage)
        }

        val fullReply = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(outgoing).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("Ghost Sensei returned an empty response.")
        }
    }
}
