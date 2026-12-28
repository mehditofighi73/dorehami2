package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.Player
import com.example.data.TelephoneChainEntry
import com.example.data.TelephoneWhisperBank
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.SafeHandoffCard
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import org.json.JSONArray
import org.json.JSONObject

private enum class WhisperPhase { HANDOFF, WRITE, REVEAL, WINNER_DONE }

@Composable
fun TelephoneWhisperGame(
    players: List<Player>,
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
    val palette = PatooghColors.current
    val accent = GameId.TELEPHONE_WHISPER.accentColor

    // Restored once from the on-device resumable slot; corrupt data fails
    // safe to a fresh chain. The in-progress draft is never persisted.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            val orderArr = o.optJSONArray("turnOrderIds") ?: return@runCatching null
            val order = (0 until orderArr.length()).mapNotNull { i ->
                players.firstOrNull { it.id == orderArr.optString(i) }
            }
            if (order.size < 2) return@runCatching null
            val chainArr = o.optJSONArray("chain") ?: JSONArray()
            val entries = (0 until chainArr.length()).mapNotNull { i ->
                val e = chainArr.optJSONObject(i) ?: return@mapNotNull null
                val text = e.optString("text").trim()
                if (text.isEmpty()) null else TelephoneChainEntry(
                    playerId = e.optString("playerId"),
                    playerName = e.optString("playerName"),
                    playerAvatar = e.optString("playerAvatar"),
                    text = text,
                )
            }
            if (entries.isEmpty()) return@runCatching null
            Triple(o, order, entries)
        }.getOrNull()
    }

    var roundSeed by remember { mutableIntStateOf(0) }
    val turnOrder = remember(roundSeed, players) {
        if (roundSeed == 0 && restored != null) restored.second else players.shuffled()
    }
    val chain = remember(roundSeed) {
        mutableStateListOf<TelephoneChainEntry>().apply {
            if (roundSeed == 0 && restored != null) addAll(restored.third)
        }
    }
    var phase by remember(roundSeed) {
        mutableStateOf(
            if (roundSeed == 0) {
                // Never resume onto the write screen (previous text visible):
                // go back to the safe handoff card for the same player.
                when (runCatching { WhisperPhase.valueOf(restored?.first?.optString("phase") ?: "") }.getOrNull()) {
                    WhisperPhase.REVEAL -> WhisperPhase.REVEAL
                    else -> WhisperPhase.HANDOFF
                }
            } else WhisperPhase.HANDOFF
        )
    }
    var stepIdx by remember(roundSeed) {
        mutableIntStateOf(
            if (roundSeed == 0) (restored?.first?.optInt("stepIdx", 0) ?: 0)
                .coerceIn(0, (turnOrder.size - 1).coerceAtLeast(0)) else 0
        )
    }
    var draft by remember(roundSeed) { mutableStateOf("") }
    var showPreviousText by remember(roundSeed) { mutableStateOf(true) }
    var chosenWinnerId by remember(roundSeed) { mutableStateOf<String?>(null) }

    // Persist after each locked sentence; finishing (winner picked) clears.
    LaunchedEffect(phase, stepIdx, chain.toList(), turnOrder) {
        when {
            phase == WhisperPhase.WINNER_DONE -> onClearSession()
            chain.isNotEmpty() -> {
                val chainArr = JSONArray()
                chain.forEach { e ->
                    chainArr.put(
                        JSONObject()
                            .put("playerId", e.playerId)
                            .put("playerName", e.playerName)
                            .put("playerAvatar", e.playerAvatar)
                            .put("text", e.text)
                    )
                }
                onSaveSession(
                    JSONObject()
                        .put("turnOrderIds", JSONArray(turnOrder.map { it.id }))
                        .put("chain", chainArr)
                        .put("stepIdx", stepIdx)
                        .put("phase", phase.name)
                        .toString()
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "تلفن بی‌سیم ایرانی",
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (phase) {
                WhisperPhase.HANDOFF -> {
                    val p = turnOrder.getOrNull(stepIdx) ?: return@Column
                    SafeHandoffCard(
                        targetPlayerName = p.name,
                        targetPlayerAvatar = p.avatar,
                        subtitle = if (stepIdx == 0) {
                            "بقیه نگاه نکنن! نفر اول جمله‌ی شروع را انتخاب یا خودش می‌نویسد."
                        } else {
                            "بقیه نگاه نکنن! فقط آخرین جمله را می‌بینی و باید با لحن خودت بازنویسی‌اش کنی."
                        },
                        progressLabel = "نفر ${(stepIdx + 1).toFa()} از ${turnOrder.size.toFa()} • پاس‌دادن امن",
                        buttonLabel = "من ${p.name} هستم، باز کن!",
                        accentColor = accent,
                        testTag = "whisper_handoff_ready_button",
                        onReady = {
                            sound.playTombak()
                            draft = if (stepIdx == 0) TelephoneWhisperBank.starterSentences.random() else ""
                            showPreviousText = true
                            phase = WhisperPhase.WRITE
                        },
                    )
                }

                WhisperPhase.WRITE -> {
                    val p = turnOrder.getOrNull(stepIdx) ?: return@Column
                    val prevEntry = chain.lastOrNull()

                    Text(
                        text = "${p.avatar} ${p.name} • نوبت ${(stepIdx + 1).toFa()} از ${turnOrder.size.toFa()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                    )

                    if (prevEntry == null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.5.dp, accent),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "جمله‌ی شروع را بنویس یا یکی تصادفی بردار:",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedButton(
                                    onClick = {
                                        sound.playTick()
                                        draft = TelephoneWhisperBank.starterSentences.random()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("whisper_random_sentence_button"),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent)
                                    Spacer(Modifier.width(6.dp))
                                    Text("جمله‌ی پیشنهادی دیگر", color = accent)
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.5.dp, palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "پیامی که به گوشت رسید:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLight,
                                )
                                if (showPreviousText) {
                                    Text(
                                        text = "«${prevEntry.text}»",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Center,
                                    )
                                } else {
                                    Text(
                                        text = "🔒 پیام پنهان شد — حالا از حافظه و لحن خودت بنویس!",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        sound.playTick()
                                        showPreviousText = !showPreviousText
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(if (showPreviousText) "مخفی کن تا بنویسم!" else "نمایش دوباره")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 140) draft = it },
                        label = {
                            Text(if (prevEntry == null) "جمله‌ی اول (حداکثر ۱۴۰ حرف)" else "بازنویسی با لحن خودت!")
                        },
                        minLines = 3,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.5f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whisper_sentence_input"),
                    )

                    Button(
                        onClick = {
                            val clean = draft.trim()
                            if (clean.isEmpty()) return@Button
                            chain.add(
                                TelephoneChainEntry(
                                    playerId = p.id,
                                    playerName = p.name,
                                    playerAvatar = p.avatar,
                                    text = clean,
                                )
                            )
                            draft = ""
                            if (stepIdx < turnOrder.lastIndex) {
                                stepIdx++
                                sound.playTombak()
                                phase = WhisperPhase.HANDOFF
                            } else {
                                sound.playWin()
                                phase = WhisperPhase.REVEAL
                            }
                        },
                        enabled = draft.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("whisper_submit_step_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stepIdx < turnOrder.lastIndex) "قفل کن و بده نفر بعدی" else "افشای کل زنجیره‌ی خنده!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                WhisperPhase.REVEAL, WhisperPhase.WINNER_DONE -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("📞🤣", fontSize = 42.sp)
                            Text(
                                text = "سرنوشتِ جمله‌ی امشب!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "از اول تا آخر ببینید چقدر داستان عوض شده!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    chain.forEachIndexed { idx, entry ->
                        val isFirst = idx == 0
                        val isLast = idx == chain.lastIndex
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isFirst || isLast) palette.surfaceElevated else palette.surface,
                            border = BorderStroke(
                                if (isFirst || isLast) 1.8.dp else 1.dp,
                                when {
                                    isFirst -> palette.success
                                    isLast -> palette.dangerLight
                                    else -> accent.copy(alpha = 0.45f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${(idx + 1).toFa()}. ${entry.playerAvatar} ${entry.playerName}" +
                                        when {
                                            isFirst -> " • شروع داستان"
                                            isLast -> " • نتیجه‌ی نهایی!"
                                            else -> ""
                                        },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isFirst -> palette.success
                                        isLast -> palette.dangerLight
                                        else -> accent
                                    },
                                )
                                Text(
                                    text = "«${entry.text}»",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    if (phase == WhisperPhase.REVEAL) {
                        Text(
                            text = "جمع رأی بدهد: بامزه‌ترین تغییر کارِ کی بود؟ (+۵ امتیاز)",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        val candidates = chain.drop(1).ifEmpty { chain }
                        candidates.forEach { entry ->
                            OutlinedButton(
                                onClick = {
                                    chosenWinnerId = entry.playerId
                                    onAddScores(mapOf(entry.playerId to 5))
                                    onRecordMatch(
                                        "تلفن بی‌سیم ایرانی",
                                        entry.playerName,
                                        "بامزه‌ترین تغییر در زنجیره‌ی ${chain.size.toFa()} نفره (+۵)",
                                    )
                                    sound.playApplause()
                                    phase = WhisperPhase.WINNER_DONE
                                },
                                border = BorderStroke(1.2.dp, palette.primaryLight),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("whisper_vote_${entry.playerName}"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.primaryLight)
                                Spacer(Modifier.width(6.dp))
                                Text("${entry.playerAvatar} ${entry.playerName}", color = palette.primaryLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        val winner = players.firstOrNull { it.id == chosenWinnerId }
                        if (winner != null) {
                            Text(
                                text = "🏆 +۵ امتیاز برای ${winner.avatar} ${winner.name} ثبت شد!",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.success,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Button(
                            onClick = {
                                sound.playTombak()
                                onClearSession()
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
                                .testTag("whisper_play_again_button"),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("یک زنجیره‌ی خنده‌دار دیگر!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
