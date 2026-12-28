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
import androidx.compose.material.icons.rounded.Gavel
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
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.data.CourtCase
import com.example.data.GameId
import com.example.data.NewGamesBank
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import org.json.JSONArray
import org.json.JSONObject

private enum class CourtPhase { TRIAL, VERDICT }

data class CourtRoles(
    val defendant: Player?,
    val judge: Player?,
    val lawyer: Player?,
    val prosecutor: Player?,
    val mergedJudgeProsecutor: Boolean,
)

fun assignCourtRoles(shuffled: List<Player>): CourtRoles {
    val isThreePlayers = shuffled.size == 3
    return CourtRoles(
        defendant = shuffled.getOrNull(0),
        judge = shuffled.getOrNull(1),
        lawyer = shuffled.getOrNull(2),
        prosecutor = if (isThreePlayers) shuffled.getOrNull(1) else shuffled.getOrNull(3),
        mergedJudgeProsecutor = isThreePlayers,
    )
}

@Composable
fun PatoghCourtGame(
    players: List<Player>,
    drawCase: () -> com.example.data.CourtCase = { NewGamesBank.courtCases.random() },
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    onOpenPenaltyWheel: (String?) -> Unit,
    savedSessionPayload: String? = null,
    onSaveSession: (String) -> Unit = {},
    onClearSession: () -> Unit = {},
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.PATOGH_COURT.accentColor

    // Restored once from the on-device resumable slot; corrupt data fails
    // safe to a fresh case. A trial in progress is the saved round.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            val charge = o.optString("charge").trim()
            val punishment = o.optString("funnyPunishment").trim()
            if (charge.isEmpty() || punishment.isEmpty()) return@runCatching null
            val evidenceArr = o.optJSONArray("sampleEvidence") ?: JSONArray()
            val evidence = (0 until evidenceArr.length()).map { evidenceArr.optString(it) }
                .filter { it.isNotBlank() }
            val orderArr = o.optJSONArray("roleOrderIds") ?: return@runCatching null
            val order = (0 until orderArr.length()).mapNotNull { i ->
                players.firstOrNull { it.id == orderArr.optString(i) }
            }
            if (order.size < 3) return@runCatching null
            Triple(o, com.example.data.CourtCase(charge, punishment, evidence), order)
        }.getOrNull()
    }

    var roundSeed by remember { mutableIntStateOf(0) }
    var currentCase by remember(roundSeed) {
        mutableStateOf(if (roundSeed == 0 && restored != null) restored.second else drawCase())
    }
    val roleOrder = remember(roundSeed, players) {
        if (roundSeed == 0 && restored != null) restored.third else players.shuffled()
    }
    val roles = remember(roleOrder) { assignCourtRoles(roleOrder) }
    val defendant = roles.defendant
    val judge = roles.judge
    val lawyer = roles.lawyer
    val prosecutor = roles.prosecutor

    val revealedEvidence = remember(roundSeed) {
        mutableStateListOf<String>().apply {
            if (roundSeed == 0 && restored != null) {
                val arr = restored.first.optJSONArray("revealedEvidence")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val ev = arr.optString(i)
                        if (ev.isNotBlank() && ev !in this) add(ev)
                    }
                }
            }
            if (isEmpty()) addAll(currentCase.sampleEvidence.take(1))
        }
    }
    var secondsLeft by remember(roundSeed) {
        mutableIntStateOf(
            if (roundSeed == 0) (restored?.first?.optInt("secondsLeft", 45) ?: 45).coerceIn(0, 45) else 45
        )
    }
    var timerRunning by remember(roundSeed) { mutableStateOf(false) }
    var phase by remember(roundSeed) { mutableStateOf(CourtPhase.TRIAL) }
    var isGuilty by remember(roundSeed) { mutableStateOf(false) }

    // Persist the trial (case, roles, revealed evidence); the verdict is the
    // finish line and clears the slot.
    LaunchedEffect(phase, currentCase, roleOrder, revealedEvidence.toList()) {
        when (phase) {
            CourtPhase.VERDICT -> onClearSession()
            CourtPhase.TRIAL -> onSaveSession(
                JSONObject()
                    .put("charge", currentCase.charge)
                    .put("funnyPunishment", currentCase.funnyPunishment)
                    .put("sampleEvidence", JSONArray(currentCase.sampleEvidence))
                    .put("roleOrderIds", JSONArray(roleOrder.map { it.id }))
                    .put("revealedEvidence", JSONArray(revealedEvidence.toList()))
                    .put("secondsLeft", secondsLeft)
                    .toString()
            )
        }
    }

    AccurateCountdownEffect(
        running = timerRunning && phase == CourtPhase.TRIAL,
        secondsLeft = secondsLeft,
        onSecondsChanged = { next ->
            secondsLeft = next
            if (next in 1..5) sound.playTick()
        },
        onFinished = {
            timerRunning = false
            sound.playBuzz()
        },
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "دادگاه پاتوق",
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
            if (phase == CourtPhase.TRIAL) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("⚖️", fontSize = 46.sp)
                        Text(
                            text = "پرونده‌ی امشب",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                        )
                        Text(
                            text = "متهم: ${defendant?.avatar.orEmpty()} ${defendant?.name.orEmpty()}",
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "اتهام: ${currentCase.charge}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Roles card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("نقش‌های دادگاه:", style = MaterialTheme.typography.titleMedium, color = palette.secondaryLight)
                        if (roles.mergedJudgeProsecutor && judge != null) {
                            Text("👨‍⚖️🔎 قاضی و دادستان (ترکیبی ۳نفره): ${judge.avatar} ${judge.name}", color = palette.textPrimary)
                        } else {
                            if (judge != null) Text("👨‍⚖️ قاضی: ${judge.avatar} ${judge.name}", color = palette.textPrimary)
                            if (prosecutor != null) Text("🔎 دادستان: ${prosecutor.avatar} ${prosecutor.name}", color = palette.textPrimary)
                        }
                        if (lawyer != null) Text("🛡️ وکیل مدافع: ${lawyer.avatar} ${lawyer.name}", color = palette.textPrimary)
                        if (players.size > 4) {
                            Text("👥 هیئت منصفه: بقیه‌ی جمع!", color = palette.textSecondary)
                        }
                    }
                }

                // Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TimerPill(secondsLeft = secondsLeft)
                    Button(
                        onClick = {
                            sound.playTick()
                            if (secondsLeft <= 0) secondsLeft = 45
                            timerRunning = !timerRunning
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("court_timer_toggle_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (timerRunning) "مکث" else "تایمر دفاعیه", fontWeight = FontWeight.Bold)
                    }
                }

                // Evidence deck
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("📂 مدارک پرونده:", style = MaterialTheme.typography.titleMedium, color = palette.secondaryLight)
                        revealedEvidence.forEach { ev ->
                            Text("• $ev", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                        OutlinedButton(
                            onClick = {
                                val next = (currentCase.sampleEvidence + NewGamesBank.surpriseEvidencePool)
                                    .firstOrNull { it !in revealedEvidence }
                                    ?: NewGamesBank.surpriseEvidencePool.random()
                                revealedEvidence.add(next)
                                sound.playTombak()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("court_new_evidence_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.primaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("رو کردن مدرک جدید!", color = palette.primaryLight)
                        }
                    }
                }

                Text("رأی نهایی هیئت منصفه:", style = MaterialTheme.typography.titleMedium, color = palette.primaryLight)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            isGuilty = true
                            val deltas = mutableMapOf<String, Int>()
                            if (roles.mergedJudgeProsecutor && judge != null) {
                                deltas[judge.id] = 4
                            } else {
                                if (prosecutor != null) deltas[prosecutor.id] = 4
                                if (judge != null) deltas[judge.id] = 2
                            }
                            if (deltas.isNotEmpty()) onAddScores(deltas)
                            onRecordMatch("دادگاه پاتوق", prosecutor?.name ?: judge?.name ?: "دادستانی", "رأی: گناهکار!")
                            sound.playBuzz()
                            phase = CourtPhase.VERDICT
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger,
                            contentColor = palette.textPrimary,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("court_verdict_guilty_button"),
                    ) {
                        Text("گناهکار! 🔨", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            isGuilty = false
                            val deltas = mutableMapOf<String, Int>()
                            if (defendant != null) deltas[defendant.id] = 5
                            if (lawyer != null) deltas[lawyer.id] = 4
                            if (deltas.isNotEmpty()) onAddScores(deltas)
                            onRecordMatch("دادگاه پاتوق", defendant?.name ?: "متهم", "رأی: بی‌گناه!")
                            sound.playApplause()
                            phase = CourtPhase.VERDICT
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.success,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("court_verdict_innocent_button"),
                    ) {
                        Text("تبرئه شد! 🎉", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, if (isGuilty) palette.dangerLight else palette.success),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(if (isGuilty) "⚖️🔨" else "🎉🕊️", fontSize = 54.sp)
                        Text(
                            text = if (isGuilty) "حکم صادر شد: گناهکار!" else "حکم صادر شد: بی‌گناه!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (isGuilty) palette.dangerLight else palette.success,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (isGuilty) {
                                "مجازات خنده‌دار ${defendant?.name.orEmpty()}:\n${currentCase.funnyPunishment}"
                            } else {
                                "${defendant?.name.orEmpty()} با افتخار تبرئه شد! (+۵ امتیاز برای متهم و +۴ برای وکیل مدافع)"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (isGuilty && defendant != null) {
                    OutlinedButton(
                        onClick = { onOpenPenaltyWheel(defendant.id) },
                        border = BorderStroke(1.5.dp, palette.dangerLight),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = palette.dangerLight)
                        Spacer(Modifier.width(8.dp))
                        Text("ارسال ${defendant.name} به چرخ جریمه!", color = palette.dangerLight)
                    }
                }

                Button(
                    onClick = {
                        sound.playTombak()
                        onClearSession()
                        roundSeed++
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("court_next_case_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("پرونده‌ی بعدی!", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
