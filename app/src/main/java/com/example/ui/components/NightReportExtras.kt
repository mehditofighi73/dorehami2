package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.toFa
import com.example.data.Player
import com.example.data.ScoreNormalization
import com.example.ui.theme.PatooghColors

data class NightlyChallenge(
    val id: String,
    val title: String,
    val emoji: String,
)

val DEFAULT_NIGHTLY_CHALLENGES = listOf(
    NightlyChallenge(id = "best_memory", title = "بهترین خاطره", emoji = "📖"),
    NightlyChallenge(id = "funniest", title = "خنده‌دارترین لحظه", emoji = "😂"),
    NightlyChallenge(id = "taarof_king", title = "شاهِ تعارف امشب", emoji = "🫖"),
    NightlyChallenge(id = "bluff_master", title = "استاد بلوف", emoji = "🎭"),
)

@Composable
fun ScoreDistributionChart(
    players: List<Player>,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val ranked = remember(players) { players.sortedByDescending { it.score } }
    val normalized = remember(ranked) { ScoreNormalization.normalize(ranked) }
    val maxScore = remember(ranked) { ranked.maxOfOrNull { it.score }?.coerceAtLeast(1) ?: 1 }
    var showNormalized by remember { mutableStateOf(false) }
    if (ranked.isEmpty() || ranked.all { it.score <= 0 }) return

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("score_distribution_chart"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "نمودار امتیازهای امشب",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryLight,
                )
                Surface(
                    onClick = { showNormalized = !showNormalized },
                    shape = RoundedCornerShape(50.dp),
                    color = if (showNormalized) palette.secondary.copy(alpha = 0.25f) else palette.surfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (showNormalized) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("score_chart_normalize_toggle"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (showNormalized) "مقیاس ۱۰۰ ✓" else "امتیاز خام",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (showNormalized) palette.secondaryLight else palette.textSecondary,
                        )
                    }
                }
            }
            ranked.forEachIndexed { idx, p ->
                val displayedScore = if (showNormalized) (normalized[p.id] ?: 0) else p.score
                val targetFraction = if (showNormalized) {
                    (displayedScore.toFloat() / 100f).coerceIn(0f, 1f)
                } else {
                    (p.score.toFloat() / maxScore.toFloat()).coerceIn(0f, 1f)
                }
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    label = "score_bar_${p.id}",
                )
                val barColor = when (idx) {
                    0 -> palette.primary
                    1 -> palette.secondaryLight
                    2 -> palette.success
                    else -> palette.borderAccent
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${p.avatar} ${p.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(88.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.backgroundDeep.copy(alpha = 0.55f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction.coerceAtLeast(if (p.score > 0) 0.04f else 0f))
                                .height(14.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(barColor),
                        )
                    }
                    Text(
                        text = if (showNormalized) "${displayedScore.toFa()}%" else displayedScore.toFa(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = barColor,
                        modifier = Modifier.width(42.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightlyChallengesCard(
    players: List<Player>,
    selectedAwards: Map<String, String>,
    onSelectAward: (challengeTitle: String, playerId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    var activeChallenge by remember { mutableStateOf<NightlyChallenge?>(DEFAULT_NIGHTLY_CHALLENGES.firstOrNull()) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("nightly_challenges_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "چالش‌های شبانه و جایزه‌های جمع ✨",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.secondaryLight,
            )
            Text(
                text = "برای هر جایزه‌ی امشب، برنده‌اش را انتخاب کنید تا در متن کارنامه بیاید:",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DEFAULT_NIGHTLY_CHALLENGES.forEach { challenge ->
                    val isSelected = activeChallenge?.id == challenge.id
                    val winnerName = selectedAwards[challenge.title]?.let { winnerId ->
                        players.firstOrNull { it.id == winnerId }?.name
                    }
                    Surface(
                        onClick = { activeChallenge = challenge },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isSelected) palette.secondary.copy(alpha = 0.25f) else palette.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("challenge_chip_${challenge.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(challenge.emoji, fontSize = 15.sp)
                            Text(
                                text = if (winnerName != null) "${challenge.title}: $winnerName" else challenge.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || winnerName != null) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) palette.secondaryLight else palette.textPrimary,
                            )
                        }
                    }
                }
            }

            val current = activeChallenge
            if (current != null && players.isNotEmpty()) {
                Text(
                    text = "برنده‌ی «${current.title}» کیست؟",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryLight,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    players.forEach { p ->
                        val isWinner = selectedAwards[current.title] == p.id
                        Surface(
                            onClick = { onSelectAward(current.title, p.id) },
                            shape = RoundedCornerShape(50.dp),
                            color = if (isWinner) palette.primary else palette.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isWinner) palette.primaryLight else palette.borderAccent.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("award_player_${current.id}_${p.name}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${p.avatar} ${p.name}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isWinner) palette.backgroundDeep else palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
