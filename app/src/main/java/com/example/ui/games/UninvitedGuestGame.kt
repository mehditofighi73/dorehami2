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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import com.example.data.LocationItem
import com.example.data.LocationsBank
import com.example.data.NewGamesBank
import com.example.data.Player
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class GuestPhase {
    REVEAL_ROLES,
    DISCUSS_TIMER,
    VOTE_SUSPECT,
    GUEST_LAST_GUESS,
    RESULT,
}

@Composable
fun UninvitedGuestGame(
    players: List<Player>,
    drawLocation: () -> LocationItem,
    drawWordPair: () -> com.example.data.SimilarWordPair = { NewGamesBank.similarWordPairs.random() },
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
    val accent = GameId.UNINVITED_GUEST.accentColor

    var roundSeed by remember { mutableIntStateOf(0) }
    var useSimilarWordMode by rememberSaveable { mutableStateOf(false) }
    val location = remember(roundSeed) { drawLocation() }
    val wordPair = remember(roundSeed) { drawWordPair() }
    val guestIndex = remember(roundSeed, players.size) {
        players.indices.random()
    }
    val guestPlayer = players[guestIndex]
    val guessOptions = remember(roundSeed, location.name) {
        val others = LocationsBank.items.map { it.name }.filter { it != location.name }.shuffled().take(7)
        (others + location.name).shuffled()
    }

    var phase by rememberSaveable(roundSeed) { mutableStateOf(GuestPhase.REVEAL_ROLES) }
    var currentRevealIdx by rememberSaveable(roundSeed) { mutableIntStateOf(0) }
    var secondsLeft by rememberSaveable(roundSeed) { mutableIntStateOf(300) } // 5 minutes
    var timerRunning by rememberSaveable(roundSeed) { mutableStateOf(true) }
    var votedPlayerId by rememberSaveable(roundSeed) { mutableStateOf<String?>(null) }
    var guestCaught by rememberSaveable(roundSeed) { mutableStateOf(false) }
    var guestGuessedRight by rememberSaveable(roundSeed) { mutableStateOf(false) }
    var guestPickedPlace by rememberSaveable(roundSeed) { mutableStateOf<String?>(null) }
    var loserId by rememberSaveable(roundSeed) { mutableStateOf<String?>(null) }
    var resultMessage by rememberSaveable(roundSeed) { mutableStateOf("") }

    AccurateCountdownEffect(
        running = phase == GuestPhase.DISCUSS_TIMER && timerRunning && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            phase = GuestPhase.VOTE_SUSPECT
        },
        resetKey = Pair(phase, roundSeed),
        warningThreshold = 10,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "مهمون ناخونده",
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
            when (phase) {
                GuestPhase.REVEAL_ROLES -> {
                    val currentPlayer = players[currentRevealIdx]
                    val isGuest = currentRevealIdx == guestIndex
                    if (currentRevealIdx == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = { sound.playTick(); useSimilarWordMode = false },
                                shape = RoundedCornerShape(14.dp),
                                color = if (!useSimilarWordMode) accent.copy(alpha = 0.24f) else palette.surface,
                                border = BorderStroke(1.dp, if (!useSimilarWordMode) accent else palette.borderAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guest_mode_location"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "📍 مکان مشترک",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (!useSimilarWordMode) FontWeight.Bold else FontWeight.Normal),
                                        color = if (!useSimilarWordMode) accent else palette.textSecondary,
                                    )
                                }
                            }
                            Surface(
                                onClick = { sound.playTick(); useSimilarWordMode = true },
                                shape = RoundedCornerShape(14.dp),
                                color = if (useSimilarWordMode) palette.secondary.copy(alpha = 0.24f) else palette.surface,
                                border = BorderStroke(1.dp, if (useSimilarWordMode) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guest_mode_word_impostor"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "🔑 نفوذیِ واژه",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (useSimilarWordMode) FontWeight.Bold else FontWeight.Normal),
                                        color = if (useSimilarWordMode) palette.secondaryLight else palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "گوشی را بدهید به:",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = "${currentPlayer.avatar} ${currentPlayer.name}",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.primary,
                    )
                    Text(
                        text = "نفر ${(currentRevealIdx + 1).toFa()} از ${players.size.toFa()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )

                    HoldToRevealCard(
                        hiddenTitle = "کارت مخفی ${currentPlayer.name}",
                        hiddenHint = "انگشتت را نگه دار تا فقط خودت ببینی!",
                        accentColor = accent,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (useSimilarWordMode) {
                                val shownWord = if (isGuest) wordPair.impostorWord else wordPair.citizenWord
                                Text("🔑", fontSize = 42.sp)
                                Text(
                                    text = "واژه‌ی محرمانه‌ی تو (${wordPair.category}):",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLight,
                                )
                                Text(
                                    text = shownWord,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "شاید واژه‌ی تو کمی با بقیه فرق داشته باشه! خیلی ریز توضیح بده تا خودت رو لو ندی.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            } else if (isGuest) {
                                Text("🕵️", fontSize = 48.sp)
                                Text(
                                    text = "تو «مهمون ناخونده» هستی!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.dangerLight,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "مکان رو نمی‌دونی! هوشمندانه سؤال بپرس و جواب بده تا لو نری.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                            } else {
                                Text("📍", fontSize = 40.sp)
                                Text(
                                    text = "مکان مشترک امشب:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLight,
                                )
                                Text(
                                    text = location.name,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                                Surface(
                                    color = palette.backgroundDeep.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(
                                        text = "سرنخ‌ها: ${location.hints.joinToString(" • ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            if (currentRevealIdx < players.lastIndex) {
                                currentRevealIdx++
                            } else {
                                phase = GuestPhase.DISCUSS_TIMER
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("guest_next_player_button"),
                    ) {
                        Text(
                            text = if (currentRevealIdx < players.lastIndex) "دیدم، بده به نفر بعدی" else "همه دیدن! شروع سؤال‌وجواب",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                GuestPhase.DISCUSS_TIMER -> {
                    Text(
                        text = "زمان سؤال‌وجواب غیرمستقیم",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    TimerPill(secondsLeft = secondsLeft, urgentThreshold = 30)

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("💡 سؤال‌های پیشنهادی:", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                            Text(
                                text = "• اینجا معمولاً صبح‌ها شلوغ‌تره یا شب‌ها؟\n• با کی بیشتر میای اینجا؟\n• بو و صدای خاص اینجا چیه؟",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { timerRunning = !timerRunning },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Icon(
                                if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerRunning) "مکث" else "ادامه")
                        }
                        Button(
                            onClick = {
                                sound.playTombak()
                                phase = GuestPhase.VOTE_SUSPECT
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.danger,
                                contentColor = palette.textPrimary,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("guest_go_vote_button"),
                        ) {
                            Text("وقت رأی‌گیری!", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                GuestPhase.VOTE_SUSPECT -> {
                    Text(
                        text = "به کی مشکوکید؟",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.primary,
                    )
                    Text(
                        text = "جمع تصمیم بگیرد و روی مظنون اصلی بزنید:",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                    )

                    players.chunked(2).forEach { rowPlayers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowPlayers.forEach { p ->
                                val selected = votedPlayerId == p.id
                                Surface(
                                    onClick = {
                                        sound.playTick()
                                        votedPlayerId = p.id
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) palette.danger.copy(alpha = 0.28f) else palette.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.dangerLight else palette.borderAccent.copy(alpha = 0.4f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(p.avatar, fontSize = 26.sp)
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                            }
                            if (rowPlayers.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    Button(
                        onClick = {
                            val picked = votedPlayerId ?: return@Button
                            guestCaught = picked == guestPlayer.id
                            if (guestCaught) {
                                if (useSimilarWordMode) {
                                    sound.playApplause()
                                    val winners = players.filter { it.id != guestPlayer.id }.associate { it.id to 4 }
                                    onAddScores(winners)
                                    loserId = guestPlayer.id
                                    resultMessage = "آفرین! نفوذی (${guestPlayer.name}) لو رفت! واژه‌ی جمع «${wordPair.citizenWord}» بود و واژه‌ی نفوذی «${wordPair.impostorWord}»."
                                    onRecordMatch(
                                        "نفوذیِ واژه",
                                        "جمع میزبانان",
                                        "«${wordPair.citizenWord}» vs «${wordPair.impostorWord}»",
                                    )
                                    phase = GuestPhase.RESULT
                                } else {
                                    sound.playKettleWhistle()
                                    phase = GuestPhase.GUEST_LAST_GUESS
                                }
                            } else {
                                sound.playBuzz()
                                val deltas = mapOf(guestPlayer.id to 8)
                                onAddScores(deltas)
                                loserId = picked
                                val revealInfo = if (useSimilarWordMode) {
                                    "واژه‌ی جمع «${wordPair.citizenWord}» و واژه‌ی نفوذی «${wordPair.impostorWord}» بود!"
                                } else {
                                    "مکان «${location.name}» بود!"
                                }
                                resultMessage = "اشتباه گرفتید! ${guestPlayer.avatar} ${guestPlayer.name} برنده شد و ۸ امتیاز گرفت! $revealInfo"
                                onRecordMatch(
                                    if (useSimilarWordMode) "نفوذیِ واژه" else "مهمون ناخونده",
                                    "مهمون (${guestPlayer.name})",
                                    if (useSimilarWordMode) "فرار موفق با «${wordPair.impostorWord}» (+۸)" else "مکان «${location.name}» • ناخونده فرار کرد (+۸)",
                                )
                                phase = GuestPhase.RESULT
                            }
                        },
                        enabled = votedPlayerId != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("guest_confirm_vote_button"),
                    ) {
                        Text("افشای مهمون ناخونده!", fontWeight = FontWeight.Bold)
                    }
                }

                GuestPhase.GUEST_LAST_GUESS -> {
                    Text("🎯 لو رفتی ${guestPlayer.avatar} ${guestPlayer.name}!", style = MaterialTheme.typography.headlineMedium, color = palette.dangerLight)
                    Text(
                        text = "آخرین شانس تو! اگر مکان مشترک را درست حدس بزنی، ۵ امتیاز می‌گیری:",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    guessOptions.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { place ->
                                val selected = guestPickedPlace == place
                                Surface(
                                    onClick = { guestPickedPlace = place },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) accent.copy(alpha = 0.28f) else palette.surface,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) accent else palette.borderAccent.copy(alpha = 0.35f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = place,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Button(
                        onClick = {
                            val guess = guestPickedPlace ?: return@Button
                            guestGuessedRight = guess == location.name
                            if (guestGuessedRight) {
                                sound.playWin()
                                onAddScores(mapOf(guestPlayer.id to 5))
                                resultMessage = "وای چه هوشی! ناخونده (${guestPlayer.name}) لو رفت ولی مکان «${location.name}» را درست حدس زد (+۵ امتیاز)!"
                                onRecordMatch(
                                    "مهمون ناخونده",
                                    "مهمون (${guestPlayer.name})",
                                    "مکان «${location.name}» را درست حدس زد (+۵)",
                                )
                                loserId = null
                            } else {
                                sound.playApplause()
                                val winners = players.filter { it.id != guestPlayer.id }.associate { it.id to 4 }
                                onAddScores(winners)
                                resultMessage = "آفرین به جمع! ناخونده (${guestPlayer.name}) لو رفت و حدسش هم غلط بود؛ بقیه هرکدام +۴ امتیاز گرفتند!"
                                onRecordMatch(
                                    "مهمون ناخونده",
                                    "جمع میزبانان",
                                    "ناخونده (${guestPlayer.name}) در «${location.name}» لو رفت (+۴)",
                                )
                                loserId = guestPlayer.id
                            }
                            phase = GuestPhase.RESULT
                        },
                        enabled = guestPickedPlace != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Text("ثبت حدس آخر", fontWeight = FontWeight.Bold)
                    }
                }

                GuestPhase.RESULT -> {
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
                            Text(if (guestCaught && !guestGuessedRight) "🏆" else "🕵️", fontSize = 48.sp)
                            Text(
                                text = resultMessage,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (useSimilarWordMode) {
                                    "واژه‌ی اصلی: ${wordPair.citizenWord}  •  واژه‌ی نفوذی: ${wordPair.impostorWord}"
                                } else {
                                    "مکان اصلی: ${location.name}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.secondaryLight,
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
