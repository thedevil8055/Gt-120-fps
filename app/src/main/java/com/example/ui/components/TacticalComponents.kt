package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ReticleStyle
import com.example.model.ScopeSensitivity
import com.example.model.SensitivityProfile
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.TacticalLime

@Composable
fun TacticalSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorChipGroup(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .testTag("${testTagPrefix}_$option")
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(option) }
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SensitivityMatrixCard(
    profile: SensitivityProfile,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = profile.fpsTier,
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalLime,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val headers = listOf("TPP", "FPP", "RD", "2x", "3x", "4x", "6x", "8x")
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "MODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.3f)
                )
                headers.forEach { h ->
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            ScopeRow(label = "CAM", band = profile.camera, accent = PhantomCyan)
            ScopeRow(label = "ADS", band = profile.ads, accent = TacticalLime)
            ScopeRow(label = "GYRO", band = profile.gyro, accent = MaterialTheme.colorScheme.tertiary)
            ScopeRow(label = "A-GY", band = profile.adsGyro, accent = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ScopeRow(
    label: String,
    band: ScopeSensitivity,
    accent: Color
) {
    val values = listOf(
        band.tppNoScope,
        band.fppNoScope,
        band.redDot,
        band.scope2x,
        band.scope3x,
        band.scope4x,
        band.scope6x,
        band.scope8x
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.weight(1.3f)
        )
        values.forEach { v ->
            Text(
                text = v.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun InstantApplyActionRow(
    onCopyAll: () -> Unit,
    onLaunchGhostAndBgmi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onCopyAll,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("copy_sensitivity_button")
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy sensitivity values",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy All", style = MaterialTheme.typography.labelLarge)
        }

        Button(
            onClick = onLaunchGhostAndBgmi,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .weight(1.3f)
                .height(48.dp)
                .testTag("instant_apply_bgmi_button")
        ) {
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "Open Ghost HUD and BGMI",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Ghost HUD + BGMI", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun GhostReticlePreviewBox(
    style: ReticleStyle,
    color: Color,
    opacity: Float,
    gt120Hz: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color(0xFF070A0F))
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val tint = color.copy(alpha = opacity)
            when (style) {
                ReticleStyle.PHANTOM_DOT -> {
                    drawCircle(color = tint, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(
                        color = tint.copy(alpha = opacity * 0.45f),
                        radius = 16.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                ReticleStyle.TACTICAL_CROSS -> {
                    val gap = 7.dp.toPx()
                    val arm = 18.dp.toPx()
                    val stroke = 2.4.dp.toPx()
                    drawLine(tint, Offset(cx - arm, cy), Offset(cx - gap, cy), strokeWidth = stroke)
                    drawLine(tint, Offset(cx + gap, cy), Offset(cx + arm, cy), strokeWidth = stroke)
                    drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy - gap), strokeWidth = stroke)
                    drawLine(tint, Offset(cx, cy + gap), Offset(cx, cy + arm), strokeWidth = stroke)
                    drawCircle(tint, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
                }
                ReticleStyle.DYNAMIC_RING -> {
                    drawCircle(
                        color = tint,
                        radius = 19.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(tint, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
                }
            }
        }

        if (gt120Hz) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = TacticalLime,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "GT 120Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalLime
                    )
                }
            }
        }
    }
}
