package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.HaftSinCoopEngine
import com.example.data.HaftSinItem
import com.example.data.Player
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.SafeHandoffCard
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

private enum class HaftSinPhase { HANDOFF, CLUE_PEEK, ARRANGE, SOLVED }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HaftSinCoopGame(
    players: List<Player>,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.HAFT_SIN_COOP.accentColor

    var roundSeed by remember { mutableIntStateOf(0) }
    val puzzle = remember(roundSeed, players.size) {
        val constraintCount = players.size.coerceIn(4, 7)
        HaftSinCoopEngine.generatePuzzle(constraintCount = constraintCount, seed = System.nanoTime() + roundSeed)
    }
    val tableSlots = remember(roundSeed, puzzle) {
        mutableStateListOf<HaftSinItem>().apply { addAll(puzzle.initialArrangement) }
    }
    var phase by remember(roundSeed) { mutableStateOf(HaftSinPhase.HANDOFF) }
    var peekIdx by remember(roundSeed) { mutableIntStateOf(0) }
    var selectedSlot by remember(roundSeed) { mutableStateOf<Int?>(null) }
    var swapCount by remember(roundSeed) { mutableIntStateOf(0) }
    var showAllClues by remember(roundSeed) { mutableStateOf(false) }

    val satisfied = HaftSinCoopEngine.satisfiedCount(tableSlots, puzzle.constraints)
    val totalClues = puzzle.constraints.size

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "سفره‌ی هفت‌سین (همکاری)",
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (phase) {
                HaftSinPhase.HANDOFF -> {
                    val p = players.getOrNull(peekIdx % players.size.coerceAtLeast(1)) ?: return@Column
                    SafeHandoffCard(
                        targetPlayerName = p.name,
                        targetPlayerAvatar = p.avatar,
                        subtitle = "سرنخ مخفی خودت را فقط در ذهنت نگه دار تا در چیدن سفره‌ی هفت‌سین به جمع کمک کنی! این بازی هیچ حذفی ندارد.",
                        progressLabel = "پخش سرنخ ${(peekIdx + 1).toFa()} از ${players.size.toFa()}",
                        buttonLabel = "من ${p.name} هستم، سرنخم را نشان بده!",
                        accentColor = accent,
                        testTag = "haftsin_handoff_ready_button",
                        onReady = {
                            sound.playTombak()
                            phase = HaftSinPhase.CLUE_PEEK
                        },
                    )
                }

                HaftSinPhase.CLUE_PEEK -> {
                    val p = players.getOrNull(peekIdx % players.size.coerceAtLeast(1)) ?: return@Column
                    val myClue = puzzle.constraints[peekIdx % puzzle.constraints.size]

                    Text(
                        text = "سرنخ مخفیِ ${p.avatar} ${p.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
                        textAlign = TextAlign.Center,
                    )

                    HoldToRevealCard(
                        hiddenTitle = "انگشتت را نگه دار تا سرنخ را ببینی",
                        hiddenHint = "بعد از خواندن، گوشی را به نفر بعدی بده!",
                        accentColor = accent,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("🌱", fontSize = 42.sp)
                            Text(
                                text = "شرط تو برای سفره‌ی امشب:",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                            )
                            Text(
                                text = myClue.description,
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            if (peekIdx < players.lastIndex) {
                                peekIdx++
                                phase = HaftSinPhase.HANDOFF
                            } else {
                                phase = HaftSinPhase.ARRANGE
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
                            .testTag("haftsin_next_clue_button"),
                    ) {
                        Text(
                            text = if (peekIdx < players.lastIndex) "حفظ کردم، بده به نفر بعدی" else "همه دیدیم! چیدمان سفره را شروع کنیم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                HaftSinPhase.ARRANGE -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "سرنخ‌های درست‌شده: ${satisfied.toFa()} از ${totalClues.toFa()}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (satisfied == totalClues) palette.success else accent,
                            )
                            Text(
                                text = "روی دو سین بزنید تا جایشان عوض شود • تعداد جابه‌جایی: ${swapCount.toFa()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // 7 slots arranged cleanly
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        tableSlots.forEachIndexed { idx, item ->
                            val isSelected = selectedSlot == idx
                            Surface(
                                onClick = {
                                    sound.playTick()
                                    val prev = selectedSlot
                                    if (prev == null) {
                                        selectedSlot = idx
                                    } else if (prev == idx) {
                                        selectedSlot = null
                                    } else {
                                        val tmp = tableSlots[prev]
                                        tableSlots[prev] = tableSlots[idx]
                                        tableSlots[idx] = tmp
                                        swapCount++
                                        selectedSlot = null
                                        if (HaftSinCoopEngine.isSolved(tableSlots, puzzle.constraints)) {
                                            sound.playWin()
                                            onAddScores(players.associate { it.id to 4 })
                                            onRecordMatch(
                                                "سفره‌ی هفت‌سین",
                                                "کل جمع (همکاری!)",
                                                "حل شده با ${swapCount.toFa()} جابه‌جایی (+۴ برای همه)",
                                            )
                                            phase = HaftSinPhase.SOLVED
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) accent.copy(alpha = 0.24f) else palette.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) accent else palette.borderAccent.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("haftsin_slot_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = (idx + 1).toFa(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                        )
                                    }
                                    Text(item.emoji, fontSize = 26.sp)
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isSelected) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "انتخاب‌شده", tint = accent)
                                    }
                                }
                            }
                        }
                    }

                    // Individual status pills (shows only green/amber dots without leaking clue text unless user reveals)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        puzzle.constraints.forEachIndexed { idx, c ->
                            val ok = c.isSatisfiedBy(tableSlots)
                            val owner = players[idx % players.size]
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = if (ok) palette.success.copy(alpha = 0.2f) else palette.danger.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, if (ok) palette.success else palette.dangerLight),
                            ) {
                                Text(
                                    text = "${owner.avatar} ${owner.name}: ${if (ok) "سبز ✓" else "هنوز نه"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ok) palette.success else palette.dangerLight,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAllClues = !showAllClues },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("haftsin_toggle_clues_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (showAllClues) "مخفی کردن متن سرنخ‌ها" else "فراموش کردید؟ نمایش همه‌ی سرنخ‌ها")
                    }

                    if (showAllClues) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                puzzle.constraints.forEachIndexed { idx, c ->
                                    val ok = c.isSatisfiedBy(tableSlots)
                                    Text(
                                        text = "${if (ok) "✅" else "⬜"} (${players[idx % players.size].name}) ${c.description}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (ok) palette.success else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                HaftSinPhase.SOLVED -> {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.success),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(56.dp),
                            )
                            Text(
                                text = "سفره‌ی هفت‌سین کامل شد! 🎉",
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.success,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "آفرین به هم‌فکری جمع! با ${swapCount.toFa()} جابه‌جایی همه‌ی سرنخ‌ها سبز شدند و همه‌ی بازیکنان +۴ امتیاز گرفتند.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = tableSlots.joinToString("  ←  ") { "${it.emoji} ${it.title}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            roundSeed++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("haftsin_play_again_button"),
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("چیدن یک سفره‌ی تازه!", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
