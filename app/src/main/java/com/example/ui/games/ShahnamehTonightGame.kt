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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.NarrationStyle
import com.example.data.Player
import com.example.data.GolestanBank
import com.example.data.ShahnamehBank
import com.example.data.ShahnamehChapter
import com.example.data.ShahnamehPoemBank
import com.example.data.ShahnamehTone
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import org.json.JSONArray
import org.json.JSONObject

private enum class ShahnamehGameMode {
    MEMORY_STORY,
    POEM_QUIZ,
}

private enum class ShahnamehPhase {
    COLLECT_HANDOFF,
    COLLECT_WRITE,
    CHAPTER_GUESS,
    CHAPTER_REVEAL,
    SCROLL_END,
}

private data class MemoryEntry(
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val prompt: String,
    val answer: String,
)

private const val QUESTIONS_PER_PLAYER = 2

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShahnamehTonightGame(
    players: List<Player>,
    extraPrompts: List<String> = emptyList(),
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    savedSessionPayload: String? = null,
    onSaveSession: (String) -> Unit = {},
    onClearSession: () -> Unit = {},
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = PatooghColors.current
    val accent = GameId.SHAHNAMEH_TONIGHT.accentColor

    // Secret answers are stored ONLY in the on-device, cloud-backup-excluded
    // resumable slot so an interrupted night can continue; they are cleared
    // when the scroll finishes, on confirmed exit, or via the wipe button.
    // Corrupt payloads fail safe to a fresh night. The answer draft is
    // never persisted.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            if (o.optString("mode") == ShahnamehGameMode.POEM_QUIZ.name) return@runCatching o
            fun parseEntries(key: String): List<MemoryEntry> {
                val arr = o.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    val e = arr.optJSONObject(i) ?: return@mapNotNull null
                    val answer = e.optString("answer").trim()
                    if (answer.isEmpty()) null else MemoryEntry(
                        authorId = e.optString("authorId"),
                        authorName = e.optString("authorName"),
                        authorAvatar = e.optString("authorAvatar"),
                        prompt = e.optString("prompt"),
                        answer = answer,
                    )
                }
            }
            if (parseEntries("entries").isEmpty()) return@runCatching null
            if (o.optString("phase") == ShahnamehPhase.SCROLL_END.name) return@runCatching null
            val savedPhase = o.optString("phase")
            if ((savedPhase == ShahnamehPhase.CHAPTER_GUESS.name ||
                    savedPhase == ShahnamehPhase.CHAPTER_REVEAL.name) &&
                parseEntries("shuffledChapters").isEmpty()
            ) return@runCatching null
            o
        }.getOrNull()
    }
    val restoredIsPoemQuiz = restored?.optString("mode") == ShahnamehGameMode.POEM_QUIZ.name
    fun restoredEntries(key: String): List<MemoryEntry> {
        val arr = restored?.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val e = arr.optJSONObject(i) ?: return@mapNotNull null
            val answer = e.optString("answer").trim()
            if (answer.isEmpty()) null else MemoryEntry(
                authorId = e.optString("authorId"),
                authorName = e.optString("authorName"),
                authorAvatar = e.optString("authorAvatar"),
                prompt = e.optString("prompt"),
                answer = answer,
            )
        }
    }

    var gameMode by remember {
        mutableStateOf(if (restoredIsPoemQuiz) ShahnamehGameMode.POEM_QUIZ else ShahnamehGameMode.MEMORY_STORY)
    }
    var selectedChapter by remember {
        mutableStateOf(runCatching { ShahnamehChapter.valueOf(restored?.optString("selectedChapter") ?: "") }.getOrDefault(ShahnamehChapter.ALL))
    }
    var selectedTone by remember {
        mutableStateOf(runCatching { ShahnamehTone.valueOf(restored?.optString("selectedTone") ?: "") }.getOrDefault(ShahnamehTone.ALL))
    }
    var selectedStyle by remember {
        mutableStateOf(runCatching { NarrationStyle.valueOf(restored?.optString("selectedStyle") ?: "") }.getOrDefault(NarrationStyle.PLAIN))
    }
    val allPrompts = remember(extraPrompts, selectedChapter, selectedTone) {
        (ShahnamehBank.promptsFor(selectedChapter, selectedTone) + extraPrompts).distinct()
    }
    val promptDeck = remember(allPrompts) { mutableStateListOf<String>().apply { addAll(allPrompts.shuffled()) } }
    val entries = remember { mutableStateListOf<MemoryEntry>().apply { if (!restoredIsPoemQuiz) addAll(restoredEntries("entries")) } }
    val sessionScores = remember { mutableStateMapOf<String, Int>().apply { val o = restored?.optJSONObject("sessionScores"); if (!restoredIsPoemQuiz && o != null) { val k = o.keys(); while (k.hasNext()) { val key = k.next(); put(key, o.optInt(key, 0)) } } } }
    val liveTitles = remember { mutableStateMapOf<String, String>().apply { val o = restored?.optJSONObject("liveTitles"); if (!restoredIsPoemQuiz && o != null) { val k = o.keys(); while (k.hasNext()) { val key = k.next(); put(key, o.optString(key)) } } } }
    val fooledEntries = remember { mutableStateListOf<MemoryEntry>().apply { if (!restoredIsPoemQuiz) addAll(restoredEntries("fooledEntries")) } }
    var funniestEntry by remember { mutableStateOf(if (restoredIsPoemQuiz) null else restoredEntries("funniestEntry").firstOrNull()) }

    var phase by remember {
        mutableStateOf(
            if (restoredIsPoemQuiz) ShahnamehPhase.COLLECT_HANDOFF
            else when (runCatching { ShahnamehPhase.valueOf(restored?.optString("phase") ?: "") }.getOrNull()) {
                // Never resume onto the write screen: safe handoff first.
                ShahnamehPhase.CHAPTER_GUESS -> ShahnamehPhase.CHAPTER_GUESS
                ShahnamehPhase.CHAPTER_REVEAL -> ShahnamehPhase.CHAPTER_REVEAL
                else -> ShahnamehPhase.COLLECT_HANDOFF
            }
        )
    }
    var collectPlayerIdx by remember { mutableIntStateOf(if (restoredIsPoemQuiz) 0 else (restored?.optInt("collectPlayerIdx", 0) ?: 0).coerceIn(0, (players.size - 1).coerceAtLeast(0))) }
    var questionStep by remember { mutableIntStateOf(if (restoredIsPoemQuiz) 0 else (restored?.optInt("questionStep", 0) ?: 0).coerceIn(0, QUESTIONS_PER_PLAYER - 1)) } // 0..1 per player
    var currentPrompt by remember { mutableStateOf(if (!restoredIsPoemQuiz) restored?.optString("currentPrompt")?.takeIf { it.isNotBlank() } ?: (promptDeck.firstOrNull() ?: allPrompts.first()) else (promptDeck.firstOrNull() ?: allPrompts.first())) }
    var answerDraft by remember { mutableStateOf("") }
    var infoNotice by remember { mutableStateOf("") }

    var shuffledChapters by remember { mutableStateOf(if (restoredIsPoemQuiz) emptyList() else restoredEntries("shuffledChapters")) }
    var chapterIdx by remember { mutableIntStateOf(if (restoredIsPoemQuiz) 0 else (restored?.optInt("chapterIdx", 0) ?: 0).coerceIn(0, (shuffledChapters.size - 1).coerceAtLeast(0))) }
    var guessedAuthorId by remember { mutableStateOf(if (restoredIsPoemQuiz) null else restored?.optString("guessedAuthorId")?.takeIf { id -> players.any { it.id == id } }) }
    var wasCorrectGuess by remember { mutableStateOf(!restoredIsPoemQuiz && (restored?.optBoolean("wasCorrectGuess", false) ?: false)) }
    var detectivePickedId by remember { mutableStateOf(if (restoredIsPoemQuiz) null else restored?.optString("detectivePickedId")?.takeIf { id -> players.any { it.id == id } }) }
    var scoresCommitted by remember { mutableStateOf(!restoredIsPoemQuiz && (restored?.optBoolean("scoresCommitted", false) ?: false)) }

    fun drawNextPrompt(): String {
        if (promptDeck.isEmpty()) promptDeck.addAll(allPrompts.shuffled())
        return promptDeck.removeAt(0)
    }

    fun startChaptersOrStay() {
        if (entries.isEmpty()) {
            infoNotice = "حداقل یک نفر باید به یک سؤال جواب بدهد تا فصل‌های شاهنامه شروع شوند!"
            sound.playBuzz()
            return
        }
        infoNotice = ""
        shuffledChapters = entries.shuffled()
        chapterIdx = 0
        guessedAuthorId = null
        detectivePickedId = null
        phase = ShahnamehPhase.CHAPTER_GUESS
        sound.playWin()
    }

    fun advanceAfterQuestion() {
        answerDraft = ""
        if (questionStep + 1 < QUESTIONS_PER_PLAYER) {
            questionStep++
            currentPrompt = drawNextPrompt()
        } else if (collectPlayerIdx < players.lastIndex) {
            collectPlayerIdx++
            questionStep = 0
            currentPrompt = drawNextPrompt()
            phase = ShahnamehPhase.COLLECT_HANDOFF
        } else {
            startChaptersOrStay()
        }
    }

    fun wipeAndRestart() {
        onClearSession()
        entries.clear()
        sessionScores.clear()
        liveTitles.clear()
        fooledEntries.clear()
        funniestEntry = null
        shuffledChapters = emptyList()
        chapterIdx = 0
        collectPlayerIdx = 0
        questionStep = 0
        answerDraft = ""
        infoNotice = ""
        guessedAuthorId = null
        detectivePickedId = null
        scoresCommitted = false
        promptDeck.clear()
        promptDeck.addAll(allPrompts.shuffled())
        currentPrompt = drawNextPrompt()
        phase = ShahnamehPhase.COLLECT_HANDOFF
        Toast.makeText(context, "همه‌ی خاطره‌ها پاک شدند!", Toast.LENGTH_SHORT).show()
        sound.playTick()
    }


    // Persist the memory-story round once at least one secret answer exists;
    // the finished scroll clears the slot (answers do not linger).
    LaunchedEffect(
        gameMode, phase, entries.toList(), sessionScores.toMap(), liveTitles.toMap(),
        fooledEntries.toList(), funniestEntry, collectPlayerIdx, questionStep,
        currentPrompt, shuffledChapters, chapterIdx, guessedAuthorId,
        wasCorrectGuess, detectivePickedId, scoresCommitted,
        selectedChapter, selectedTone, selectedStyle,
    ) {
        if (gameMode != ShahnamehGameMode.MEMORY_STORY) return@LaunchedEffect
        when {
            phase == ShahnamehPhase.SCROLL_END -> onClearSession()
            entries.isNotEmpty() -> {
                fun entriesJson(list: List<MemoryEntry>): JSONArray {
                    val arr = JSONArray()
                    list.forEach { e ->
                        arr.put(
                            JSONObject()
                                .put("authorId", e.authorId)
                                .put("authorName", e.authorName)
                                .put("authorAvatar", e.authorAvatar)
                                .put("prompt", e.prompt)
                                .put("answer", e.answer)
                        )
                    }
                    return arr
                }
                val scoresObj = JSONObject()
                sessionScores.forEach { (k, v) -> scoresObj.put(k, v) }
                val titlesObj = JSONObject()
                liveTitles.forEach { (k, v) -> titlesObj.put(k, v) }
                onSaveSession(
                    JSONObject()
                        .put("mode", ShahnamehGameMode.MEMORY_STORY.name)
                        .put("selectedChapter", selectedChapter.name)
                        .put("selectedTone", selectedTone.name)
                        .put("selectedStyle", selectedStyle.name)
                        .put("entries", entriesJson(entries.toList()))
                        .put("sessionScores", scoresObj)
                        .put("liveTitles", titlesObj)
                        .put("fooledEntries", entriesJson(fooledEntries.toList()))
                        .put("funniestEntry", entriesJson(listOfNotNull(funniestEntry)))
                        .put("phase", phase.name)
                        .put("collectPlayerIdx", collectPlayerIdx)
                        .put("questionStep", questionStep)
                        .put("currentPrompt", currentPrompt)
                        .put("shuffledChapters", entriesJson(shuffledChapters))
                        .put("chapterIdx", chapterIdx)
                        .put("guessedAuthorId", guessedAuthorId ?: "")
                        .put("wasCorrectGuess", wasCorrectGuess)
                        .put("detectivePickedId", detectivePickedId ?: "")
                        .put("scoresCommitted", scoresCommitted)
                        .toString()
                )
            }
        }
    }

    fun buildScrollText(): String {
        val champion = players.maxByOrNull { sessionScores[it.id] ?: 0 }
        val highlight = fooledEntries.lastOrNull() ?: funniestEntry ?: shuffledChapters.firstOrNull()
        return buildString {
            appendLine("📜 طومار شاهنامه‌ی امشب")
            appendLine("━━━━━━━━━━━━━━")
            if (champion != null) {
                appendLine("👑 قهرمان امشب: ${champion.avatar} ${champion.name} (${(sessionScores[champion.id] ?: 0).toFa()} امتیاز)")
            }
            if (highlight != null) {
                appendLine()
                appendLine("🔥 رسواترین لحظه‌ی شب:")
                appendLine("«${highlight.answer}» — کارِ ${highlight.authorName}!")
            }
            appendLine()
            appendLine("🏷️ لقب‌های امشب:")
            players.forEachIndexed { i, p ->
                val title = liveTitles[p.id] ?: ShahnamehBank.titleTemplates[i % ShahnamehBank.titleTemplates.size].let { "${it.first} ${it.second}" }
                appendLine("• ${p.avatar} ${p.name}: $title (${(sessionScores[p.id] ?: 0).toFa()})")
            }
            appendLine()
            appendLine("ساخته‌شده در پاتوق • بدون اینترنت و کاملاً محرمانه")
        }.trim()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "شاهنامه‌ی امشب ۲",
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
            // Mode switcher: keep «خاطره‌گویی» and add «مسابقه‌ی شعر گنجور» as a separate mode alongside it
            if (phase == ShahnamehPhase.COLLECT_HANDOFF && entries.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isMemory = gameMode == ShahnamehGameMode.MEMORY_STORY
                    Surface(
                        onClick = { gameMode = ShahnamehGameMode.MEMORY_STORY; sound.playTick() },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMemory) accent else palette.surface,
                        border = BorderStroke(1.2.dp, if (isMemory) palette.primaryLight else palette.borderAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("shahnameh_mode_memory"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = "📜 خاطره‌گویی جمع",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isMemory) palette.backgroundDeep else palette.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                    Surface(
                        onClick = { gameMode = ShahnamehGameMode.POEM_QUIZ; sound.playTick() },
                        shape = RoundedCornerShape(16.dp),
                        color = if (!isMemory) accent else palette.surface,
                        border = BorderStroke(1.2.dp, if (!isMemory) palette.primaryLight else palette.borderAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("shahnameh_mode_poem_quiz"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = "📚 مسابقه‌ی گنجور (${(ShahnamehPoemBank.cards.size + GolestanBank.cards.size).toFa()})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (!isMemory) palette.backgroundDeep else palette.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (gameMode == ShahnamehGameMode.POEM_QUIZ) {
                ShahnamehPoemQuizContent(
                    players = players,
                    sound = sound,
                    onAddScores = onAddScores,
                    onRecordMatch = onRecordMatch,
                    onSwitchBackToModes = { gameMode = ShahnamehGameMode.MEMORY_STORY },
                    savedSessionPayload = if (restoredIsPoemQuiz) savedSessionPayload else null,
                    onSaveSession = onSaveSession,
                    onClearSession = onClearSession,
                )
            } else {
            // Privacy lock pill
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = palette.secondary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.secondaryLight.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.secondaryLight,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "فقط روی همین گوشی • آفلاین؛ برای ادامهٔ دور ذخیره و با پایان دور پاک می‌شود",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryLight,
                    )
                }
            }

            when (phase) {
                ShahnamehPhase.COLLECT_HANDOFF -> {
                    val p = players.getOrNull(collectPlayerIdx) ?: return@Column
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, accent),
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
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("📜", fontSize = 52.sp)
                            Text(
                                text = "گوشی را بده به:",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary,
                            )
                            Text(
                                text = "${p.avatar} ${p.name}",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "نفر ${(collectPlayerIdx + 1).toFa()} از ${players.size.toFa()} • خاطره ثبت‌شده: ${entries.size.toFa()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                            )
                            Text(
                                text = "بقیه نگاه نکنن! ۲ سؤال کوتاه می‌آید و اگر دوست نداشتی هرکدام را می‌تونی رد کنی.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (collectPlayerIdx == 0 && entries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "فصل موضوعی امشب:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryLight,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ShahnamehBank.chapters.forEach { ch ->
                                        val selected = selectedChapter == ch
                                        Surface(
                                            onClick = {
                                                sound.playTick()
                                                selectedChapter = ch
                                            },
                                            shape = RoundedCornerShape(50.dp),
                                            color = if (selected) accent else palette.surfaceElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) accent else palette.borderAccent.copy(alpha = 0.35f),
                                            ),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${ch.emoji} ${ch.label}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    ),
                                                    color = if (selected) palette.backgroundDeep else palette.textPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "لحن سؤال‌ها:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLight,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ShahnamehBank.tones.forEach { t ->
                                        val selected = selectedTone == t
                                        Surface(
                                            onClick = {
                                                sound.playTick()
                                                selectedTone = t
                                            },
                                            shape = RoundedCornerShape(50.dp),
                                            color = if (selected) palette.secondary else palette.surfaceElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.35f),
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("shahnameh_tone_${t.name.lowercase()}"),
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${t.emoji} ${t.label}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    ),
                                                    color = if (selected) palette.backgroundDeep else palette.textPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (infoNotice.isNotEmpty()) {
                        Text(
                            text = infoNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerLight,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            infoNotice = ""
                            questionStep = 0
                            currentPrompt = drawNextPrompt()
                            answerDraft = ""
                            phase = ShahnamehPhase.COLLECT_WRITE
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("shahnameh_ready_write_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("من ${p.name} هستم، آماده‌ام!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    if (entries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { startChaptersOrStay() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("shahnameh_start_early_button"),
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = palette.primaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("همین الان فصل‌ها را شروع کن (${entries.size.toFa()} خاطره)", color = palette.primaryLight)
                        }
                    }
                }

                ShahnamehPhase.COLLECT_WRITE -> {
                    val p = players.getOrNull(collectPlayerIdx) ?: return@Column
                    Text(
                        text = "${p.avatar} ${p.name} • سؤال ${(questionStep + 1).toFa()} از ${QUESTIONS_PER_PLAYER.toFa()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                    )

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = currentPrompt,
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            OutlinedButton(
                                onClick = {
                                    sound.playTick()
                                    currentPrompt = drawNextPrompt()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("سؤال دیگر")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = answerDraft,
                        onValueChange = { if (it.length <= 160) answerDraft = it },
                        label = { Text("جواب کوتاه و مخفی (حداکثر ۱۶۰ حرف)") },
                        placeholder = { Text("مثلاً: یک بار با چای، برنج دم کردم...") },
                        minLines = 3,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.55f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shahnameh_answer_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playTick()
                                advanceAfterQuestion()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("shahnameh_skip_button"),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("رد کردن سؤال")
                        }
                        Button(
                            onClick = {
                                val cleaned = answerDraft.trim()
                                if (cleaned.isNotEmpty()) {
                                    entries.add(
                                        MemoryEntry(
                                            authorId = p.id,
                                            authorName = p.name,
                                            authorAvatar = p.avatar,
                                            prompt = currentPrompt,
                                            answer = cleaned,
                                        )
                                    )
                                    liveTitles[p.id] = "🎭 خاطره‌سازِ درجه‌یک"
                                    sound.playTombak()
                                    advanceAfterQuestion()
                                }
                            },
                            enabled = answerDraft.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(54.dp)
                                .testTag("shahnameh_save_answer_button"),
                        ) {
                            Text("ثبت مخفیانه", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ShahnamehPhase.CHAPTER_GUESS -> {
                    val chapter = shuffledChapters.getOrNull(chapterIdx) ?: return@Column
                    val opener = ShahnamehBank.chapterOpeners[chapterIdx % ShahnamehBank.chapterOpeners.size]

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = accent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, accent),
                    ) {
                        Text(
                            text = "فصل ${(chapterIdx + 1).toFa()} از ${shuffledChapters.size.toFa()} • این خاطره مال کیست؟",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }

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
                            Text(
                                text = opener,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "سؤال: ${chapter.prompt}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.backgroundDeep.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = ShahnamehBank.narrateOffline(chapter.answer, selectedStyle),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
                            Text(
                                text = "سبک روایت (کاملاً آفلاین و محرمانه):",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondaryLight,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ShahnamehBank.narrationStyles.forEach { st ->
                                    val active = selectedStyle == st
                                    Surface(
                                        onClick = {
                                            sound.playTick()
                                            selectedStyle = st
                                        },
                                        shape = RoundedCornerShape(50.dp),
                                        color = if (active) palette.secondary.copy(alpha = 0.28f) else palette.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.3f),
                                        ),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${st.emoji} ${st.label}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = if (active) palette.secondaryLight else palette.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "جمع تصمیم بگیرد: این خاطره مال کیه؟",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryLight,
                    )

                    players.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { p ->
                                val selected = guessedAuthorId == p.id
                                Surface(
                                    onClick = {
                                        sound.playTick()
                                        guessedAuthorId = p.id
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) accent.copy(alpha = 0.25f) else palette.surface,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) accent else palette.borderAccent.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Text(p.avatar, fontSize = 22.sp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(p.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    Button(
                        onClick = {
                            val guess = guessedAuthorId ?: return@Button
                            wasCorrectGuess = (guess == chapter.authorId)
                            detectivePickedId = null
                            if (!wasCorrectGuess) {
                                sound.playWin()
                                sessionScores[chapter.authorId] = (sessionScores[chapter.authorId] ?: 0) + 4
                                liveTitles[chapter.authorId] = "🕵️ راویِ مرموز"
                                fooledEntries.add(chapter)
                            } else {
                                sound.playApplause()
                                funniestEntry = funniestEntry ?: chapter
                            }
                            phase = ShahnamehPhase.CHAPTER_REVEAL
                        },
                        enabled = guessedAuthorId != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("shahnameh_reveal_button"),
                    ) {
                        Text("پرده کنار برود! 🎭", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                ShahnamehPhase.CHAPTER_REVEAL -> {
                    val chapter = shuffledChapters.getOrNull(chapterIdx) ?: return@Column
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, if (wasCorrectGuess) palette.success else palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (wasCorrectGuess) "🎉" else "😈", fontSize = 52.sp)
                            Text(
                                text = if (wasCorrectGuess) "درست حدس زدید!" else "همه رو گول زد!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (wasCorrectGuess) palette.success else palette.primaryLight,
                            )
                            Text(
                                text = "صاحب خاطره: ${chapter.authorAvatar} ${chapter.authorName}",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "«${chapter.answer}»",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                            if (!wasCorrectGuess) {
                                Text(
                                    text = "+۴ امتیاز برای ${chapter.authorName} • لقب جدید: 🕵️ راویِ مرموز",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    if (wasCorrectGuess && detectivePickedId == null) {
                        Text(
                            text = "اولین نفری که درست حدس زد کی بود؟ (+۵ امتیاز):",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        val detectives = players.filter { it.id != chapter.authorId }
                        detectives.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { d ->
                                    OutlinedButton(
                                        onClick = {
                                            detectivePickedId = d.id
                                            sessionScores[d.id] = (sessionScores[d.id] ?: 0) + 5
                                            liveTitles[d.id] = "🔍 کارآگاهِ خاطره‌ها"
                                            sound.playTombak()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                    ) {
                                        Text("${d.avatar} ${d.name}")
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            funniestEntry = chapter
                            sound.playTick()
                            Toast.makeText(context, "به عنوان رسواترین لحظه‌ی طومار انتخاب شد!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            if (funniestEntry == chapter) "🔥 انتخاب‌شده برای طومار" else "ثبت به‌عنوان رسواترین لحظه 🔥",
                            color = palette.primaryLight,
                        )
                    }

                    val isLastChapter = chapterIdx >= shuffledChapters.lastIndex
                    Button(
                        onClick = {
                            if (isLastChapter) {
                                if (!scoresCommitted) {
                                    val top = players.maxByOrNull { sessionScores[it.id] ?: 0 }
                                    if (top != null && (sessionScores[top.id] ?: 0) > 0) {
                                        liveTitles[top.id] = "👑 سلطانِ شاهنامه‌ی امشب"
                                    }
                                    onAddScores(sessionScores.toMap())
                                    onRecordMatch(
                                        "شاهنامه‌ی امشب",
                                        top?.name ?: "جمع",
                                        "${shuffledChapters.size.toFa()} فصل • طومار امشب نوشته شد",
                                    )
                                    scoresCommitted = true
                                }
                                sound.playWin()
                                phase = ShahnamehPhase.SCROLL_END
                            } else {
                                chapterIdx++
                                guessedAuthorId = null
                                detectivePickedId = null
                                phase = ShahnamehPhase.CHAPTER_GUESS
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
                            .testTag("shahnameh_next_chapter_button"),
                    ) {
                        Text(
                            text = if (isLastChapter) "مشاهده‌ی طومار امشب! 📜" else "فصل بعدی",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                ShahnamehPhase.SCROLL_END -> {
                    val champion = players.maxByOrNull { sessionScores[it.id] ?: 0 }
                    val highlight = fooledEntries.lastOrNull() ?: funniestEntry ?: shuffledChapters.firstOrNull()
                    val scrollText = remember(shuffledChapters, champion?.id, highlight) { buildScrollText() }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.5.dp, palette.primary),
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.primary.copy(alpha = 0.2f),
                                            palette.surfaceElevated,
                                            accent.copy(alpha = 0.14f),
                                        )
                                    )
                                )
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("📜 طومار شاهنامه‌ی امشب 📜", style = MaterialTheme.typography.headlineMedium, color = palette.primaryLight)
                            if (champion != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.backgroundDeep.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text("👑 قهرمان امشب", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                                        Text(
                                            text = "${champion.avatar} ${champion.name}",
                                            style = MaterialTheme.typography.displayMedium,
                                            color = palette.primaryLight,
                                        )
                                        Text(
                                            text = "${(sessionScores[champion.id] ?: 0).toFa()} امتیاز در این شب‌نشینی",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.secondaryLight,
                                        )
                                    }
                                }
                            }
                            if (highlight != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.danger.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("🔥 رسواترین لحظه‌ی شب", style = MaterialTheme.typography.labelLarge, color = palette.dangerLight)
                                        Text(
                                            text = "«${highlight.answer}»",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text("کارِ ${highlight.authorAvatar} ${highlight.authorName}", style = MaterialTheme.typography.labelMedium, color = palette.secondaryLight)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("🏷️ لقب‌های نهایی امشب:", style = MaterialTheme.typography.titleMedium, color = accent)
                                players.forEachIndexed { idx, p ->
                                    val fallback = ShahnamehBank.titleTemplates[idx % ShahnamehBank.titleTemplates.size].let { "${it.first} ${it.second}" }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("${p.avatar} ${p.name}", color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = "${liveTitles[p.id] ?: fallback} (${(sessionScores[p.id] ?: 0).toFa()})",
                                            color = palette.primaryLight,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("طومار شاهنامه‌ی امشب", scrollText))
                                Toast.makeText(context, "طومار امشب کپی شد!", Toast.LENGTH_SHORT).show()
                                sound.playTick()
                            },
                            border = BorderStroke(1.5.dp, palette.secondaryLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("shahnameh_copy_scroll_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("کپی طومار", color = palette.secondaryLight)
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, scrollText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری طومار شاهنامه‌ی امشب"))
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
                                .testTag("shahnameh_share_scroll_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ارسال در گروه", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { wipeAndRestart() },
                        border = BorderStroke(1.5.dp, palette.dangerLight),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("shahnameh_wipe_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.dangerLight)
                        Spacer(Modifier.width(8.dp))
                        Text("پاک‌کردن همه‌ی خاطرات و شروع تازه", color = palette.dangerLight, fontWeight = FontWeight.Bold)
                    }
                }
            }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
