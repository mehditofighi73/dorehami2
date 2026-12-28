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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ReportCardImageHelper
import com.example.core.SoundEngine
import com.example.core.getFunRankTitle
import com.example.core.toFa
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.ui.components.NightlyChallengesCard
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.ScoreDistributionChart
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@Composable
fun NightReportScreen(
    players: List<Player>,
    groupName: String = "جمع امشب",
    matchHistory: List<MatchRecord>,
    freshCardCount: Int,
    tonightStake: String = "",
    starScoringEnabled: Boolean = true,
    sound: SoundEngine,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenPenaltyWheel: (String?) -> Unit,
    onOpenHallOfFame: () -> Unit = {},
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = PatooghColors.current

    val ranked = remember(players) { players.sortedByDescending { it.score } }
    val champion = ranked.firstOrNull()
    val lastPlace = ranked.lastOrNull()
    val totalPoints = remember(players) { players.sumOf { it.score } }

    var selectedAwards by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val scoreLabel = if (starScoringEnabled) "ستاره" else "امتیاز"
    val reportText = remember(ranked, freshCardCount, totalPoints, selectedAwards, groupName, tonightStake, starScoringEnabled) {
        buildString {
            appendLine("🫖 کارنامه‌ی شب‌نشینی «پاتوق ۲» — $groupName")
            if (tonightStake.isNotBlank()) {
                appendLine("🎯 شرط امشب: $tonightStake")
            }
            appendLine("مجموع ${scoreLabel}‌های جمع: ${totalPoints.toFa()}")
            appendLine("────────────────")
            ranked.forEachIndexed { idx, p ->
                val badge = when (idx) {
                    0 -> "🥇"
                    1 -> "🥈"
                    2 -> "🥉"
                    else -> "☕"
                }
                val title = getFunRankTitle(p.score, isTopScorer = idx == 0 && p.score > 0, rankIndex = idx)
                appendLine("$badge ${p.avatar} ${p.name} — ${p.score.toFa()} $scoreLabel ($title)")
            }
            if (champion != null && champion.score > 0) {
                appendLine()
                appendLine("👑 قهرمان امشب: ${champion.name}!")
            }
            if (selectedAwards.isNotEmpty()) {
                appendLine()
                appendLine("✨ جایزه‌های چالش‌های شبانه:")
                selectedAwards.forEach { (challengeTitle, winnerId) ->
                    val winner = players.firstOrNull { it.id == winnerId }
                    if (winner != null) {
                        appendLine("• $challengeTitle: ${winner.avatar} ${winner.name}")
                    }
                }
            }
            if (freshCardCount > 0) {
                appendLine("✨ کارت‌های شخصی/اضافه‌شده: ${freshCardCount.toFa()}")
            }
            if (matchHistory.isNotEmpty()) {
                appendLine()
                appendLine("🎮 بازی‌های ثبت‌شده: ${matchHistory.size.toFa()} مسابقه")
                matchHistory.take(5).forEach { rec ->
                    appendLine("• ${rec.gameTitle}: برنده ${rec.winnerLabel} (${rec.scoreSummary})")
                }
            }
            appendLine()
            appendLine("شب‌نشینیِ توی گوشی — پاتوق ۲")
        }.trim()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "کارنامه‌ی امشب",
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
            // Champion Hero Card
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
                        if (champion != null && champion.score > 0) {
                            Text(
                                text = "سلطانِ امشب: ${champion.avatar} ${champion.name}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.primaryLight,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${getFunRankTitle(champion.score, true, 0)} • ${champion.score.toFa()} $scoreLabel",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.secondaryLight,
                            )
                        } else {
                            Text(
                                text = "هنوز امتیازی ثبت نشده!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.primaryLight,
                            )
                            Text(
                                text = "چند دور بازی کنید تا قهرمانِ امشب معلوم شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (tonightStake.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = palette.secondary.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, palette.secondaryLight),
                            ) {
                                Text(
                                    text = "🎯 شرط امشب: $tonightStake",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryLight,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            SummaryStatChip(label = if (starScoringEnabled) "کل ستاره‌ها" else "کل امتیازها", value = totalPoints.toFa())
                            SummaryStatChip(label = "هم‌نشین‌ها", value = players.size.toFa())
                            if (freshCardCount > 0) {
                                SummaryStatChip(label = "کارت اضافه", value = freshCardCount.toFa())
                            }
                        }
                    }
                }
            }

            // Share PNG Card + Copy & Share Text Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val ok = ReportCardImageHelper.shareReportImage(
                                context = context,
                                groupName = groupName,
                                players = players,
                                matchHistory = matchHistory,
                                freshCardCount = freshCardCount,
                                palette = palette,
                            )
                            if (ok) {
                                sound.playApplause()
                            } else {
                                Toast.makeText(context, "ساخت تصویر کارنامه ممکن نشد؛ از اشتراک متنی استفاده کنید.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("share_report_image_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اشتراک تصویر کارنامه در گروه 🖼️", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("کارنامه‌ی امشب", reportText))
                                Toast.makeText(context, "کارنامه‌ی امشب کپی شد!", Toast.LENGTH_SHORT).show()
                                sound.playTick()
                            },
                            border = BorderStroke(1.5.dp, palette.secondaryLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("copy_report_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.secondaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("کپی متن", color = palette.secondaryLight)
                        }
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری متنی کارنامه‌ی پاتوق"))
                                sound.playTick()
                            },
                            border = BorderStroke(1.5.dp, palette.primaryLight),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_report_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.primaryLight)
                            Spacer(Modifier.width(6.dp))
                            Text("اشتراک متن", color = palette.primaryLight)
                        }
                    }
                }
            }

            // Hall of fame of this group
            item {
                OutlinedButton(
                    onClick = onOpenHallOfFame,
                    border = BorderStroke(1.5.dp, palette.primaryLight),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("night_report_hall_of_fame_button"),
                ) {
                    Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = palette.primaryLight)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تالار افتخار این جمع 🏆",
                        color = palette.primaryLight,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            // Visual Score Distribution Bars
            if (totalPoints > 0) {
                item {
                    ScoreDistributionChart(players = ranked)
                }
            }

            // Nightly Challenges Selector
            item {
                NightlyChallengesCard(
                    players = players,
                    selectedAwards = selectedAwards,
                    onSelectAward = { challengeTitle, playerId ->
                        sound.playTick()
                        selectedAwards = if (selectedAwards[challengeTitle] == playerId) {
                            selectedAwards - challengeTitle
                        } else {
                            selectedAwards + (challengeTitle to playerId)
                        }
                    },
                )
            }

            // Ranked list
            itemsIndexed(ranked, key = { _, p -> p.id }) { idx, p ->
                val medal = when (idx) {
                    0 -> "🥇"
                    1 -> "🥈"
                    2 -> "🥉"
                    else -> (idx + 1).toFa()
                }
                val title = getFunRankTitle(p.score, isTopScorer = idx == 0 && p.score > 0, rankIndex = idx)
                val note = when {
                    idx == 0 && p.score > 0 -> "قهرمانِ بی‌رقیب دورهمی"
                    idx == ranked.lastIndex && ranked.size > 1 && p.score < (champion?.score ?: 0) -> "کاندیدای ویژه چرخ جریمه و چای‌ریزی!"
                    else -> "یارِ همیشه حاضر پاتوق"
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (idx == 0) palette.surfaceElevated else palette.surface,
                    border = BorderStroke(
                        if (idx == 0) 2.dp else 1.dp,
                        if (idx == 0) palette.primary else palette.borderAccent.copy(alpha = 0.35f)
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
                            Text(medal, fontSize = if (idx < 3) 20.sp else 15.sp, color = palette.primaryLight)
                        }
                        Text(p.avatar, fontSize = 26.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "$title • $note",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondaryLight,
                            )
                        }
                        Text(
                            text = "${p.score.toFa()}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.primary,
                        )
                    }
                }
            }

            // Friendly final wheel button for last place
            if (lastPlace != null && ranked.size > 1 && totalPoints > 0) {
                item {
                    OutlinedButton(
                        onClick = { onOpenPenaltyWheel(lastPlace.id) },
                        border = BorderStroke(1.5.dp, palette.dangerLight),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, tint = palette.dangerLight)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "جریمه‌ی آخرِ جدول (${lastPlace.avatar} ${lastPlace.name}) در چرخ جریمه",
                            color = palette.dangerLight,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            // Match History Section
            if (matchHistory.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = palette.secondaryLight)
                            Text(
                                text = "تاریخچه‌ی بازی‌های امشب (${matchHistory.size.toFa()})",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.secondaryLight,
                            )
                        }
                        OutlinedButton(
                            onClick = onClearHistory,
                            border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.5f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "پاک کردن تاریخچه",
                                tint = palette.dangerLight,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("پاک کردن", color = palette.dangerLight, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                itemsIndexed(matchHistory, key = { _, m -> m.id }) { _, rec ->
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
                                    text = rec.gameTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryLight,
                                )
                                Text(
                                    text = "🏆 ${rec.winnerLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.success,
                                )
                            }
                            if (rec.scoreSummary.isNotBlank()) {
                                Text(
                                    text = rec.scoreSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun SummaryStatChip(label: String, value: String) {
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
