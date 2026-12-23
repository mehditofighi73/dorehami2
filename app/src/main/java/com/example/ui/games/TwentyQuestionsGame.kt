package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.runtime.mutableStateListOf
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
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.ChistanItem
import com.example.data.GameId
import com.example.data.Player
import com.example.data.TwentyQItem
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

private enum class TwentyQMode { CLASSIC_20Q, CHISTAN }
private enum class AnswerTag(val label: String, val emoji: String) {
    YES("آره", "✅"),
    NO("نه", "❌"),
    MAYBE("نصفه‌نیمه", "🤷"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwentyQuestionsGame(
    players: List<Player>,
    drawTwentyQ: () -> TwentyQItem,
    drawChistan: () -> ChistanItem,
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
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.TWENTY_QUESTIONS.accentColor

    var mode by remember { mutableStateOf(TwentyQMode.CLASSIC_20Q) }
    var currentItem by remember { mutableStateOf(drawTwentyQ()) }
    var currentChistan by remember { mutableStateOf(drawChistan()) }
    var seenFreshCount by remember { mutableIntStateOf(freshCardCount) }

    // 20Q state
    val answerLog = remember { mutableStateListOf<AnswerTag>() }
    var unlockedHints by remember { mutableIntStateOf(0) }
    var isSolved by remember { mutableStateOf(false) }
    var isFailed by remember { mutableStateOf(false) }
    var showWinnerPicker by remember { mutableStateOf(false) }
    var awardedText by remember { mutableStateOf("") }

    // Chistan state
    var chistanHintShown by remember { mutableStateOf(false) }
    var chistanAnswerShown by remember { mutableStateOf(false) }

    fun resetClassic() {
        currentItem = drawTwentyQ()
        answerLog.clear()
        unlockedHints = 0
        isSolved = false
        isFailed = false
        showWinnerPicker = false
        awardedText = ""
    }

    fun resetChistan() {
        currentChistan = drawChistan()
        chistanHintShown = false
        chistanAnswerShown = false
        showWinnerPicker = false
        awardedText = ""
    }

    LaunchedEffect(freshCardCount) {
        if (freshCardCount > seenFreshCount) {
            seenFreshCount = freshCardCount
            if (mode == TwentyQMode.CLASSIC_20Q && answerLog.isEmpty() && !isSolved && !isFailed) {
                currentItem = drawTwentyQ()
            }
        }
    }

    val questionCount = answerLog.size
    val potentialPoints = (21 - questionCount).coerceIn(3, 20)

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "بیست‌سؤالی و چیستان",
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
            // Mode Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = { sound.playTick(); mode = TwentyQMode.CLASSIC_20Q },
                    shape = RoundedCornerShape(16.dp),
                    color = if (mode == TwentyQMode.CLASSIC_20Q) accent.copy(alpha = 0.24f) else palette.surface,
                    border = BorderStroke(if (mode == TwentyQMode.CLASSIC_20Q) 2.dp else 1.dp, accent),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "❓ بیست‌سؤالی (ایرانی)",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (mode == TwentyQMode.CLASSIC_20Q) accent else palette.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                Surface(
                    onClick = { sound.playTick(); mode = TwentyQMode.CHISTAN },
                    shape = RoundedCornerShape(16.dp),
                    color = if (mode == TwentyQMode.CHISTAN) palette.primary.copy(alpha = 0.24f) else palette.surface,
                    border = BorderStroke(if (mode == TwentyQMode.CHISTAN) 2.dp else 1.dp, palette.primary),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "📜 چیستانِ سنتی",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (mode == TwentyQMode.CHISTAN) palette.primaryLight else palette.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }

            if (mode == TwentyQMode.CLASSIC_20Q) {
                // Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("سؤال پرسیده", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            Text("${questionCount.toFa()} از ۲۰", style = MaterialTheme.typography.headlineMedium, color = accent)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.primary),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("ارزش حدس الان", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            Text("+${potentialPoints.toFa()} امتیاز", style = MaterialTheme.typography.headlineMedium, color = palette.primaryLight)
                        }
                    }
                }

                // Category badge (public)
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "دسته‌بندی: ${currentItem.category}",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                if (!isSolved && !isFailed) {
                    HoldToRevealCard(
                        hiddenTitle = "جوابِ مخفی را فقط پاسخگو ببیند!",
                        hiddenHint = "انگشتت را نگه دار تا کلمه را ببینی",
                        accentColor = accent,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(currentItem.category, style = MaterialTheme.typography.labelLarge, color = accent)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = currentItem.answer,
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Progressive Hint Card
                    if (unlockedHints > 0) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("💡 سرنخ‌های باز شده:", style = MaterialTheme.typography.labelLarge, color = palette.primaryLight)
                                currentItem.hints.take(unlockedHints).forEachIndexed { idx, h ->
                                    Text(
                                        text = "${(idx + 1).toFa()}. $h",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Yes / No / Maybe buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnswerTag.entries.forEach { tag ->
                            val btnColor = when (tag) {
                                AnswerTag.YES -> palette.success
                                AnswerTag.NO -> palette.dangerLight
                                AnswerTag.MAYBE -> palette.primaryLight
                            }
                            Button(
                                onClick = {
                                    if (answerLog.size < 20) {
                                        sound.playTick()
                                        answerLog.add(tag)
                                        val count = answerLog.size
                                        if (count == 5 && unlockedHints < 1) unlockedHints = 1
                                        if (count == 10 && unlockedHints < 2) unlockedHints = 2
                                        if (count == 15 && unlockedHints < 3) unlockedHints = 3
                                        if (count == 20) {
                                            sound.playKettleWhistle()
                                            isFailed = true
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor.copy(alpha = 0.22f),
                                    contentColor = btnColor,
                                ),
                                border = BorderStroke(1.5.dp, btnColor),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                            ) {
                                Text("${tag.emoji} ${tag.label}", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    // Answer history pills
                    if (answerLog.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            answerLog.forEachIndexed { idx, tag ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        text = "${(idx + 1).toFa()}:${tag.emoji}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Manual hint & Solved buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (unlockedHints < currentItem.hints.size) {
                                    sound.playTick()
                                    unlockedHints++
                                }
                            },
                            enabled = unlockedHints < currentItem.hints.size,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = palette.primaryLight)
                            Spacer(Modifier.width(4.dp))
                            Text("باز کردن سرنخ", color = palette.primaryLight)
                        }
                        Button(
                            onClick = {
                                sound.playApplause()
                                showWinnerPicker = true
                                isSolved = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.success,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("twentyq_solved_button"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("حدس درست! 🏆", fontWeight = FontWeight.Bold)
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
                                text = if (geminiStatus is GeminiStatus.Loading) "در حال ساخت معمای تازه..." else "کارت بیست‌سؤالی تازه با Gemini",
                                color = palette.secondaryLight,
                            )
                        }
                        if (geminiStatus is GeminiStatus.Success) {
                            Text(geminiStatus.message, color = palette.success, style = MaterialTheme.typography.bodyMedium)
                        } else if (geminiStatus is GeminiStatus.Error) {
                            Text(geminiStatus.message, color = palette.primaryLight, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, if (isSolved) palette.success else palette.dangerLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (isSolved) "🎉" else "⏰", fontSize = 48.sp)
                            Text(
                                text = if (isSolved) "آفرین! جواب درست بود!" else "۲۰ سؤال تمام شد!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isSolved) palette.success else palette.dangerLight,
                            )
                            Text(
                                text = "جواب: «${currentItem.answer}»",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            if (awardedText.isNotEmpty()) {
                                Text(awardedText, color = palette.secondaryLight, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    if (isSolved && showWinnerPicker && awardedText.isEmpty()) {
                        Text("کی درست حدس زد؟ (+${potentialPoints.toFa()} امتیاز):", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            players.forEach { p ->
                                Surface(
                                    onClick = {
                                        onAddScore(p.id, potentialPoints)
                                        onRecordMatch(
                                            "بیست‌سؤالی",
                                            "${p.avatar} ${p.name}",
                                            "حدس «${currentItem.answer}» در سؤال ${questionCount.toFa()} (+${potentialPoints.toFa()})",
                                        )
                                        awardedText = "+${potentialPoints.toFa()} امتیاز به ${p.avatar} ${p.name} داده شد!"
                                        showWinnerPicker = false
                                        sound.playWin()
                                    },
                                    shape = RoundedCornerShape(50.dp),
                                    color = palette.success.copy(alpha = 0.18f),
                                    border = BorderStroke(1.5.dp, palette.success),
                                ) {
                                    Text(
                                        text = "${p.avatar} ${p.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { sound.playTombak(); resetClassic() },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بیست‌سؤالی بعدی!", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // CHISTAN MODE (Authentic Persian Poetic Riddles)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("🏺", fontSize = 46.sp)
                        Text(
                            text = currentChistan.riddle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        if (chistanHintShown) {
                            Text(
                                text = "💡 راهنمایی: ${currentChistan.hint}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (chistanAnswerShown) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.success.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, palette.success),
                            ) {
                                Text(
                                    text = "جواب: ${currentChistan.answer}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.success,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                        if (awardedText.isNotEmpty()) {
                            Text(awardedText, color = palette.primaryLight, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { sound.playTick(); chistanHintShown = true },
                        enabled = !chistanHintShown,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = palette.secondaryLight)
                        Spacer(Modifier.width(4.dp))
                        Text("راهنمایی", color = palette.secondaryLight)
                    }
                    Button(
                        onClick = { sound.playApplause(); chistanAnswerShown = true },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text("نمایش جواب", fontWeight = FontWeight.Bold)
                    }
                }

                if (chistanAnswerShown && awardedText.isEmpty()) {
                    val chistanPts = if (chistanHintShown) 8 else 15
                    Text("کی جواب چیستان رو گفت؟ (+${chistanPts.toFa()} امتیاز):", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        players.forEach { p ->
                            Surface(
                                onClick = {
                                    onAddScore(p.id, chistanPts)
                                    onRecordMatch(
                                        "چیستانِ سنتی",
                                        "${p.avatar} ${p.name}",
                                        "پاسخ «${currentChistan.answer}» (+${chistanPts.toFa()})",
                                    )
                                    awardedText = "+${chistanPts.toFa()} امتیاز به ${p.avatar} ${p.name}!"
                                    sound.playWin()
                                },
                                shape = RoundedCornerShape(50.dp),
                                color = palette.primary.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, palette.primary),
                            ) {
                                Text(
                                    text = "${p.avatar} ${p.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { sound.playTombak(); resetChistan() },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("چیستان بعدی!", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
