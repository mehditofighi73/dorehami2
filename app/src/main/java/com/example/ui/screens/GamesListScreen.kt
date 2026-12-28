package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.toFa
import com.example.data.GameId
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

private enum class GameCategoryFilter(val label: String) {
    ALL("همه"),
    FEATURED("ویژه و جدید"),
    ACTING("خنده و اجرا"),
    BRAIN("فکری و معما"),
    QUICK("دورهمی سریع"),
    APPENDIX("ضمیمه"),
}

private fun matchesFilter(game: GameId, filter: GameCategoryFilter): Boolean = when (filter) {
    GameCategoryFilter.ALL -> true
    GameCategoryFilter.FEATURED -> game == GameId.MAFIA_NARRATOR ||
        game == GameId.SHAHNAMEH_TONIGHT ||
        game == GameId.SECRET_MISSION ||
        game == GameId.PATOGH_COURT ||
        game == GameId.TIME_BOMB ||
        game == GameId.TELEPHONE_WHISPER ||
        game == GameId.HAFT_SIN_COOP
    GameCategoryFilter.ACTING -> game == GameId.PANTOMIME ||
        game == GameId.TAAROF_BATTLE ||
        game == GameId.NAQQALI ||
        game == GameId.HAFT_SANG ||
        game == GameId.PATOGH_COURT ||
        game == GameId.TELEPHONE_WHISPER
    GameCategoryFilter.BRAIN -> game == GameId.MAFIA_NARRATOR ||
        game == GameId.TWENTY_QUESTIONS ||
        game == GameId.UNINVITED_GUEST ||
        game == GameId.ESM_FAMIL ||
        game == GameId.MOSHAREH ||
        game == GameId.HAFT_SIN_COOP
    GameCategoryFilter.QUICK -> game == GameId.GOL_YA_POOCH ||
        game == GameId.SHAH_DOZD_VAZIR ||
        game == GameId.TIME_BOMB ||
        game == GameId.SECRET_MISSION ||
        game == GameId.TELEPHONE_WHISPER
    GameCategoryFilter.APPENDIX -> game.isAppendix
}

@Composable
fun GamesListScreen(
    playerCount: Int,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onQuickMatch: () -> Unit,
    onSelectGame: (GameId) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(GameCategoryFilter.ALL) }

    val orderedGames = remember {
        listOf(
            GameId.MAFIA_NARRATOR,
            GameId.SHAHNAMEH_TONIGHT,
            GameId.TELEPHONE_WHISPER,
            GameId.HAFT_SIN_COOP,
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
            GameId.HAFEZ_FAL,
        )
    }

    val filtered = remember(query, selectedFilter) {
        val q = query.trim()
        orderedGames.filter { game ->
            val catOk = matchesFilter(game, selectedFilter)
            val textOk = q.isEmpty() ||
                game.title.contains(q, ignoreCase = true) ||
                game.subtitle.contains(q, ignoreCase = true)
            catOk && textOk
        }
    }

    val showShahnamehHero = query.isBlank() &&
        (selectedFilter == GameCategoryFilter.ALL || selectedFilter == GameCategoryFilter.FEATURED)
    val gridGames = remember(filtered, showShahnamehHero) {
        filtered.filterNot {
            (showShahnamehHero && it == GameId.SHAHNAMEH_TONIGHT) ||
                (it == GameId.HAFEZ_FAL && query.isBlank() && selectedFilter == GameCategoryFilter.ALL)
        }
    }
    val showHafezWide = query.isBlank() && selectedFilter == GameCategoryFilter.ALL

    Column(modifier = modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "همهٔ بازی‌های پاتوق (${orderedGames.size.toFa()})",
            themeMode = themeMode,
            soundEnabled = soundEnabled,
            onBack = onBack,
            onToggleTheme = onToggleTheme,
            onToggleSound = onToggleSound,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search + quick random pick row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("اسم بازی رو بنویس...") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "جست‌وجو",
                                tint = palette.textSecondary,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "پاک کردن جست‌وجو",
                                        tint = palette.textSecondary,
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceElevated,
                            unfocusedContainerColor = palette.surface,
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.45f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("games_search_input"),
                    )
                    Surface(
                        onClick = onQuickMatch,
                        shape = RoundedCornerShape(18.dp),
                        color = palette.primary,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("games_list_quick_match_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "انتخاب تصادفی",
                                tint = palette.backgroundDeep,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "قرعهٔ شانسی",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.backgroundDeep,
                            )
                        }
                    }
                }
            }

            // Category Filter Pills
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(GameCategoryFilter.entries) { filter ->
                        val active = filter == selectedFilter
                        val count = remember(filter) { orderedGames.count { matchesFilter(it, filter) } }
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(50.dp),
                            color = if (active) palette.secondary else palette.surface,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .semantics { selected = active }
                                .testTag("games_filter_${filter.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${filter.label} (${count.toFa()})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (active) palette.backgroundDeep else palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // Subtle helper caption
            item {
                Text(
                    text = "بازی‌های مناسب ${playerCount.toFa()} نفر رو با برچسب تعداد بازیکن نشون می‌دیم؛ دل رو بزنین به دریا و یکی رو انتخاب کنین!",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }

            // Featured Shahnameh Hero Banner
            if (showShahnamehHero) {
                item {
                    val shahnameh = GameId.SHAHNAMEH_TONIGHT
                    FeaturedWideGameCard(
                        game = shahnameh,
                        badgeText = "ویژه",
                        badgeColor = palette.danger,
                        description = "فصل‌های موضوعی، سبک‌های روایت طنز/حماسی، طومار امشب و کاملاً آفلاین",
                        onClick = { onSelectGame(shahnameh) },
                        testTag = "game_tile_shahnameh_tonight",
                    )
                }
            }

            // Balanced 2-column Grid
            if (gridGames.isNotEmpty()) {
                val pairs = gridGames.chunked(2)
                items(pairs.size) { rowIdx ->
                    val rowGames = pairs[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowGames.forEach { game ->
                            val isNew = game == GameId.MAFIA_NARRATOR ||
                                game == GameId.TELEPHONE_WHISPER ||
                                game == GameId.HAFT_SIN_COOP ||
                                game == GameId.SECRET_MISSION ||
                                game == GameId.PATOGH_COURT ||
                                game == GameId.TIME_BOMB
                            val fitsGroup = playerCount >= game.minPlayers && playerCount <= game.recommendedMax
                            GameLibraryTile(
                                game = game,
                                isNew = isNew,
                                fitsGroup = fitsGroup,
                                onClick = { onSelectGame(game) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowGames.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else if (!showShahnamehHero) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "با این جست‌وجو بازی‌ای پیدا نشد",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "جست‌وجو رو پاک کنین یا دسته‌ی «همه» رو بزنین تا همهٔ بازی‌ها برگردن.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Appendix: Fal-e Hafez
            if (showHafezWide) {
                item {
                    val appendix = GameId.HAFEZ_FAL
                    FeaturedWideGameCard(
                        game = appendix,
                        badgeText = "ضمیمه",
                        badgeColor = palette.primary,
                        description = "۳۶ بیت اصیل حافظ با تعبیر خنده‌دار جمع و دستیار هوشمند اختیاری",
                        onClick = { onSelectGame(appendix) },
                        testTag = "game_tile_hafez",
                    )
                }
            }

            item { Spacer(Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun FeaturedWideGameCard(
    game: GameId,
    badgeText: String,
    badgeColor: Color,
    description: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = PatooghColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(2.dp, game.accentColor.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            game.accentColor.copy(alpha = 0.28f),
                            palette.surfaceElevated,
                            palette.secondary.copy(alpha = 0.14f),
                        )
                    )
                )
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(game.accentColor.copy(alpha = 0.22f))
                        .border(1.5.dp, game.accentColor, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(game.emoji, fontSize = 30.sp)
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
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryLight,
                        )
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = badgeColor,
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.backgroundDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameLibraryTile(
    game: GameId,
    isNew: Boolean,
    fitsGroup: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(158.dp)
            .testTag("game_tile_${game.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (isNew) 1.8.dp else 1.dp,
            color = game.accentColor.copy(alpha = if (isNew) 0.85f else 0.5f),
        ),
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            game.accentColor.copy(alpha = 0.2f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(12.dp),
        ) {
            if (isNew) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = palette.danger,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = "جدید",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            } else if (!fitsGroup) {
                Box(
                    Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(palette.textSecondary.copy(alpha = 0.45f))
                )
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(game.accentColor.copy(alpha = 0.2f))
                        .border(1.dp, game.accentColor.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(game.emoji, fontSize = 26.sp)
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
                    style = MaterialTheme.typography.labelSmall,
                    color = game.accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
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
