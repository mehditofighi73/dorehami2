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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.ActiveMissionSession
import com.example.data.GameId
import com.example.data.MissionOutcome
import com.example.data.MissionPhase
import com.example.data.NewGamesBank
import com.example.data.Player
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@Composable
fun SecretMissionGame(
    players: List<Player>,
    savedSession: ActiveMissionSession?,
    onSaveSession: (ActiveMissionSession) -> Unit,
    onClearSession: () -> Unit,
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
    val accent = GameId.SECRET_MISSION.accentColor

    fun buildFreshSession(): ActiveMissionSession {
        val shuffled = NewGamesBank.secretMissions.shuffled()
        val assigned = players.mapIndexed { idx, p -> p.id to shuffled[idx % shuffled.size] }.toMap()
        return ActiveMissionSession(missions = assigned, phase = MissionPhase.ASSIGN, assignIdx = 0)
    }

    // Reuse saved session if it covers the current players; otherwise deal a fresh set.
    val session = remember(savedSession, players) {
        val hasAllPlayers = savedSession != null && players.all { it.id in savedSession.missions }
        if (hasAllPlayers) savedSession else buildFreshSession()
    }

    LaunchedEffect(session) {
        if (savedSession != session && session.missions.isNotEmpty()) {
            onSaveSession(session)
        }
    }

    var bustedPickerTarget by remember { mutableStateOf<Player?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    fun updateSession(next: ActiveMissionSession) {
        onSaveSession(next)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "مأموریت مخفی",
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
            when (session.phase) {
                MissionPhase.ASSIGN -> {
                    val safeIdx = session.assignIdx.coerceIn(0, players.lastIndex.coerceAtLeast(0))
                    val p = players.getOrNull(safeIdx) ?: return@Column
                    val missionText = session.missions[p.id].orEmpty()

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = accent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, accent),
                    ) {
                        Text(
                            text = "نفر ${(safeIdx + 1).toFa()} از ${players.size.toFa()} • پخش محرمانه (ذخیره‌شده)",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }

                    Text(
                        text = "گوشی را بده به ${p.avatar} ${p.name}",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )

                    HoldToRevealCard(
                        hiddenTitle = "مأموریت مخفیِ ${p.name}",
                        hiddenHint = "انگشتت را نگه دار تا فقط خودت بخوانی",
                        accentColor = accent,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("🕵️‍♂️", fontSize = 44.sp)
                            Text(
                                text = "مأموریت تو:",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                            Text(
                                text = missionText,
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "اگر بدون لو رفتن انجامش بدی: +۵ امتیاز!",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.success,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            if (safeIdx < players.lastIndex) {
                                updateSession(session.copy(assignIdx = safeIdx + 1))
                            } else {
                                updateSession(session.copy(phase = MissionPhase.BOARD))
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
                            .testTag("mission_next_player_button"),
                    ) {
                        Text(
                            text = if (safeIdx < players.lastIndex) "دیدم، بده به نفر بعدی" else "همه گرفتند! شروع دورهمی",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                MissionPhase.BOARD -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("🕵️‍♂️ مأموریت‌ها ذخیره و در جریان است!", style = MaterialTheme.typography.headlineMedium, color = accent, textAlign = TextAlign.Center)
                            Text(
                                text = "خیالتان راحت! حتی اگر الان بیرون بروید و بازی دیگری اجرا کنید، این مأموریت‌ها محفوظ می‌مانند تا برگردید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    players.forEach { p ->
                        val status = session.outcomes[p.id] ?: MissionOutcome.ACTIVE
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surface,
                            border = BorderStroke(
                                1.5.dp,
                                when (status) {
                                    MissionOutcome.COMPLETED -> palette.success
                                    MissionOutcome.BUSTED -> palette.dangerLight
                                    MissionOutcome.ACTIVE -> palette.borderAccent.copy(alpha = 0.45f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${p.avatar} ${p.name}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = when (status) {
                                            MissionOutcome.ACTIVE -> "مخفی 🤫"
                                            MissionOutcome.COMPLETED -> "موفق ✅ (+۵)"
                                            MissionOutcome.BUSTED -> "لو رفت 🚨"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when (status) {
                                            MissionOutcome.ACTIVE -> accent
                                            MissionOutcome.COMPLETED -> palette.success
                                            MissionOutcome.BUSTED -> palette.dangerLight
                                        },
                                    )
                                }
                                if (status == MissionOutcome.ACTIVE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                sound.playWin()
                                                updateSession(
                                                    session.copy(outcomes = session.outcomes + (p.id to MissionOutcome.COMPLETED))
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.success,
                                                contentColor = palette.backgroundDeep,
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("mission_done_${p.name}"),
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("انجام شد!", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                sound.playBuzz()
                                                bustedPickerTarget = p
                                            },
                                            border = BorderStroke(1.dp, palette.dangerLight),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("mission_busted_${p.name}"),
                                        ) {
                                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.dangerLight)
                                            Spacer(Modifier.width(4.dp))
                                            Text("لو رفت!", color = palette.dangerLight)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (!session.committed) {
                                val deltas = mutableMapOf<String, Int>()
                                players.forEach { p ->
                                    when (session.outcomes[p.id]) {
                                        MissionOutcome.COMPLETED -> deltas[p.id] = (deltas[p.id] ?: 0) + 5
                                        MissionOutcome.BUSTED -> {
                                            val detector = session.detectorMap[p.id]
                                            if (detector != null) {
                                                deltas[detector] = (deltas[detector] ?: 0) + 3
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                                if (deltas.isNotEmpty()) {
                                    onAddScores(deltas)
                                    val winner = players.maxByOrNull { deltas[it.id] ?: 0 }
                                    onRecordMatch(
                                        "مأموریت مخفی",
                                        winner?.name ?: "جمع",
                                        "${session.outcomes.count { it.value == MissionOutcome.COMPLETED }.toFa()} مأموریت موفق",
                                    )
                                }
                                updateSession(session.copy(phase = MissionPhase.REVEAL, committed = true))
                            } else {
                                updateSession(session.copy(phase = MissionPhase.REVEAL))
                            }
                            sound.playApplause()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("mission_reveal_all_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("افشای همه‌ی مأموریت‌ها و ثبت امتیاز!", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mission_reset_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.dangerLight)
                        Spacer(Modifier.width(6.dp))
                        Text("پاک‌سازی و شروع دور تازه", color = palette.dangerLight)
                    }
                }

                MissionPhase.REVEAL -> {
                    Text(
                        text = "پرده کنار رفت! مأموریت‌های امشب:",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )
                    players.forEach { p ->
                        val status = session.outcomes[p.id] ?: MissionOutcome.ACTIVE
                        val detectorName = session.detectorMap[p.id]?.let { id -> players.firstOrNull { it.id == id }?.name }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${p.avatar} ${p.name}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primaryLight)
                                    Text(
                                        when (status) {
                                            MissionOutcome.COMPLETED -> "✅ +۵ امتیاز"
                                            MissionOutcome.BUSTED -> if (detectorName != null) "🚨 لو رفت توسط $detectorName (+۳)" else "🚨 لو رفت"
                                            MissionOutcome.ACTIVE -> "ناتمام"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (status == MissionOutcome.COMPLETED) palette.success else palette.dangerLight,
                                    )
                                }
                                Text(
                                    text = session.missions[p.id].orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playTombak()
                                onSaveSession(buildFreshSession())
                            },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("mission_new_round_button"),
                        ) {
                            Text("دور تازه!", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                onClearSession()
                                onBack()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("mission_finish_and_exit_button"),
                        ) {
                            Text("پایان و بازگشت", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val target = bustedPickerTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { bustedPickerTarget = null },
            containerColor = palette.surfaceElevated,
            title = { Text("کی مچ ${target.name} رو گرفت؟", color = palette.dangerLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "کاشفِ مأموریت +۳ امتیاز می‌گیرد!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    players.filter { it.id != target.id }.forEach { detector ->
                        OutlinedButton(
                            onClick = {
                                updateSession(
                                    session.copy(
                                        outcomes = session.outcomes + (target.id to MissionOutcome.BUSTED),
                                        detectorMap = session.detectorMap + (target.id to detector.id),
                                    )
                                )
                                bustedPickerTarget = null
                                sound.playTick()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("${detector.avatar} ${detector.name}", color = palette.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateSession(
                            session.copy(outcomes = session.outcomes + (target.id to MissionOutcome.BUSTED))
                        )
                        bustedPickerTarget = null
                    }
                ) { Text("خودش لو داد (بدون امتیاز)", color = palette.primaryLight) }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("شروع مأموریت‌های تازه؟", color = palette.dangerLight) },
            text = {
                Text(
                    "مأموریت‌های فعلی پاک می‌شوند و برای همه‌ی بازیکن‌ها کارت مخفی جدید پخش می‌شود.",
                    color = palette.textPrimary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onSaveSession(buildFreshSession())
                        sound.playTombak()
                    }
                ) { Text("بله، دور جدید", color = palette.dangerLight) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("انصراف", color = palette.textSecondary)
                }
            },
        )
    }
}
