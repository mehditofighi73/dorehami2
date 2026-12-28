package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.MosharehBank
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

@Composable
fun MosharehGame(
    players: List<Player>,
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
    val accent = GameId.MOSHAREH.accentColor

    val team1Players = remember(players) { players.filterIndexed { idx, _ -> idx % 2 == 0 } }
    val team2Players = remember(players) { players.filterIndexed { idx, _ -> idx % 2 == 1 }.ifEmpty { team1Players } }

    var starter by remember { mutableStateOf(MosharehBank.starterCouplets.random()) }
    var currentLetter by rememberSaveable { mutableStateOf(starter.second) }
    var activeTeam by rememberSaveable { mutableIntStateOf(1) } // 1 or 2
    var team1Lives by rememberSaveable { mutableIntStateOf(3) }
    var team2Lives by rememberSaveable { mutableIntStateOf(3) }
    var team1Verses by rememberSaveable { mutableIntStateOf(0) }
    var team2Verses by rememberSaveable { mutableIntStateOf(0) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(20) }
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var showObjectionDialog by rememberSaveable { mutableStateOf(false) }
    var winnerTeam by rememberSaveable { mutableStateOf<Int?>(null) }
    var allowPenultimateForHard by rememberSaveable { mutableStateOf(true) }
    val hardLetters = remember { setOf("ژ", "ذ", "ض", "ظ", "غ", "ث", "ص", "ط", "چ", "پ", "گ") }

    fun finishMatch(winningTeam: Int) {
        winnerTeam = winningTeam
        isRunning = false
        val winners = if (winningTeam == 1) team1Players else team2Players
        if (winners.isNotEmpty()) {
            onAddScores(winners.associate { it.id to 10 })
        }
        val winName = if (winningTeam == 1) "تیم لاجورد" else "تیم انار"
        onRecordMatch(
            "مشاعره‌ی نبردی",
            winName,
            "لاجورد ${team1Verses.toFa()} بیت • انار ${team2Verses.toFa()} بیت (+۱۰)",
        )
        sound.playWin()
    }

    fun loseHeart(team: Int) {
        sound.playBuzz()
        if (team == 1) {
            team1Lives = (team1Lives - 1).coerceAtLeast(0)
            if (team1Lives == 0) {
                finishMatch(2)
            }
        } else {
            team2Lives = (team2Lives - 1).coerceAtLeast(0)
            if (team2Lives == 0) {
                finishMatch(1)
            }
        }
        activeTeam = if (team == 1) 2 else 1
        secondsLeft = 20
    }

    AccurateCountdownEffect(
        running = hasStarted && winnerTeam == null && isRunning && !showObjectionDialog && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = { loseHeart(activeTeam) },
        resetKey = Triple(activeTeam, team1Verses + team2Verses, team1Lives + team2Lives),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "مشاعره‌ی نبردی",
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Two Teams Scoreboard & Hearts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeamHeartsCard(
                    title = "تیم لاجورد",
                    membersLabel = team1Players.joinToString("، ") { it.name },
                    lives = team1Lives,
                    verses = team1Verses,
                    isActive = activeTeam == 1 && winnerTeam == null,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                TeamHeartsCard(
                    title = "تیم انار",
                    membersLabel = team2Players.joinToString("، ") { it.name },
                    lives = team2Lives,
                    verses = team2Verses,
                    isActive = activeTeam == 2 && winnerTeam == null,
                    color = palette.dangerLight,
                    modifier = Modifier.weight(1f),
                )
            }

            if (!hasStarted && winnerTeam == null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("📜", fontSize = 48.sp)
                        Text(
                            text = "آماده‌اید؟",
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.primaryLight,
                        )
                        Text(
                            text = "تیم لاجورد با حرف «${currentLetter}» شروع می‌کند. هر تیم ۳ جان دارد و برای هر بیت ۲۰ ثانیه فرصت!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "بیت پیشنهادی شروع:\n${starter.first}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            onClick = {
                                sound.playTick()
                                allowPenultimateForHard = !allowPenultimateForHard
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (allowPenultimateForHard) palette.secondary.copy(alpha = 0.2f) else palette.surface,
                            border = BorderStroke(1.dp, if (allowPenultimateForHard) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("moshareh_hard_letter_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = if (allowPenultimateForHard) "قانون حرف‌های سخت فعال: حرف آخر یا یکی قبل‌تر ✓" else "قانون حرف‌های سخت خاموش (فقط حرف آخر)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (allowPenultimateForHard) palette.secondaryLight else palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        sound.playTombak()
                        secondsLeft = 20
                        hasStarted = true
                        isRunning = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("moshareh_ready_start_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("شروع دور مشاعره!", style = MaterialTheme.typography.titleLarge)
                }
            } else if (winnerTeam != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("🏆", fontSize = 52.sp)
                        Text(
                            text = if (winnerTeam == 1) "تیم لاجورد پیروز شد!" else "تیم انار پیروز شد!",
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "شاعرترین جمعِ امشب!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary,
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
                        Text("جریمه‌ی بازنده", color = palette.dangerLight)
                    }
                    Button(
                        onClick = {
                            starter = MosharehBank.starterCouplets.random()
                            currentLetter = starter.second
                            team1Lives = 3
                            team2Lives = 3
                            team1Verses = 0
                            team2Verses = 0
                            activeTeam = 1
                            secondsLeft = 20
                            hasStarted = false
                            isRunning = false
                            winnerTeam = null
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
                        Text("مشاعره‌ی تازه!", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Current starting letter + Timer
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "بیت شروع کن با حرف:",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(palette.primary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = currentLetter,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = palette.primaryLight,
                                )
                            }
                            TimerPill(secondsLeft = secondsLeft, urgentThreshold = 6)
                            OutlinedButton(
                                onClick = {
                                    sound.playTick()
                                    isRunning = !isRunning
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isRunning) "مکث تایمر" else "ادامه تایمر",
                                )
                            }
                        }
                        if (allowPenultimateForHard && currentLetter in hardLetters) {
                            Text(
                                text = "💡 «$currentLetter» حرف سختیه! می‌تونید با حرف یکی قبل‌ترش هم بیت بگید.",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (team1Verses == 0 && team2Verses == 0) {
                            Text(
                                text = "بیت پیشنهادی شروع:\n${starter.first}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Objection + Pass buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            showObjectionDialog = true
                        },
                        border = BorderStroke(1.5.dp, palette.dangerLight),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("moshareh_objection_button"),
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = palette.dangerLight)
                        Spacer(Modifier.width(6.dp))
                        Text("اعتراض! ✋", color = palette.dangerLight)
                    }
                    OutlinedButton(
                        onClick = { loseHeart(activeTeam) },
                        border = BorderStroke(1.dp, palette.textSecondary.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text("بیت نداشت (−۱ جان)", color = palette.textPrimary)
                    }
                }

                // 32-letter Persian touch grid
                Text(
                    text = "بیت خوندن؟ با یک لمس حرف آخرش رو ثبت کن:",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                )

                MosharehBank.persianAlphabet.chunked(8).forEach { rowLetters ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowLetters.forEach { ch ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .semantics {
                                        contentDescription = "ثبت حرف آخر «$ch» و نوبت تیم بعد"
                                    }
                                    .clickable(role = Role.Button) {
                                        sound.playTombak()
                                        if (activeTeam == 1) team1Verses++ else team2Verses++
                                        currentLetter = ch
                                        activeTeam = if (activeTeam == 1) 2 else 1
                                        secondsLeft = 20
                                        isRunning = true
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showObjectionDialog) {
        val prevTeam = if (activeTeam == 1) 2 else 1
        AlertDialog(
            onDismissRequest = {
                showObjectionDialog = false
                isRunning = true
            },
            containerColor = palette.surfaceElevated,
            title = { Text("رأی جمع روی اعتراض", color = palette.primaryLight) },
            text = {
                Text(
                    "آیا بیتِ قبلی (تیم ${if (prevTeam == 1) "لاجورد" else "انار"}) واقعی و درست بود؟",
                    color = palette.textPrimary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showObjectionDialog = false
                        isRunning = true
                        sound.playApplause()
                    }
                ) { Text("بیت درست بود ✅", color = palette.success) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showObjectionDialog = false
                        isRunning = true
                        loseHeart(prevTeam)
                    }
                ) { Text("من‌درآوردی بود! (−۱ جان)", color = palette.dangerLight) }
            },
        )
    }
}

@Composable
private fun TeamHeartsCard(
    title: String,
    membersLabel: String,
    lives: Int,
    verses: Int,
    isActive: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) palette.surfaceElevated else palette.surface,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else palette.borderAccent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
            if (membersLabel.isNotBlank()) {
                Text(
                    text = membersLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
            Text(
                text = "❤️".repeat(lives) + "🖤".repeat((3 - lives).coerceAtLeast(0)),
                fontSize = 16.sp,
            )
            Text(
                text = "${verses.toFa()} بیت",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
            )
        }
    }
}
