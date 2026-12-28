package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.getFunRankTitle
import com.example.core.toFa
import com.example.data.GameId
import com.example.data.Player
import com.example.data.StarScoring
import com.example.ui.components.AnimatedSamovar
import com.example.ui.components.NaqqalBanner
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    players: List<Player>,
    activeGroupName: String = "جمع امشب",
    customCardCount: Int = 0,
    hostPlayer: Player? = null,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    aiFeaturesEnabled: Boolean = false,
    starScoringEnabled: Boolean = true,
    goldenRoundEnabled: Boolean = false,
    tonightStake: String = "",
    naqqalLine: String,
    sound: SoundEngine,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onToggleVibration: () -> Unit,
    onToggleAiFeatures: () -> Unit = {},
    onToggleStarScoring: () -> Unit = {},
    onToggleGoldenRound: () -> Unit = {},
    onSetTonightStake: (String) -> Unit = {},
    onAdvanceHost: () -> Unit = {},
    onQuickMatch: () -> Unit = {},
    onOpenGamesList: () -> Unit = {},
    onOpenPartyPlanner: () -> Unit = {},
    onCycleHostPersona: () -> Unit = {},
    hostBannerTitle: String = "🫖 میرزا پاتوق می‌گه: (لمس برای تغییر لحن)",
    hasActivePartyPlan: Boolean = false,
    onOpenPlayers: () -> Unit,
    onOpenCustomCards: () -> Unit,
    onOpenPenaltyWheel: () -> Unit,
    onOpenNightReport: () -> Unit,
    onOpenHallOfFame: () -> Unit = {},
    onSelectGame: (GameId) -> Unit,
    resumableGameTitle: String? = null,
    resumableGameEmoji: String = "▶️",
    onResumeSession: () -> Unit = {},
    onDiscardSession: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val leader = players.maxByOrNull { it.score }
    val totalGames = GameId.entries.size
    val scoreUnit = if (starScoringEnabled) "⭐" else "امتیاز"

    // Curated 2 hero cards + 4 quick-pick chips (the 6 core party hits!)
    val suggestions = remember(players.size) {
        val primary = if (players.size >= 4) GameId.MAFIA_NARRATOR else GameId.TIME_BOMB
        listOf(primary, GameId.SHAHNAMEH_TONIGHT)
    }
    val quickPicks = remember(players.size) {
        val first = if (players.size >= 4) GameId.TIME_BOMB else GameId.MAFIA_NARRATOR
        listOf(first, GameId.PANTOMIME, GameId.UNINVITED_GUEST, GameId.TAAROF_BATTLE)
    }

    val scope = rememberCoroutineScope()
    var showStarterPicker by remember { mutableStateOf(false) }
    var showStakeDialog by remember { mutableStateOf(false) }
    var customStakeInput by remember(tonightStake) { mutableStateOf(tonightStake) }
    var isRollingStarter by remember { mutableStateOf(false) }
    var highlightedPlayer by remember { mutableStateOf<Player?>(null) }
    var finalStarter by remember { mutableStateOf<Player?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        val topTitle = when (themeMode) {
            AppThemeMode.YALDA -> "پاتوقِ شب یلدا 🍉"
            AppThemeMode.NOWRUZ -> "پاتوقِ نوروزی 🌱"
            AppThemeMode.SADEH -> "پاتوقِ جشن سده 🔥"
            AppThemeMode.BLACKOUT -> "پاتوقِ شب خاموشی 🕯️"
            AppThemeMode.GHAHVEKHANEH -> "پاتوق شبانه 🫖"
        }
        PatooghTopBar(
            title = topTitle,
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = null,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
            onAbout = onOpenAbout,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Compact, elegant Hero
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedSamovar(modifier = Modifier.size(124.dp))
                    Text(
                        text = "پاتوق ۲",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                        color = palette.primary,
                    )
                    Text(
                        text = "شب‌نشینیِ توی گوشی • ${activeGroupName} (${players.size.toFa()} نفر)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    if (hostPlayer != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onAdvanceHost,
                                shape = RoundedCornerShape(50.dp),
                                color = palette.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_host_rotation_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "تغییر میزبان",
                                        tint = palette.primaryLight,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "میزبان: ${hostPlayer.avatar} ${hostPlayer.name}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                onClick = { showStakeDialog = true },
                                shape = RoundedCornerShape(50.dp),
                                color = if (tonightStake.isNotBlank()) palette.secondary.copy(alpha = 0.2f) else palette.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (tonightStake.isNotBlank()) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_tonight_stake_chip"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (tonightStake.isNotBlank()) "شرط: $tonightStake" else "امشب سر چی؟ 🎯",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (tonightStake.isNotBlank()) palette.secondaryLight else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Resume an in-progress round saved before the app was closed.
            if (resumableGameTitle != null) {
                item {
                    Surface(
                        onClick = onResumeSession,
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(2.dp, palette.primary),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_resume_session_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(resumableGameEmoji, fontSize = 30.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ادامهٔ دور قبلی: $resumableGameTitle",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryLight,
                                )
                                Text(
                                    text = "دور نیمه‌کاره روی همین گوشی ذخیره شده؛ از همان‌جا ادامه بدهید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            TextButton(
                                onClick = onDiscardSession,
                                modifier = Modifier.testTag("home_discard_session_button"),
                            ) {
                                Text("حذف دور", color = palette.dangerLight)
                            }
                        }
                    }
                }
            }

            // Primary Hero Card: «امشب رو بسپر به پاتوق!»
            item {
                Surface(
                    onClick = onOpenPartyPlanner,
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.secondaryLight),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_party_planner_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        palette.secondary.copy(alpha = 0.28f),
                                        palette.surfaceElevated,
                                        palette.primary.copy(alpha = 0.18f),
                                    )
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(palette.secondary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.secondaryLight,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasActivePartyPlan) "ادامه‌ی برنامه‌ی امشب" else "امشب رو بسپر به پاتوق!",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryLight,
                            )
                            Text(
                                text = "میرزا بازی‌ها رو بر اساس جمع و وقتتون می‌چینه",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = palette.secondaryLight,
                        )
                    }
                }
            }

            // Main Games Hub Button + Quick Match
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onOpenGamesList,
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.8.dp, palette.primary),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(66.dp)
                            .testTag("home_open_games_list_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = "همهٔ بازی‌ها",
                                    tint = palette.primaryLight,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "همهٔ بازی‌ها",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryLight,
                                )
                                Text(
                                    text = "${totalGames.toFa()} بازی برای هر سلیقه‌ای",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = palette.primaryLight,
                            )
                        }
                    }

                    Surface(
                        onClick = onQuickMatch,
                        shape = RoundedCornerShape(22.dp),
                        color = palette.primary,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(66.dp)
                            .testTag("home_quick_match_button"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "یه بازی فوری",
                                tint = palette.backgroundDeep,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "یه بازی فوری بزن!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.backgroundDeep,
                            )
                        }
                    }
                }
            }

            // Mirza Patogh Smart Host Banner
            item {
                NaqqalBanner(
                    text = naqqalLine,
                    hostTitle = hostBannerTitle,
                    onClick = onCycleHostPersona,
                )
            }

            // Curated Suggestions Section (just 2 crisp picks!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "پیشنهاد میرزا برای امشب",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryLight,
                        )
                        TextButton(
                            onClick = onOpenGamesList,
                            modifier = Modifier.testTag("home_see_all_games_button"),
                        ) {
                            Text("همه‌ی بازی‌ها", color = palette.secondaryLight)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        suggestions.forEach { game ->
                            SuggestionMiniCard(
                                game = game,
                                badgeText = if (game == GameId.MAFIA_NARRATOR) "جدید 🔥" else if (game == GameId.SHAHNAMEH_TONIGHT) "ویژه" else "داغ",
                                onClick = { onSelectGame(game) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    // 4 crisp quick picks to round out the 6 core favorites
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickPicks.forEach { game ->
                            Surface(
                                onClick = { onSelectGame(game) },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_quick_${game.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(game.emoji, fontSize = 14.sp)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = game.title.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact 2x2 Quick Tools Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "بساط دورهمی",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryLight,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ToolShortcutCard(
                            icon = Icons.Rounded.Groups,
                            title = "بازیکن‌ها و جمع‌ها",
                            subtitle = if (leader != null && leader.score > 0) {
                                "صدر: ${leader.avatar} ${leader.name}"
                            } else {
                                "$activeGroupName (${players.size.toFa()})"
                            },
                            accent = palette.secondaryLight,
                            onClick = onOpenPlayers,
                            testTag = "open_players_button",
                            modifier = Modifier.weight(1f),
                        )
                        ToolShortcutCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "کارنامه‌ی امشب",
                            subtitle = "کارنامه رو قاب بگیر و بفرست گروه",
                            accent = palette.primaryLight,
                            onClick = onOpenNightReport,
                            testTag = "home_night_report_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ToolShortcutCard(
                            icon = Icons.Rounded.Casino,
                            title = "چرخ جریمه",
                            subtitle = "جرئت یا حقیقت (۴۰)",
                            accent = palette.dangerLight,
                            onClick = onOpenPenaltyWheel,
                            testTag = "open_penalty_wheel_button",
                            modifier = Modifier.weight(1f),
                        )
                        ToolShortcutCard(
                            icon = Icons.Rounded.MilitaryTech,
                            title = "تالار افتخار",
                            subtitle = "قهرمان‌ها و رکوردهای جمع",
                            accent = palette.primaryLight,
                            onClick = onOpenHallOfFame,
                            testTag = "home_hall_of_fame_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ToolShortcutCard(
                            icon = Icons.Rounded.QrCode2,
                            title = "کارت‌سازی و QR",
                            subtitle = if (customCardCount > 0) {
                                "${customCardCount.toFa()} کارت شخصی"
                            } else {
                                "کارت‌های خودتون رو بسازید"
                            },
                            accent = palette.success,
                            onClick = onOpenCustomCards,
                            testTag = "open_custom_cards_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Minimal Bottom Settings & Starter Spinner Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            if (players.isNotEmpty()) {
                                showStarterPicker = true
                                finalStarter = null
                                highlightedPlayer = players.first()
                                isRollingStarter = true
                                scope.launch {
                                    repeat(14) { step ->
                                        highlightedPlayer = players.random()
                                        sound.playTick()
                                        delay(55L + step * 16L)
                                    }
                                    val chosen = players.random()
                                    highlightedPlayer = chosen
                                    finalStarter = chosen
                                    isRollingStarter = false
                                    sound.playApplause()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("home_random_starter_button"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "قرعه‌کشی شروع‌کننده",
                                tint = palette.primaryLight,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("کی شروع کنه؟", style = MaterialTheme.typography.labelLarge, color = palette.primaryLight)
                        }
                    }
                    Surface(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(50.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_theme_chip"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(themeMode.emoji, fontSize = 15.sp)
                            Spacer(Modifier.width(4.dp))
                            Text(themeMode.persianTitle, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1)
                        }
                    }
                    Surface(
                        onClick = onToggleVibration,
                        shape = RoundedCornerShape(50.dp),
                        color = if (vibrationEnabled) palette.secondary.copy(alpha = 0.2f) else palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (vibrationEnabled) palette.secondaryLight else palette.textSecondary.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .semantics {
                                stateDescription = if (vibrationEnabled) "ویبره روشن" else "ویبره خاموش"
                            }
                            .testTag("home_vibration_chip"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = if (vibrationEnabled) "خاموش کردن ویبره" else "روشن کردن ویبره",
                                tint = if (vibrationEnabled) palette.secondaryLight else palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Fair Star Scoring + Optional AI toggle row (offline-first defaults!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onToggleStarScoring,
                        shape = RoundedCornerShape(50.dp),
                        color = if (starScoringEnabled) palette.primary.copy(alpha = 0.16f) else palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (starScoringEnabled) palette.primary else palette.borderAccent.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .semantics {
                                stateDescription = if (starScoringEnabled) {
                                    "امتیاز ستاره‌ای روشن"
                                } else {
                                    "امتیاز عددی خام"
                                }
                            }
                            .testTag("home_star_scoring_chip"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = if (starScoringEnabled) "⭐ امتیاز ستاره‌ای (عادلانه)" else "🔢 امتیاز عددی خام",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (starScoringEnabled) palette.primaryLight else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleAiFeatures,
                        shape = RoundedCornerShape(50.dp),
                        color = if (aiFeaturesEnabled) palette.secondary.copy(alpha = 0.18f) else palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (aiFeaturesEnabled) palette.secondaryLight else palette.textSecondary.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .semantics {
                                stateDescription = if (aiFeaturesEnabled) {
                                    "دکمه‌های AI روشن"
                                } else {
                                    "حالت تمام‌آفلاین"
                                }
                            }
                            .testTag("home_ai_toggle_chip"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = if (aiFeaturesEnabled) "✨ دستیار هوشمند روشنه" else "📴 حالت تمام‌آفلاین؛ بی‌نیاز از اینترنت",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (aiFeaturesEnabled) palette.secondaryLight else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Optional Golden Round (2x catch-up multiplier for next game only)
            item {
                Surface(
                    onClick = onToggleGoldenRound,
                    shape = RoundedCornerShape(50.dp),
                    color = if (goldenRoundEnabled) palette.primary.copy(alpha = 0.24f) else palette.surface,
                    border = BorderStroke(
                        if (goldenRoundEnabled) 1.5.dp else 1.dp,
                        if (goldenRoundEnabled) palette.primaryLight else palette.borderAccent.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics {
                            stateDescription = if (goldenRoundEnabled) "دور طلایی فعال" else "دور طلایی غیرفعال"
                        }
                        .testTag("home_golden_round_chip"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = if (goldenRoundEnabled) {
                                "✨ دور طلایی روشنه: امتیاز بازی بعدی دوبرابر می‌شه! (فقط یک بار)"
                            } else {
                                "✨ دور طلایی رو روشن کن (امتیاز بازی بعدی دوبرابر، برای جبران)"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (goldenRoundEnabled) palette.primaryLight else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Quiet leader strip only when a game has been scored
            if (leader != null && leader.score > 0) {
                item {
                    val rankTitle = getFunRankTitle(leader.score, isTopScorer = true, rankIndex = 0)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(leader.avatar, fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "پیشرو امشب: ${leader.name}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = rankTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primaryLight,
                                )
                            }
                            Text(
                                text = "${leader.score.toFa()} $scoreUnit",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }

    if (showStarterPicker) {
        val displayed = finalStarter ?: highlightedPlayer
        AlertDialog(
            onDismissRequest = { if (!isRollingStarter) showStarterPicker = false },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    text = if (isRollingStarter) "در حال قرعه‌کشی..." else "قرعه به نامش افتاد!",
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(displayed?.avatar ?: "🫖", fontSize = 54.sp)
                    Text(
                        text = displayed?.name.orEmpty(),
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.textPrimary,
                    )
                    if (!isRollingStarter && finalStarter != null) {
                        Text(
                            text = "نوبت شروع بازی و ریختنِ چای با ${finalStarter!!.name} است!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.secondaryLight,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isRollingStarter && players.isNotEmpty()) {
                            finalStarter = null
                            isRollingStarter = true
                            scope.launch {
                                repeat(14) { step ->
                                    highlightedPlayer = players.random()
                                    sound.playTick()
                                    delay(55L + step * 16L)
                                }
                                val chosen = players.random()
                                highlightedPlayer = chosen
                                finalStarter = chosen
                                isRollingStarter = false
                                sound.playApplause()
                            }
                        }
                    },
                    enabled = !isRollingStarter,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                ) { Text("دوباره قرعه بکش") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStarterPicker = false },
                    enabled = !isRollingStarter,
                ) { Text("باشه!", color = palette.textPrimary) }
            },
        )
    }

    if (showStakeDialog) {
        AlertDialog(
            onDismissRequest = { showStakeDialog = false },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    text = "امشب سر چی بازی می‌کنیم؟ 🎯",
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "یکی از شرط‌های دوستانه را انتخاب کنید یا شرط خودتان را بنویسید (در کارنامه‌ی شب نمایش داده می‌شود):",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    StarScoring.presetStakes.forEach { preset ->
                        Surface(
                            onClick = {
                                onSetTonightStake(preset)
                                showStakeDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (tonightStake == preset) palette.secondary.copy(alpha = 0.24f) else palette.surface,
                            border = BorderStroke(
                                1.dp,
                                if (tonightStake == preset) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(preset, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customStakeInput,
                        onValueChange = { customStakeInput = it.take(50) },
                        label = { Text("شرط خودتون رو بنویسین") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.5f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_stake_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetTonightStake(customStakeInput)
                        showStakeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                ) { Text("ثبت شرط") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onSetTonightStake("")
                        customStakeInput = ""
                        showStakeDialog = false
                    },
                ) { Text("بدون شرط", color = palette.textSecondary) }
            },
        )
    }
}

@Composable
private fun SuggestionMiniCard(
    game: GameId,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(142.dp)
            .testTag("home_suggestion_${game.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.5.dp, game.accentColor.copy(alpha = 0.75f)),
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            game.accentColor.copy(alpha = 0.22f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = game.accentColor,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.backgroundDeep,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(game.accentColor.copy(alpha = 0.2f))
                        .border(1.dp, game.accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(game.emoji, fontSize = 24.sp)
                }
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = game.recommendedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ToolShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .height(74.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
