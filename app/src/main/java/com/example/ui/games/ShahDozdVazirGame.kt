package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.Player
import com.example.data.ShahRole
import com.example.data.TraditionalGamesBank
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class ShahPhase { DEAL, COURT, ACCUSE, DECREE }

private fun assignShahRoles(players: List<Player>): Map<String, ShahRole> {
    val roles = mutableListOf(ShahRole.SHAH, ShahRole.VAZIR, ShahRole.DOZD)
    if (players.size >= 4) roles.add(ShahRole.JALLAD)
    if (players.size >= 5) roles.add(ShahRole.ASAS)
    while (roles.size < players.size) {
        roles.add(ShahRole.RAYAT)
    }
    val shuffled = roles.shuffled()
    return players.mapIndexed { idx, p -> p.id to shuffled[idx] }.toMap()
}

@Composable
fun ShahDozdVazirGame(
    players: List<Player>,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    onOpenPenaltyWheel: (String?) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.SHAH_DOZD_VAZIR.accentColor

    var phase by rememberSaveable { mutableStateOf(ShahPhase.DEAL) }
    var roundNumber by rememberSaveable { mutableIntStateOf(1) }
    var roleMap by remember { mutableStateOf(assignShahRoles(players)) }
    var dealIndex by rememberSaveable { mutableIntStateOf(0) }
    var shahRevealed by rememberSaveable { mutableStateOf(false) }
    var vazirRevealed by rememberSaveable { mutableStateOf(false) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(45) }
    var isCourtTimerRunning by rememberSaveable { mutableStateOf(true) }
    var currentQuestion by rememberSaveable { mutableStateOf(TraditionalGamesBank.vazirQuestions.random()) }
    var accusedPlayerId by rememberSaveable { mutableStateOf<String?>(null) }
    var vazirCaughtThief by rememberSaveable { mutableStateOf(false) }
    var selectedDecree by rememberSaveable { mutableStateOf(TraditionalGamesBank.royalDecrees.random()) }
    var scoresApplied by rememberSaveable { mutableStateOf(false) }

    val shahPlayer = remember(roleMap, players) { players.find { roleMap[it.id] == ShahRole.SHAH } }
    val vazirPlayer = remember(roleMap, players) { players.find { roleMap[it.id] == ShahRole.VAZIR } }
    val dozdPlayer = remember(roleMap, players) { players.find { roleMap[it.id] == ShahRole.DOZD } }
    val jalladPlayer = remember(roleMap, players) { players.find { roleMap[it.id] == ShahRole.JALLAD } }

    val suspects = remember(players, shahPlayer, vazirPlayer) {
        players.filter { it.id != shahPlayer?.id && it.id != vazirPlayer?.id }
    }

    AccurateCountdownEffect(
        running = phase == ShahPhase.COURT && isCourtTimerRunning && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = { sound.playKettleWhistle() },
        resetKey = Pair(phase, roundNumber),
    )

    fun startNextRound() {
        roundNumber++
        roleMap = assignShahRoles(players)
        dealIndex = 0
        shahRevealed = false
        vazirRevealed = false
        secondsLeft = 45
        isCourtTimerRunning = true
        accusedPlayerId = null
        scoresApplied = false
        currentQuestion = TraditionalGamesBank.vazirQuestions.random()
        selectedDecree = TraditionalGamesBank.royalDecrees.random()
        phase = ShahPhase.DEAL
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "شاه، دزد، وزیر",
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
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "دستِ ${roundNumber.toFa()} • دربارِ پاتوق",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            when (phase) {
                ShahPhase.DEAL -> {
                    val currentPlayer = players.getOrNull(dealIndex)
                    if (currentPlayer != null) {
                        val role = roleMap[currentPlayer.id] ?: ShahRole.RAYAT
                        Text(
                            text = "گوشی را بده به: ${currentPlayer.avatar} ${currentPlayer.name}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "نفر ${(dealIndex + 1).toFa()} از ${players.size.toFa()} — بقیه چشم‌ها رو ببندند!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )

                        HoldToRevealCard(
                            hiddenTitle = "کاغذِ قرعه‌ی ${currentPlayer.name}",
                            hiddenHint = "انگشتت رو نگه دار تا نقشت رو ببینی!",
                            accentColor = Color(role.accentHex),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(role.emoji, fontSize = 54.sp)
                                Text(
                                    text = role.title,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color(role.accentHex),
                                )
                                Text(
                                    text = role.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                sound.playTombak()
                                if (dealIndex < players.lastIndex) {
                                    dealIndex++
                                } else {
                                    secondsLeft = 45
                                    isCourtTimerRunning = true
                                    phase = ShahPhase.COURT
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("shah_deal_next"),
                        ) {
                            Text(
                                text = if (dealIndex < players.lastIndex) "دیدم! بده به نفر بعدی" else "همه دیدن! شروع دربار!",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                ShahPhase.COURT -> {
                    Text(
                        text = "«وزیرِ من کیه؟»",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.primaryLight,
                    )
                    Text(
                        text = "اول شاه و وزیر با دکمه‌ی زیر معرفی بشن، بعد ۴۵ ثانیه بازجویی!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = {
                                sound.playTombak()
                                shahRevealed = true
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(2.dp, accent),
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Text("👑", fontSize = 28.sp)
                                Text(
                                    text = if (shahRevealed && shahPlayer != null) "${shahPlayer.avatar} ${shahPlayer.name}" else "معرفی شاه",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                sound.playTombak()
                                vazirRevealed = true
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(2.dp, palette.secondaryLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Text("⚖️", fontSize = 28.sp)
                                Text(
                                    text = if (vazirRevealed && vazirPlayer != null) "${vazirPlayer.avatar} ${vazirPlayer.name}" else "معرفی وزیر",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryLight,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                        OutlinedButton(
                            onClick = {
                                sound.playTick()
                                isCourtTimerRunning = !isCourtTimerRunning
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("shah_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isCourtTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isCourtTimerRunning) "مکث تایمر" else "ادامه تایمر",
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isCourtTimerRunning) "مکث" else "ادامه")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("پیشنهاد سؤال برای وزیر:", style = MaterialTheme.typography.labelLarge, color = palette.secondaryLight)
                            Text(
                                text = "«$currentQuestion»",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            OutlinedButton(
                                onClick = {
                                    sound.playTick()
                                    currentQuestion = TraditionalGamesBank.vazirQuestions.random()
                                },
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("سؤال بعدی")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            phase = ShahPhase.ACCUSE
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.secondary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("shah_go_accuse"),
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("وزیر تصمیمش رو گرفت!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                ShahPhase.ACCUSE -> {
                    Text(
                        text = if (vazirPlayer != null) "${vazirPlayer.avatar} ${vazirPlayer.name}، دزد کیه؟" else "دزد کیه؟",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "یک نفر را انتخاب کن تا مهر سلطنتی بخورد!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )

                    suspects.forEach { p ->
                        Surface(
                            onClick = {
                                accusedPlayerId = p.id
                                vazirCaughtThief = (p.id == dozdPlayer?.id)
                                if (!scoresApplied) {
                                    val deltas = mutableMapOf<String, Int>()
                                    if (vazirCaughtThief) {
                                        shahPlayer?.id?.let { deltas[it] = 5 }
                                        vazirPlayer?.id?.let { deltas[it] = 10 }
                                        jalladPlayer?.id?.let { deltas[it] = 3 }
                                        players.filter { roleMap[it.id] == ShahRole.ASAS || roleMap[it.id] == ShahRole.RAYAT }
                                            .forEach { deltas[it.id] = 2 }
                                        sound.playApplause()
                                        onRecordMatch(
                                            "شاه، دزد، وزیر",
                                            "وزیر (${vazirPlayer?.name ?: "دربار"})",
                                            "دزد (${dozdPlayer?.name ?: ""}) دستگیر شد!",
                                        )
                                    } else {
                                        dozdPlayer?.id?.let { deltas[it] = 10 }
                                        shahPlayer?.id?.let { deltas[it] = 3 }
                                        sound.playBuzz()
                                        onRecordMatch(
                                            "شاه، دزد، وزیر",
                                            "دزد (${dozdPlayer?.name ?: ""})",
                                            "وزیر (${vazirPlayer?.name ?: ""}) اشتباه حدس زد!",
                                        )
                                    }
                                    onAddScores(deltas)
                                    scoresApplied = true
                                }
                                phase = ShahPhase.DECREE
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(p.avatar, fontSize = 24.sp)
                                }
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text("انتخاب", color = palette.dangerLight, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { phase = ShahPhase.COURT },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("بازگشت به دربار")
                    }
                }

                ShahPhase.DECREE -> {
                    val punishedPlayer = if (vazirCaughtThief) dozdPlayer else vazirPlayer
                    val accusedPlayer = players.find { it.id == accusedPlayerId }

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, if (vazirCaughtThief) palette.success else palette.dangerLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            (if (vazirCaughtThief) palette.success else palette.danger).copy(alpha = 0.2f),
                                            palette.surfaceElevated,
                                        )
                                    )
                                )
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (vazirCaughtThief) "🎉" else "😈", fontSize = 52.sp)
                            Text(
                                text = if (vazirCaughtThief) "آفرین وزیر! دزد دستگیر شد!" else "ای وای! ${accusedPlayer?.name ?: ""} بی‌گناه بود و دزد فرار کرد!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (vazirCaughtThief) palette.success else palette.dangerLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "دزد واقعی: ${dozdPlayer?.avatar ?: "🕵️"} ${dozdPlayer?.name ?: ""}  •  وزیر: ${vazirPlayer?.avatar ?: "⚖️"} ${vazirPlayer?.name ?: ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "امتیازها خودکار در جدول اصلی ثبت شدند!",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryLight,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "👑 حکمِ شاه برای ${punishedPlayer?.avatar ?: ""} ${punishedPlayer?.name ?: ""}:",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                            Text(
                                text = selectedDecree,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            OutlinedButton(
                                onClick = {
                                    sound.playTick()
                                    selectedDecree = TraditionalGamesBank.royalDecrees.random()
                                },
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حکم سلطنتی دیگر")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenPenaltyWheel(punishedPlayer?.id) },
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
                                sound.playTombak()
                                startNextRound()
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
                            Text("دست بعدی!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
