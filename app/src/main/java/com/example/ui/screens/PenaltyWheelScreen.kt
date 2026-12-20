package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.PenaltyItem
import com.example.data.Player
import com.example.ui.components.NaqqalBanner
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun PenaltyWheelScreen(
    players: List<Player>,
    suggestedLoserId: String?,
    penalties: List<PenaltyItem>,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    naqqalLine: String,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAwardBravePoint: (String) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var selectedPlayerId by remember(suggestedLoserId, players) {
        mutableStateOf(suggestedLoserId ?: players.firstOrNull()?.id)
    }
    var currentPenalty by remember { mutableStateOf<PenaltyItem?>(null) }
    var awarded by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf("همه") }
    val filteredPenalties = remember(penalties, filterMode) {
        when (filterMode) {
            "جرئت" -> penalties.filter { it.type == "جرئت" }
            "حقیقت" -> penalties.filter { it.type == "حقیقت" }
            else -> penalties
        }.ifEmpty { penalties }
    }

    val sliceColors = listOf(
        palette.danger,
        palette.secondary,
        palette.primary,
        Color(0xFF7C3AED),
        Color(0xFF0EA5E9),
        Color(0xFFEC4899),
        Color(0xFFF97316),
        Color(0xFF22C55E),
    )
    val sliceCount = 12

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "چرخ جریمه (جرئت یا حقیقت)",
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = onBack,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NaqqalBanner(text = naqqalLine)

            // Loser / Victim Picker
            Text(
                text = "نوبت جریمه‌ی کیه؟",
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryLight,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(players, key = { it.id }) { p ->
                    val selected = p.id == selectedPlayerId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPlayerId = p.id },
                        label = { Text("${p.avatar} ${p.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.danger,
                            selectedLabelColor = palette.textPrimary,
                            containerColor = palette.surface,
                            labelColor = palette.textPrimary,
                        ),
                    )
                }
            }

            // Category Filter Chips (همه / جرئت / حقیقت)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("همه" to "همه (${penalties.size.toFa()})", "جرئت" to "فقط جرئت 🔥", "حقیقت" to "فقط حقیقت 🤭").forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = {
                            sound.playTick()
                            filterMode = key
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = palette.backgroundDeep,
                            containerColor = palette.surface,
                            labelColor = palette.textPrimary,
                        ),
                    )
                }
            }

            // Spinning Canvas Wheel
            Box(
                modifier = Modifier.size(270.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = size.minDimension - 16.dp.toPx()
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val sweep = 360f / sliceCount

                    rotate(degrees = rotation.value) {
                        for (i in 0 until sliceCount) {
                            drawArc(
                                color = sliceColors[i % sliceColors.size],
                                startAngle = i * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                            )
                            drawArc(
                                color = palette.backgroundDeep.copy(alpha = 0.7f),
                                startAngle = i * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                        // Outer golden rim
                        drawCircle(
                            color = palette.primary,
                            radius = diameter / 2f,
                            center = center,
                            style = Stroke(width = 6.dp.toPx()),
                        )
                    }

                    // Center hub
                    drawCircle(
                        color = palette.backgroundDeep,
                        radius = 30.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = palette.primary,
                        radius = 26.dp.toPx(),
                        center = center,
                        style = Stroke(width = 3.dp.toPx()),
                    )

                    // Top pointer arrow
                    val ptr = Path().apply {
                        moveTo(center.x, 30.dp.toPx())
                        lineTo(center.x - 14.dp.toPx(), 2.dp.toPx())
                        lineTo(center.x + 14.dp.toPx(), 2.dp.toPx())
                        close()
                    }
                    drawPath(ptr, color = palette.textPrimary)
                    drawPath(ptr, color = palette.danger, style = Stroke(width = 2.dp.toPx()))
                }

                Text(
                    text = if (isSpinning) "⏳" else "🎯",
                    fontSize = 24.sp,
                )
            }

            Button(
                onClick = {
                    if (isSpinning) return@Button
                    isSpinning = true
                    awarded = false
                    currentPenalty = null
                    scope.launch {
                        sound.playTombak()
                        val extraSpin = 1440f + Random.nextFloat() * 1080f
                        val sliceStep = 360f / sliceCount
                        var lastSliceIdx = (rotation.value / sliceStep).toInt()
                        rotation.animateTo(
                            targetValue = rotation.value + extraSpin,
                            animationSpec = tween(
                                durationMillis = 2800,
                                easing = CubicBezierEasing(0.15f, 0.85f, 0.25f, 1f),
                            ),
                        ) {
                            val currentSliceIdx = (value / sliceStep).toInt()
                            if (currentSliceIdx != lastSliceIdx) {
                                lastSliceIdx = currentSliceIdx
                                sound.playTick()
                            }
                        }
                        currentPenalty = filteredPenalties.random()
                        sound.playApplause()
                        isSpinning = false
                    }
                },
                enabled = !isSpinning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.danger,
                    contentColor = palette.textPrimary,
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("spin_wheel_button"),
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSpinning) "داره می‌چرخه..." else "بچرخون! (${filteredPenalties.size.toFa()} جریمه)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            AnimatedVisibility(visible = currentPenalty != null) {
                val item = currentPenalty ?: return@AnimatedVisibility
                val chosen = players.find { it.id == selectedPlayerId }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(
                        2.dp,
                        if (item.type == "جرئت") palette.dangerLight else palette.secondaryLight
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (item.type == "جرئت") palette.danger.copy(alpha = 0.3f)
                                    else palette.secondary.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(50.dp),
                                )
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${item.type} ${if (item.type == "جرئت") "🔥" else "🤭"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                        }
                        if (chosen != null) {
                            Text(
                                text = "برای ${chosen.avatar} ${chosen.name}:",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryLight,
                            )
                        }
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        if (chosen != null && !awarded) {
                            Button(
                                onClick = {
                                    onAwardBravePoint(chosen.id)
                                    sound.playWin()
                                    awarded = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.success,
                                    contentColor = palette.backgroundDeep,
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("penalty_done_button"),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("انجام داد! (+۳ امتیاز شجاعت)")
                            }
                        } else if (awarded) {
                            Text(
                                text = "✅ امتیاز شجاعت ثبت شد! دمش گرم!",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.success,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
