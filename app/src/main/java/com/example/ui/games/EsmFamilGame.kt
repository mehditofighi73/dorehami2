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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.GeminiStatus
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.EsmFamilBank
import com.example.data.GameId
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class EsmFamilPhase { READY, PLAYING, SCORING, RESULT }

@Composable
fun EsmFamilGame(
    players: List<Player>,
    drawLetter: () -> String,
    geminiStatus: GeminiStatus,
    freshCrazyCategories: List<String>?,
    freshCrazyCount: Int,
    onGenerateCrazyCategories: () -> Unit,
    aiFeaturesEnabled: Boolean = false,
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
    val accent = GameId.ESM_FAMIL.accentColor

    var roundSeed by rememberSaveable { mutableIntStateOf(0) }
    var chosenDuration by rememberSaveable { mutableIntStateOf(90) }
    var letter by remember(roundSeed) { mutableStateOf(drawLetter()) }
    var categories by remember(roundSeed) { mutableStateOf(EsmFamilBank.drawSixMixedCategories()) }
    var seenCrazyCount by rememberSaveable { mutableIntStateOf(freshCrazyCount) }
    var phase by rememberSaveable(roundSeed) { mutableStateOf(EsmFamilPhase.READY) }

    LaunchedEffect(freshCrazyCount) {
        if (freshCrazyCount > seenCrazyCount) {
            seenCrazyCount = freshCrazyCount
            val aiCats = freshCrazyCategories
            if (!aiCats.isNullOrEmpty() && phase == EsmFamilPhase.READY) {
                val classics = EsmFamilBank.classicCategories.shuffled().take(3)
                categories = (classics + aiCats).shuffled()
            }
        }
    }
    var secondsLeft by rememberSaveable(roundSeed, chosenDuration) { mutableIntStateOf(chosenDuration) }
    var stoppedByWhistle by rememberSaveable(roundSeed) { mutableStateOf(false) }

    // playerId -> (categoryIdx -> score: 0, 5, or 10)
    var currentScoreIdx by remember(roundSeed) { mutableIntStateOf(0) }
    val roundScores = remember(roundSeed) { mutableStateMapOf<String, Int>() }
    val catPoints = remember(roundSeed, currentScoreIdx) {
        mutableStateMapOf<Int, Int>().apply {
            categories.indices.forEach { put(it, 0) }
        }
    }

    AccurateCountdownEffect(
        running = phase == EsmFamilPhase.PLAYING && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            stoppedByWhistle = true
            phase = EsmFamilPhase.SCORING
        },
        resetKey = Pair(phase, roundSeed),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "اسم‌وفامیلِ انفجاری",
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
            when (phase) {
                EsmFamilPhase.READY -> {
                    Text(
                        text = "مدت زمان دور:",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(60, 90, 120).forEach { sec ->
                            FilterChip(
                                selected = chosenDuration == sec,
                                onClick = {
                                    chosenDuration = sec
                                    secondsLeft = sec
                                },
                                label = { Text("${sec.toFa()} ثانیه") },
                            )
                        }
                    }

                    // Letter reveal hero
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 60.sp),
                            color = palette.primaryLight,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { letter = drawLetter(); sound.playTick() }) {
                            Text("حرف جدید")
                        }
                        OutlinedButton(onClick = { categories = EsmFamilBank.drawSixMixedCategories(); sound.playTick() }) {
                            Text("دسته‌های تازه")
                        }
                    }

                    if (aiFeaturesEnabled) OutlinedButton(
                        onClick = onGenerateCrazyCategories,
                        enabled = geminiStatus !is GeminiStatus.Loading,
                        border = BorderStroke(1.5.dp, palette.secondaryLight.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("esmfamil_gemini_categories_button"),
                    ) {
                        if (geminiStatus is GeminiStatus.Loading) {
                            CircularProgressIndicator(
                                color = palette.secondaryLight,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("در حال ساخت ۳ دسته‌ی دیوانه...", color = palette.secondaryLight)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("۳ دسته‌ی دیوانه با Gemini (اختیاری)", color = palette.secondaryLight)
                        }
                    }
                    when (geminiStatus) {
                        is GeminiStatus.Success -> Text(geminiStatus.message, color = palette.success, style = MaterialTheme.typography.bodyMedium)
                        is GeminiStatus.Error -> Text(geminiStatus.message, color = palette.primaryLight, style = MaterialTheme.typography.bodyMedium)
                        else -> Unit
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surface,
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("۶ دسته‌ی این دور (۳ تاش دیوانه‌ست!):", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                            categories.forEachIndexed { idx, cat ->
                                Text(
                                    text = "${(idx + 1).toFa()}. $cat",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            secondsLeft = chosenDuration
                            phase = EsmFamilPhase.PLAYING
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("esmfamil_start_button"),
                    ) {
                        Text("شروع! کاغذ و خودکار آماده!", style = MaterialTheme.typography.titleLarge)
                    }
                }

                EsmFamilPhase.PLAYING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.displayLarge,
                                color = palette.primaryLight,
                            )
                        }
                        TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            categories.forEachIndexed { idx, cat ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = (idx + 1).toFa(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = accent,
                                    )
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playKettleWhistle()
                            stoppedByWhistle = false
                            phase = EsmFamilPhase.SCORING
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger,
                            contentColor = palette.textPrimary,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .testTag("esmfamil_stop_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("استپ! خودکارها پایین!", style = MaterialTheme.typography.headlineLarge)
                    }
                }

                EsmFamilPhase.SCORING -> {
                    val p = players[currentScoreIdx]
                    Text(
                        text = if (stoppedByWhistle) "🫖 سوت کتری زده شد! امتیازدهی:" else "✋ استپ! امتیازدهی:",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.dangerLight,
                    )
                    Text(
                        text = "${p.avatar} ${p.name}",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.primary,
                    )
                    Text(
                        text = "نفر ${(currentScoreIdx + 1).toFa()} از ${players.size.toFa()} (۱۰ یکتا • ۵ تکراری • ۰ خالی)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    categories.forEachIndexed { idx, cat ->
                        val pts = catPoints[idx] ?: 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(cat, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "۰ خالی", 5 to "۵ تکراری", 10 to "۱۰ یکتا").forEach { (value, label) ->
                                        val selected = pts == value
                                        Surface(
                                            onClick = {
                                                sound.playTick()
                                                catPoints[idx] = value
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) {
                                                when (value) {
                                                    10 -> palette.success.copy(alpha = 0.28f)
                                                    5 -> palette.primary.copy(alpha = 0.28f)
                                                    else -> palette.danger.copy(alpha = 0.25f)
                                                }
                                            } else palette.surfaceElevated,
                                            border = BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) palette.primaryLight else palette.textSecondary.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.textPrimary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val sum = catPoints.values.sum()
                    Button(
                        onClick = {
                            sound.playTombak()
                            roundScores[p.id] = sum
                            if (currentScoreIdx < players.lastIndex) {
                                currentScoreIdx++
                            } else {
                                onAddScores(roundScores.toMap())
                                val top = players.maxByOrNull { roundScores[it.id] ?: 0 }
                                val topScore = top?.let { roundScores[it.id] ?: 0 } ?: 0
                                onRecordMatch(
                                    "اسم‌وفامیلِ انفجاری",
                                    top?.name ?: "جمع",
                                    "حرف «$letter» • امتیاز برتر: ${topScore.toFa()}",
                                )
                                sound.playWin()
                                phase = EsmFamilPhase.RESULT
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Text(
                            text = if (currentScoreIdx < players.lastIndex) "ثبت ${sum.toFa()} امتیاز و نفر بعدی" else "ثبت ${sum.toFa()} امتیاز و دیدن برنده!",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                EsmFamilPhase.RESULT -> {
                    val ranked = players.sortedByDescending { roundScores[it.id] ?: 0 }
                    val top = ranked.firstOrNull()
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("💥", fontSize = 46.sp)
                            if (top != null) {
                                Text(
                                    text = "برنده‌ی دور: ${top.avatar} ${top.name}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = palette.primaryLight,
                                )
                            }
                            ranked.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${(idx + 1).toFa()}. ${p.avatar} ${p.name}", color = palette.textPrimary)
                                    Text("+${(roundScores[p.id] ?: 0).toFa()}", color = palette.success, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { roundSeed++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("دور جدید با حرف و دسته‌ی تازه!", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
