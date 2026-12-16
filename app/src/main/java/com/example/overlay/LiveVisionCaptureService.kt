package com.example.overlay

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.GhostPreferencesRepository
import com.example.data.ai.GeminiSensitivityEngine
import com.example.data.local.GhostSensDatabase
import com.example.data.local.SensitivityEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "LiveVisionCaptureSvc"
private const val CHANNEL_ID = "live_vision_channel"
private const val NOTIFICATION_ID = 4042

const val ACTION_START_LIVE_VISION = "com.example.overlay.ACTION_START_LIVE_VISION"
const val ACTION_CAPTURE_AND_ANALYZE = "com.example.overlay.ACTION_CAPTURE_AND_ANALYZE"
const val ACTION_STOP_LIVE_VISION = "com.example.overlay.ACTION_STOP_LIVE_VISION"
const val EXTRA_RESULT_CODE = "extra_result_code"
const val EXTRA_RESULT_DATA = "extra_result_data"

class LiveVisionCaptureService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsRepo: GhostPreferencesRepository
    private val aiEngine by lazy { GeminiSensitivityEngine() }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    private var captureWidth = 720
    private var captureHeight = 1280
    private var densityDpi = 320

    private val isAnalyzing = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefsRepo = GhostPreferencesRepository(this)
        createNotificationChannel()
        handlerThread = HandlerThread("LiveVisionCapture").apply { start() }
        backgroundHandler = Handler(handlerThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LIVE_VISION -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    Log.w(TAG, "Missing MediaProjection consent; stopping.")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForegroundProjection()
                initProjection(resultCode, resultData)
            }
            ACTION_CAPTURE_AND_ANALYZE -> {
                captureCurrentScreenAndGenerate()
            }
            ACTION_STOP_LIVE_VISION -> {
                stopProjectionAndSelf()
            }
        }
        return START_STICKY
    }

    private fun startForegroundProjection() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun initProjection(resultCode: Int, data: Intent) {
        cleanupProjectionOnly()

        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = projectionManager.getMediaProjection(resultCode, data)
        if (projection == null) {
            Log.e(TAG, "getMediaProjection returned null")
            stopProjectionAndSelf()
            return
        }

        computeCaptureBounds()

        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                Log.d(TAG, "MediaProjection stopped by system/user")
                stopProjectionAndSelf()
            }

            override fun onCapturedContentResize(width: Int, height: Int) {
                if (width > 0 && height > 0) {
                    val scale = 960f / max(width, height).toFloat()
                    val targetW = if (scale < 1f) (width * scale).roundToInt() else width
                    val targetH = if (scale < 1f) (height * scale).roundToInt() else height
                    if (targetW > 0 && targetH > 0 && (targetW != captureWidth || targetH != captureHeight)) {
                        captureWidth = targetW
                        captureHeight = targetH
                        recreateVirtualDisplay()
                    }
                }
            }
        }, backgroundHandler)

        mediaProjection = projection
        recreateVirtualDisplay()

        serviceScope.launch {
            prefsRepo.setLiveVisionActive(true)
            prefsRepo.setLiveScanStatus("LIVE READY")
        }
        Toast.makeText(this, "Live BGMI Watcher ready! Tap SCAN in Ghost HUD.", Toast.LENGTH_SHORT).show()
    }

    private fun computeCaptureBounds() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val rawWidth: Int
        val rawHeight: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            rawWidth = bounds.width()
            rawHeight = bounds.height()
            densityDpi = resources.configuration.densityDpi
        } else {
            val dm = resources.displayMetrics
            rawWidth = dm.widthPixels
            rawHeight = dm.heightPixels
            densityDpi = dm.densityDpi
        }
        val maxSide = max(rawWidth, rawHeight).coerceAtLeast(1)
        val scale = if (maxSide > 960) 960f / maxSide.toFloat() else 1f
        captureWidth = (rawWidth * scale).roundToInt().coerceAtLeast(320)
        captureHeight = (rawHeight * scale).roundToInt().coerceAtLeast(320)
    }

    private fun recreateVirtualDisplay() {
        virtualDisplay?.release()
        imageReader?.close()

        val reader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "GhostSensLiveCapture",
            captureWidth,
            captureHeight,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            backgroundHandler
        )
    }

    private fun captureCurrentScreenAndGenerate() {
        if (mediaProjection == null || imageReader == null) {
            Toast.makeText(this, "Live Watcher inactive. Re-enable in GhostSens.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!isAnalyzing.compareAndSet(false, true)) {
            Toast.makeText(this, "Already scanning BGMI screen...", Toast.LENGTH_SHORT).show()
            return
        }

        serviceScope.launch {
            prefsRepo.setLiveScanStatus("SCANNING...")
            Toast.makeText(this@LiveVisionCaptureService, "Watching BGMI screen & building sensitivity...", Toast.LENGTH_SHORT).show()

            try {
                val bitmap = withContext(Dispatchers.Default) {
                    grabLatestFrameBitmap()
                }
                if (bitmap == null) {
                    prefsRepo.setLiveScanStatus("RETRY SCAN")
                    Toast.makeText(this@LiveVisionCaptureService, "Frame not ready yet—tap SCAN again.", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val request = prefsRepo.getSavedAnalyzerRequest()
                val generated = aiEngine.generateSensitivityProfile(bitmap, request)
                bitmap.recycle()

                val dao = GhostSensDatabase.getInstance(this@LiveVisionCaptureService).dao()
                dao.insertAndActivate(SensitivityEntity.fromDomain(generated))

                prefsRepo.setLiveScanStatus("READY: TAP INSERT")
                Toast.makeText(
                    this@LiveVisionCaptureService,
                    "${generated.name} ready! Tap INSERT in Ghost HUD.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live screen scan failed", e)
                prefsRepo.setLiveScanStatus("SCAN FAILED")
                Toast.makeText(
                    this@LiveVisionCaptureService,
                    "Scan failed: ${e.localizedMessage ?: "Try again"}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isAnalyzing.set(false)
            }
        }
    }

    private fun grabLatestFrameBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        val image = reader.acquireLatestImage() ?: return null
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val fullWidth = image.width + rowPadding / pixelStride
            val rawBitmap = Bitmap.createBitmap(fullWidth, image.height, Bitmap.Config.ARGB_8888)
            rawBitmap.copyPixelsFromBuffer(buffer)
            if (fullWidth != image.width) {
                Bitmap.createBitmap(rawBitmap, 0, 0, image.width, image.height).also {
                    rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }
        } catch (e: Exception) {
            Log.e(TAG, "Bitmap conversion failed", e)
            null
        } finally {
            image.close()
        }
    }

    private fun cleanupProjectionOnly() {
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching { mediaProjection?.stop() }
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    private fun stopProjectionAndSelf() {
        cleanupProjectionOnly()
        serviceScope.launch {
            runCatching { prefsRepo.setLiveVisionActive(false) }
            runCatching { prefsRepo.setLiveScanStatus("") }
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Live BGMI Vision Watcher",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Captures gameplay frame on demand when SCAN is tapped in Ghost HUD."
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("GhostSens Live Watcher Active")
        .setContentText("Tap SCAN on the Ghost HUD while playing BGMI to build sensitivity.")
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                10,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .addAction(
            0,
            "Stop Watcher",
            PendingIntent.getService(
                this,
                11,
                Intent(this, LiveVisionCaptureService::class.java).apply { action = ACTION_STOP_LIVE_VISION },
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    override fun onDestroy() {
        super.onDestroy()
        cleanupProjectionOnly()
        runCatching { handlerThread?.quitSafely() }
        serviceScope.cancel()
    }
}
