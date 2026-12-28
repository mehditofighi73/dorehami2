package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.toFa
import com.example.data.HallOfFame
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

/**
 * «تالار افتخار» of the active saved group: overall champion, most recorded
 * wins, the group's favourite game and the latest titles — all derived from
 * the group's real scores and match history (see [HallOfFame]).
 */
@Composable
fun HallOfFameScreen(
    players: List<Player>,
    groupName: String = "جمع امشب",
    matchHistory: List<MatchRecord>,
    starScoringEnabled: Boolean = true,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenGamesList: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = PatooghColors.current
    val summary = remember(players, matchHistory) { HallOfFame.summarize(players, matchHistory) }
    val scoreLabel = if (starScoringEnabled) "ستاره" else "امتیاز"
    val shareText = remember(groupName, summary, starScoringEnabled) {
        HallOfFame.shareText(groupName, summary, starScoringEnabled)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "تالار افتخار 🏆",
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Champion hero / inviting empty state
            item {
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
                                    listOf(
                                        palette.primary.copy(alpha = 0.24f),
                                        palette.surfaceElevated,
                                        palette.secondary.copy(alpha = 0.14f),
                                    )
                                )
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("🏆", fontSize = 54.sp)
                        Text(
                            text = "تالار افتخار «$groupName»",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryLight,
                            textAlign = TextAlign.Center,
                        )
                        when {
                            summary.champions.isNotEmpty() -> {
                                val names = summary.champions.joinToString(" و ") { "${it.avatar} ${it.name}" }
                                Text(
                                    text = if (summary.champions.size > 1) {
                                        "قهرمان‌های کلی: $names"
                                    } else {
                                        "قهرمان کلی: $names"
                                    },
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "${summary.championScore.toFa()} $scoreLabel • تاج پاتوق فعلاً دست اوست! 👑",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.secondaryLight,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            summary.totalMatches > 0 -> {
                                Text(
                                    text = "تاج قهرمانی هنوز صاحب ندارد!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.primaryLight,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "بازی‌ها ثبت شده‌اند، ولی هنوز امتیازی روی تابلو نیست؛ دور بعدی تاج را معلوم می‌کند.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            else -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("hall_of_fame_empty_state"),
                                ) {
                                    Text(
                                        text = "این تالار هنوز خالی است… ولی چه خالیِ پرامیدی! ✨",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.primaryLight,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "هنوز هیچ مسابقه‌ای برای این جمع ثبت نشده. اولین بازی را شروع کنید؛ " +
                                            "برنده‌اش اسمش را همین‌جا، بالای تالار، می‌بیند و جمع تا مدت‌ها یادش می‌ماند! 🫖",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = onOpenGamesList,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.primary,
                                            contentColor = palette.backgroundDeep,
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("hall_of_fame_start_game_button"),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("شروع اولین بازی و ثبت افتخار", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (summary.totalMatches > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 6.dp),
                            ) {
                                HonorStatChip(label = "مسابقه‌ی ثبت‌شده", value = summary.totalMatches.toFa())
                                HonorStatChip(label = "بازی مختلف", value = summary.distinctGames.toFa())
                                HonorStatChip(label = "هم‌نشین‌ها", value = players.size.toFa())
                            }
                        }
                    }
                }
            }

            if (!summary.isEmpty) {
                // Awards derived from the recorded history
                if (summary.mostWins.isNotEmpty()) {
                    item {
                        val names = summary.mostWins.joinToString(" و ") {
                            "${it.player.avatar} ${it.player.name}"
                        }
                        AwardCard(
                            icon = Icons.Rounded.Star,
                            title = "پرافتخارترین",
                            headline = names,
                            detail = "${summary.mostWins.first().wins.toFa()} برد ثبت‌شده در تاریخچه‌ی این جمع 🎖️",
                        )
                    }
                }
                if (summary.favoriteGames.isNotEmpty()) {
                    item {
                        AwardCard(
                            icon = Icons.Rounded.SportsEsports,
                            title = "بازی محبوب جمع",
                            headline = summary.favoriteGames.joinToString(" و "),
                            detail = "${summary.favoriteGamePlays.toFa()} بار برای این جمع بازی شده؛ " +
                                "انگار پاتوق بدون آن کامل نمی‌شود! 🎲",
                        )
                    }
                }
                summary.latest?.let { latest ->
                    item {
                        AwardCard(
                            icon = Icons.Rounded.Whatshot,
                            title = "آخرین قهرمان",
                            headline = latest.winnerLabel,
                            detail = "در «${latest.gameTitle}»" +
                                if (latest.scoreSummary.isNotBlank()) " • ${latest.scoreSummary}" else "",
                        )
                    }
                }

                // Standings: every current player by recorded wins, then score
                if (summary.standings.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.secondaryLight)
                            Text(
                                text = "جدول افتخار هم‌نشین‌ها",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.secondaryLight,
                            )
                        }
                    }
                    itemsIndexed(summary.standings, key = { _, honor -> honor.player.id }) { idx, honor ->
                        val player = honor.player
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (idx == 0 && honor.wins > 0) palette.surfaceElevated else palette.surface,
                            border = BorderStroke(
                                if (idx == 0 && honor.wins > 0) 2.dp else 1.dp,
                                if (idx == 0 && honor.wins > 0) {
                                    palette.primary
                                } else {
                                    palette.borderAccent.copy(alpha = 0.35f)
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = when (idx) {
                                            0 -> "🥇"
                                            1 -> "🥈"
                                            2 -> "🥉"
                                            else -> (idx + 1).toFa()
                                        },
                                        fontSize = if (idx < 3) 20.sp else 15.sp,
                                        color = palette.primaryLight,
                                    )
                                }
                                Text(player.avatar, fontSize = 26.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = when {
                                            honor.wins > 0 -> "${honor.wins.toFa()} برد ثبت‌شده"
                                            summary.totalMatches > 0 -> "هنوز بردی به نامش ثبت نشده؛ نوبتش می‌رسد!"
                                            else -> "در انتظار اولین افتخار"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.secondaryLight,
                                    )
                                }
                                Text(
                                    text = "${player.score.toFa()} $scoreLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                    if (summary.unattributedWins > 0) {
                        item {
                            Text(
                                text = "🎉 ${summary.unattributedWins.toFa()} برد هم به نام تیم‌ها یا کل جمع ثبت شده؛ " +
                                    "افتخار مشترک، شیرینی‌اش بیشتر است!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Recent titles
                if (summary.recentTitles.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = palette.secondaryLight)
                            Text(
                                text = "عنوان‌های اخیر",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.secondaryLight,
                            )
                        }
                    }
                    itemsIndexed(summary.recentTitles, key = { _, record -> record.id }) { _, record ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = record.gameTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryLight,
                                    )
                                    Text(
                                        text = "🏆 ${record.winnerLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.success,
                                    )
                                }
                                if (record.scoreSummary.isNotBlank()) {
                                    Text(
                                        text = record.scoreSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Share / copy the honours summary
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    type = "text/plain"
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "اشتراک‌گذاری تالار افتخار پاتوق"),
                                )
                                sound.playApplause()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("hall_of_fame_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("اشتراک تالار افتخار", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("تالار افتخار", shareText))
                                Toast.makeText(context, "تالار افتخار کپی شد!", Toast.LENGTH_SHORT).show()
                                sound.playTick()
                            },
                            border = BorderStroke(1.5.dp, palette.secondaryLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("hall_of_fame_copy_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("کپی متن", color = palette.secondaryLight)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun AwardCard(icon: ImageVector, title: String, headline: String, detail: String) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.primaryLight, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryLight,
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun HonorStatChip(label: String, value: String) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.backgroundDeep.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = palette.primaryLight)
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        }
    }
}
