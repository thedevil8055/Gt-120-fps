package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.firebase.configureAppCheck
import com.example.overlay.ACTION_START_LIVE_VISION
import com.example.overlay.ACTION_STOP_LIVE_VISION
import com.example.overlay.EXTRA_REQUEST_LIVE_VISION
import com.example.overlay.EXTRA_RESULT_CODE
import com.example.overlay.EXTRA_RESULT_DATA
import com.example.overlay.GhostOverlayService
import com.example.overlay.LiveVisionCaptureService
import com.example.ui.GhostSensViewModel
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.GhostModeScreen
import com.example.ui.screens.LoadoutsScreen
import com.example.ui.theme.GhostSensTheme
import com.example.ui.theme.TacticalLime
import com.example.util.GtModeHelper
import com.example.util.copyTextToClipboard
import com.example.util.launchBgmiOrNull
import kotlinx.coroutines.launch

const val ROUTE_ANALYZER = "analyzer"
const val ROUTE_GHOST_GT = "ghost_gt"
const val ROUTE_COACH = "coach"
const val ROUTE_LOADOUTS = "loadouts"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var liveVisionTriggerSignal by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        if (intent?.getBooleanExtra(EXTRA_REQUEST_LIVE_VISION, false) == true) {
            liveVisionTriggerSignal++
        }

        enableEdgeToEdge()
        setContent {
            GhostSensTheme {
                GhostSensAppShell(
                    activity = this,
                    liveVisionTriggerSignal = liveVisionTriggerSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_REQUEST_LIVE_VISION, false)) {
            liveVisionTriggerSignal++
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhostSensAppShell(
    activity: ComponentActivity,
    liveVisionTriggerSignal: Int,
    vm: GhostSensViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val selectedImageUri by vm.selectedImageUri.collectAsStateWithLifecycle()
    val analyzerRequest by vm.analyzerRequest.collectAsStateWithLifecycle()
    val analyzerState by vm.analyzerState.collectAsStateWithLifecycle()
    val activeProfile by vm.activeProfile.collectAsStateWithLifecycle()
    val allProfiles by vm.allProfiles.collectAsStateWithLifecycle()
    val ghostSettings by vm.ghostSettings.collectAsStateWithLifecycle()
    val gtModeEnabled by vm.gtModeEnabled.collectAsStateWithLifecycle()
    val liveVisionActive by vm.liveVisionActive.collectAsStateWithLifecycle()
    val liveScanStatus by vm.liveScanStatus.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val recentDrills by vm.recentDrills.collectAsStateWithLifecycle()
    val coachMessages by vm.coachMessages.collectAsStateWithLifecycle()
    val isCoachBusy by vm.isCoachBusy.collectAsStateWithLifecycle()
    val coachError by vm.coachError.collectAsStateWithLifecycle()

    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    fun startOrStopOverlay(start: Boolean) {
        val serviceIntent = Intent(context, GhostOverlayService::class.java)
        if (start) {
            if (!Settings.canDrawOverlays(context)) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(permIntent)
                scope.launch {
                    snackbarHostState.showSnackbar("Enable 'Display over other apps' for Ghost HUD.")
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        } else {
            context.stopService(serviceIntent)
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val captureIntent = Intent(context, LiveVisionCaptureService::class.java).apply {
                action = ACTION_START_LIVE_VISION
                putExtra(EXTRA_RESULT_CODE, result.resultCode)
                putExtra(EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(captureIntent)
            } else {
                context.startService(captureIntent)
            }
            if (Settings.canDrawOverlays(context)) {
                startOrStopOverlay(true)
            }
            val launched = launchBgmiOrNull(context)
            scope.launch {
                val msg = if (launched) {
                    "Live Watcher & Ghost HUD started! Tap SCAN in BGMI."
                } else {
                    "Live Watcher active! Open BGMI and tap SCAN on the Ghost Pill."
                }
                snackbarHostState.showSnackbar(msg)
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Screen capture permission cancelled.")
            }
        }
    }

    fun requestStartLiveWatcher() {
        if (!Settings.canDrawOverlays(context)) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(permIntent)
            scope.launch {
                snackbarHostState.showSnackbar("First allow 'Display over other apps', then tap Watch BGMI Live.")
            }
            return
        }
        val projectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    fun toggleLiveWatcher() {
        if (liveVisionActive) {
            val stopIntent = Intent(context, LiveVisionCaptureService::class.java).apply {
                action = ACTION_STOP_LIVE_VISION
            }
            context.startService(stopIntent)
            scope.launch { snackbarHostState.showSnackbar("Live BGMI Watcher stopped.") }
        } else {
            requestStartLiveWatcher()
        }
    }

    LaunchedEffect(liveVisionTriggerSignal) {
        if (liveVisionTriggerSignal > 0 && !liveVisionActive) {
            requestStartLiveWatcher()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                vm.refreshTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gtModeEnabled) {
        GtModeHelper.applyWindowRefreshPreference(activity, gtModeEnabled)
    }

    fun handleGhostHudAndLaunchBgmi() {
        activeProfile?.let { profile ->
            copyTextToClipboard(context, "BGMI Sensitivity", profile.toClipboardSummary())
        }
        if (Settings.canDrawOverlays(context)) {
            startOrStopOverlay(true)
        }
        val launched = launchBgmiOrNull(context)
        if (!launched) {
            scope.launch {
                val msg = if (Settings.canDrawOverlays(context)) {
                    "Sensitivity copied & Ghost HUD active. Open BGMI & tap INSERT!"
                } else {
                    "Sensitivity copied! Allow Overlay Permission in Ghost & GT tab for floating HUD."
                }
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val navItems = listOf(
        NavDestinationItem(
            route = ROUTE_ANALYZER,
            labelRes = R.string.nav_analyzer,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome,
            testTag = "nav_analyzer"
        ),
        NavDestinationItem(
            route = ROUTE_GHOST_GT,
            labelRes = R.string.nav_ghost,
            selectedIcon = Icons.Filled.CenterFocusStrong,
            unselectedIcon = Icons.Outlined.CenterFocusStrong,
            testTag = "nav_ghost_gt"
        ),
        NavDestinationItem(
            route = ROUTE_COACH,
            labelRes = R.string.nav_coach,
            selectedIcon = Icons.Filled.Psychology,
            unselectedIcon = Icons.Outlined.Psychology,
            testTag = "nav_coach"
        ),
        NavDestinationItem(
            route = ROUTE_LOADOUTS,
            labelRes = R.string.nav_loadouts,
            selectedIcon = Icons.Filled.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            testTag = "nav_loadouts"
        )
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GHOST",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SENS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = {
                            val next = !gtModeEnabled
                            vm.toggleGtMode(next)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (next) "GT Mode ON • 120 FPS & sensitivity calibrated!" else "GT Mode OFF"
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (gtModeEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("topbar_gt_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Toggle GT Mode",
                                tint = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (gtModeEnabled) "GT ${telemetry.currentRefreshHz}Hz" else "GT OFF",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                navItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = stringResource(item.labelRes)
                            )
                        },
                        label = { Text(stringResource(item.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(item.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_ANALYZER,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(ROUTE_ANALYZER) {
                AnalyzerScreen(
                    selectedImageUri = selectedImageUri,
                    request = analyzerRequest,
                    analyzerState = analyzerState,
                    activeProfile = activeProfile,
                    gtModeEnabled = gtModeEnabled,
                    liveVisionActive = liveVisionActive,
                    liveScanStatus = liveScanStatus,
                    currentRefreshHz = telemetry.currentRefreshHz,
                    onSelectImage = vm::setScreenshotUri,
                    onUpdateRequest = vm::updateRequest,
                    onAnalyzeClick = vm::analyzeAndGenerateSensitivity,
                    onToggleLiveWatcher = ::toggleLiveWatcher,
                    onToggleGtMode = {
                        val next = !gtModeEnabled
                        vm.toggleGtMode(next)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (next) "GT Mode ON • 120 FPS ready!" else "GT Mode OFF"
                            )
                        }
                    },
                    onCopyProfile = { profile ->
                        copyTextToClipboard(context, "BGMI Sensitivity", profile.toClipboardSummary())
                        scope.launch {
                            snackbarHostState.showSnackbar("Copied ${profile.name} sensitivity!")
                        }
                    },
                    onLaunchGhostAndBgmi = ::handleGhostHudAndLaunchBgmi
                )
            }

            composable(ROUTE_GHOST_GT) {
                GhostModeScreen(
                    hudSettings = ghostSettings,
                    gtModeEnabled = gtModeEnabled,
                    telemetry = telemetry,
                    activeProfile = activeProfile,
                    recentDrills = recentDrills,
                    hasOverlayPermission = hasOverlayPermission,
                    onToggleGtMode = vm::toggleGtMode,
                    onRefreshTelemetry = vm::refreshTelemetry,
                    onCalibrate120Fps = {
                        vm.calibrateActiveProfileFor120Fps()
                        scope.launch {
                            snackbarHostState.showSnackbar("Active loadout calibrated for 120 FPS!")
                        }
                    },
                    onOpenDisplaySettings = { GtModeHelper.openDisplaySettings(context) },
                    onUpdateReticleStyle = vm::updateReticleStyle,
                    onUpdateReticleColor = vm::updateReticleColor,
                    onUpdateOpacity = vm::updateOverlayOpacity,
                    onUpdateShowQuickSens = vm::updateShowQuickSens,
                    onToggleOverlayService = ::startOrStopOverlay,
                    onRequestOverlayPermission = {
                        val permIntent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(permIntent)
                    },
                    onRecordDrill = vm::recordDrillSession
                )
            }

            composable(ROUTE_COACH) {
                CoachScreen(
                    messages = coachMessages,
                    isBusy = isCoachBusy,
                    errorMessage = coachError,
                    onSendMessage = vm::sendCoachMessage,
                    onDismissError = vm::clearCoachError
                )
            }

            composable(ROUTE_LOADOUTS) {
                LoadoutsScreen(
                    profiles = allProfiles,
                    onActivate = { id ->
                        vm.activateProfile(id)
                        scope.launch { snackbarHostState.showSnackbar("Loadout activated for Ghost HUD!") }
                    },
                    onCopy = { profile ->
                        copyTextToClipboard(context, "BGMI Sensitivity", profile.toClipboardSummary())
                        scope.launch { snackbarHostState.showSnackbar("Copied ${profile.name}!") }
                    },
                    onSaveEdit = { updated ->
                        vm.saveProfileEdits(updated)
                        scope.launch { snackbarHostState.showSnackbar("Saved changes to ${updated.name}.") }
                    },
                    onDelete = vm::deleteProfile
                )
            }
        }
    }
}
