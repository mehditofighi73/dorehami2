package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GeminiStatus
import com.example.core.SoundEngine
import com.example.data.GameId
import com.example.data.HafezCouplet
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@Composable
fun HafezFalGame(
    players: List<Player>,
    drawHafez: () -> HafezCouplet,
    hafezAiStatus: GeminiStatus,
    onGenerateInterpretation: (HafezCouplet) -> Unit,
    onClearInterpretation: () -> Unit,
    aiFeaturesEnabled: Boolean = false,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScore: (String, Int) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.HAFEZ_FAL.accentColor

    var ownerIdx by remember { mutableIntStateOf(0) }
    var currentFal by remember { mutableStateOf<HafezCouplet?>(null) }
    var winnerPickedId by remember { mutableStateOf<String?>(null) }
    val owner = players[ownerIdx % players.size]

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "ضمیمه: فال حافظ",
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "نیت کن ${owner.avatar} ${owner.name}!",
                style = MaterialTheme.typography.displayMedium,
                color = palette.primaryLight,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(players.size) { idx ->
                    val p = players[idx]
                    FilterChip(
                        selected = idx == (ownerIdx % players.size),
                        onClick = {
                            ownerIdx = idx
                            currentFal = null
                            winnerPickedId = null
                            onClearInterpretation()
                        },
                        label = { Text("${p.avatar} ${p.name}") },
                    )
                }
            }

            if (currentFal == null) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accent.copy(alpha = 0.25f),
                                        palette.surfaceElevated,
                                    )
                                )
                            )
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("🌹", fontSize = 56.sp)
                        Text(
                            text = "ای حافظِ شیرازی، تو محرم هر رازی...",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "چشم‌ها را ببند، نیت کن و دیوان را بگشا!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Button(
                    onClick = {
                        sound.playWin()
                        currentFal = drawHafez()
                        winnerPickedId = null
                        onClearInterpretation()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = palette.textPrimary,
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("draw_hafez_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("گشودن فال حافظ", style = MaterialTheme.typography.titleLarge)
                }
            } else {
                val fal = currentFal!!
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.5.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.primary.copy(alpha = 0.14f),
                                        accent.copy(alpha = 0.18f),
                                    )
                                )
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("✨ بیتِ فالِ ${owner.name} ✨", style = MaterialTheme.typography.labelLarge, color = palette.primaryLight)
                        Text(
                            text = fal.firstLine,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = fal.secondLine,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Box(
                            modifier = Modifier
                                .background(palette.backgroundDeep.copy(alpha = 0.55f), RoundedCornerShape(50.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "حس و حال: ${fal.themeHint}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLight,
                            )
                        }
                    }
                }

                // Optional humorous AI interpretation via Gemini (hidden when offline-only mode is active)
                if (aiFeaturesEnabled) OutlinedButton(
                    onClick = { onGenerateInterpretation(fal) },
                    enabled = hafezAiStatus !is GeminiStatus.Loading,
                    border = BorderStroke(1.5.dp, palette.secondaryLight.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("hafez_ai_interpret_button"),
                ) {
                    if (hafezAiStatus is GeminiStatus.Loading) {
                        CircularProgressIndicator(
                            color = palette.secondaryLight,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("در حال نوشتن تعبیر طنز...", color = palette.secondaryLight)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondaryLight)
                        Spacer(Modifier.width(6.dp))
                        Text("تعبیر طنز با Gemini (اختیاری)", color = palette.secondaryLight)
                    }
                }
                if (aiFeaturesEnabled) when (hafezAiStatus) {
                    is GeminiStatus.Success -> Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.secondary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.secondaryLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("✨ تعبیرِ بانمکِ Gemini:", style = MaterialTheme.typography.labelLarge, color = palette.secondaryLight)
                            Text(hafezAiStatus.message, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                        }
                    }
                    is GeminiStatus.Error -> Text(
                        text = hafezAiStatus.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )
                    else -> Unit
                }

                Text(
                    text = "بقیه هرکدام یک تعبیر خنده‌دار بگویند!\nبهترین تعبیرگر را انتخاب کن (+۵ امتیاز):",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                )

                val others = players.filter { it.id != owner.id }
                others.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { interpreter ->
                            val picked = winnerPickedId == interpreter.id
                            Surface(
                                onClick = {
                                    if (winnerPickedId == null) {
                                        winnerPickedId = interpreter.id
                                        onAddScore(interpreter.id, 5)
                                        onRecordMatch(
                                            "فال حافظ",
                                            interpreter.name,
                                            "بهترین تعبیر برای فال ${owner.name} (+۵)",
                                        )
                                        sound.playApplause()
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (picked) palette.success.copy(alpha = 0.25f) else palette.surface,
                                border = BorderStroke(
                                    if (picked) 2.dp else 1.dp,
                                    if (picked) palette.success else palette.borderAccent.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(interpreter.avatar, fontSize = 24.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(interpreter.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                AnimatedVisibility(visible = winnerPickedId != null) {
                    val winner = players.find { it.id == winnerPickedId }
                    Text(
                        text = "🎉 تعبیرِ طلایی به ${winner?.name.orEmpty()} رسید (+۵ امتیاز)!",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.success,
                    )
                }

                Button(
                    onClick = {
                        ownerIdx = (ownerIdx + 1) % players.size
                        currentFal = null
                        winnerPickedId = null
                        onClearInterpretation()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فالِ نفر بعدی!", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
