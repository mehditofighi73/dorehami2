package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GeminiStatus
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.HaftSangCard
import com.example.data.HaftSangMode
import com.example.data.Player
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class HaftSangPhase { SETUP, READY, PLAYING, TURN_END, MATCH_END }
private enum class CardOutcome { HIT, FOUL, PASS }

private data class PlayedStoneLog(
    val card: HaftSangCard,
    val styleLabel: String,
    val outcome: CardOutcome,
    val points: Int,
)

private fun pickEffectiveStyle(mode: HaftSangMode, stoneIndex: Int): String = when (mode) {
    HaftSangMode.PANTOMIME -> "پانتومیمِ خالص 🎭"
    HaftSangMode.TABOO -> "تابو (کلمه‌ی ممنوعه) 🚫"
    HaftSangMode.ONE_WORD -> "یک‌کلمه‌ایِ سرعتی 🗣️"
    HaftSangMode.MIXED -> when (stoneIndex % 3) {
        0 -> "پانتومیمِ خالص 🎭"
        1 -> "تابو (کلمه‌ی ممنوعه) 🚫"
        else -> "یک‌کلمه‌ایِ سرعتی 🗣️"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HaftSangGame(
    players: List<Player>,
    drawCard: () -> HaftSangCard,
    drawTwist: () -> String,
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
    onOpenPenaltyWheel: (String?) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.HAFT_SANG.accentColor

    var phase by remember { mutableStateOf(HaftSangPhase.SETUP) }
    var team1Name by remember { mutableStateOf("تیم فیروزه") }
    var team2Name by remember { mutableStateOf("تیم زعفران") }
    var team1Members by remember {
        mutableStateOf(players.filterIndexed { i, _ -> i % 2 == 0 }.map { it.id })
    }
    var team2Members by remember {
        mutableStateOf(players.filterIndexed { i, _ -> i % 2 == 1 }.map { it.id })
    }
    var mode by remember { mutableStateOf(HaftSangMode.MIXED) }
    var turnDurationSec by remember { mutableIntStateOf(60) }
    var totalRounds by remember { mutableIntStateOf(2) } // rounds per team
    var useTwist by remember { mutableStateOf(true) }

    // Match state
    var currentRound by remember { mutableIntStateOf(1) }
    var activeTeam by remember { mutableIntStateOf(1) } // 1 or 2
    var team1Score by remember { mutableIntStateOf(0) }
    var team2Score by remember { mutableIntStateOf(0) }
    var team1ActorIdx by remember { mutableIntStateOf(0) }
    var team2ActorIdx by remember { mutableIntStateOf(0) }
    val actorHits = remember { mutableStateMapOf<String, Int>() }
    var savedToLeaderboard by remember { mutableStateOf(false) }

    // Turn state
    var stonesDown by rememberSaveable { mutableIntStateOf(0) } // 0..7
    var currentCard by remember { mutableStateOf(drawCard()) }
    var currentTwist by remember { mutableStateOf(drawTwist()) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(turnDurationSec) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var passesLeft by rememberSaveable { mutableIntStateOf(2) }
    var seenFreshCount by rememberSaveable { mutableIntStateOf(freshCardCount) }
    val turnLog = remember { mutableStateListOf<PlayedStoneLog>() }

    // Keep fresh Gemini card immediately usable
    LaunchedEffect(freshCardCount) {
        if (freshCardCount > seenFreshCount) {
            seenFreshCount = freshCardCount
            if (phase == HaftSangPhase.READY) {
                currentCard = drawCard()
            }
        }
    }

    // Accurate elapsedRealtime timer loop
    AccurateCountdownEffect(
        running = phase == HaftSangPhase.PLAYING && !isPaused && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            phase = HaftSangPhase.TURN_END
        },
        resetKey = phase,
    )

    val activeMemberIds = if (activeTeam == 1) team1Members else team2Members
    val activeActor = remember(players, activeMemberIds, activeTeam, team1ActorIdx, team2ActorIdx) {
        val ids = activeMemberIds.ifEmpty { players.map { it.id } }
        val idx = if (activeTeam == 1) team1ActorIdx else team2ActorIdx
        val targetId = ids.getOrNull(idx % ids.size)
        players.find { it.id == targetId }
    }
    val activeTeamName = if (activeTeam == 1) team1Name.ifBlank { "تیم ۱" } else team2Name.ifBlank { "تیم ۲" }
    val activeTeamColor = if (activeTeam == 1) accent else palette.primaryLight
    val effectiveStyle = pickEffectiveStyle(mode, stonesDown)

    val isTrailingTeam = (activeTeam == 1 && team2Score - team1Score >= 2) ||
        (activeTeam == 2 && team1Score - team2Score >= 2)
    val isComebackDoubleRound = isTrailingTeam && currentRound == totalRounds

    fun startNewTurn() {
        stonesDown = 0
        val trailingNow = (activeTeam == 1 && team2Score - team1Score >= 2) ||
            (activeTeam == 2 && team1Score - team2Score >= 2)
        passesLeft = if (trailingNow) 3 else 2
        isPaused = false
        secondsLeft = turnDurationSec
        turnLog.clear()
        currentCard = drawCard()
        currentTwist = drawTwist()
        phase = HaftSangPhase.READY
    }

    fun calculateTurnPoints(): Pair<Int, Boolean> {
        val hitPoints = turnLog.filter { it.outcome == CardOutcome.HIT }.sumOf { it.points }
        val hitCount = turnLog.count { it.outcome == CardOutcome.HIT }
        val fullTower = hitCount >= 7
        val base = hitPoints + (if (fullTower) 5 else 0)
        val total = if (isComebackDoubleRound) base * 2 else base
        return total to fullTower
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "هفت‌سنگِ پیشرفته",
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
            // Live scoreboard strip (visible outside SETUP)
            if (phase != HaftSangPhase.SETUP) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TeamScoreTile(
                        name = team1Name.ifBlank { "تیم ۱" },
                        score = team1Score,
                        isActive = activeTeam == 1 && phase != HaftSangPhase.MATCH_END,
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                    TeamScoreTile(
                        name = team2Name.ifBlank { "تیم ۲" },
                        score = team2Score,
                        isActive = activeTeam == 2 && phase != HaftSangPhase.MATCH_END,
                        color = palette.primaryLight,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when (phase) {
                HaftSangPhase.SETUP -> {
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
                                Text(
                                    text = "تیم‌بندی و نام تیم‌ها",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.primaryLight,
                                )
                                OutlinedButton(
                                    onClick = {
                                        val shuffled = players.shuffled().map { it.id }
                                        team1Members = shuffled.filterIndexed { i, _ -> i % 2 == 0 }
                                        team2Members = shuffled.filterIndexed { i, _ -> i % 2 == 1 }
                                        sound.playTick()
                                    },
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.testTag("haftsang_shuffle_teams"),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصادفی", color = accent)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = team1Name,
                                    onValueChange = { if (it.length <= 16) team1Name = it },
                                    label = { Text("تیم ۱") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = accent.copy(alpha = 0.45f),
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = team2Name,
                                    onValueChange = { if (it.length <= 16) team2Name = it },
                                    label = { Text("تیم ۲") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.primaryLight,
                                        unfocusedBorderColor = palette.primaryLight.copy(alpha = 0.45f),
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Text(
                                text = "برای جابه‌جایی بازیکن بین دو تیم روی اسمش بزن:",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )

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
                                            Text(
                                                text = p.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.textPrimary,
                                            )
                                            Icon(
                                                Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = chipColor,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "${team1Name.ifBlank { "تیم ۱" }}: ${team1Members.size.toFa()} نفر  •  ${team2Name.ifBlank { "تیم ۲" }}: ${team2Members.size.toFa()} نفر",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondaryLight,
                            )
                        }
                    }

                    // Mode Selection
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "حالت بازی و قوانین",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.primaryLight,
                            )
                            HaftSangMode.entries.forEach { m ->
                                val selected = m == mode
                                Surface(
                                    onClick = {
                                        sound.playTick()
                                        mode = m
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) accent.copy(alpha = 0.2f) else palette.surfaceElevated.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) accent else palette.borderAccent.copy(alpha = 0.3f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(m.emoji, fontSize = 24.sp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = m.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = m.hint,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }

                            // Time & Rounds & Twist selectors
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(45, 60, 90).forEach { sec ->
                                    val selected = turnDurationSec == sec
                                    Surface(
                                        onClick = { sound.playTick(); turnDurationSec = sec },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) palette.primary else palette.borderAccent.copy(alpha = 0.3f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "${sec.toFa()} ثانیه",
                                            textAlign = TextAlign.Center,
                                            color = if (selected) palette.primaryLight else palette.textSecondary,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(1, 2, 3).forEach { r ->
                                    val selected = totalRounds == r
                                    Surface(
                                        onClick = { sound.playTick(); totalRounds = r },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.secondary.copy(alpha = 0.22f) else palette.surfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.3f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "${r.toFa()} دور",
                                            textAlign = TextAlign.Center,
                                            color = if (selected) palette.secondaryLight else palette.textSecondary,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { sound.playTick(); useTwist = !useTwist },
                                shape = RoundedCornerShape(14.dp),
                                color = if (useTwist) palette.danger.copy(alpha = 0.16f) else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (useTwist) palette.dangerLight else palette.borderAccent.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (useTwist) "⚡ چالش حرکتیِ ویژه فعال است (خنده‌دارتر!)" else "چالش حرکتیِ ویژه خاموش",
                                    color = if (useTwist) palette.dangerLight else palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                )
                            }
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
                                text = if (geminiStatus is GeminiStatus.Loading) "در حال ساخت کارت هفت‌سنگ..." else "کارت تازه هفت‌سنگ با Gemini",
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
                            currentRound = 1
                            activeTeam = 1
                            team1Score = 0
                            team2Score = 0
                            team1ActorIdx = 0
                            team2ActorIdx = 0
                            actorHits.clear()
                            savedToLeaderboard = false
                            startNewTurn()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("haftsang_begin_match"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("شروع مسابقه‌ی هفت‌سنگ!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                HaftSangPhase.READY -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = activeTeamColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, activeTeamColor.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "دور ${currentRound.toFa()} از ${totalRounds.toFa()} • نوبت $activeTeamName",
                            style = MaterialTheme.typography.labelLarge,
                            color = activeTeamColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    Text(
                        text = if (activeActor != null) "${activeActor.avatar} ${activeActor.name} بیاد وسط!" else "$activeTeamName آماده!",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )

                    HaftSangTower(stonesDown = 0, accentColor = activeTeamColor)

                    if (isTrailingTeam) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.success),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isComebackDoubleRound) {
                                    "🔥 فرصت طلایی جبران: ۱ پاس اضافه + امتیاز دوبرابر (×۲) در دور آخر!"
                                } else {
                                    "🤝 قانون جبران فعال است: این نوبت ۱ پاس اضافه دارید!"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.success,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    if (useTwist) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.danger.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, palette.dangerLight),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "⚡ چالش این نوبت: $currentTwist",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.dangerLight,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    Text(
                        text = "سبک اولین سنگ: $effectiveStyle",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryLight,
                    )

                    Button(
                        onClick = {
                            sound.playTombak()
                            secondsLeft = turnDurationSec
                            isPaused = false
                            phase = HaftSangPhase.PLAYING
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeTeamColor,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("haftsang_start_turn"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("شروع ${turnDurationSec.toFa()} ثانیه!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                HaftSangPhase.PLAYING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, activeTeamColor),
                        ) {
                            Text(
                                text = "سنگ افتاده: ${stonesDown.toFa()} از ۷",
                                style = MaterialTheme.typography.labelLarge,
                                color = activeTeamColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                sound.playTick()
                                isPaused = !isPaused
                            },
                            modifier = Modifier.testTag("haftsang_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPaused) "ادامه" else "توقف",
                                tint = palette.primaryLight,
                            )
                        }
                    }

                    // Animated 7-stone tower
                    HaftSangTower(stonesDown = stonesDown, accentColor = activeTeamColor)

                    if (useTwist) {
                        Text(
                            text = "⚡ $currentTwist",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.dangerLight,
                            textAlign = TextAlign.Center,
                        )
                    }

                    HoldToRevealCard(
                        hiddenTitle = "نگه دار تا کارت هفت‌سنگ را ببینی",
                        hiddenHint = "$effectiveStyle • +${currentCard.difficulty.toFa()} امتیاز",
                        accentColor = activeTeamColor,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = activeTeamColor.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = currentCard.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = activeTeamColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = palette.primary.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = "${currentCard.difficulty.toFa()} امتیازی",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.primaryLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = effectiveStyle,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                            )
                            Text(
                                text = currentCard.phrase,
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            if (effectiveStyle.contains("تابو") && currentCard.tabooWords.isNotEmpty()) {
                                Text(
                                    text = "🚫 کلمه‌های ممنوعه:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.dangerLight,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    currentCard.tabooWords.forEach { bad ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.danger.copy(alpha = 0.24f),
                                            border = BorderStroke(1.dp, palette.dangerLight),
                                        ) {
                                            Text(
                                                text = bad,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.dangerLight,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playApplause()
                            turnLog.add(
                                PlayedStoneLog(
                                    card = currentCard,
                                    styleLabel = effectiveStyle,
                                    outcome = CardOutcome.HIT,
                                    points = currentCard.difficulty,
                                )
                            )
                            stonesDown++
                            if (stonesDown >= 7) {
                                sound.playWin()
                                phase = HaftSangPhase.TURN_END
                            } else {
                                currentCard = drawCard()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.success,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("haftsang_hit_button"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "سنگ افتاد! (+${currentCard.difficulty.toFa()})",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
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
                                    turnLog.add(
                                        PlayedStoneLog(currentCard, effectiveStyle, CardOutcome.PASS, 0)
                                    )
                                    currentCard = drawCard()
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
                                turnLog.add(
                                    PlayedStoneLog(currentCard, effectiveStyle, CardOutcome.FOUL, 0)
                                )
                                currentCard = drawCard()
                            },
                            border = BorderStroke(1.5.dp, palette.dangerLight),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.dangerLight)
                            Spacer(Modifier.width(4.dp))
                            Text("خطا / سوخت", color = palette.dangerLight)
                        }
                    }
                }

                HaftSangPhase.TURN_END -> {
                    val (turnPoints, fullTower) = calculateTurnPoints()
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, if (fullTower) palette.primary else activeTeamColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(if (fullTower) "🏆" else "🪨", fontSize = 44.sp)
                            Text(
                                text = if (fullTower) "برج هفت‌سنگ فرو ریخت! (+۵ بونوس)" else "پایان نوبت $activeTeamName",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isComebackDoubleRound) {
                                    "مجموع این نوبت (×۲ جبران): +${turnPoints.toFa()} امتیاز"
                                } else {
                                    "مجموع این نوبت: +${turnPoints.toFa()} امتیاز"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.success,
                            )
                            Text(
                                text = "روی هر کارت بزن تا در صورت اعتراض داوری را اصلاح کنی:",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Editable turn card log
                    if (turnLog.isEmpty()) {
                        Text(
                            text = "هیچ کارتی در این نوبت ثبت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    } else {
                        turnLog.forEachIndexed { idx, entry ->
                            val isHit = entry.outcome == CardOutcome.HIT
                            val color = when (entry.outcome) {
                                CardOutcome.HIT -> palette.success
                                CardOutcome.FOUL -> palette.dangerLight
                                CardOutcome.PASS -> palette.textSecondary
                            }
                            val label = when (entry.outcome) {
                                CardOutcome.HIT -> "✓ +${entry.points.toFa()}"
                                CardOutcome.FOUL -> "✗ خطا"
                                CardOutcome.PASS -> "⏭ پاس"
                            }
                            Surface(
                                onClick = {
                                    sound.playTick()
                                    val nextOutcome = when (entry.outcome) {
                                        CardOutcome.HIT -> CardOutcome.FOUL
                                        CardOutcome.FOUL -> CardOutcome.PASS
                                        CardOutcome.PASS -> CardOutcome.HIT
                                    }
                                    turnLog[idx] = entry.copy(
                                        outcome = nextOutcome,
                                        points = entry.card.difficulty,
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isHit) palette.success.copy(alpha = 0.14f) else palette.surface,
                                border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = entry.card.phrase,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = color,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val (pts, _) = calculateTurnPoints()
                            if (activeTeam == 1) {
                                team1Score += pts
                                team1ActorIdx++
                            } else {
                                team2Score += pts
                                team2ActorIdx++
                            }
                            activeActor?.id?.let { id ->
                                actorHits[id] = (actorHits[id] ?: 0) + turnLog.count { it.outcome == CardOutcome.HIT }
                            }

                            val isLastTurn = (activeTeam == 2 && currentRound >= totalRounds)
                            if (isLastTurn) {
                                sound.playWin()
                                val t1 = team1Name.ifBlank { "تیم ۱" }
                                val t2 = team2Name.ifBlank { "تیم ۲" }
                                val winner = when {
                                    team1Score > team2Score -> t1
                                    team2Score > team1Score -> t2
                                    else -> "مساوی دوستانه!"
                                }
                                onRecordMatch(
                                    "هفت‌سنگِ پیشرفته",
                                    winner,
                                    "$t1 (${team1Score.toFa()}) — $t2 (${team2Score.toFa()})",
                                )
                                phase = HaftSangPhase.MATCH_END
                            } else {
                                if (activeTeam == 2) currentRound++
                                activeTeam = if (activeTeam == 1) 2 else 1
                                sound.playTombak()
                                startNewTurn()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("haftsang_confirm_turn"),
                    ) {
                        Text(
                            text = if (activeTeam == 2 && currentRound >= totalRounds) "ثبت و نمایش نتیجه نهایی!" else "ثبت امتیاز و نوبت تیم بعد",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                HaftSangPhase.MATCH_END -> {
                    val t1 = team1Name.ifBlank { "تیم ۱" }
                    val t2 = team2Name.ifBlank { "تیم ۲" }
                    val winningTeam = when {
                        team1Score > team2Score -> 1
                        team2Score > team1Score -> 2
                        else -> 0
                    }
                    val winnerText = when (winningTeam) {
                        1 -> "قهرمان هفت‌سنگ: $t1!"
                        2 -> "قهرمان هفت‌سنگ: $t2!"
                        else -> "مساوی جذاب بین هر دو تیم!"
                    }
                    val mvpEntry = actorHits.maxByOrNull { it.value }
                    val mvpPlayer = mvpEntry?.let { e -> players.find { it.id == e.key } }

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
                                    Brush.verticalGradient(
                                        listOf(palette.primary.copy(alpha = 0.24f), palette.surfaceElevated)
                                    )
                                )
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(56.dp),
                            )
                            Text(
                                text = winnerText,
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "$t1: ${team1Score.toFa()}  •  $t2: ${team2Score.toFa()}",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.secondaryLight,
                            )
                            if (mvpPlayer != null && mvpEntry.value > 0) {
                                Text(
                                    text = "⭐ ستاره‌ی میدان: ${mvpPlayer.avatar} ${mvpPlayer.name} (${mvpEntry.value.toFa()} سنگ)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    // Bulk Group Score Sync to Main Leaderboard!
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.success,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("haftsang_sync_group_scores"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (savedToLeaderboard) "امتیاز گروهی در جدول اصلی ثبت شد ✓" else "ثبت امتیاز گروهی برای اعضای هر دو تیم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    val loserSuggestedId = when (winningTeam) {
                        1 -> team2Members.firstOrNull()
                        2 -> team1Members.firstOrNull()
                        else -> null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenPenaltyWheel(loserSuggestedId) },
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
                            onClick = { phase = HaftSangPhase.SETUP },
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
                            Text("بازی دوباره", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun TeamScoreTile(
    name: String,
    score: Int,
    isActive: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) palette.surfaceElevated else palette.surface,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, color.copy(alpha = if (isActive) 1f else 0.45f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = score.toFa(),
                style = MaterialTheme.typography.displayMedium,
                color = palette.textPrimary,
            )
        }
    }
}

@Composable
private fun HaftSangTower(
    stonesDown: Int,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    val palette = PatooghColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        // 7 stones from top (small, index 6) down to base (wide, index 0)
        for (level in 6 downTo 0) {
            val isKnocked = (6 - level) < stonesDown
            val targetWidth = (64 + (6 - level) * 20).dp
            val widthAnim by animateDpAsState(
                targetValue = if (isKnocked) 36.dp else targetWidth,
                animationSpec = spring(),
                label = "stone_w_$level",
            )
            val colorAnim by animateColorAsState(
                targetValue = if (isKnocked) {
                    palette.danger.copy(alpha = 0.28f)
                } else when {
                    level == 6 -> palette.primary
                    level % 2 == 0 -> accentColor
                    else -> palette.secondaryLight
                },
                label = "stone_c_$level",
            )
            Box(
                modifier = Modifier
                    .width(widthAnim)
                    .height(14.dp)
                    .alpha(if (isKnocked) 0.35f else 1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colorAnim)
                    .border(1.dp, palette.backgroundDeep.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            )
        }
    }
}
