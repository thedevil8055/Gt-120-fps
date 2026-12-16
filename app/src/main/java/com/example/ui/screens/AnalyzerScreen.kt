package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AnalyzerRequest
import com.example.model.SensitivityProfile
import com.example.ui.AnalyzerUiState
import com.example.ui.components.InstantApplyActionRow
import com.example.ui.components.SelectorChipGroup
import com.example.ui.components.SensitivityMatrixCard
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.theme.CrimsonRecoil
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.TacticalLime

@Composable
fun AnalyzerScreen(
    selectedImageUri: Uri?,
    request: AnalyzerRequest,
    analyzerState: AnalyzerUiState,
    activeProfile: SensitivityProfile?,
    gtModeEnabled: Boolean,
    liveVisionActive: Boolean,
    liveScanStatus: String,
    currentRefreshHz: Int,
    onSelectImage: (Uri?) -> Unit,
    onUpdateRequest: ((AnalyzerRequest) -> AnalyzerRequest) -> Unit,
    onAnalyzeClick: () -> Unit,
    onToggleLiveWatcher: () -> Unit,
    onToggleGtMode: () -> Unit,
    onCopyProfile: (SensitivityProfile) -> Unit,
    onLaunchGhostAndBgmi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onSelectImage(uri) }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(MaterialTheme.shapes.large)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_analyzer),
                contentDescription = "BGMI Vision Sensitivity Analyzer Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.2f),
                                ObsidianBg.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE BGMI VISION & GT",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (gtModeEnabled) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "GT ${currentRefreshHz}Hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalLime,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Game khelte time floating SCAN se sensitivity banayein, 1-click INSERT & GT Mode chalu karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1-CLICK LIVE WATCHER & 1-CLICK GT MODE COMMAND CARD
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.5.dp,
                if (liveVisionActive) PhantomCyan else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (liveVisionActive) PhantomCyan else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (liveVisionActive) "LIVE WATCHER ACTIVE" else "In-Game Live Watcher",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (liveVisionActive) PhantomCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (liveScanStatus.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = liveScanStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = PhantomCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Launch karte hi floating pill (SCAN • INSERT • GT) BGMI ke upar dikhegi. Game me 1 click par SCAN aur 1 click par INSERT karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onToggleLiveWatcher,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (liveVisionActive) CrimsonRecoil else PhantomCyan,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("one_click_live_watcher_button")
                    ) {
                        Icon(
                            imageVector = if (liveVisionActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (liveVisionActive) "Stop Live Watch" else "Watch BGMI Live",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleGtMode,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.5.dp,
                            if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("one_click_gt_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (gtModeEnabled) "GT 120 ON" else "GT 120Hz",
                            color = if (gtModeEnabled) TacticalLime else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Screenshot Picker Card (Offline / Gallery Scan option)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (selectedImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("screenshot_picker_card")
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
        ) {
            if (selectedImageUri == null) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Upload BGMI screenshot",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Or Upload Saved BGMI Screenshot",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Gameplay, Training Ground, HUD, ya Sensitivity screen select karein.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = "Selected BGMI screenshot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianBg.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(
                            onClick = { onSelectImage(null) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove screenshot",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBg.copy(alpha = 0.82f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Screenshot Ready for AI Scan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Calibration Controls
        TacticalSectionHeader(
            title = "Player & Device Profile",
            subtitle = "Live Watcher & Screenshot AI dono is setup ka use karenge"
        )

        SelectorChipGroup(
            label = "CLAW / GRIP",
            options = listOf("2-Finger", "3-Finger Claw", "4-Finger Claw", "5-Finger"),
            selected = request.gripStyle,
            onSelect = { sel -> onUpdateRequest { it.copy(gripStyle = sel) } },
            testTagPrefix = "grip"
        )

        SelectorChipGroup(
            label = "GYROSCOPE",
            options = listOf("Always On", "Scope On", "Off"),
            selected = request.gyroMode,
            onSelect = { sel -> onUpdateRequest { it.copy(gyroMode = sel) } },
            testTagPrefix = "gyro"
        )

        SelectorChipGroup(
            label = "FRAME RATE",
            options = listOf("60 FPS", "90 FPS", "120 FPS"),
            selected = request.fpsTier,
            onSelect = { sel -> onUpdateRequest { it.copy(fpsTier = sel) } },
            testTagPrefix = "fps"
        )

        SelectorChipGroup(
            label = "WEAPON FOCUS",
            options = listOf("M416 + 4x", "AKM / Beryl", "SCAR-L", "AWM / Sniper", "SMG / TDM"),
            selected = request.weaponFocus,
            onSelect = { sel -> onUpdateRequest { it.copy(weaponFocus = sel) } },
            testTagPrefix = "weapon"
        )

        SelectorChipGroup(
            label = "PLAYSTYLE",
            options = listOf("Laser Spray", "Close Range", "Sniper / DMR", "Balanced"),
            selected = request.playstyle,
            onSelect = { sel -> onUpdateRequest { it.copy(playstyle = sel) } },
            testTagPrefix = "style"
        )

        OutlinedTextField(
            value = request.notes,
            onValueChange = { txt -> onUpdateRequest { it.copy(notes = txt) } },
            label = { Text("Extra issue (optional)") },
            placeholder = { Text("e.g. 4x spray upar ja rahi hai ya TDM slow lag raha hai") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("analyzer_notes_input")
        )

        // Generate CTA
        Button(
            onClick = onAnalyzeClick,
            enabled = analyzerState !is AnalyzerUiState.Loading,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("generate_sensitivity_button")
        ) {
            if (analyzerState is AnalyzerUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Analyzing BGMI Setup...", style = MaterialTheme.typography.titleSmall)
            } else {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedImageUri != null) "Scan Screenshot & Generate Sensitivity" else "Generate AI Sensitivity",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        // Error Banner
        AnimatedVisibility(visible = analyzerState is AnalyzerUiState.Error) {
            val message = (analyzerState as? AnalyzerUiState.Error)?.message.orEmpty()
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Result / Active Profile Display + Instant Apply Bar
        val displayProfile = (analyzerState as? AnalyzerUiState.Success)?.profile ?: activeProfile
        if (displayProfile != null) {
            if (analyzerState is AnalyzerUiState.Success) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = TacticalLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "New AI sensitivity activated! Tap Ghost HUD + BGMI to view & insert values inside the game.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            TacticalSectionHeader(
                title = "Active Quick-Insert Matrix",
                subtitle = displayProfile.detectedContext
            )

            SensitivityMatrixCard(profile = displayProfile)

            if (displayProfile.proTips.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tactical Recoil Notes",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        displayProfile.proTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            InstantApplyActionRow(
                onCopyAll = { onCopyProfile(displayProfile) },
                onLaunchGhostAndBgmi = onLaunchGhostAndBgmi
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
