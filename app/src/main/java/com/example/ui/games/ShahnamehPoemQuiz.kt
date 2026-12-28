package com.example.ui.games

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.DeckManager
import com.example.data.GameId
import com.example.data.GolestanBank
import com.example.data.Player
import com.example.data.ShahnamehPoemBank
import com.example.data.ShahnamehPoemCard
import com.example.ui.components.TimerPill
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.theme.PatooghColors

private enum class PoemQuizPhase {
    SETUP,
    READING,
    QUESTION,
    SUMMARY,
}

private enum class GanjoorBook(val title: String, val matchTitle: String, val emoji: String) {
    SHAHNAMEH("شاهنامه فردوسی", "مسابقه‌ی شعر شاهنامه", "📜"),
    GOLESTAN("گلستان سعدی", "مسابقه‌ی حکایت گلستان", "🌹"),
    MIXED("ترکیبی", "مسابقه‌ی ادبی گنجور", "✨"),
}

private enum class PoemReadStyle(val title: String, val subtitle: String, val emoji: String) {
    ALOUD("بلندخوانی جمعی", "یک نفر می‌خواند، همه گوش می‌دهند و رقابت می‌کنند", "📢"),
    SILENT("خواندن بی‌صدا", "هر دور نوبت یک نفر است؛ زمان کوتاه‌تر و سرعتی", "📖"),
}

/**
 * Shared Ganjoor reading & quiz mode supporting Shahnameh poem cards, Golestan prose anecdotes,
 * and a mixed deck alongside the existing Shahnameh memory-story game.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShahnamehPoemQuizContent(
    players: List<Player>,
    sound: SoundEngine,
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    onSwitchBackToModes: () -> Unit,
    savedSessionPayload: String? = null,
    onSaveSession: (String) -> Unit = {},
    onClearSession: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = PatooghColors.current
    val accent = GameId.SHAHNAMEH_TONIGHT.accentColor

    // Restored once from the on-device resumable slot (mode = POEM_QUIZ of
    // Shahnameh Tonight). Cards are re-found by their Ganjoor URL, which is
    // unique across both banks; corrupt payloads fail safe to SETUP.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            if (o.optString("mode") != "POEM_QUIZ") return@runCatching null
            val urlsArr = o.optJSONArray("cardUrls") ?: return@runCatching null
            val allCards = ShahnamehPoemBank.cards + GolestanBank.cards
            val cards = (0 until urlsArr.length()).mapNotNull { i ->
                allCards.firstOrNull { it.url == urlsArr.optString(i) }
            }
            if (cards.isEmpty() || cards.size != urlsArr.length()) return@runCatching null
            val savedPhase = runCatching { PoemQuizPhase.valueOf(o.optString("phase")) }.getOrNull()
            if (savedPhase != PoemQuizPhase.READING && savedPhase != PoemQuizPhase.QUESTION) {
                return@runCatching null
            }
            o to cards
        }.getOrNull()
    }

    var selectedBook by remember {
        mutableStateOf(runCatching { GanjoorBook.valueOf(restored?.first?.optString("selectedBook") ?: "") }.getOrDefault(GanjoorBook.SHAHNAMEH))
    }
    val shahnamehDeck = remember { DeckManager(ShahnamehPoemBank.cards) }
    val golestanDeck = remember { DeckManager(GolestanBank.cards) }
    val mixedDeck = remember { DeckManager(ShahnamehPoemBank.cards + GolestanBank.cards) }
    val activeCards = remember(selectedBook) {
        when (selectedBook) {
            GanjoorBook.SHAHNAMEH -> ShahnamehPoemBank.cards
            GanjoorBook.GOLESTAN -> GolestanBank.cards
            GanjoorBook.MIXED -> ShahnamehPoemBank.cards + GolestanBank.cards
        }
    }
    // Persisted seen state per deck, so poem cards do not repeat across
    // nights until the bank is exhausted. Cards are keyed by source + id,
    // which stays stable when card text is edited in a later release.
    // (Deck persistence package; the session-only decks above are superseded
    // by these persisted ones, and the resumable-session restore above is
    // kept intact.)
    val deckStore = remember { com.example.data.LocalStorage(context) }
    val persistedShahnamehDeck = remember {
        DeckManager(ShahnamehPoemBank.cards, deckId = "shahnameh_poem", store = deckStore,
            keyOf = { "${it.source}:${it.id}" })
    }
    val persistedGolestanDeck = remember {
        DeckManager(GolestanBank.cards, deckId = "golestan", store = deckStore,
            keyOf = { "${it.source}:${it.id}" })
    }
    val persistedMixedDeck = remember {
        DeckManager(ShahnamehPoemBank.cards + GolestanBank.cards, deckId = "ganjoor_mixed", store = deckStore,
            keyOf = { "${it.source}:${it.id}" })
    }
    val activeDeck = remember(selectedBook) {
        when (selectedBook) {
            GanjoorBook.SHAHNAMEH -> persistedShahnamehDeck
            GanjoorBook.GOLESTAN -> persistedGolestanDeck
            GanjoorBook.MIXED -> persistedMixedDeck
        }
    }
    val activeAttribution = remember(selectedBook) {
        when (selectedBook) {
            GanjoorBook.SHAHNAMEH -> ShahnamehPoemBank.ATTRIBUTION
            GanjoorBook.GOLESTAN -> GolestanBank.ATTRIBUTION
            GanjoorBook.MIXED -> "متن ابیات و حکایت‌ها: گنجور (ganjoor.net) — شاهنامه فردوسی و گلستان سعدی"
        }
    }

    var readStyle by remember { mutableStateOf(runCatching { PoemReadStyle.valueOf(restored?.first?.optString("readStyle") ?: "") }.getOrDefault(PoemReadStyle.ALOUD)) }
    var targetCardCount by remember { mutableIntStateOf((restored?.first?.optInt("targetCardCount", 5) ?: 5).coerceIn(1, 20)) }
    var phase by remember { mutableStateOf(runCatching { PoemQuizPhase.valueOf(restored?.first?.optString("phase") ?: "") }.getOrDefault(PoemQuizPhase.SETUP)) }

    var roundCards by remember { mutableStateOf<List<ShahnamehPoemCard>>(restored?.second ?: emptyList()) }
    var cardIdx by remember { mutableIntStateOf((restored?.first?.optInt("cardIdx", 0) ?: 0).coerceIn(0, (roundCards.size - 1).coerceAtLeast(0))) }
    var questionIdx by remember { mutableIntStateOf((restored?.first?.optInt("questionIdx", 0) ?: 0).coerceAtLeast(0)) }
    var readerIdx by remember { mutableIntStateOf((restored?.first?.optInt("readerIdx", 0) ?: 0).coerceAtLeast(0)) }

    var secondsLeft by remember { mutableIntStateOf((restored?.first?.optInt("secondsLeft", 90) ?: 90).coerceAtLeast(0)) }
    var timerRunning by remember { mutableStateOf(false) }

    var selectedOptionIdx by remember { mutableStateOf(restored?.first?.optInt("selectedOptionIdx", -1)?.takeIf { it >= 0 }) }
    var awardedThisQuestion by remember { mutableStateOf(restored?.first?.optBoolean("awardedThisQuestion", false) ?: false) }
    var winnerPickId by remember { mutableStateOf(restored?.first?.optString("winnerPickId")?.takeIf { id -> players.any { it.id == id } }) }
    var totalCorrect by remember { mutableIntStateOf((restored?.first?.optInt("totalCorrect", 0) ?: 0).coerceAtLeast(0)) }
    var totalAnswered by remember { mutableIntStateOf((restored?.first?.optInt("totalAnswered", 0) ?: 0).coerceAtLeast(0)) }
    var scoresCommitted by remember { mutableStateOf(restored?.first?.optBoolean("scoresCommitted", false) ?: false) }
    val sessionScores = remember { mutableStateMapOf<String, Int>().apply { val o = restored?.first?.optJSONObject("sessionScores"); if (o != null) { val k = o.keys(); while (k.hasNext()) { val key = k.next(); put(key, o.optInt(key, 0)) } } } }

    val currentCard = roundCards.getOrNull(cardIdx)
    val currentQuestion = currentCard?.questions?.getOrNull(questionIdx)
    val currentReader = players.getOrNull(readerIdx % players.size.coerceAtLeast(1))


    // Persist the quiz round while reading/answering; SUMMARY is the finish
    // line and clears the slot. SETUP never replaces another saved round.
    LaunchedEffect(
        phase, selectedBook, readStyle, targetCardCount, roundCards, cardIdx,
        questionIdx, readerIdx, selectedOptionIdx, awardedThisQuestion,
        winnerPickId, totalCorrect, totalAnswered, scoresCommitted,
        sessionScores.toMap(),
    ) {
        when {
            phase == PoemQuizPhase.SUMMARY -> onClearSession()
            (phase == PoemQuizPhase.READING || phase == PoemQuizPhase.QUESTION) &&
                roundCards.isNotEmpty() -> {
                val scoresObj = JSONObject()
                sessionScores.forEach { (k, v) -> scoresObj.put(k, v) }
                onSaveSession(
                    JSONObject()
                        .put("mode", "POEM_QUIZ")
                        .put("selectedBook", selectedBook.name)
                        .put("readStyle", readStyle.name)
                        .put("targetCardCount", targetCardCount)
                        .put("phase", phase.name)
                        .put("cardUrls", JSONArray(roundCards.map { it.url }))
                        .put("cardIdx", cardIdx)
                        .put("questionIdx", questionIdx)
                        .put("readerIdx", readerIdx)
                        .put("secondsLeft", secondsLeft)
                        .put("selectedOptionIdx", selectedOptionIdx ?: -1)
                        .put("awardedThisQuestion", awardedThisQuestion)
                        .put("winnerPickId", winnerPickId ?: "")
                        .put("totalCorrect", totalCorrect)
                        .put("totalAnswered", totalAnswered)
                        .put("scoresCommitted", scoresCommitted)
                        .put("sessionScores", scoresObj)
                        .toString()
                )
            }
        }
    }

    fun startNewSession() {
        val picked = activeDeck.drawMultiple(targetCardCount.coerceIn(1, activeCards.size))
        roundCards = picked
        cardIdx = 0
        questionIdx = 0
        selectedOptionIdx = null
        awardedThisQuestion = false
        winnerPickId = null
        totalCorrect = 0
        totalAnswered = 0
        scoresCommitted = false
        sessionScores.clear()
        val first = picked.firstOrNull()
        secondsLeft = if (readStyle == PoemReadStyle.ALOUD) first?.aloudSeconds ?: 90 else first?.silentSeconds ?: 75
        timerRunning = true
        phase = PoemQuizPhase.READING
        sound.playTombak()
    }

    fun advanceAfterQuestion() {
        val card = currentCard ?: return
        // Record awarded points once if a player was chosen
        if (!awardedThisQuestion && selectedOptionIdx == currentQuestion?.correctIndex && winnerPickId != null) {
            sessionScores[winnerPickId!!] = (sessionScores[winnerPickId!!] ?: 0) + 3
            awardedThisQuestion = true
        }
        selectedOptionIdx = null
        awardedThisQuestion = false
        winnerPickId = null

        if (questionIdx + 1 < card.questions.size) {
            questionIdx++
        } else if (cardIdx + 1 < roundCards.size) {
            cardIdx++
            questionIdx = 0
            readerIdx = (readerIdx + 1) % players.size.coerceAtLeast(1)
            val nextCard = roundCards[cardIdx]
            secondsLeft = if (readStyle == PoemReadStyle.ALOUD) nextCard.aloudSeconds else nextCard.silentSeconds
            timerRunning = true
            phase = PoemQuizPhase.READING
        } else {
            timerRunning = false
            if (!scoresCommitted && sessionScores.isNotEmpty()) {
                onAddScores(sessionScores.toMap())
                val champ = players.maxByOrNull { sessionScores[it.id] ?: 0 }
                onRecordMatch(
                    selectedBook.matchTitle,
                    champ?.name ?: "جمع امشب",
                    "${roundCards.size.toFa()} کارت • ${totalCorrect.toFa()} از ${totalAnswered.toFa()} پاسخ درست",
                )
                scoresCommitted = true
            }
            sound.playApplause()
            phase = PoemQuizPhase.SUMMARY
        }
    }

    AccurateCountdownEffect(
        running = timerRunning && phase == PoemQuizPhase.READING,
        secondsLeft = secondsLeft,
        onSecondsChanged = { next ->
            secondsLeft = next
            if (next in 1..5) sound.playTick()
        },
        onFinished = {
            timerRunning = false
            sound.playKettleWhistle()
        },
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (phase) {
            PoemQuizPhase.SETUP -> {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.8.dp, accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = 0.2f), palette.surfaceElevated)
                                )
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(selectedBook.emoji, fontSize = 46.sp)
                        Text(
                            text = selectedBook.matchTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${activeCards.size.toFa()} کارت اصیل از گنجور با سؤال‌های طنز چهارگزینه‌ای!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Book Picker (Shahnameh / Golestan / Mixed)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "انتخاب کتاب از گنجور:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryLight,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GanjoorBook.entries.forEach { book ->
                            val active = book == selectedBook
                            val count = when (book) {
                                GanjoorBook.SHAHNAMEH -> ShahnamehPoemBank.cards.size
                                GanjoorBook.GOLESTAN -> GolestanBank.cards.size
                                GanjoorBook.MIXED -> ShahnamehPoemBank.cards.size + GolestanBank.cards.size
                            }
                            Surface(
                                onClick = { selectedBook = book; sound.playTick() },
                                shape = RoundedCornerShape(16.dp),
                                color = if (active) accent.copy(alpha = 0.22f) else palette.surface,
                                border = BorderStroke(
                                    if (active) 2.dp else 1.dp,
                                    if (active) accent else palette.borderAccent.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ganjoor_book_${book.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = "${book.emoji} ${book.title} (${count.toFa()})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) palette.primaryLight else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Reading Style Picker
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "شیوه‌ی خواندن شعر:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryLight,
                    )
                    PoemReadStyle.entries.forEach { style ->
                        val active = style == readStyle
                        Surface(
                            onClick = { readStyle = style; sound.playTick() },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) accent.copy(alpha = 0.2f) else palette.surface,
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) accent else palette.borderAccent.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("poem_style_${style.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(style.emoji, fontSize = 26.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) palette.primaryLight else palette.textPrimary,
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Cards count picker
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "تعداد کارت این دور:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryLight,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(3, 5, 10).forEach { count ->
                            val active = count == targetCardCount
                            Surface(
                                onClick = { targetCardCount = count; sound.playTick() },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) palette.primary else palette.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) palette.primaryLight else palette.borderAccent.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("poem_count_$count"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${count.toFa()} کارت",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) palette.backgroundDeep else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { startNewSession() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("poem_quiz_start_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("شروع مسابقه‌ی ${selectedBook.title.substringBefore(" ")}!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }

                Text(
                    text = activeAttribution,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            PoemQuizPhase.READING -> {
                val card = currentCard ?: return@Column
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = accent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "کارت ${(cardIdx + 1).toFa()} از ${roundCards.size.toFa()}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    TimerPill(secondsLeft = secondsLeft, urgentThreshold = 10)
                }

                if (currentReader != null) {
                    Text(
                        text = if (readStyle == PoemReadStyle.ALOUD) {
                            "🎤 نوبت بلندخوانی: ${currentReader.avatar} ${currentReader.name}"
                        } else {
                            "📖 نوبت خواندن بی‌صدا: ${currentReader.avatar} ${currentReader.name}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.secondaryLight,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryLight,
                        )
                        Text(
                            text = card.source.substringAfter(" » "),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )

                        if (card.note.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.secondary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, palette.secondaryLight.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "ℹ️ ${card.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryLight,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        if (card.prose.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                card.prose.forEach { para ->
                                    Text(
                                        text = para,
                                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        if (card.prose.isNotEmpty() && card.couplets.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                        }
                        card.couplets.forEachIndexed { idx, couplet ->
                            if (idx in card.gapBefore) {
                                Text(
                                    text = "…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = couplet.first,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = couplet.second,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                    color = palette.textPrimary.copy(alpha = 0.92f),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(card.url))
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(context, "مرورگر برای باز کردن لینک پیدا نشد.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ganjoor_open_url_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("مطالعه‌ی اصل در گنجور (در صورت اتصال)", style = MaterialTheme.typography.labelMedium, color = palette.secondaryLight)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { timerRunning = !timerRunning; sound.playTick() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(54.dp),
                    ) {
                        Icon(if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (timerRunning) "مکث" else "ادامه")
                    }
                    Button(
                        onClick = {
                            timerRunning = false
                            selectedOptionIdx = null
                            awardedThisQuestion = false
                            winnerPickId = if (readStyle == PoemReadStyle.SILENT) currentReader?.id else null
                            phase = PoemQuizPhase.QUESTION
                            sound.playTombak()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(54.dp)
                            .testTag("poem_ready_question_button"),
                    ) {
                        Text("خواندیم — برو به سؤال!", fontWeight = FontWeight.Bold)
                    }
                }
            }

            PoemQuizPhase.QUESTION -> {
                val card = currentCard ?: return@Column
                val question = currentQuestion ?: return@Column
                val isAnswered = selectedOptionIdx != null
                val isCorrect = selectedOptionIdx == question.correctIndex

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                    if (card.questions.size > 1) {
                        Text(
                            text = "سؤال ${(questionIdx + 1).toFa()} از ${card.questions.size.toFa()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryLight,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.8.dp, accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = question.text,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, lineHeight = 30.sp),
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    question.options.forEachIndexed { idx, optText ->
                        val isPicked = selectedOptionIdx == idx
                        val isRightOpt = idx == question.correctIndex
                        val bgColor = when {
                            isAnswered && isRightOpt -> palette.success.copy(alpha = 0.24f)
                            isAnswered && isPicked && !isRightOpt -> palette.danger.copy(alpha = 0.24f)
                            else -> palette.surface
                        }
                        val borderColor = when {
                            isAnswered && isRightOpt -> palette.success
                            isAnswered && isPicked && !isRightOpt -> palette.dangerLight
                            else -> palette.borderAccent.copy(alpha = 0.45f)
                        }
                        Surface(
                            onClick = {
                                if (!isAnswered) {
                                    selectedOptionIdx = idx
                                    totalAnswered++
                                    if (idx == question.correctIndex) {
                                        totalCorrect++
                                        sound.playWin()
                                    } else {
                                        sound.playBuzz()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = bgColor,
                            border = BorderStroke(if (isAnswered && (isRightOpt || isPicked)) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("poem_option_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${(idx + 1).toFa()}.",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAnswered && isRightOpt) palette.success else accent,
                                )
                                Text(
                                    text = optText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isAnswered && isRightOpt) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "پاسخ درست", tint = palette.success)
                                }
                            }
                        }
                    }
                }

                if (isAnswered) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (isCorrect) palette.success else palette.dangerLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isCorrect) "آفرین! پاسخ کاملاً درسته! (+۳ امتیاز)" else "این یکی نشد؛ پاسخ درست با سبز مشخص شد!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCorrect) palette.success else palette.dangerLight,
                                textAlign = TextAlign.Center,
                            )
                            if (isCorrect) {
                                Text(
                                    text = "امتیاز این سؤال برای کی ثبت بشه؟",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    players.forEach { p ->
                                        val picked = winnerPickId == p.id
                                        Surface(
                                            onClick = { winnerPickId = p.id; sound.playTick() },
                                            shape = RoundedCornerShape(50.dp),
                                            color = if (picked) palette.success.copy(alpha = 0.25f) else palette.surface,
                                            border = BorderStroke(1.dp, if (picked) palette.success else palette.borderAccent.copy(alpha = 0.4f)),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                Text("${p.avatar} ${p.name}", color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { advanceAfterQuestion() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("poem_next_button"),
                    ) {
                        Text(
                            text = when {
                                questionIdx + 1 < card.questions.size -> "سؤال دوم همین کارت"
                                cardIdx + 1 < roundCards.size -> "کارت بعدی"
                                else -> "دیدن نتیجه‌ی مسابقه"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            PoemQuizPhase.SUMMARY -> {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("🏆", fontSize = 56.sp)
                        Text(
                            text = "پایان ${selectedBook.matchTitle}!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${totalCorrect.toFa()} پاسخ درست از ${totalAnswered.toFa()} سؤال (${roundCards.size.toFa()} کارت)",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.secondaryLight,
                        )
                    }
                }

                val ranked = players.sortedByDescending { sessionScores[it.id] ?: 0 }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ranked.forEachIndexed { idx, p ->
                        val sc = sessionScores[p.id] ?: 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, if (idx == 0 && sc > 0) accent else palette.borderAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${p.avatar} ${p.name}", color = palette.textPrimary, fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal)
                                Text("${sc.toFa()} امتیاز", color = accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Button(
                    onClick = { startNewSession() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.backgroundDeep),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("دست جدید با کارت‌های تازه!", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSwitchBackToModes,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("بازگشت به حالت خاطره‌گویی")
                }

                Text(
                    text = activeAttribution,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
