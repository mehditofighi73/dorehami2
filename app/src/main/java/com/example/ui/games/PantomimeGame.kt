package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class PantoPhase { READY, PLAYING, TURN_END }

@Composable
fun PantomimeGame(
    players: List<Player>,
    drawProverb: () -> String,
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
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    onOpenPenaltyWheel: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.PANTOMIME.accentColor

    val team1Players = remember(players) { players.filterIndexed { idx, _ -> idx % 2 == 0 } }
    val team2Players = remember(players) { players.filterIndexed { idx, _ -> idx % 2 == 1 }.ifEmpty { team1Players } }

    var team1Score by rememberSaveable { mutableIntStateOf(0) }
    var team2Score by rememberSaveable { mutableIntStateOf(0) }
    var activeTeam by rememberSaveable { mutableIntStateOf(1) }
    var phase by rememberSaveable { mutableStateOf(PantoPhase.READY) }
    var currentPhrase by rememberSaveable { mutableStateOf(drawProverb()) }
    var seenFreshCount by rememberSaveable { mutableIntStateOf(freshCardCount) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(60) }
    var isTimerRunning by rememberSaveable { mutableStateOf(true) }
    var passesLeft by rememberSaveable { mutableIntStateOf(2) }
    var lastResult by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(freshCardCount) {
        if (freshCardCount > seenFreshCount) {
            seenFreshCount = freshCardCount
            if (phase == PantoPhase.READY) {
                currentPhrase = drawProverb()
            }
        }
    }

    AccurateCountdownEffect(
        running = phase == PantoPhase.PLAYING && isTimerRunning && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            val teamLabel = if (activeTeam == 1) "فیروزه" else "زعفران"
            lastResult = "زمان تمام شد! ضرب‌المثل «$currentPhrase» بود."
            onRecordMatch("پانتومیم ضرب‌المثلی", "زمان تمام شد (تیم $teamLabel)", "عبارت: «$currentPhrase»")
            phase = PantoPhase.TURN_END
        },
        resetKey = Pair(phase, activeTeam),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "پانتومیم ضرب‌المثلی",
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
            // Team scoreboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (activeTeam == 1) palette.surfaceElevated else palette.surface,
                    border = BorderStroke(if (activeTeam == 1) 2.dp else 1.dp, accent),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("تیم فیروزه", style = MaterialTheme.typography.titleMedium, color = palette.secondaryLight)
                        Text(team1Score.toFa(), style = MaterialTheme.typography.displayMedium, color = palette.primaryLight)
                        if (team1Players.isNotEmpty()) {
                            Text(
                                text = team1Players.joinToString("، ") { it.name },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (activeTeam == 2) palette.surfaceElevated else palette.surface,
                    border = BorderStroke(if (activeTeam == 2) 2.dp else 1.dp, palette.dangerLight),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("تیم زعفران", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                        Text(team2Score.toFa(), style = MaterialTheme.typography.displayMedium, color = palette.dangerLight)
                        if (team2Players.isNotEmpty()) {
                            Text(
                                text = team2Players.joinToString("، ") { it.name },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            when (phase) {
                PantoPhase.READY -> {
                    Text(
                        text = "نوبت اجرای تیم: ${if (activeTeam == 1) "فیروزه" else "زعفران"}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                    )

                    HoldToRevealCard(
                        hiddenTitle = "پیش‌نمایش کارت بازیگر",
                        hiddenHint = "فقط بازیگر نگه دارد تا ببیند!",
                        accentColor = accent,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ضرب‌المثل این نوبت:", style = MaterialTheme.typography.labelLarge, color = accent)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = currentPhrase,
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (aiFeaturesEnabled) {
                        OutlinedButton(
                            onClick = onGenerateFreshCard,
                            enabled = geminiStatus !is GeminiStatus.Loading,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (geminiStatus is GeminiStatus.Loading) "در حال ساخت ضرب‌المثل..." else "ضرب‌المثل تازه با Gemini",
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
                            secondsLeft = 60
                            isTimerRunning = true
                            passesLeft = 2
                            phase = PantoPhase.PLAYING
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("pantomime_start_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("شروع ۶۰ ثانیه اجرا!", style = MaterialTheme.typography.titleLarge)
                    }
                }

                PantoPhase.PLAYING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                        OutlinedButton(
                            onClick = {
                                sound.playTick()
                                isTimerRunning = !isTimerRunning
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pantomime_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isTimerRunning) "مکث تایمر" else "ادامه تایمر",
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTimerRunning) "مکث" else "ادامه")
                        }
                    }

                    HoldToRevealCard(
                        hiddenTitle = "نگه دار تا ضرب‌المثل رو ببینی",
                        hiddenHint = "گوشی رو فقط خود بازیگر نگاه کنه!",
                        accentColor = accent,
                    ) {
                        Text(
                            text = currentPhrase,
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = {
                            sound.playApplause()
                            val winners = if (activeTeam == 1) team1Players else team2Players
                            val teamName = if (activeTeam == 1) "فیروزه" else "زعفران"
                            if (activeTeam == 1) team1Score += 10 else team2Score += 10
                            if (winners.isNotEmpty()) {
                                onAddScores(winners.associate { it.id to 10 })
                            }
                            onRecordMatch(
                                "پانتومیم ضرب‌المثلی",
                                "تیم $teamName",
                                "«$currentPhrase» • فیروزه ${team1Score.toFa()} - زعفران ${team2Score.toFa()}",
                            )
                            lastResult = "ای‌ول! «$currentPhrase» درست حدس زده شد! (+۱۰ امتیاز به اعضای تیم $teamName)"
                            phase = PantoPhase.TURN_END
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.success,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("pantomime_correct_button"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("درست گفتند! (+۱۰)", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (passesLeft > 0) {
                                    sound.playTick()
                                    passesLeft--
                                    currentPhrase = drawProverb()
                                }
                            },
                            enabled = passesLeft > 0,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("پاس (${passesLeft.toFa()})")
                        }
                        OutlinedButton(
                            onClick = {
                                sound.playBuzz()
                                val teamName = if (activeTeam == 1) "فیروزه" else "زعفران"
                                lastResult = "خطا! امتیاز این کارت سوخت. عبارت: «$currentPhrase»"
                                onRecordMatch("پانتومیم ضرب‌المثلی", "خطا (تیم $teamName)", "عبارت: «$currentPhrase»")
                                phase = PantoPhase.TURN_END
                            },
                            border = BorderStroke(1.5.dp, palette.dangerLight),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.dangerLight)
                            Spacer(Modifier.width(4.dp))
                            Text("خطا!", color = palette.dangerLight)
                        }
                    }
                }

                PantoPhase.TURN_END -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("🎭", fontSize = 46.sp)
                            Text(
                                text = lastResult,
                                style = MaterialTheme.typography.titleLarge,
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
                            onClick = onOpenPenaltyWheel,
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
                            onClick = {
                                activeTeam = if (activeTeam == 1) 2 else 1
                                currentPhrase = drawProverb()
                                secondsLeft = 60
                                isTimerRunning = true
                                phase = PantoPhase.READY
                            },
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
                            Text("نوبت تیم بعدی!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
