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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AccurateCountdownEffect
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.MafiaLogic
import com.example.data.MafiaRole
import com.example.data.MafiaScenario
import com.example.data.MafiaTeam
import com.example.data.MafiaWinner
import com.example.data.Player
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.SafeHandoffCard
import com.example.ui.components.TimerPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import org.json.JSONArray
import org.json.JSONObject

private enum class MafiaPhase {
    SETUP,
    DEAL_HANDOFF,
    DEAL_REVEAL,
    NIGHT_INTRO,
    NIGHT_MAFIA,
    NIGHT_DOCTOR,
    NIGHT_DETECTIVE,
    NIGHT_SNIPER,
    NIGHT_SUMMARY,
    DAY_DISCUSS,
    DAY_VOTE,
    GAME_OVER,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MafiaNarratorGame(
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
    val accent = GameId.MAFIA_NARRATOR.accentColor

    // Restored once from the on-device resumable slot (roles never leave the
    // phone). Corrupt or stale payloads fail safe to a fresh setup.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            val rolesObj = o.optJSONObject("roleMap") ?: return@runCatching null
            val playerIds = players.map { it.id }.toSet()
            val roles = mutableMapOf<String, MafiaRole>()
            val keys = rolesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val role = runCatching { MafiaRole.valueOf(rolesObj.optString(k)) }.getOrNull()
                if (k in playerIds && role != null) roles[k] = role
            }
            if (roles.isEmpty()) return@runCatching null
            val restoredPhase = runCatching { MafiaPhase.valueOf(o.optString("phase")) }
                .getOrDefault(MafiaPhase.SETUP)
            if (restoredPhase == MafiaPhase.SETUP || restoredPhase == MafiaPhase.GAME_OVER) {
                return@runCatching null
            }
            o to roles
        }.getOrNull()
    }
    fun restoredEnum(name: String, fallback: MafiaPhase): MafiaPhase =
        runCatching { MafiaPhase.valueOf(restored?.first?.optString(name) ?: "") }.getOrDefault(fallback)

    var scenario by remember { mutableStateOf(runCatching { MafiaScenario.valueOf(restored?.first?.optString("scenario") ?: "") }.getOrDefault(MafiaScenario.FAMILY_FAST)) }
    var gentleWording by remember { mutableStateOf(restored?.first?.optBoolean("gentleWording", true) ?: true) }
    var nightCuesEnabled by remember { mutableStateOf(restored?.first?.optBoolean("nightCuesEnabled", true) ?: true) }
    var phase by remember { mutableStateOf(restoredEnum("phase", MafiaPhase.SETUP).let { if (it == MafiaPhase.DEAL_REVEAL) MafiaPhase.DEAL_HANDOFF else it }) }
    var nightCount by remember { mutableIntStateOf((restored?.first?.optInt("nightCount", 1) ?: 1).coerceAtLeast(1)) }
    var dealIdx by remember { mutableIntStateOf((restored?.first?.optInt("dealIdx", 0) ?: 0).coerceIn(0, players.size.coerceAtLeast(1) - 1)) }
    var roleMap by remember { mutableStateOf<Map<String, MafiaRole>>(restored?.second ?: emptyMap()) }
    val eliminatedIds = remember { mutableStateListOf<String>().apply { val arr = restored?.first?.optJSONArray("eliminatedIds"); if (arr != null) for (i in 0 until arr.length()) { val id = arr.optString(i); if (players.any { it.id == id } && id !in this) add(id) } } }

    // Pro role states
    var armorIntact by remember { mutableStateOf(restored?.first?.optBoolean("armorIntact", true) ?: true) }
    var sniperShotsLeft by remember { mutableIntStateOf((restored?.first?.optInt("sniperShotsLeft", 1) ?: 1).coerceAtLeast(0)) }
    var mayorVetoAvailable by remember { mutableStateOf(restored?.first?.optBoolean("mayorVetoAvailable", true) ?: true) }

    var mafiaTargetId by remember { mutableStateOf(restored?.first?.optString("mafiaTargetId")?.takeIf { id -> players.any { it.id == id } }) }
    var doctorSaveId by remember { mutableStateOf(restored?.first?.optString("doctorSaveId")?.takeIf { id -> players.any { it.id == id } }) }
    var detectiveTargetId by remember { mutableStateOf(restored?.first?.optString("detectiveTargetId")?.takeIf { id -> players.any { it.id == id } }) }
    var sniperTargetId by remember { mutableStateOf(restored?.first?.optString("sniperTargetId")?.takeIf { id -> players.any { it.id == id } }) }
    var lastNightSummary by remember { mutableStateOf(restored?.first?.optString("lastNightSummary") ?: "") }

    var secondsLeft by remember { mutableIntStateOf((restored?.first?.optInt("secondsLeft", scenario.discussSeconds) ?: scenario.discussSeconds).coerceAtLeast(0)) }
    var timerRunning by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf(runCatching { MafiaWinner.valueOf(restored?.first?.optString("winner") ?: "") }.getOrDefault(MafiaWinner.ONGOING)) }
    var scoresAwarded by remember { mutableStateOf(restored?.first?.optBoolean("scoresAwarded", false) ?: false) }

    val alivePlayers = players.filter { it.id !in eliminatedIds }
    val aliveIds = alivePlayers.map { it.id }.toSet()
    val hasLivingDoctor = alivePlayers.any { roleMap[it.id] == MafiaRole.DOCTOR }
    val hasLivingDetective = alivePlayers.any { roleMap[it.id] == MafiaRole.DETECTIVE }
    val hasLivingSniperWithShot = alivePlayers.any { roleMap[it.id] == MafiaRole.SNIPER } && sniperShotsLeft > 0
    val hasLivingMayorWithVeto = alivePlayers.any { roleMap[it.id] == MafiaRole.MAYOR } && mayorVetoAvailable
    val canStartSelectedScenario = MafiaLogic.supportsScenario(scenario, players.size)

    fun cueStep(strong: Boolean = false) {
        if (!nightCuesEnabled) return
        if (strong) {
            sound.playTombak()
            sound.vibrateMedium()
        } else {
            sound.playTick()
            sound.vibrateLight()
        }
    }

    fun resolveNightAndEnterDawn() {
        val result = MafiaLogic.resolveProNight(
            mafiaTargetId = mafiaTargetId,
            doctorSaveId = doctorSaveId,
            sniperTargetId = sniperTargetId,
            roleMap = roleMap,
            armorIntact = armorIntact,
        )
        if (result.armorBroken) armorIntact = false
        if (sniperTargetId != null) sniperShotsLeft = (sniperShotsLeft - 1).coerceAtLeast(0)
        result.eliminatedIds.forEach { id ->
            if (id !in eliminatedIds) eliminatedIds.add(id)
        }

        val parts = mutableListOf<String>()
        if (result.wasSavedByDoctor) {
            parts.add("معجزه شد! ${if (gentleWording) "پزشک محله" else "دکتر"} دیشب هدف را نجات داد! 🎉")
        }
        if (result.armorBroken) {
            parts.add("🛡️ ضربه‌ی شب با زره دفع شد و زره ${if (gentleWording) "سپردار" else "زره‌پوش"} شکست!")
        }
        if (result.sniperBackfired) {
            parts.add("🎯 ${if (gentleWording) "نگهبان شب" else "تک‌تیرانداز"} اشتباهی به هم‌تیمی شلیک کرد و خودش خارج شد!")
        } else if (result.sniperHitMafia) {
            parts.add("🎯 شلیک دقیقِ ${if (gentleWording) "نگهبان شب" else "تک‌تیرانداز"} یکی از ${if (gentleWording) "شبروها" else "مافیا"} را هدف گرفت!")
        }

        val victimNames = result.eliminatedIds.mapNotNull { id ->
            players.firstOrNull { it.id == id }?.let { "${it.avatar} ${it.name}" }
        }
        if (victimNames.isNotEmpty()) {
            parts.add("افراد خارج‌شده در شب گذشته: ${victimNames.joinToString("، ")}")
        } else if (parts.isEmpty()) {
            parts.add("شب آرام گذشت و کسی از بازی خارج نشد!")
        }

        lastNightSummary = parts.joinToString("\n\n")
        if (nightCuesEnabled) {
            if (victimNames.isEmpty()) {
                sound.playWin()
                sound.vibrateWinPattern()
            } else {
                sound.playBuzz()
                sound.vibrateBuzzPattern()
            }
        }
        phase = MafiaPhase.NIGHT_SUMMARY
    }

    fun advanceFrom(current: MafiaPhase) {
        when (current) {
            MafiaPhase.NIGHT_MAFIA -> when {
                hasLivingDoctor -> {
                    cueStep()
                    phase = MafiaPhase.NIGHT_DOCTOR
                }
                hasLivingDetective -> {
                    cueStep()
                    phase = MafiaPhase.NIGHT_DETECTIVE
                }
                hasLivingSniperWithShot -> {
                    cueStep(strong = true)
                    phase = MafiaPhase.NIGHT_SNIPER
                }
                else -> resolveNightAndEnterDawn()
            }
            MafiaPhase.NIGHT_DOCTOR -> when {
                hasLivingDetective -> {
                    cueStep()
                    phase = MafiaPhase.NIGHT_DETECTIVE
                }
                hasLivingSniperWithShot -> {
                    cueStep(strong = true)
                    phase = MafiaPhase.NIGHT_SNIPER
                }
                else -> resolveNightAndEnterDawn()
            }
            MafiaPhase.NIGHT_DETECTIVE -> if (hasLivingSniperWithShot) {
                cueStep(strong = true)
                phase = MafiaPhase.NIGHT_SNIPER
            } else {
                resolveNightAndEnterDawn()
            }
            else -> resolveNightAndEnterDawn()
        }
    }

    fun finishIfWon(): Boolean {
        val w = MafiaLogic.evaluateWinner(aliveIds, roleMap)
        if (w != MafiaWinner.ONGOING) {
            winner = w
            timerRunning = false
            if (!scoresAwarded) {
                val winningTeam = if (w == MafiaWinner.CITIZEN_WIN) MafiaTeam.CITIZEN else MafiaTeam.MAFIA
                val deltas = players.filter { roleMap[it.id]?.team == winningTeam }.associate { it.id to 5 }
                onAddScores(deltas)
                val label = if (w == MafiaWinner.CITIZEN_WIN) {
                    if (gentleWording) "تیم همسایه‌ها" else "تیم شهروندان"
                } else {
                    if (gentleWording) "گروه شبروها" else "تیم مافیا"
                }
                onRecordMatch("راوی مافیا", label, "سناریو: ${scenario.title} • ${nightCount.toFa()} شب")
                scoresAwarded = true
            }
            sound.playApplause()
            phase = MafiaPhase.GAME_OVER
            return true
        }
        return false
    }


    // Persist on every meaningful transition (not in SETUP, so merely opening
    // the game never replaces another game's saved round). Finishing clears.
    LaunchedEffect(
        phase, scenario, gentleWording, nightCuesEnabled, nightCount, dealIdx,
        roleMap, eliminatedIds.toList(), armorIntact, sniperShotsLeft,
        mayorVetoAvailable, mafiaTargetId, doctorSaveId, detectiveTargetId,
        sniperTargetId, lastNightSummary, winner, scoresAwarded,
    ) {
        when {
            phase == MafiaPhase.GAME_OVER -> onClearSession()
            phase != MafiaPhase.SETUP && roleMap.isNotEmpty() -> {
                val rolesObj = JSONObject()
                roleMap.forEach { (k, v) -> rolesObj.put(k, v.name) }
                onSaveSession(
                    JSONObject()
                        .put("scenario", scenario.name)
                        .put("gentleWording", gentleWording)
                        .put("nightCuesEnabled", nightCuesEnabled)
                        .put("phase", phase.name)
                        .put("nightCount", nightCount)
                        .put("dealIdx", dealIdx)
                        .put("roleMap", rolesObj)
                        .put("eliminatedIds", JSONArray(eliminatedIds.toList()))
                        .put("armorIntact", armorIntact)
                        .put("sniperShotsLeft", sniperShotsLeft)
                        .put("mayorVetoAvailable", mayorVetoAvailable)
                        .put("mafiaTargetId", mafiaTargetId ?: "")
                        .put("doctorSaveId", doctorSaveId ?: "")
                        .put("detectiveTargetId", detectiveTargetId ?: "")
                        .put("sniperTargetId", sniperTargetId ?: "")
                        .put("lastNightSummary", lastNightSummary)
                        .put("secondsLeft", secondsLeft)
                        .put("winner", winner.name)
                        .put("scoresAwarded", scoresAwarded)
                        .toString()
                )
            }
        }
    }

    AccurateCountdownEffect(
        running = timerRunning && phase == MafiaPhase.DAY_DISCUSS,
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

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "راوی مافیا",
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
                MafiaPhase.SETUP -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.8.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("🕶️", fontSize = 48.sp)
                            Text(
                                text = "مافیای آفلاین با راوی داخل گوشی",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "یک نفر راوی می‌شود (یا گوشی دور میز می‌چرخد تا نقش‌ها لو نرود). ${players.size.toFa()} بازیکن آماده است!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    MafiaScenario.entries.forEach { sc ->
                        val selected = sc == scenario
                        val eligible = MafiaLogic.supportsScenario(sc, players.size)
                        Surface(
                            onClick = {
                                sound.playTick()
                                scenario = sc
                                gentleWording = sc.gentleDefault
                                secondsLeft = sc.discussSeconds
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) accent.copy(alpha = 0.2f) else palette.surface,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) accent else palette.borderAccent.copy(alpha = if (eligible) 0.4f else 0.2f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mafia_scenario_${sc.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(sc.emoji, fontSize = 30.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sc.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.primaryLight else palette.textPrimary,
                                    )
                                    Text(
                                        text = sc.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                    if (!eligible) {
                                        Text(
                                            text = "نیازمند ${sc.minPlayers.toFa()} تا ${sc.maxPlayers.toFa()} بازیکن",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.dangerLight,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            sound.playTick()
                            gentleWording = !gentleWording
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.secondaryLight.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mafia_gentle_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = if (gentleWording) "☕ لحن ملایم خانوادگی فعال است (شبرو / همسایه)" else "🕶️ لحن کلاسیک فعال است (مافیا / شهروند)",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            nightCuesEnabled = !nightCuesEnabled
                            if (nightCuesEnabled) {
                                sound.playTick()
                                sound.vibrateLight()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (nightCuesEnabled) palette.primaryLight.copy(alpha = 0.55f) else palette.borderAccent.copy(alpha = 0.3f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mafia_night_cues_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = if (nightCuesEnabled) "🔔 افکت صوتی و لرزش مراحل شب فعال است" else "🔕 مراحل شب بی‌صدا و بدون لرزش",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (nightCuesEnabled) palette.primaryLight else palette.textSecondary,
                            )
                        }
                    }

                    if (!canStartSelectedScenario) {
                        Text(
                            text = "برای این سناریو به ${scenario.minPlayers.toFa()} تا ${scenario.maxPlayers.toFa()} بازیکن نیاز است؛ تعداد فعلی: ${players.size.toFa()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Button(
                        enabled = canStartSelectedScenario,
                        onClick = {
                            sound.playTombak()
                            roleMap = MafiaLogic.dealRoles(players, scenario)
                            eliminatedIds.clear()
                            nightCount = 1
                            dealIdx = 0
                            armorIntact = true
                            sniperShotsLeft = 1
                            mayorVetoAvailable = true
                            scoresAwarded = false
                            winner = MafiaWinner.ONGOING
                            mafiaTargetId = null
                            doctorSaveId = null
                            detectiveTargetId = null
                            sniperTargetId = null
                            phase = MafiaPhase.DEAL_HANDOFF
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.textPrimary,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("mafia_start_deal_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("پخش مخفیانه‌ی نقش‌ها", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                MafiaPhase.DEAL_HANDOFF -> {
                    val target = players.getOrNull(dealIdx) ?: return@Column
                    SafeHandoffCard(
                        targetPlayerName = target.name,
                        targetPlayerAvatar = target.avatar,
                        subtitle = "فقط ${target.name} به صفحه نگاه کند تا نقش مخفی‌اش را ببیند.",
                        progressLabel = "بازیکن ${(dealIdx + 1).toFa()} از ${players.size.toFa()}",
                        buttonLabel = "من ${target.name} هستم — نمایش کارت",
                        accentColor = accent,
                        onReady = { phase = MafiaPhase.DEAL_REVEAL },
                        testTag = "mafia_handoff_ready_button",
                    )
                }

                MafiaPhase.DEAL_REVEAL -> {
                    val target = players.getOrNull(dealIdx) ?: return@Column
                    val role = roleMap[target.id] ?: MafiaRole.CITIZEN
                    Text(
                        text = "${target.avatar} ${target.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryLight,
                    )
                    HoldToRevealCard(
                        hiddenTitle = "کارت نقش مخفی",
                        hiddenHint = "انگشتت را نگه دار تا فقط خودت ببینی!",
                        accentColor = if (role.team == MafiaTeam.MAFIA) accent else palette.secondaryLight,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(role.emoji, fontSize = 56.sp)
                            Text(
                                text = role.displayTitle(gentleWording),
                                style = MaterialTheme.typography.displayMedium,
                                color = if (role.team == MafiaTeam.MAFIA) palette.dangerLight else palette.secondaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = role.displayDescription(gentleWording),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTick()
                            if (dealIdx + 1 < players.size) {
                                dealIdx++
                                phase = MafiaPhase.DEAL_HANDOFF
                            } else {
                                cueStep(strong = true)
                                phase = MafiaPhase.NIGHT_INTRO
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("mafia_next_deal_button"),
                    ) {
                        Text(
                            text = if (dealIdx + 1 < players.size) "دیدم — پاس به نفر بعد" else "همه نقش گرفتند — شروع شب اول!",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                MafiaPhase.NIGHT_INTRO -> {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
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
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = palette.primaryLight, modifier = Modifier.size(48.dp))
                            Text(
                                text = "شب ${nightCount.toFa()} فرا رسید!",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                            )
                            Text(
                                text = "همه‌ی جمع چشم‌ها را ببندند! گوشی را بدهید دست راوی (یا یک نفر بی‌طرف) تا مرحله‌به‌مرحله بیدارشان کند.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "افراد زنده: ${alivePlayers.size.toFa()} نفر${if (scenario == MafiaScenario.PRO) " • تیر تک‌تیرانداز: ${sniperShotsLeft.toFa()}" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            cueStep(strong = true)
                            mafiaTargetId = null
                            doctorSaveId = null
                            detectiveTargetId = null
                            sniperTargetId = null
                            phase = MafiaPhase.NIGHT_MAFIA
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.textPrimary),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("mafia_begin_night_button"),
                    ) {
                        Text("ادامه: نوبت ${if (gentleWording) "شبروها" else "مافیا"}", fontWeight = FontWeight.Bold)
                    }
                }

                MafiaPhase.NIGHT_MAFIA -> {
                    val mafiaLabel = if (gentleWording) "شبروها" else "مافیا"
                    NarratorStepCard(
                        emoji = "🕶️",
                        title = "بیدار شدن $mafiaLabel",
                        prompt = "راوی بگوید: «$mafiaLabel بیدار شوند، همدیگر را بشناسند و روی یک نفر برای خروج توافق کنند...»",
                        accent = accent,
                    )
                    PlayerTargetGrid(
                        players = alivePlayers,
                        selectedId = mafiaTargetId,
                        accent = accent,
                        onSelect = { mafiaTargetId = it; sound.playTick() },
                    )
                    Button(
                        onClick = { advanceFrom(MafiaPhase.NIGHT_MAFIA) },
                        enabled = mafiaTargetId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text("ثبت انتخاب و ادامه‌ی شب", fontWeight = FontWeight.Bold)
                    }
                }

                MafiaPhase.NIGHT_DOCTOR -> {
                    NarratorStepCard(
                        emoji = "🩺",
                        title = "بیدار شدن ${if (gentleWording) "پزشک محله" else "دکتر"}",
                        prompt = "راوی بگوید: «دکتر بیدار شود و یک نفر را برای محافظت امشب انتخاب کند...»",
                        accent = palette.success,
                    )
                    PlayerTargetGrid(
                        players = alivePlayers,
                        selectedId = doctorSaveId,
                        accent = palette.success,
                        onSelect = { doctorSaveId = it; sound.playTick() },
                    )
                    Button(
                        onClick = { advanceFrom(MafiaPhase.NIGHT_DOCTOR) },
                        enabled = doctorSaveId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.success, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text("ثبت محافظت و ادامه", fontWeight = FontWeight.Bold)
                    }
                }

                MafiaPhase.NIGHT_DETECTIVE -> {
                    NarratorStepCard(
                        emoji = "🔍",
                        title = "بیدار شدن ${if (gentleWording) "بازرس" else "کارآگاه"}",
                        prompt = "کارآگاه به یک نفر اشاره کند تا نتیجه روی صفحه نمایش داده شود:",
                        accent = palette.secondaryLight,
                    )
                    PlayerTargetGrid(
                        players = alivePlayers,
                        selectedId = detectiveTargetId,
                        accent = palette.secondaryLight,
                        onSelect = { detectiveTargetId = it; sound.playTick() },
                    )
                    if (detectiveTargetId != null) {
                        val suspectRole = roleMap[detectiveTargetId]
                        val isSus = MafiaLogic.isSuspiciousForDetective(suspectRole)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSus) accent.copy(alpha = 0.22f) else palette.success.copy(alpha = 0.18f),
                            border = BorderStroke(1.5.dp, if (isSus) accent else palette.success),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isSus) {
                                    "نتیجه‌ی استعلام: ❌ مشکوک! (${if (gentleWording) "شبرو" else "مافیا"})"
                                } else {
                                    "نتیجه‌ی استعلام: ✅ پاک (${if (gentleWording) "همسایه / عادی" else "شهروند"})"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                    Button(
                        onClick = { advanceFrom(MafiaPhase.NIGHT_DETECTIVE) },
                        enabled = detectiveTargetId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text(
                            text = if (hasLivingSniperWithShot) "ثبت استعلام و ادامه‌ی شب" else "صبح شد — اعلام نتیجه‌ی شب",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                MafiaPhase.NIGHT_SNIPER -> {
                    val sniperLabel = if (gentleWording) "نگهبان شب" else "تک‌تیرانداز"
                    NarratorStepCard(
                        emoji = "🎯",
                        title = "بیدار شدن $sniperLabel",
                        prompt = "فقط ۱ تیر در کل بازی دارد! اگر به ${if (gentleWording) "شبرو" else "مافیا"} بزند حذف می‌شود؛ اگر اشتباه بزند خودش حذف می‌شود!",
                        accent = palette.primaryLight,
                    )
                    PlayerTargetGrid(
                        players = alivePlayers,
                        selectedId = sniperTargetId,
                        accent = palette.primaryLight,
                        onSelect = { sniperTargetId = it; sound.playTick() },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                sniperTargetId = null
                                advanceFrom(MafiaPhase.NIGHT_SNIPER)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(54.dp).testTag("mafia_sniper_skip_button"),
                        ) {
                            Text("شلیک نمی‌کند")
                        }
                        Button(
                            onClick = { advanceFrom(MafiaPhase.NIGHT_SNIPER) },
                            enabled = sniperTargetId != null,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.textPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.2f).height(54.dp).testTag("mafia_sniper_fire_button"),
                        ) {
                            Text("ثبت شلیک و طلوع!", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                MafiaPhase.NIGHT_SUMMARY -> {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = palette.primaryLight, modifier = Modifier.size(48.dp))
                            Text("روز ${nightCount.toFa()} آغاز شد!", style = MaterialTheme.typography.headlineLarge, color = palette.primaryLight)
                            Text(
                                text = lastNightSummary,
                                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 26.sp),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (!finishIfWon()) {
                                secondsLeft = scenario.discussSeconds
                                timerRunning = true
                                phase = MafiaPhase.DAY_DISCUSS
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) {
                        Text("شروع گفت‌وگوی روز", fontWeight = FontWeight.Bold)
                    }
                }

                MafiaPhase.DAY_DISCUSS -> {
                    TimerPill(secondsLeft = secondsLeft, urgentThreshold = 15)
                    Text(
                        text = "جمع سرِ موضوع بحث کند! بازیکنان زنده: ${alivePlayers.size.toFa()} نفر",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (scenario == MafiaScenario.PRO) {
                        Text(
                            text = "زره: ${if (armorIntact) "سالم 🛡️" else "شکسته"} • تیر: ${sniperShotsLeft.toFa()} 🎯 • وتوی شهردار: ${if (mayorVetoAvailable) "آماده 🏛️" else "استفاده‌شده"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        alivePlayers.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = "${p.avatar} ${p.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { timerRunning = !timerRunning; sound.playTick() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerRunning) "مکث" else "ادامه")
                        }
                        Button(
                            onClick = {
                                timerRunning = false
                                cueStep(strong = true)
                                phase = MafiaPhase.DAY_VOTE
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.textPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.4f).height(52.dp).testTag("mafia_go_vote_button"),
                        ) {
                            Icon(Icons.Rounded.HowToVote, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("رأی‌گیری خروج", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                MafiaPhase.DAY_VOTE -> {
                    Text(
                        text = "جمع به خروج چه کسی رأی داد؟",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryLight,
                        textAlign = TextAlign.Center,
                    )
                    PlayerTargetGrid(
                        players = alivePlayers,
                        selectedId = null,
                        accent = accent,
                        onSelect = { targetId ->
                            sound.playBuzz()
                            if (nightCuesEnabled) sound.vibrateBuzzPattern()
                            eliminatedIds.add(targetId)
                            if (!finishIfWon()) {
                                nightCount++
                                cueStep(strong = true)
                                phase = MafiaPhase.NIGHT_INTRO
                            }
                        },
                    )
                    if (hasLivingMayorWithVeto) {
                        Button(
                            onClick = {
                                mayorVetoAvailable = false
                                if (nightCuesEnabled) {
                                    sound.playWin()
                                    sound.vibrateWinPattern()
                                }
                                nightCount++
                                phase = MafiaPhase.NIGHT_INTRO
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.secondary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("mafia_mayor_veto_button"),
                        ) {
                            Text("🏛️ لغو اخراج با وتوی ${if (gentleWording) "بزرگ محله" else "شهردار"} (۱ بار)", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            cueStep(strong = true)
                            nightCount++
                            phase = MafiaPhase.NIGHT_INTRO
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mafia_skip_vote_button"),
                    ) {
                        Text("امروز کسی خارج نشد — رفتن به شب بعدی")
                    }
                }

                MafiaPhase.GAME_OVER -> {
                    val citizenWon = winner == MafiaWinner.CITIZEN_WIN
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.5.dp, if (citizenWon) palette.success else accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (citizenWon) "🏆" else "🕶️", fontSize = 60.sp)
                            Text(
                                text = if (citizenWon) {
                                    "بردِ ${if (gentleWording) "تیم همسایه‌ها!" else "تیم شهروندان!"}"
                                } else {
                                    "بردِ ${if (gentleWording) "گروه شبروها!" else "تیم مافیا!"}"
                                },
                                style = MaterialTheme.typography.displayMedium,
                                color = if (citizenWon) palette.success else accent,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "امتیازهای برنده‌ها در جدول امشب ثبت شد!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        players.forEach { p ->
                            val r = roleMap[p.id] ?: MafiaRole.CITIZEN
                            val alive = p.id !in eliminatedIds
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, if (r.team == MafiaTeam.MAFIA) accent.copy(alpha = 0.6f) else palette.borderAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${p.avatar} ${p.name}${if (!alive) " (خارج‌شده)" else ""}", color = palette.textPrimary)
                                    Text("${r.emoji} ${r.displayTitle(gentleWording)}", color = if (r.team == MafiaTeam.MAFIA) accent else palette.secondaryLight, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            sound.playTombak()
                            onClearSession()
                            phase = MafiaPhase.SETUP
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.backgroundDeep),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("دست جدید!", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun NarratorStepCard(
    emoji: String,
    title: String,
    prompt: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.8.dp, accent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(emoji, fontSize = 42.sp)
            Text(title, style = MaterialTheme.typography.headlineMedium, color = accent, textAlign = TextAlign.Center)
            Text(prompt, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerTargetGrid(
    players: List<Player>,
    selectedId: String?,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: (String) -> Unit,
) {
    val palette = PatooghColors.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        players.forEach { p ->
            val selected = p.id == selectedId
            Surface(
                onClick = { onSelect(p.id) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) accent.copy(alpha = 0.25f) else palette.surface,
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) accent else palette.borderAccent.copy(alpha = 0.45f),
                ),
                modifier = Modifier.height(48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(p.avatar, fontSize = 18.sp)
                    Text(p.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                }
            }
        }
    }
}
