package com.example.localmusic

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(onDismiss: () -> Unit) {
    val eq by AudioEngine.eqState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        "Equalizer & FX",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        if (eq.sessionActive) "Live audio session active"
                        else "Applies automatically when playing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { AudioEngine.resetToFlat() },
                    enabled = eq.enabled
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset to Flat")
                }
                Switch(
                    checked = eq.enabled,
                    onCheckedChange = { AudioEngine.setEqEnabled(it) }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Presets Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.alpha(if (eq.enabled) 1f else 0.5f)
            ) {
                if (eq.selectedPreset == -1) {
                    item {
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = { Text("Custom") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                itemsIndexed(eq.presetNames) { index, name ->
                    val selected = eq.selectedPreset == index
                    FilterChip(
                        selected = selected,
                        onClick = { if (eq.enabled) AudioEngine.selectPreset(index) },
                        label = { Text(name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Frequency Curve + Vertical Band Faders Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (eq.enabled) 1f else 0.45f)
            ) {
                Column(Modifier.padding(16.dp)) {
                    EqCurvePreview(
                        bandLevels = eq.bandLevels,
                        minLevel = eq.minBandLevel,
                        maxLevel = eq.maxBandLevel,
                        enabled = eq.enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (band in 0 until eq.bandCount) {
                            val level = eq.bandLevels.getOrElse(band) { 0 }
                            val freqHz = eq.centerFreqsHz.getOrElse(band) { 1000 }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = formatDbLabel(level),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (eq.enabled && level != 0)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                VerticalEqSlider(
                                    value = level,
                                    min = eq.minBandLevel,
                                    max = eq.maxBandLevel,
                                    enabled = eq.enabled,
                                    onValueChange = { AudioEngine.setBandLevel(band, it) },
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(150.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = formatFreqLabel(freqHz),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bass Boost & Virtualizer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (eq.enabled) 1f else 0.45f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FxSliderCard(
                    title = "Bass Boost",
                    value = eq.bassBoostStrength,
                    enabled = eq.enabled,
                    accent = MaterialTheme.colorScheme.secondary,
                    onValueChange = { AudioEngine.setBassBoost(it) },
                    modifier = Modifier.weight(1f)
                )
                FxSliderCard(
                    title = "Surround",
                    value = eq.virtualizerStrength,
                    enabled = eq.enabled,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onValueChange = { AudioEngine.setVirtualizer(it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EqCurvePreview(
    bandLevels: List<Int>,
    minLevel: Int,
    maxLevel: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "eqLineColor"
    )
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        if (bandLevels.isEmpty()) return@Canvas
        val range = (maxLevel - minLevel).coerceAtLeast(1).toFloat()
        val zeroY = size.height * (1f - ((0 - minLevel) / range))
        drawLine(
            color = zeroLineColor,
            start = Offset(0f, zeroY),
            end = Offset(size.width, zeroY),
            strokeWidth = 1.5.dp.toPx()
        )

        val stepX = if (bandLevels.size > 1) size.width / (bandLevels.size - 1) else size.width
        val points = bandLevels.mapIndexed { i, lvl ->
            val norm = ((lvl - minLevel) / range).coerceIn(0f, 1f)
            val pad = 6.dp.toPx()
            val y = pad + (1f - norm) * (size.height - pad * 2)
            Offset(i * stepX, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun VerticalEqSlider(
    value: Int,
    min: Int,
    max: Int,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val thumbCore = MaterialTheme.colorScheme.onPrimary

    val fraction = if (max > min) ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f) else 0.5f
    val zeroFraction = if (max > min) ((0 - min).toFloat() / (max - min)).coerceIn(0f, 1f) else 0.5f

    Box(
        modifier = modifier
            .pointerInput(enabled, min, max) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val pad = 12.dp.toPx()
                    val usable = (size.height - pad * 2).coerceAtLeast(1f)
                    val norm = 1f - ((offset.y - pad) / usable).coerceIn(0f, 1f)
                    onValueChange((min + norm * (max - min)).roundToInt())
                }
            }
            .pointerInput(enabled, min, max) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val pad = 12.dp.toPx()
                    val usable = (size.height - pad * 2).coerceAtLeast(1f)
                    val norm = 1f - ((change.position.y - pad) / usable).coerceIn(0f, 1f)
                    onValueChange((min + norm * (max - min)).roundToInt())
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 12.dp.toPx()
            val trackW = 6.dp.toPx()
            val centerX = size.width / 2f
            val trackTop = pad
            val trackBottom = size.height - pad
            val trackH = (trackBottom - trackTop).coerceAtLeast(1f)

            // Background rail
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(centerX - trackW / 2f, trackTop),
                size = Size(trackW, trackH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )

            // Active fill from zero line to thumb
            val zeroY = trackBottom - zeroFraction * trackH
            val thumbY = trackBottom - fraction * trackH
            val fillTop = minOf(zeroY, thumbY)
            val fillBottom = maxOf(zeroY, thumbY)
            if (fillBottom - fillTop > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(centerX - trackW / 2f, fillTop),
                    size = Size(trackW, fillBottom - fillTop),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )
            }

            // Center zero tick
            drawCircle(
                color = activeColor.copy(alpha = 0.5f),
                radius = 2.5.dp.toPx(),
                center = Offset(centerX, zeroY)
            )

            // Thumb glow + handle
            drawCircle(
                color = activeColor.copy(alpha = 0.25f),
                radius = 13.dp.toPx(),
                center = Offset(centerX, thumbY)
            )
            drawCircle(
                color = activeColor,
                radius = 9.dp.toPx(),
                center = Offset(centerX, thumbY)
            )
            drawCircle(
                color = thumbCore,
                radius = 3.5.dp.toPx(),
                center = Offset(centerX, thumbY)
            )
        }
    }
}

@Composable
private fun FxSliderCard(
    title: String,
    value: Int,
    enabled: Boolean,
    accent: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = ((value / 1000f) * 100).roundToInt()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled && pct > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Slider(
                value = value.toFloat(),
                onValueChange = { if (enabled) onValueChange(it.roundToInt()) },
                valueRange = 0f..1000f,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                )
            )
        }
    }
}

private fun formatDbLabel(millibels: Int): String {
    val db = millibels / 100
    return when {
        db > 0 -> "+$db"
        else -> "$db"
    }
}

private fun formatFreqLabel(hz: Int): String =
    if (hz >= 1000) {
        val khz = hz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()}k" else "%.1fk".format(khz)
    } else {
        "${hz}Hz"
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(onDismiss: () -> Unit) {
    val state by AudioEngine.sleepTimerState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMinutes by remember { mutableFloatStateOf(25f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Automatically pause playback",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.isActive) {
                Spacer(Modifier.height(20.dp))
                val progress by animateFloatAsState(
                    targetValue = when {
                        state.endOfTrack -> 1f
                        state.totalMs > 0L -> (state.remainingMs.toFloat() / state.totalMs).coerceIn(0f, 1f)
                        else -> 0f
                    },
                    animationSpec = tween(300),
                    label = "sleepRing"
                )
                val ringColor = MaterialTheme.colorScheme.tertiary
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(164.dp)
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Timer,
                            contentDescription = null,
                            tint = ringColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.endOfTrack) "End of\ntrack" else formatTime(state.remainingMs),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!state.endOfTrack) {
                        OutlinedButton(
                            onClick = { AudioEngine.addSleepMinutes(5) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("5 min")
                        }
                    }
                    Button(
                        onClick = { AudioEngine.cancelSleepTimer() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text("Turn Off")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "QUICK PRESETS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            val row1 = listOf(10, 15, 30)
            val row2 = listOf(45, 60)

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row1.forEach { mins ->
                    SleepPresetTile(
                        label = "$mins min",
                        onClick = { AudioEngine.startSleepTimer(mins) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row2.forEach { mins ->
                    SleepPresetTile(
                        label = "$mins min",
                        onClick = { AudioEngine.startSleepTimer(mins) },
                        modifier = Modifier.weight(1f)
                    )
                }
                SleepPresetTile(
                    label = "End of track",
                    highlighted = state.isActive && state.endOfTrack,
                    onClick = { AudioEngine.startEndOfTrackTimer() },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Custom duration
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom duration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${customMinutes.roundToInt()} min",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Slider(
                        value = customMinutes,
                        onValueChange = { customMinutes = it },
                        valueRange = 5f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.tertiary,
                            activeTrackColor = MaterialTheme.colorScheme.tertiary
                        )
                    )
                    Button(
                        onClick = { AudioEngine.startSleepTimer(customMinutes.roundToInt()) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Start ${customMinutes.roundToInt()} min timer")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { AudioEngine.setSleepFadeOut(!state.fadeOut) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Fade out audio", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Smoothly lower volume over the final 10 seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.fadeOut,
                        onCheckedChange = { AudioEngine.setSleepFadeOut(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepPresetTile(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    songs: List<Song>,
    ui: PlayerUiState,
    player: Player,
    favorites: Set<Long>,
    onToggleFavorite: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val songMap = remember(songs) { songs.associateBy { it.id.toString() } }
    val queueSongs = remember(ui.queueMediaIds, songMap) {
        ui.queueMediaIds.mapNotNull { id -> songMap[id] }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Playing Queue", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${queueSongs.size} ${if (queueSongs.size == 1) "track" else "tracks"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (queueSongs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Queue is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(queueSongs, key = { idx, s -> "${idx}_${s.id}" }) { index, song ->
                        val isCurrent = index == ui.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    if (index in 0 until player.mediaItemCount) {
                                        player.seekTo(index, 0L)
                                        player.play()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                                AlbumArt(
                                    song = song,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp)),
                                    sizePx = 128
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedNowPlayingBars(
                                            isPlaying = ui.isPlaying,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${song.artist} • ${formatTime(song.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FavoriteIconButton(
                                isFavorite = song.id in favorites,
                                onToggle = { onToggleFavorite(song.id) },
                                iconSize = 20.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
