package com.example.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.GhostPreferencesRepository
import com.example.data.local.GhostSensDatabase
import com.example.data.local.SensitivityEntity
import com.example.model.GhostHudSettings
import com.example.model.ReticleStyle
import com.example.model.ScopeSensitivity
import com.example.model.SensitivityProfile
import com.example.util.GtModeHelper
import com.example.util.copyTextToClipboard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TAG = "GhostOverlayService"
private const val CHANNEL_ID = "ghost_hud_channel"
private const val NOTIFICATION_ID = 4041
const val ACTION_STOP_GHOST_HUD = "com.example.overlay.ACTION_STOP_GHOST_HUD"
const val EXTRA_REQUEST_LIVE_VISION = "extra_request_live_vision"

class GhostOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var prefsRepo: GhostPreferencesRepository

    private var reticleView: ReticleOverlayView? = null
    private var pillContainer: LinearLayout? = null
    private var dragHandleView: TextView? = null
    private var scanBtnView: TextView? = null
    private var insertBtnView: TextView? = null
    private var gtBtnView: TextView? = null
    private var drawerContainer: LinearLayout? = null
    private var drawerTitleText: TextView? = null
    private var drawerSummaryText: TextView? = null
    private var isDrawerExpanded = false

    private var latestProfile: SensitivityProfile? = null
    private var latestSettings = GhostHudSettings()
    private var latestGtModeEnabled = false
    private var latestLiveVisionActive = false
    private var latestScanStatus = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission missing; stopping GhostOverlayService.")
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefsRepo = GhostPreferencesRepository(this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        serviceScope.launch {
            prefsRepo.setOverlayRunning(true)
        }

        setupOverlayViews()

        val dao = GhostSensDatabase.getInstance(this).dao()
        serviceScope.launch {
            combine(
                dao.observeActiveProfile(),
                prefsRepo.settingsFlow,
                prefsRepo.gtModeEnabledFlow,
                prefsRepo.liveVisionActiveFlow,
                prefsRepo.liveScanStatusFlow
            ) { activeEntity, hudSettings, gtEnabled, liveActive, scanStatus ->
                OverlayStateSnapshot(
                    profile = activeEntity?.toDomain(),
                    settings = hudSettings,
                    gtEnabled = gtEnabled,
                    liveVisionActive = liveActive,
                    scanStatus = scanStatus
                )
            }.collect { snap ->
                latestProfile = snap.profile
                latestSettings = snap.settings
                latestGtModeEnabled = snap.gtEnabled
                latestLiveVisionActive = snap.liveVisionActive
                latestScanStatus = snap.scanStatus
                updateOverlayContent()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_GHOST_HUD) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun pillChipDrawable(fillColor: Int, strokeColor: Int, density: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = 10 * density
            setStroke((1f * density).toInt(), strokeColor)
        }

    private fun setupOverlayViews() {
        val density = resources.displayMetrics.density
        val reticleSizePx = (64 * density).toInt()

        // 1. Center non-touchable practice reticle
        val rView = ReticleOverlayView(this)
        val reticleParams = WindowManager.LayoutParams(
            reticleSizePx,
            reticleSizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        runCatching {
            windowManager.addView(rView, reticleParams)
            reticleView = rView
        }.onFailure { Log.e(TAG, "Failed to add reticle overlay", it) }

        // 2. Draggable 1-Click Command Pill (GHOST | SCAN | INSERT | GT)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.argb(228, 11, 15, 24))
                cornerRadius = 16 * density
                setStroke((1.2f * density).toInt(), Color.argb(180, 0, 240, 255))
            }
            val padH = (9 * density).toInt()
            val padV = (7 * density).toInt()
            setPadding(padH, padV, padH, padV)
        }

        val commandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dragHandle = TextView(this).apply {
            text = "GHOST"
            setTextColor(Color.rgb(0, 240, 255))
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setPadding((4 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
        }
        dragHandleView = dragHandle
        commandRow.addView(dragHandle)

        val scanBtn = TextView(this).apply {
            text = "SCAN"
            setTextColor(Color.rgb(0, 240, 255))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = pillChipDrawable(Color.argb(60, 0, 240, 255), Color.rgb(0, 240, 255), density)
            setPadding((9 * density).toInt(), (5 * density).toInt(), (9 * density).toInt(), (5 * density).toInt())
            setOnClickListener { handleOneClickScan() }
        }
        scanBtnView = scanBtn
        commandRow.addView(scanBtn)

        commandRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams((6 * density).toInt(), 1) })

        val insertBtn = TextView(this).apply {
            text = "INSERT"
            setTextColor(Color.rgb(10, 13, 18))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = pillChipDrawable(Color.rgb(0, 240, 255), Color.rgb(0, 240, 255), density)
            setPadding((9 * density).toInt(), (5 * density).toInt(), (9 * density).toInt(), (5 * density).toInt())
            setOnClickListener { handleOneClickInsert() }
        }
        insertBtnView = insertBtn
        commandRow.addView(insertBtn)

        commandRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams((6 * density).toInt(), 1) })

        val gtBtn = TextView(this).apply {
            text = "GT"
            setTextColor(Color.rgb(203, 213, 225))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = pillChipDrawable(Color.argb(70, 51, 65, 85), Color.rgb(71, 85, 105), density)
            setPadding((9 * density).toInt(), (5 * density).toInt(), (9 * density).toInt(), (5 * density).toInt())
            setOnClickListener { handleOneClickGtToggle() }
        }
        gtBtnView = gtBtn
        commandRow.addView(gtBtn)

        root.addView(commandRow)

        // Expandable 1-Click Quick-Insert Scope Matrix Drawer
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, (8 * density).toInt(), 0, 0)
        }

        val drawerTitle = TextView(this).apply {
            setTextColor(Color.rgb(163, 255, 18))
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            text = "Active BGMI Loadout"
        }
        drawer.addView(drawerTitle)
        drawerTitleText = drawerTitle

        val summary = TextView(this).apply {
            setTextColor(Color.rgb(241, 245, 249))
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            setPadding(0, (4 * density).toInt(), 0, 0)
            text = "No active profile"
        }
        drawer.addView(summary)
        drawerSummaryText = summary

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (8 * density).toInt(), 0, 0)
        }

        val hideBtn = TextView(this).apply {
            text = "HIDE"
            setTextColor(Color.rgb(148, 163, 184))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = pillChipDrawable(Color.argb(50, 148, 163, 184), Color.rgb(100, 116, 139), density)
            setPadding((10 * density).toInt(), (5 * density).toInt(), (10 * density).toInt(), (5 * density).toInt())
            setOnClickListener {
                isDrawerExpanded = false
                updateOverlayContent()
            }
        }

        val closeBtn = TextView(this).apply {
            text = "STOP HUD"
            setTextColor(Color.rgb(255, 59, 92))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = pillChipDrawable(Color.argb(45, 255, 59, 92), Color.rgb(255, 59, 92), density)
            setPadding((10 * density).toInt(), (5 * density).toInt(), (10 * density).toInt(), (5 * density).toInt())
            setOnClickListener { stopSelf() }
        }

        actionsRow.addView(hideBtn)
        actionsRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams((8 * density).toInt(), 1) })
        actionsRow.addView(closeBtn)
        drawer.addView(actionsRow)

        root.addView(drawer)
        drawerContainer = drawer

        val pillParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (14 * density).toInt()
            y = (90 * density).toInt()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        dragHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = pillParams.x
                    initialY = pillParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    pillParams.x = initialX + dx
                    pillParams.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(root, pillParams) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isDrawerExpanded = !isDrawerExpanded
                        updateOverlayContent()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(root, pillParams)
            pillContainer = root
        }.onFailure { Log.e(TAG, "Failed to add Ghost HUD pill", it) }
    }

    private fun handleOneClickScan() {
        if (latestLiveVisionActive) {
            val scanIntent = Intent(this, LiveVisionCaptureService::class.java).apply {
                action = ACTION_CAPTURE_AND_ANALYZE
            }
            startService(scanIntent)
        } else {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_REQUEST_LIVE_VISION, true)
            }
            startActivity(openAppIntent)
            Toast.makeText(this, "Grant Live Watch once to scan BGMI in-game!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleOneClickInsert() {
        val profile = latestProfile
        if (profile == null) {
            Toast.makeText(this, "Tap SCAN first to generate sensitivity!", Toast.LENGTH_SHORT).show()
            return
        }
        copyTextToClipboard(this, "BGMI Sensitivity", profile.toClipboardSummary())
        isDrawerExpanded = true
        updateOverlayContent()
        Toast.makeText(
            this,
            "Copied & Quick-Insert Card opened! Match sliders in BGMI.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun handleOneClickGtToggle() {
        val nextEnabled = !latestGtModeEnabled
        serviceScope.launch {
            prefsRepo.setGtModeEnabled(nextEnabled)
            if (nextEnabled) {
                val dao = GhostSensDatabase.getInstance(this@GhostOverlayService).dao()
                val active = dao.getActiveProfileOnce()?.toDomain()
                if (active != null && active.fpsTier != "120 FPS") {
                    val calibrated = active.copy(
                        fpsTier = "120 FPS",
                        camera = scaleBand(active.camera, 1.04f, 300),
                        ads = scaleBand(active.ads, 1.04f, 300),
                        gyro = scaleBand(active.gyro, 1.05f, 400),
                        adsGyro = scaleBand(active.adsGyro, 1.05f, 400)
                    )
                    dao.insertProfile(SensitivityEntity.fromDomain(calibrated))
                }
            }
            val telemetry = GtModeHelper.readDeviceTelemetry(this@GhostOverlayService)
            val msg = if (nextEnabled) {
                "GT Mode ON (${telemetry.currentRefreshHz}Hz • 120FPS Sens Ready)"
            } else {
                "GT Mode OFF"
            }
            Toast.makeText(this@GhostOverlayService, msg, Toast.LENGTH_SHORT).show()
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

    private fun updateOverlayContent() {
        val density = resources.displayMetrics.density

        reticleView?.apply {
            style = latestSettings.reticleStyle
            colorArgb = latestSettings.colorOption.argb.toInt()
            alpha = latestSettings.opacity
            invalidate()
        }

        val telemetry = GtModeHelper.readDeviceTelemetry(this)

        scanBtnView?.apply {
            text = when {
                latestScanStatus == "SCANNING..." -> "SCAN..."
                latestLiveVisionActive -> "SCAN"
                else -> "WATCH"
            }
        }

        gtBtnView?.apply {
            if (latestGtModeEnabled) {
                text = "GT ${telemetry.currentRefreshHz}"
                setTextColor(Color.rgb(10, 13, 18))
                background = pillChipDrawable(Color.rgb(163, 255, 18), Color.rgb(163, 255, 18), density)
            } else {
                text = "GT OFF"
                setTextColor(Color.rgb(203, 213, 225))
                background = pillChipDrawable(Color.argb(70, 51, 65, 85), Color.rgb(100, 116, 139), density)
            }
        }

        val profile = latestProfile
        if (profile == null) {
            drawerTitleText?.text = "No Active Loadout"
            drawerSummaryText?.text = "Tap SCAN to analyze BGMI screen."
        } else {
            val statusBadge = if (latestScanStatus.isNotBlank()) " • $latestScanStatus" else ""
            drawerTitleText?.text = "${profile.name}$statusBadge"
            drawerSummaryText?.text = buildString {
                if (latestGtModeEnabled) {
                    appendLine("GT: ${telemetry.currentRefreshHz}/${telemetry.maxSupportedHz}Hz • ${telemetry.thermalLabel} • ${telemetry.availableRamMb}MB")
                }
                appendLine("MODE TPP  RD  2x  3x  4x  6x  8x")
                appendLine("CAM  ${fmtRow(profile.camera)}")
                appendLine("ADS  ${fmtRow(profile.ads)}")
                appendLine("GYRO ${fmtRow(profile.gyro)}")
                append("A-GY ${fmtRow(profile.adsGyro)}")
            }
        }

        pillContainer?.alpha = latestSettings.opacity.coerceAtLeast(0.68f)
        drawerContainer?.visibility = if (isDrawerExpanded && latestSettings.showQuickSens) View.VISIBLE else View.GONE
    }

    private fun fmtRow(s: ScopeSensitivity): String =
        listOf(s.tppNoScope, s.redDot, s.scope2x, s.scope3x, s.scope4x, s.scope6x, s.scope8x)
            .joinToString(" ") { it.toString().padStart(3, ' ') }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ghost HUD Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active floating tactical sensitivity reference"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("GhostSens HUD Active")
        .setContentText("Use SCAN, INSERT & GT buttons right over BGMI.")
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .addAction(
            0,
            "Stop Ghost HUD",
            PendingIntent.getService(
                this,
                1,
                Intent(this, GhostOverlayService::class.java).apply { action = ACTION_STOP_GHOST_HUD },
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.launch {
            runCatching { prefsRepo.setOverlayRunning(false) }
            serviceScope.cancel()
        }
        reticleView?.let { runCatching { windowManager.removeView(it) } }
        pillContainer?.let { runCatching { windowManager.removeView(it) } }
        reticleView = null
        pillContainer = null
    }

    private data class OverlayStateSnapshot(
        val profile: SensitivityProfile?,
        val settings: GhostHudSettings,
        val gtEnabled: Boolean,
        val liveVisionActive: Boolean,
        val scanStatus: String
    )
}

private class ReticleOverlayView(context: Context) : View(context) {
    var style: ReticleStyle = ReticleStyle.TACTICAL_CROSS
    var colorArgb: Int = Color.CYAN

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val density = resources.displayMetrics.density

        paint.color = colorArgb
        paint.strokeWidth = 2.2f * density

        when (style) {
            ReticleStyle.PHANTOM_DOT -> {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, 3.2f * density, paint)
                paint.style = Paint.Style.STROKE
                paint.alpha = 110
                canvas.drawCircle(cx, cy, 11f * density, paint)
                paint.alpha = 255
            }
            ReticleStyle.TACTICAL_CROSS -> {
                paint.style = Paint.Style.STROKE
                val gap = 5f * density
                val arm = 13f * density
                canvas.drawLine(cx - arm, cy, cx - gap, cy, paint)
                canvas.drawLine(cx + gap, cy, cx + arm, cy, paint)
                canvas.drawLine(cx, cy - arm, cx, cy - gap, paint)
                canvas.drawLine(cx, cy + gap, cx, cy + arm, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, 2f * density, paint)
            }
            ReticleStyle.DYNAMIC_RING -> {
                paint.style = Paint.Style.STROKE
                canvas.drawCircle(cx, cy, 14f * density, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, 2.6f * density, paint)
            }
        }
    }
}
