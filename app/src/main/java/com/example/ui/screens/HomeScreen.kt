package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.core.getFunRankTitle
import com.example.core.toFa
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.GameId
import com.example.data.Player
import com.example.ui.components.AnimatedSamovar
import com.example.ui.components.NaqqalBanner
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@Composable
fun HomeScreen(
    players: List<Player>,
    activeGroupName: String = "جمع امشب",
    customCardCount: Int = 0,
    hostPlayer: Player? = null,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    naqqalLine: String,
    sound: SoundEngine,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onAdvanceHost: () -> Unit = {},
    onQuickMatch: () -> Unit = {},
    onOpenPartyPlanner: () -> Unit = {},
    onCycleHostPersona: () -> Unit = {},
    hostBannerTitle: String = "🫖 میرزا پاتوق می‌گه: (لمس برای تغییر لحن)",
    hasActivePartyPlan: Boolean = false,
    onOpenPlayers: () -> Unit,
    onOpenCustomCards: () -> Unit,
    onOpenPenaltyWheel: () -> Unit,
    onOpenNightReport: () -> Unit,
    onSelectGame: (GameId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val mainGames = remember {
        listOf(
            GameId.SECRET_MISSION,
            GameId.PATOGH_COURT,
            GameId.TIME_BOMB,
            GameId.GOL_YA_POOCH,
            GameId.SHAH_DOZD_VAZIR,
            GameId.TWENTY_QUESTIONS,
            GameId.HAFT_SANG,
            GameId.UNINVITED_GUEST,
            GameId.TAAROF_BATTLE,
            GameId.MOSHAREH,
            GameId.ESM_FAMIL,
            GameId.PANTOMIME,
            GameId.NAQQALI,
        )
    }
    val appendix = GameId.HAFEZ_FAL
    val leader = players.maxByOrNull { it.score }
    val scope = rememberCoroutineScope()
    var showStarterPicker by remember { mutableStateOf(false) }
    var isRollingStarter by remember { mutableStateOf(false) }
    var highlightedPlayer by remember { mutableStateOf<Player?>(null) }
    var finalStarter by remember { mutableStateOf<Player?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        val topTitle = when (themeMode) {
            AppThemeMode.YALDA -> "پاتوقِ شب یلدا 🍉"
            AppThemeMode.NOWRUZ -> "پاتوقِ نوروزی 🌱"
            AppThemeMode.SADEH -> "پاتوقِ جشن سده 🔥"
            AppThemeMode.GHAHVEKHANEH -> "پاتوق شبانه 🫖"
        }
        PatooghTopBar(
            title = topTitle,
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = null,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Samovar Section
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedSamovar(
                        modifier = Modifier.size(168.dp),
                    )
                    Text(
                        text = "پاتوق ۲",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                        color = palette.primary,
                    )
                    Text(
                        text = "شب‌نشینیِ توی گوشی • ۳ تا ۱۲ نفر",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            // Theme Chip + Vibration Toggle Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(50.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("home_theme_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(themeMode.emoji, fontSize = 16.sp)
                            Text(
                                text = "تم: ${themeMode.persianTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        onClick = onToggleVibration,
                        shape = RoundedCornerShape(50.dp),
                        color = if (vibrationEnabled) palette.secondary.copy(alpha = 0.22f) else palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (vibrationEnabled) palette.secondaryLight else palette.textSecondary.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("home_vibration_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = "ویبره",
                                tint = if (vibrationEnabled) palette.secondaryLight else palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (vibrationEnabled) "ویبره روشن" else "ویبره خاموش",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (vibrationEnabled) palette.secondaryLight else palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Rotating Host Chip + Quick Match Row
            if (hostPlayer != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onAdvanceHost,
                            shape = RoundedCornerShape(50.dp),
                            color = palette.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("home_host_rotation_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "نوبت میزبانی",
                                    tint = palette.primaryLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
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
                            onClick = onQuickMatch,
                            shape = RoundedCornerShape(50.dp),
                            color = palette.primary,
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("home_quick_match_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "شروع سریع",
                                    tint = palette.backgroundDeep,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "شروع سریع",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.backgroundDeep,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Mirza Patogh Smart Host Banner (tap to cycle persona & commentary)
            item {
                NaqqalBanner(
                    text = naqqalLine,
                    hostTitle = hostBannerTitle,
                    onClick = onCycleHostPersona,
                )
            }

            // Flagship «امشب رو بسپر به پاتوق» Party Conductor Banner
            item {
                Surface(
                    onClick = onOpenPartyPlanner,
                    shape = RoundedCornerShape(22.dp),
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.secondary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✨", fontSize = 26.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasActivePartyPlan) "ادامه‌ی برنامه‌ی امشب با پاتوق" else "امشب رو بسپر به پاتوق!",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryLight,
                            )
                            Text(
                                text = "چیدمان خودکار بازی‌ها بر اساس جمع، حال‌وهوا و زمان + کلمه‌ی ممنوعه",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Quick Starter Picker & End-of-Night Report Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                        shape = RoundedCornerShape(18.dp),
                        color = palette.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("home_random_starter_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "قرعه‌کشی شروع‌کننده",
                                tint = palette.primaryLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "کی شروع کنه؟ 🫖",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenNightReport,
                        shape = RoundedCornerShape(18.dp),
                        color = palette.secondary.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, palette.secondaryLight.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_night_report_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "کارنامه‌ی امشب",
                                tint = palette.secondaryLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "کارنامه‌ی امشب",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.secondaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Quick Actions: Players Roster & Penalty Wheel
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = onOpenPlayers,
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.5.dp, palette.secondary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_players_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "بازیکن‌ها",
                                    tint = palette.secondaryLight,
                                )
                            }
                            Column {
                                Text(
                                    text = "$activeGroupName (${players.size.toFa()})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (leader != null && leader.score > 0) {
                                        "صدر: ${leader.avatar} ${leader.name}"
                                    } else {
                                        "تغییر جمع و بازیکن‌ها"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenPenaltyWheel,
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.5.dp, palette.danger.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_penalty_wheel_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.danger.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = "چرخ جریمه",
                                    tint = palette.dangerLight,
                                )
                            }
                            Column {
                                Text(
                                    text = "چرخ جریمه",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "جرئت یا حقیقت (۴۰)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Custom Card Creator & QR Share Tile
            item {
                Surface(
                    onClick = onOpenCustomCards,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_custom_cards_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "کارت‌سازی و QR",
                                tint = palette.primaryLight,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "کارت‌سازی شخصی و QR",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryLight,
                            )
                            Text(
                                text = "ساخت سؤال و کارت آفلاین برای جمع خودتان",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                        if (customCardCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = palette.primary.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, palette.primaryLight),
                            ) {
                                Text(
                                    text = "${customCardCount.toFa()} کارت",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                    Text(
                        text = "کاشی‌های بازی امشب",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryLight,
                    )
                }
            }

            // Flagship Hero Banner: Shahnameh Tonight (offline & private memory game)
            item {
                val shahnameh = GameId.SHAHNAMEH_TONIGHT
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("game_tile_shahnameh_tonight")
                        .clickable { onSelectGame(shahnameh) },
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(2.dp, palette.primary),
                    shadowElevation = 8.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        shahnameh.accentColor.copy(alpha = 0.3f),
                                        palette.surfaceElevated,
                                        palette.secondary.copy(alpha = 0.16f),
                                    )
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(shahnameh.accentColor.copy(alpha = 0.25f))
                                    .border(1.5.dp, palette.primaryLight, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(shahnameh.emoji, fontSize = 32.sp)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = shahnameh.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.primaryLight,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = palette.danger,
                                    ) {
                                        Text(
                                            text = "ویژه",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "فصل‌های موضوعی، سبک‌های روایت طنز/حماسی، طومار امشب و کاملاً آفلاین",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // 2-column balanced grid of all 10 Persian party games
            val pairs = mainGames.chunked(2)
            items(pairs.size) { rowIdx ->
                val rowGames = pairs[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowGames.forEach { game ->
                        GameTileCard(
                            game = game,
                            isNew = game == GameId.SECRET_MISSION ||
                                game == GameId.PATOGH_COURT ||
                                game == GameId.TIME_BOMB,
                            onClick = { onSelectGame(game) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowGames.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Appendix: Fal-e Hafez Featured Wide Tile
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("game_tile_hafez")
                        .clickable { onSelectGame(appendix) },
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surface,
                    border = BorderStroke(2.dp, palette.primary.copy(alpha = 0.75f)),
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        appendix.accentColor.copy(alpha = 0.28f),
                                        palette.surface,
                                        palette.primary.copy(alpha = 0.14f),
                                    )
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(appendix.accentColor.copy(alpha = 0.25f))
                                    .border(1.5.dp, palette.primary, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(appendix.emoji, fontSize = 30.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ضمیمه: ${appendix.title}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.primaryLight,
                                )
                                Text(
                                    text = "۳۶ بیت اصیل حافظ با تعبیر خنده‌دار جمع",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Top scorer fun badge if scores exist
            if (leader != null && leader.score > 0) {
                item {
                    val rankTitle = getFunRankTitle(leader.score, isTopScorer = true, rankIndex = 0)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(leader.avatar, fontSize = 26.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "پیشرو امشب: ${leader.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = rankTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primaryLight,
                                )
                            }
                            Text(
                                text = "${leader.score.toFa()} امتیاز",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(22.dp)) }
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
                ) { Text("دوباره بچرخون") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStarterPicker = false },
                    enabled = !isRollingStarter,
                ) { Text("باشه!", color = palette.textPrimary) }
            },
        )
    }
}

@Composable
private fun GameTileCard(
    game: GameId,
    isNew: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(160.dp)
            .testTag("game_tile_${game.name.lowercase()}"),
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = BorderStroke(if (isNew) 2.dp else 1.5.dp, game.accentColor.copy(alpha = if (isNew) 0.9f else 0.65f)),
        shadowElevation = 5.dp,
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
            // Decorative tiny corner tile dots or NEW badge
            if (isNew) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = palette.danger.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = "جدید",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            } else {
                Box(
                    Modifier
                        .size(6.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.6f))
                )
            }
            Box(
                Modifier
                    .size(6.dp)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .background(game.accentColor.copy(alpha = 0.7f))
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(game.accentColor.copy(alpha = 0.2f))
                        .border(1.dp, game.accentColor.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(game.emoji, fontSize = 28.sp)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = game.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = game.accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "بهترین: ${game.recommendedLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
