package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.NewGamesBank
import com.example.data.PartyDuration
import com.example.data.PartyGroupType
import com.example.data.PartyMood
import com.example.data.PartyNightPlan
import com.example.data.PartyPlanner
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyPlannerScreen(
    players: List<Player>,
    activePlan: PartyNightPlan?,
    currentStageIndex: Int,
    recentGameTitles: List<String>,
    forbiddenWords: List<String>,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onSavePlan: (PartyNightPlan) -> Unit,
    onClearPlan: () -> Unit,
    onAdvanceStage: () -> Unit,
    onPlayGame: (GameId) -> Unit,
    onRotateForbiddenWords: () -> Unit,
    onOpenNightReport: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current

    var selectedGroup by remember { mutableStateOf(activePlan?.groupType ?: PartyGroupType.CLOSE_FRIENDS) }
    var selectedMood by remember { mutableStateOf(activePlan?.mood ?: PartyMood.LAUGH) }
    var selectedDuration by remember { mutableStateOf(activePlan?.duration ?: PartyDuration.MIN_60) }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "امشب با پاتوق",
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = onBack,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Forbidden Words side-challenge strip (works with zero permissions!)
            item {
                val activeWords = forbiddenWords.ifEmpty { NewGamesBank.forbiddenWordSets.first() }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.danger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "🚫 کلمه‌های ممنوعه‌ی امشب (جانبی)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.dangerLight,
                            )
                            OutlinedButton(
                                onClick = {
                                    sound.playTick()
                                    onRotateForbiddenWords()
                                },
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rotate_forbidden_words_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "تغییر کلمات ممنوعه",
                                    modifier = Modifier.size(16.dp),
                                    tint = palette.dangerLight,
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("عوض کن", style = MaterialTheme.typography.labelMedium, color = palette.dangerLight)
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            activeWords.forEach { w ->
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "«$w»",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "بدون نیاز به میکروفون! هرکس وسط دورهمی این ۳ کلمه را بگوید، جمع خطایش را حساب می‌کند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            if (activePlan == null) {
                // Hero header
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.5.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(palette.primary.copy(alpha = 0.22f), palette.surfaceElevated)
                                    )
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("✨🫖", fontSize = 40.sp)
                            Text(
                                text = "امشب رو بسپر به پاتوق!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "۳ تا سؤال کوتاه جواب بده تا یک برنامه‌ی کامل و مرحله‌ای برای ${players.size.toFa()} نفر بسازیم.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Step 1: Group type
                item {
                    SelectionCard(title = "۱. امشب چه جمعی داریم؟") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PartyGroupType.entries.forEach { item ->
                                ChoiceChipPill(
                                    label = "${item.emoji} ${item.label}",
                                    selected = selectedGroup == item,
                                    onClick = {
                                        sound.playTick()
                                        selectedGroup = item
                                    },
                                    testTag = "planner_group_${item.name.lowercase()}",
                                )
                            }
                        }
                    }
                }

                // Step 2: Mood
                item {
                    SelectionCard(title = "۲. حال‌وهوای امشب چیه؟") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PartyMood.entries.forEach { item ->
                                ChoiceChipPill(
                                    label = "${item.emoji} ${item.label}",
                                    selected = selectedMood == item,
                                    onClick = {
                                        sound.playTick()
                                        selectedMood = item
                                    },
                                    testTag = "planner_mood_${item.name.lowercase()}",
                                )
                            }
                        }
                    }
                }

                // Step 3: Duration
                item {
                    SelectionCard(title = "۳. چقدر وقت داریم؟") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PartyDuration.entries.forEach { item ->
                                ChoiceChipPill(
                                    label = item.label,
                                    selected = selectedDuration == item,
                                    onClick = {
                                        sound.playTick()
                                        selectedDuration = item
                                    },
                                    testTag = "planner_duration_${item.name.lowercase()}",
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val plan = PartyPlanner.buildPlan(
                                groupType = selectedGroup,
                                mood = selectedMood,
                                duration = selectedDuration,
                                playerCount = players.size,
                                recentGameTitles = recentGameTitles,
                            )
                            sound.playWin()
                            onSavePlan(plan)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("build_party_plan_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ساخت برنامه‌ی امشب! ✨",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            } else {
                // Active Plan Tracker
                val total = activePlan.stages.size.coerceAtLeast(1)
                val isFinished = currentStageIndex >= total
                val progress = (currentStageIndex.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = activePlan.headline,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryLight,
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = palette.primary,
                                trackColor = palette.backgroundDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                            Text(
                                text = if (isFinished) {
                                    "🎉 همه‌ی مراحل امشب تمام شد! وقتِ دیدن کارنامه‌ست!"
                                } else {
                                    "مرحله‌ی ${(currentStageIndex + 1).toFa()} از ${total.toFa()}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryLight,
                            )
                            Text(
                                text = activePlan.backgroundGameHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        sound.playTick()
                                        onPlayGame(GameId.SECRET_MISSION)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("planner_open_secret_mission_button"),
                                ) {
                                    Text("🕵️‍♂️ مأموریت مخفی", maxLines = 1, color = palette.secondaryLight)
                                }
                                OutlinedButton(
                                    onClick = {
                                        sound.playTick()
                                        onClearPlan()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .height(48.dp)
                                        .testTag("planner_reset_button"),
                                ) {
                                    Text("برنامه تازه", maxLines = 1, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                itemsIndexed(activePlan.stages, key = { _, s -> s.stepNumber }) { idx, stage ->
                    val isDone = idx < currentStageIndex
                    val isCurrent = idx == currentStageIndex
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isCurrent) palette.surfaceElevated else palette.surface.copy(alpha = if (isDone) 0.65f else 0.94f),
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = when {
                                isCurrent -> stage.gameId.accentColor
                                isDone -> palette.success.copy(alpha = 0.6f)
                                else -> palette.borderAccent.copy(alpha = 0.35f)
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(stage.gameId.accentColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isDone) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "انجام شد", tint = palette.success)
                                    } else {
                                        Text(stage.gameId.emoji, fontSize = 22.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${stage.stepNumber.toFa()}. ${stage.gameId.title}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCurrent) palette.primaryLight else palette.textPrimary,
                                    )
                                    Text(
                                        text = "${stage.stageRole} • حدود ${stage.estimatedMinutes.toFa()} دقیقه",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = stage.gameId.accentColor,
                                    )
                                }
                            }
                            Text(
                                text = stage.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                            if (isCurrent) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onPlayGame(stage.gameId) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = stage.gameId.accentColor,
                                            contentColor = palette.backgroundDeep,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(50.dp)
                                            .testTag("planner_play_current_stage_button"),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("شروع این مرحله", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            sound.playTick()
                                            onAdvanceStage()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(50.dp)
                                            .testTag("planner_skip_stage_button"),
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null)
                                        Spacer(Modifier.width(2.dp))
                                        Text("مرحله بعد")
                                    }
                                }
                            }
                        }
                    }
                }

                if (isFinished) {
                    item {
                        Button(
                            onClick = onOpenNightReport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.secondary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("planner_open_report_button"),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("دیدن کارنامه و اهدای لقب‌ها!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SelectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryLight,
            )
            content()
        }
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) palette.primary else palette.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.primaryLight else palette.borderAccent.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = if (selected) palette.backgroundDeep else palette.textPrimary,
            )
        }
    }
}
