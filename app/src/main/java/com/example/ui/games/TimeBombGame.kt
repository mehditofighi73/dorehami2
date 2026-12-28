package com.example.ui.games

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.NewGamesBank
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class BombPhase { READY, TICKING, BOOM, GAME_OVER }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBombGame(
    players: List<Player>,
    drawCategory: () -> String = { NewGamesBank.timeBombCategories.random() },
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddScore: (String, Int) -> Unit,
    onRecordMatch: (gameTitle: String, winnerLabel: String, scoreSummary: String) -> Unit,
    savedSessionPayload: String? = null,
    onSaveSession: (String) -> Unit = {},
    onClearSession: () -> Unit = {},
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    val accent = GameId.TIME_BOMB.accentColor

    // Restored once from the on-device resumable slot. The hidden fuse is
    // never persisted: a round interrupted mid-tick resumes at READY with
    // the same lives, category and holder. Corrupt data fails safe.
    val restored = remember {
        runCatching {
            val o = JSONObject(savedSessionPayload ?: return@runCatching null)
            val livesObj = o.optJSONObject("lives") ?: return@runCatching null
            val restoredLives = players.associate { player ->
                player.id to livesObj.optInt(player.id, 3).coerceIn(0, 3)
            }
            if (restoredLives.values.all { it == 3 }) return@runCatching null
            if (restoredLives.values.count { it > 0 } < 2) return@runCatching null
            o to restoredLives
        }.getOrNull()
    }

    val lives = remember(players) {
        mutableStateMapOf<String, Int>().apply {
            players.forEach { put(it.id, restored?.second?.get(it.id) ?: 3) }
        }
    }
    var holderIdx by remember { mutableIntStateOf((restored?.first?.optInt("holderIdx", 0) ?: 0).coerceAtLeast(0)) }
    var currentCategory by remember {
        mutableStateOf(restored?.first?.optString("category")?.takeIf { it.isNotBlank() } ?: drawCategory())
    }
    var phase by remember {
        mutableStateOf(
            if (restored?.first?.optString("phase") == BombPhase.BOOM.name) BombPhase.BOOM else BombPhase.READY
        )
    }
    var roundToken by remember { mutableIntStateOf(0) }
    var blastedPlayer by remember {
        mutableStateOf(players.firstOrNull { it.id == restored?.first?.optString("blastedPlayerId") })
    }

    // Persist once a life has been lost (merely opening the game must not
    // replace another game's saved round); finishing clears the slot.
    LaunchedEffect(phase, holderIdx, currentCategory, lives.toMap(), blastedPlayer) {
        when {
            phase == BombPhase.GAME_OVER -> onClearSession()
            lives.values.any { it < 3 } -> {
                val livesObj = JSONObject()
                lives.forEach { (k, v) -> livesObj.put(k, v) }
                onSaveSession(
                    JSONObject()
                        .put("lives", livesObj)
                        .put("holderIdx", holderIdx)
                        .put("category", currentCategory)
                        .put("phase", if (phase == BombPhase.BOOM) BombPhase.BOOM.name else BombPhase.READY.name)
                        .put("blastedPlayerId", blastedPlayer?.id ?: "")
                        .toString()
                )
            }
        }
    }

    val alivePlayers = players.filter { (lives[it.id] ?: 0) > 0 }
    val currentHolder = alivePlayers.getOrNull(holderIdx % alivePlayers.size.coerceAtLeast(1))

    LaunchedEffect(phase, roundToken) {
        if (phase != BombPhase.TICKING) return@LaunchedEffect
        val durationMs = Random.nextLong(12_000L, 34_000L)
        val deadline = SystemClock.elapsedRealtime() + durationMs
        while (true) {
            val remaining = deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                sound.playKettleWhistle()
                val victim = alivePlayers.getOrNull(holderIdx % alivePlayers.size.coerceAtLeast(1))
                blastedPlayer = victim
                if (victim != null) {
                    val left = ((lives[victim.id] ?: 1) - 1).coerceAtLeast(0)
                    lives[victim.id] = left
                }
                val survivors = players.filter { (lives[it.id] ?: 0) > 0 }
                if (survivors.size <= 1) {
                    val winner = survivors.firstOrNull()
                    if (winner != null) {
                        onAddScore(winner.id, 8)
                        onRecordMatch("بمب ساعتی", winner.name, "آخرین بازمانده (+۸ امتیاز)")
                    }
                    sound.playApplause()
                    phase = BombPhase.GAME_OVER
                } else {
                    phase = BombPhase.BOOM
                }
                break
            }
            sound.playTick()
            val tickDelay = when {
                remaining < 4_000L -> 220L
                remaining < 9_000L -> 420L
                else -> 750L
            }
            delay(tickDelay)
        }
    }

    val pulse = rememberInfiniteTransition(label = "bomb_pulse")
    val bombScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (phase == BombPhase.TICKING) 1.15f else 1.03f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "bomb_scale",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "بمب ساعتی",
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
            // Lives strip — renders ALL players cleanly (no take(6) cutoff)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                players.forEach { p ->
                    val hp = lives[p.id] ?: 0
                    val isHolding = currentHolder?.id == p.id && phase == BombPhase.TICKING
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isHolding) accent.copy(alpha = 0.25f) else palette.surface,
                        border = BorderStroke(
                            if (isHolding) 2.dp else 1.dp,
                            if (isHolding) accent else palette.borderAccent.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.width(84.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(p.avatar, fontSize = 20.sp)
                            Text(p.name, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
                            Text(if (hp > 0) "❤️".repeat(hp) else "💀", fontSize = 10.sp)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(2.dp, if (phase == BombPhase.BOOM) palette.dangerLight else accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (phase == BombPhase.BOOM) "💥" else "💣",
                        fontSize = 72.sp,
                        modifier = Modifier.scale(if (phase == BombPhase.TICKING) bombScale else 1f),
                    )
                    when (phase) {
                        BombPhase.READY -> {
                            Text("موضوع این دور:", style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(
                                text = currentCategory,
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "تایمر مخفیه! بعد از گفتن جواب غیرتکراری سریع دکمه‌ی «پاس بده» رو بزن و گوشی رو بده نفر بعد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        BombPhase.TICKING -> {
                            Text(
                                text = "گوشی دستِ ${currentHolder?.avatar.orEmpty()} ${currentHolder?.name.orEmpty()}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text(
                                text = currentCategory,
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "تیک تاک... زمان مخفیه! سریع جواب بده!",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.dangerLight,
                            )
                        }
                        BombPhase.BOOM -> {
                            Text(
                                text = "بوووم! ترکید دستِ ${blastedPlayer?.avatar.orEmpty()} ${blastedPlayer?.name.orEmpty()}!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.dangerLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "جان‌های باقی‌مانده: ${(lives[blastedPlayer?.id] ?: 0).toFa()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                        }
                        BombPhase.GAME_OVER -> {
                            val winner = alivePlayers.firstOrNull()
                            Text(
                                text = "🏆 قهرمان: ${winner?.avatar.orEmpty()} ${winner?.name.orEmpty()}!",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "تنها بازمانده‌ی انفجار! (+۸ امتیاز ثبت شد)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.success,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            when (phase) {
                BombPhase.READY -> Button(
                    onClick = {
                        sound.playTombak()
                        roundToken++
                        phase = BombPhase.TICKING
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = palette.textPrimary,
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("bomb_start_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("روشن کردن بمب!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                BombPhase.TICKING -> Button(
                    onClick = {
                        sound.playTombak()
                        holderIdx = (holderIdx + 1) % alivePlayers.size.coerceAtLeast(1)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .testTag("bomb_pass_button"),
                ) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("جواب دادم — پاس به نفر بعد!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                BombPhase.BOOM -> Button(
                    onClick = {
                        currentCategory = drawCategory()
                        holderIdx = (holderIdx + 1) % alivePlayers.size.coerceAtLeast(1)
                        roundToken++
                        phase = BombPhase.READY
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("bomb_next_round_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("دور بعدی با موضوع تازه!", fontWeight = FontWeight.Bold)
                }
                BombPhase.GAME_OVER -> Button(
                    onClick = {
                        onClearSession()
                        players.forEach { lives[it.id] = 3 }
                        currentCategory = drawCategory()
                        holderIdx = 0
                        blastedPlayer = null
                        phase = BombPhase.READY
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.secondary,
                        contentColor = palette.backgroundDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Text("شروع مجدد بازی!", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
