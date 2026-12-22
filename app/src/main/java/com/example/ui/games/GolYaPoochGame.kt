package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.Player
import com.example.data.TraditionalGamesBank
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class GolPhase { SETUP, HIDE_GOL, BLUFF, ROUND_END, MATCH_END }
private enum class GuessAction { EMPTY_CALL, GOL_CALL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GolYaPoochGame(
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
    val accent = GameId.GOL_YA_POOCH.accentColor

    var phase by rememberSaveable { mutableStateOf(GolPhase.SETUP) }
    var team1Members by remember {
        mutableStateOf(players.filterIndexed { i, _ -> i % 2 == 0 }.map { it.id })
    }
    var team2Members by remember {
        mutableStateOf(players.filterIndexed { i, _ -> i % 2 == 1 }.map { it.id })
    }
    var targetScore by rememberSaveable { mutableIntStateOf(9) }
    var team1Score by rememberSaveable { mutableIntStateOf(0) }
    var team2Score by rememberSaveable { mutableIntStateOf(0) }
    var hostTeam by rememberSaveable { mutableIntStateOf(1) } // 1 or 2
    var isShahGol by rememberSaveable { mutableStateOf(false) }
    var secretHandIndex by rememberSaveable { mutableIntStateOf(0) }
    var revealedEmpty by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var guessAction by rememberSaveable { mutableStateOf(GuessAction.EMPTY_CALL) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(45) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var roundMessage by rememberSaveable { mutableStateOf("") }
    var lastRoundHostWon by rememberSaveable { mutableStateOf(false) }
    var savedToLeaderboard by rememberSaveable { mutableStateOf(false) }

    val hostIds = if (hostTeam == 1) team1Members else team2Members
    val hostTeamName = if (hostTeam == 1) "تیم فیروزه" else "تیم زعفران"
    val guessTeamName = if (hostTeam == 1) "تیم زعفران" else "تیم فیروزه"
    val hostPlayers = remember(players, hostIds) {
        val list = players.filter { it.id in hostIds }
        if (list.isEmpty()) players.take(2) else list
    }
    val totalHands = (hostPlayers.size * 2).coerceIn(4, 12)
    val roundValue = if (isShahGol) 2 else 1

    // Accurate elapsedRealtime timer during BLUFF phase
    AccurateCountdownEffect(
        running = phase == GolPhase.BLUFF && !isPaused && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            if (hostTeam == 1) team1Score += roundValue else team2Score += roundValue
            lastRoundHostWon = true
            roundMessage = "وقت تمام شد! $hostTeamName با بلوفِ عالی +${roundValue.toFa()} امتیاز گرفت."
            phase = GolPhase.ROUND_END
        },
        resetKey = phase,
    )

    fun handLabel(index: Int): String {
        val owner = hostPlayers.getOrNull((index / 2).coerceAtMost(hostPlayers.lastIndex))
        val side = if (index % 2 == 0) "راست" else "چپ"
        return if (owner != null) "${owner.avatar} ${owner.name} ($side)" else "دست ${(index + 1).toFa()}"
    }

    fun finishRound(hostWon: Boolean, msg: String) {
        if (hostWon) {
            if (hostTeam == 1) team1Score += roundValue else team2Score += roundValue
            sound.playBuzz()
        } else {
            if (hostTeam == 1) team2Score += roundValue else team1Score += roundValue
            sound.playApplause()
        }
        lastRoundHostWon = hostWon
        roundMessage = msg
        phase = GolPhase.ROUND_END
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "گل یا پوچِ تیمی",
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = onBack,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (phase != GolPhase.SETUP) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (hostTeam == 1) palette.surfaceElevated else palette.surface,
                        border = BorderStroke(if (hostTeam == 1) 2.dp else 1.dp, accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (hostTeam == 1) "تیم فیروزه (میزبان)" else "تیم فیروزه",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${team1Score.toFa()} / ${targetScore.toFa()}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (hostTeam == 2) palette.surfaceElevated else palette.surface,
                        border = BorderStroke(if (hostTeam == 2) 2.dp else 1.dp, palette.primaryLight),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (hostTeam == 2) "تیم زعفران (میزبان)" else "تیم زعفران",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${team2Score.toFa()} / ${targetScore.toFa()}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }

            when (phase) {
                GolPhase.SETUP -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("تیم‌بندی گل یا پوچ", style = MaterialTheme.typography.titleLarge, color = palette.primaryLight)
                                OutlinedButton(
                                    onClick = {
                                        val shuffled = players.shuffled().map { it.id }
                                        team1Members = shuffled.filterIndexed { i, _ -> i % 2 == 0 }
                                        team2Members = shuffled.filterIndexed { i, _ -> i % 2 == 1 }
                                        sound.playTick()
                                    },
                                    border = BorderStroke(1.dp, accent),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصادفی", color = accent)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                players.forEach { p ->
                                    val inTeam1 = p.id in team1Members
                                    val chipColor = if (inTeam1) accent else palette.primaryLight
                                    Surface(
                                        onClick = {
                                            sound.playTick()
                                            if (inTeam1 && team1Members.size > 1) {
                                                team1Members = team1Members - p.id
                                                team2Members = team2Members + p.id
                                            } else if (!inTeam1 && team2Members.size > 1) {
                                                team2Members = team2Members - p.id
                                                team1Members = team1Members + p.id
                                            }
                                        },
                                        shape = RoundedCornerShape(50.dp),
                                        color = chipColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.5.dp, chipColor),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(p.avatar, fontSize = 16.sp)
                                            Text(p.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = chipColor, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Text("امتیاز پایان مسابقه:", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(7, 9, 11).forEach { goal ->
                                    val selected = targetScore == goal
                                    Surface(
                                        onClick = { sound.playTick(); targetScore = goal },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) accent.copy(alpha = 0.24f) else palette.surface,
                                        border = BorderStroke(1.5.dp, if (selected) accent else palette.borderAccent.copy(alpha = 0.35f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "تا ${goal.toFa()}",
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) accent else palette.textSecondary,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            team1Score = 0
                            team2Score = 0
                            hostTeam = 1
                            isShahGol = false
                            savedToLeaderboard = false
                            revealedEmpty = emptySet()
                            phase = GolPhase.HIDE_GOL
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("gol_start_match"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("شروع گل یا پوچ!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                GolPhase.HIDE_GOL -> {
                    Text(
                        text = "گوشی دستِ $hostTeamName!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primaryLight,
                    )
                    Text(
                        text = "مخفیانه انتخاب کن «گل» در کدام مشت قایم شود (بقیه نگاه نکنند!):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    // Shah-Gol toggle
                    Surface(
                        onClick = {
                            sound.playTick()
                            isShahGol = !isShahGol
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isShahGol) palette.primary.copy(alpha = 0.24f) else palette.surface,
                        border = BorderStroke(1.5.dp, if (isShahGol) palette.primary else palette.borderAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isShahGol) "👑 شاه‌گل فعال است! (این دست ۲ امتیاز دارد)" else "⚪ تک‌گل معمولی (۱ امتیاز) — برای شاه‌گل بزن",
                            color = if (isShahGol) palette.primaryLight else palette.textSecondary,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }

                    // Hands Grid to hide the Gol
                    val rows = (0 until totalHands).chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { idx ->
                                Surface(
                                    onClick = {
                                        secretHandIndex = idx
                                        revealedEmpty = emptySet()
                                        guessAction = GuessAction.EMPTY_CALL
                                        secondsLeft = 45
                                        isPaused = false
                                        sound.playTombak()
                                        phase = GolPhase.BLUFF
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(78.dp),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text("✊", fontSize = 26.sp)
                                        Text(
                                            text = handLabel(idx),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            secretHandIndex = (0 until totalHands).random()
                            revealedEmpty = emptySet()
                            guessAction = GuessAction.EMPTY_CALL
                            secondsLeft = 45
                            isPaused = false
                            sound.vibrateLight()
                            sound.playTombak()
                            phase = GolPhase.BLUFF
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.secondaryLight)
                        Spacer(Modifier.width(6.dp))
                        Text("پنهان کردنِ تصادفی و مخفی (هیجان بیشتر!)", color = palette.secondaryLight)
                    }
                }

                GolPhase.BLUFF -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                        if (isShahGol) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = palette.primary.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, palette.primary),
                            ) {
                                Text("👑 شاه‌گل (۲)", color = palette.primaryLight, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                        IconButton(onClick = { sound.playTick(); isPaused = !isPaused }) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = "توقف/ادامه",
                                tint = palette.primaryLight,
                            )
                        }
                    }

                    Text(
                        text = "نوبت حدسِ $guessTeamName!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = remember(revealedEmpty.size) { TraditionalGamesBank.golYaPoochQuips.random() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryLight,
                        textAlign = TextAlign.Center,
                    )

                    // Action Mode Switcher: Empty Call vs Gol Call
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = { sound.playTick(); guessAction = GuessAction.EMPTY_CALL },
                            shape = RoundedCornerShape(16.dp),
                            color = if (guessAction == GuessAction.EMPTY_CALL) palette.secondary.copy(alpha = 0.25f) else palette.surface,
                            border = BorderStroke(if (guessAction == GuessAction.EMPTY_CALL) 2.dp else 1.dp, palette.secondaryLight),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "💨 پوچ‌گیری (خالی کن!)",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                        Surface(
                            onClick = { sound.playTick(); guessAction = GuessAction.GOL_CALL },
                            shape = RoundedCornerShape(16.dp),
                            color = if (guessAction == GuessAction.GOL_CALL) palette.primary.copy(alpha = 0.25f) else palette.surface,
                            border = BorderStroke(if (guessAction == GuessAction.GOL_CALL) 2.dp else 1.dp, palette.primary),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "🎯 گل اینجاست!",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryLight,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }

                    // Hands Grid
                    val rows = (0 until totalHands).chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { idx ->
                                val isEmptyOpen = idx in revealedEmpty
                                val scale by animateFloatAsState(
                                    targetValue = if (isEmptyOpen) 0.94f else 1f,
                                    animationSpec = spring(),
                                    label = "hand_scale_$idx",
                                )
                                val bg by animateColorAsState(
                                    targetValue = when {
                                        isEmptyOpen -> palette.backgroundDeep.copy(alpha = 0.5f)
                                        guessAction == GuessAction.GOL_CALL -> palette.primary.copy(alpha = 0.16f)
                                        else -> palette.surfaceElevated
                                    },
                                    label = "hand_bg_$idx",
                                )
                                Surface(
                                    onClick = {
                                        if (!isEmptyOpen) {
                                            if (guessAction == GuessAction.EMPTY_CALL) {
                                                if (idx == secretHandIndex) {
                                                    finishRound(
                                                        hostWon = true,
                                                        msg = "ای وای! روی دستِ گل گفتی «خالی کن»! گل توی «${handLabel(idx)}» بود و +${roundValue.toFa()} امتیاز به $hostTeamName رسید!"
                                                    )
                                                } else {
                                                    sound.playTick()
                                                    revealedEmpty = revealedEmpty + idx
                                                    if (revealedEmpty.size == totalHands - 1) {
                                                        finishRound(
                                                            hostWon = false,
                                                            msg = "استادانه! همه‌ی پوچ‌ها رو گرفتی و فقط گلِ «${handLabel(secretHandIndex)}» موند! +${roundValue.toFa()} امتیاز!"
                                                        )
                                                    }
                                                }
                                            } else {
                                                if (idx == secretHandIndex) {
                                                    finishRound(
                                                        hostWon = false,
                                                        msg = "دقیقاً زدین به هدف! گل توی «${handLabel(idx)}» بود! +${roundValue.toFa()} امتیاز برای $guessTeamName!"
                                                    )
                                                } else {
                                                    finishRound(
                                                        hostWon = true,
                                                        msg = "پوچ بود! گل واقعی توی «${handLabel(secretHandIndex)}» قایم بود! +${roundValue.toFa()} امتیاز برای $hostTeamName!"
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isEmptyOpen,
                                    shape = RoundedCornerShape(20.dp),
                                    color = bg,
                                    border = BorderStroke(
                                        1.5.dp,
                                        when {
                                            isEmptyOpen -> palette.textSecondary.copy(alpha = 0.2f)
                                            guessAction == GuessAction.GOL_CALL -> palette.primary
                                            else -> palette.secondaryLight.copy(alpha = 0.7f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(80.dp)
                                        .scale(scale),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(if (isEmptyOpen) "✋" else "✊", fontSize = 26.sp)
                                        Text(
                                            text = if (isEmptyOpen) "پوچ!" else handLabel(idx),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isEmptyOpen) palette.textSecondary else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Captain secret peek
                    HoldToRevealCard(
                        hiddenTitle = "نگاهِ مخفیِ کاپیتان میزبان",
                        hiddenHint = "فقط میزبان نگه دارد تا جای گل را یادآوری کند",
                        accentColor = accent,
                    ) {
                        Text(
                            text = "گل اینجاست: ${handLabel(secretHandIndex)} 💎",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                GolPhase.ROUND_END -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, if (lastRoundHostWon) palette.primary else palette.success),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (lastRoundHostWon) "🎭" else "💎", fontSize = 50.sp)
                            Text(
                                text = roundMessage,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    val matchWon = team1Score >= targetScore || team2Score >= targetScore
                    Button(
                        onClick = {
                            if (matchWon) {
                                sound.playWin()
                                val winner = if (team1Score > team2Score) "تیم فیروزه" else "تیم زعفران"
                                onRecordMatch(
                                    "گل یا پوچِ تیمی",
                                    winner,
                                    "فیروزه (${team1Score.toFa()}) — زعفران (${team2Score.toFa()})",
                                )
                                phase = GolPhase.MATCH_END
                            } else {
                                // Only swap host if guessing team won (authentic Iranian Gol ya Pooch rule!)
                                if (!lastRoundHostWon) {
                                    hostTeam = if (hostTeam == 1) 2 else 1
                                }
                                isShahGol = false
                                revealedEmpty = emptySet()
                                sound.playTombak()
                                phase = GolPhase.HIDE_GOL
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Text(
                            text = if (matchWon) "مشاهده‌ی قهرمان نهایی!" else if (!lastRoundHostWon) "تعویض میزبان و دست بعدی!" else "ادامه‌ی میزبانی و دست بعدی!",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                GolPhase.MATCH_END -> {
                    val t1Won = team1Score >= team2Score
                    val winner = if (t1Won) "تیم فیروزه" else "تیم زعفران"
                    val loserFirstId = if (t1Won) team2Members.firstOrNull() else team1Members.firstOrNull()

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.25f), palette.surfaceElevated))
                                )
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.primary, modifier = Modifier.size(56.dp))
                            Text("قهرمان گل یا پوچ: $winner!", style = MaterialTheme.typography.headlineLarge, color = palette.primaryLight, textAlign = TextAlign.Center)
                            Text("فیروزه: ${team1Score.toFa()}  •  زعفران: ${team2Score.toFa()}", style = MaterialTheme.typography.titleLarge, color = palette.secondaryLight)
                        }
                    }

                    Button(
                        onClick = {
                            if (!savedToLeaderboard) {
                                val deltas = mutableMapOf<String, Int>()
                                team1Members.forEach { id -> deltas[id] = (deltas[id] ?: 0) + team1Score }
                                team2Members.forEach { id -> deltas[id] = (deltas[id] ?: 0) + team2Score }
                                onAddScores(deltas)
                                savedToLeaderboard = true
                                sound.playApplause()
                            }
                        },
                        enabled = !savedToLeaderboard,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.success, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (savedToLeaderboard) "امتیاز گروهی ثبت شد ✓" else "ثبت امتیاز گروهی در جدول اصلی")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenPenaltyWheel(loserFirstId) },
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
                            onClick = { phase = GolPhase.SETUP },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.backgroundDeep),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("بازی دوباره", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
