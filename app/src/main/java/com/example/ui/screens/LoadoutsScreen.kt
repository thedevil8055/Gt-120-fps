package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SensitivityProfile
import com.example.ui.components.SensitivityMatrixCard
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.theme.TacticalLime
import kotlin.math.roundToInt

@Composable
fun LoadoutsScreen(
    profiles: List<SensitivityProfile>,
    onActivate: (Long) -> Unit,
    onCopy: (SensitivityProfile) -> Unit,
    onSaveEdit: (SensitivityProfile) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingProfile by remember { mutableStateOf<SensitivityProfile?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TacticalSectionHeader(
                title = "Saved BGMI Loadouts",
                subtitle = "Active loadout instantly syncs with your Floating Ghost HUD"
            )
        }

        items(profiles, key = { it.id }) { profile ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.5.dp,
                    if (profile.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (profile.isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalLime,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${profile.gripStyle} • ${profile.gyroMode} • ${profile.fpsTier} • ${profile.weaponFocus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!profile.isPreset && !profile.isActive) {
                            IconButton(
                                onClick = { onDelete(profile.id) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete loadout",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    SensitivityMatrixCard(profile = profile)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!profile.isActive) {
                            Button(
                                onClick = { onActivate(profile.id) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("activate_profile_${profile.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Activate", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        OutlinedButton(
                            onClick = { onCopy(profile) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { editingProfile = profile },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tune", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    editingProfile?.let { target ->
        QuickTuneDialog(
            profile = target,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                onSaveEdit(updated)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun QuickTuneDialog(
    profile: SensitivityProfile,
    onDismiss: () -> Unit,
    onSave: (SensitivityProfile) -> Unit
) {
    var adsRedDot by remember { mutableIntStateOf(profile.ads.redDot) }
    var ads3x by remember { mutableIntStateOf(profile.ads.scope3x) }
    var ads4x by remember { mutableIntStateOf(profile.ads.scope4x) }
    var gyroRedDot by remember { mutableIntStateOf(profile.gyro.redDot) }
    var gyro3x by remember { mutableIntStateOf(profile.gyro.scope3x) }
    var gyro4x by remember { mutableIntStateOf(profile.gyro.scope4x) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Fine-Tune ${profile.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TuneSlider("ADS Red Dot", adsRedDot, 10..200) { adsRedDot = it }
                TuneSlider("ADS 3x Scope", ads3x, 10..150) { ads3x = it }
                TuneSlider("ADS 4x Scope", ads4x, 5..120) { ads4x = it }
                TuneSlider("Gyro Red Dot", gyroRedDot, 50..400) { gyroRedDot = it }
                TuneSlider("Gyro 3x Scope", gyro3x, 50..400) { gyro3x = it }
                TuneSlider("Gyro 4x Scope", gyro4x, 50..400) { gyro4x = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = profile.copy(
                        ads = profile.ads.copy(redDot = adsRedDot, scope3x = ads3x, scope4x = ads4x),
                        gyro = profile.gyro.copy(redDot = gyroRedDot, scope3x = gyro3x, scope4x = gyro4x),
                        adsGyro = profile.adsGyro.copy(redDot = gyroRedDot, scope3x = gyro3x, scope4x = gyro4x)
                    )
                    onSave(updated)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TuneSlider(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}
