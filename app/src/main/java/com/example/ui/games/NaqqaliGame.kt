package com.example.ui.games

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay

private enum class NaqqaliPhase { TELLING, RATING, STORY_END }

private data class StoryLine(
    val author: String,
    val words: List<String>,
    val text: String,
    val stars: Int,
)

@Composable
fun NaqqaliGame(
    players: List<Player>,
    drawThreeWords: () -> List<String>,
    drawOpening: () -> String,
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
    val context = LocalContext.current
    val palette = PatooghColors.current
    val accent = GameId.NAQQALI.accentColor

    var roundSeed by rememberSaveable { mutableIntStateOf(0) }
    val opening = remember(roundSeed) { drawOpening() }
    var playerIdx by rememberSaveable(roundSeed) { mutableIntStateOf(0) }
    var words by remember(roundSeed) { mutableStateOf(drawThreeWords()) }
    var lineDraft by rememberSaveable(roundSeed) { mutableStateOf("") }
    var secondsLeft by rememberSaveable(roundSeed) { mutableIntStateOf(20) }
    var timerRunning by rememberSaveable(roundSeed) { mutableStateOf(false) }
    var rerollUsed by rememberSaveable(roundSeed) { mutableStateOf(false) }
    var phase by rememberSaveable(roundSeed) { mutableStateOf(NaqqaliPhase.TELLING) }
    val storyLines = remember(roundSeed) { mutableStateListOf<StoryLine>() }

    AccurateCountdownEffect(
        running = phase == NaqqaliPhase.TELLING && timerRunning && secondsLeft > 0,
        secondsLeft = secondsLeft,
        onSecondsChanged = { secondsLeft = it },
        onTickWarning = { sound.playTick() },
        onFinished = {
            sound.playKettleWhistle()
            phase = NaqqaliPhase.RATING
        },
        resetKey = Pair(phase, playerIdx),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "نقالیِ دیوانه",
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
                NaqqaliPhase.TELLING -> {
                    val p = players[playerIdx]
                    Text(
                        text = "نوبت نقال: ${p.avatar} ${p.name}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primary,
                    )
                    Text(
                        text = "نفر ${(playerIdx + 1).toFa()} از ${players.size.toFa()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ادامه‌ی داستان:", style = MaterialTheme.typography.labelLarge, color = palette.secondaryLight)
                            val lastLine = storyLines.lastOrNull()?.text ?: opening
                            Text(
                                text = lastLine,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    // 3 Random Iranian Words
                    Text("۳ کلمه‌ی اجباری:", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        words.forEach { w ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accent.copy(alpha = 0.22f),
                                border = BorderStroke(1.5.dp, accent),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = w,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!rerollUsed) {
                                sound.playTick()
                                rerollUsed = true
                                words = drawThreeWords()
                            }
                        },
                        enabled = !rerollUsed,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (rerollUsed) "تعویض انجام شد" else "۳ کلمه‌ی دیگر (۱ بار)")
                    }

                    TimerPill(secondsLeft = secondsLeft, urgentThreshold = 5)

                    OutlinedTextField(
                        value = lineDraft,
                        onValueChange = { lineDraft = it },
                        label = { Text("خلاصه‌ی جمله‌ی حماسی (اختیاری)") },
                        placeholder = { Text("برای ثبت در حماسه‌ی امشب بنویسید...") },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.45f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playTombak()
                                timerRunning = !timerRunning
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text(if (timerRunning) "مکث تایمر" else "شروع ۲۰ ثانیه")
                        }
                        Button(
                            onClick = {
                                sound.playApplause()
                                timerRunning = false
                                phase = NaqqaliPhase.RATING
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("naqqali_finish_turn_button"),
                        ) {
                            Text("تمام! امتیازدهی", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                NaqqaliPhase.RATING -> {
                    val p = players[playerIdx]
                    Text(
                        text = "جمع به اجرای حماسی ${p.avatar} ${p.name} چند ستاره می‌دهد؟",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (1..5).forEach { stars ->
                            Button(
                                onClick = {
                                    sound.playWin()
                                    onAddScore(p.id, stars)
                                    val savedText = lineDraft.trim().ifEmpty {
                                        "با ${words.joinToString(" و ")} حماسه‌ی عجیبی آفرید!"
                                    }
                                    storyLines.add(StoryLine(p.name, words, savedText, stars))
                                    lineDraft = ""
                                    if (playerIdx < players.lastIndex) {
                                        playerIdx++
                                        words = drawThreeWords()
                                        secondsLeft = 20
                                        timerRunning = false
                                        rerollUsed = false
                                        phase = NaqqaliPhase.TELLING
                                    } else {
                                        val topLine = storyLines.maxByOrNull { it.stars }
                                        onRecordMatch(
                                            "نقالیِ دیوانه",
                                            topLine?.author ?: p.name,
                                            "حماسه‌ی ${storyLines.size.toFa()} بخشی • برتر: ${topLine?.stars?.toFa() ?: stars.toFa()} ستاره",
                                        )
                                        phase = NaqqaliPhase.STORY_END
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.surfaceElevated,
                                    contentColor = palette.primaryLight,
                                ),
                                border = BorderStroke(1.5.dp, palette.primary),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.Star, contentDescription = "امتیاز ${stars.toFa()} ستاره", tint = palette.primary)
                                    Text(stars.toFa(), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                NaqqaliPhase.STORY_END -> {
                    val fullStory = buildString {
                        appendLine("📜 حماسه‌ی امشبِ پاتوق:")
                        appendLine()
                        appendLine(opening)
                        storyLines.forEach { s ->
                            appendLine("• (${s.author}): ${s.text}")
                        }
                    }.trim()

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "🔥 حماسه‌ی امشب",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = fullStory,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("حماسه‌ی امشب", fullStory))
                                Toast.makeText(context, "حماسه‌ی امشب کپی شد!", Toast.LENGTH_SHORT).show()
                                sound.playTick()
                            },
                            border = BorderStroke(1.5.dp, palette.secondaryLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("naqqali_copy_story_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("کپی متن حماسه", color = palette.secondaryLight)
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, fullStory)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری حماسه‌ی امشب"))
                                sound.playTick()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.secondary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("naqqali_share_story_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("اشتراک‌گذاری", fontWeight = FontWeight.Bold)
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
                        Text("حماسه‌ی تازه!", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
