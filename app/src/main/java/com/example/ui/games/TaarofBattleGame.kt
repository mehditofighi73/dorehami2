package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GeminiStatus
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.Player
import com.example.data.TaarofScenario
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TaarofMeter
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class TaarofPhase { SETUP, BATTLE, VOTE, RESULT }

@Composable
fun TaarofBattleGame(
    players: List<Player>,
    drawScenario: () -> TaarofScenario,
    geminiStatus: GeminiStatus,
    freshCardCount: Int,
    onGenerateFreshCard: () -> Unit,
    aiFeaturesEnabled: Boolean = false,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScore: (String, Int) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    onOpenPenaltyWheel: (String?) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.TAAROF_BATTLE.accentColor

    var roundSeed by rememberSaveable { mutableIntStateOf(0) }
    var scenario by remember(roundSeed) { mutableStateOf(drawScenario()) }
    var seenFreshCount by rememberSaveable { mutableIntStateOf(freshCardCount) }
    var phase by rememberSaveable(roundSeed) { mutableStateOf(TaarofPhase.SETUP) }

    LaunchedEffect(freshCardCount) {
        if (freshCardCount > seenFreshCount) {
            seenFreshCount = freshCardCount
            if (phase == TaarofPhase.SETUP) {
                scenario = drawScenario()
            }
        }
    }

    var p1Id by rememberSaveable { mutableStateOf(players.getOrNull(0)?.id) }
    var p2Id by rememberSaveable { mutableStateOf(players.getOrNull(1)?.id ?: players.getOrNull(0)?.id) }
    val p1 = players.find { it.id == p1Id } ?: players[0]
    val p2 = players.find { it.id == p2Id } ?: players.getOrElse(1) { players[0] }

    var activePlayer by rememberSaveable(roundSeed) { mutableIntStateOf(1) } // 1 or 2
    var turnSeconds by rememberSaveable(roundSeed) { mutableIntStateOf(4) }
    var isPaused by rememberSaveable(roundSeed) { mutableStateOf(false) }
    var volleyCount by rememberSaveable(roundSeed) { mutableIntStateOf(0) }
    var meterValue by rememberSaveable(roundSeed) { mutableFloatStateOf(0.5f) } // 0 = p2 leads, 1 = p1 leads
    val animatedMeter by animateFloatAsState(meterValue, animationSpec = spring(), label = "meter")
    var winnerId by rememberSaveable(roundSeed) { mutableStateOf<String?>(null) }
    var loserId by rememberSaveable(roundSeed) { mutableStateOf<String?>(null) }
    var reasonText by rememberSaveable(roundSeed) { mutableStateOf("") }

    AccurateCountdownEffect(
        running = phase == TaarofPhase.BATTLE && !isPaused && turnSeconds > 0,
        secondsLeft = turnSeconds,
        onSecondsChanged = { turnSeconds = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playBuzz()
            val loser = if (activePlayer == 1) p1 else p2
            val winner = if (activePlayer == 1) p2 else p1
            winnerId = winner.id
            loserId = loser.id
            reasonText = "${loser.name} بیشتر از ۴ ثانیه مکث کرد و تعارف رو باخت!"
            onAddScore(winner.id, 6)
            onRecordMatch(
                "نبرد تعارف",
                winner.name,
                "«${scenario.title}» • ${volleyCount.toFa()} پاس‌کاری (+۶)",
            )
            phase = TaarofPhase.RESULT
        },
        resetKey = Pair(activePlayer, volleyCount),
        warningThreshold = 4,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "نبرد تعارف",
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Scenario Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(2.dp, accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "🫖 ${scenario.title}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
                    )
                    Text(
                        text = scenario.scenario,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.backgroundDeep.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = "جمله شروع: «${scenario.opener}»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            when (phase) {
                TaarofPhase.SETUP -> {
                    Text("مبارز اول:", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(players, key = { "p1_${it.id}" }) { p ->
                            FilterChip(
                                selected = p.id == p1Id,
                                onClick = { p1Id = p.id },
                                label = { Text("${p.avatar} ${p.name}") },
                            )
                        }
                    }
                    Text("مبارز دوم:", style = MaterialTheme.typography.titleMedium, color = palette.secondaryLight)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(players, key = { "p2_${it.id}" }) { p ->
                            FilterChip(
                                selected = p.id == p2Id,
                                onClick = { p2Id = p.id },
                                label = { Text("${p.avatar} ${p.name}") },
                            )
                        }
                    }
                    if (aiFeaturesEnabled) {
                        OutlinedButton(
                            onClick = {
                                onGenerateFreshCard()
                            },
                            enabled = geminiStatus !is GeminiStatus.Loading,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (geminiStatus is GeminiStatus.Loading) "در حال ساخت سناریوی تازه..." else "سناریوی تازه با Gemini",
                                color = palette.secondaryLight,
                            )
                        }
                        if (geminiStatus is GeminiStatus.Success) {
                            Text(geminiStatus.message, color = palette.success, style = MaterialTheme.typography.bodyMedium)
                        } else if (geminiStatus is GeminiStatus.Error) {
                            Text(geminiStatus.message, color = palette.primaryLight, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            phase = TaarofPhase.BATTLE
                        },
                        enabled = p1Id != p2Id || players.size < 2,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("taarof_start_button"),
                    ) {
                        Text("شروع نبرد تعارف!", style = MaterialTheme.typography.titleLarge)
                    }
                }

                TaarofPhase.BATTLE -> {
                    val current = if (activePlayer == 1) p1 else p2
                    Text(
                        text = "نوبت: ${current.avatar} ${current.name}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (activePlayer == 1) palette.primaryLight else palette.secondaryLight,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (turnSeconds <= 2) palette.danger.copy(alpha = 0.35f) else palette.surface,
                            border = BorderStroke(2.dp, if (turnSeconds <= 2) palette.dangerLight else accent),
                        ) {
                            Text(
                                text = "${turnSeconds.toFa()} ثانیه",
                                style = MaterialTheme.typography.displayMedium,
                                color = if (turnSeconds <= 2) palette.dangerLight else palette.primaryLight,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                sound.playTick()
                                isPaused = !isPaused
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("taarof_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPaused) "ادامه تایمر" else "مکث تایمر",
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPaused) "ادامه" else "مکث")
                        }
                    }

                    Text(
                        text = "تعداد پاس‌کاری تعارف: ${volleyCount.toFa()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                    )

                    // Primary button: Successfully taarof'd! Resets 4-sec timer and switches turn!
                    Button(
                        onClick = {
                            sound.playTombak()
                            volleyCount++
                            activePlayer = if (activePlayer == 1) 2 else 1
                            turnSeconds = 4
                            isPaused = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.secondary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("taarof_pass_button"),
                    ) {
                        Text("تعارف زدم! پاس به حریف 🔁", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playBuzz()
                                val loser = current
                                val winner = if (activePlayer == 1) p2 else p1
                                winnerId = winner.id
                                loserId = loser.id
                                reasonText = "${loser.name} قبول کرد یا جمله تکراری گفت!"
                                onAddScore(winner.id, 6)
                                onRecordMatch(
                                    "نبرد تعارف",
                                    winner.name,
                                    "«${scenario.title}» • ${loser.name} قبول کرد (+۶)",
                                )
                                phase = TaarofPhase.RESULT
                            },
                            border = BorderStroke(1.5.dp, palette.dangerLight),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text("قبول کرد / تکرار ❌", color = palette.dangerLight)
                        }
                        OutlinedButton(
                            onClick = {
                                sound.playApplause()
                                phase = TaarofPhase.VOTE
                            },
                            border = BorderStroke(1.5.dp, palette.primary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text("تعارف‌سنج جمع 📊", color = palette.primary)
                        }
                    }
                }

                TaarofPhase.VOTE -> {
                    Text(
                        text = "تعارف‌سنجِ جمع",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primary,
                    )
                    TaarofMeter(
                        progress = animatedMeter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${p2.avatar} ${p2.name}", color = palette.secondaryLight, style = MaterialTheme.typography.titleMedium)
                        Text("${p1.avatar} ${p1.name}", color = palette.dangerLight, style = MaterialTheme.typography.titleMedium)
                    }
                    Slider(
                        value = meterValue,
                        onValueChange = { meterValue = it },
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primary,
                            activeTrackColor = palette.danger,
                            inactiveTrackColor = palette.secondary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            sound.playWin()
                            val p1Wins = meterValue >= 0.5f
                            val winner = if (p1Wins) p1 else p2
                            val loser = if (p1Wins) p2 else p1
                            winnerId = winner.id
                            loserId = loser.id
                            reasonText = "تعارف‌سنج جمع ${winner.name} را استاد تعارفِ این دور اعلام کرد!"
                            onAddScore(winner.id, 7)
                            onRecordMatch(
                                "نبرد تعارف",
                                winner.name,
                                "«${scenario.title}» • رأی تعارف‌سنج (+۷)",
                            )
                            phase = TaarofPhase.RESULT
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
                        Text("ثبت رأی تعارف‌سنج", fontWeight = FontWeight.Bold)
                    }
                }

                TaarofPhase.RESULT -> {
                    val winner = players.find { it.id == winnerId }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.success),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("👑", fontSize = 48.sp)
                            Text(
                                text = "برنده: ${winner?.avatar.orEmpty()} ${winner?.name.orEmpty()}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.primaryLight,
                            )
                            Text(
                                text = reasonText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenPenaltyWheel(loserId) },
                            border = BorderStroke(1.5.dp, palette.dangerLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, tint = palette.dangerLight)
                            Spacer(Modifier.width(6.dp))
                            Text("چرخ جریمه", color = palette.dangerLight)
                        }
                        Button(
                            onClick = { roundSeed++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("دور بعدی", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
