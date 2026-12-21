package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.getFunRankTitle
import com.example.core.toFa
import com.example.data.AVAILABLE_AVATARS
import com.example.data.Player
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayersScreen(
    players: List<Player>,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddPlayer: (String, String) -> Unit,
    onRemovePlayer: (String) -> Unit,
    onChangeAvatar: (String, String) -> Unit,
    onAdjustScore: (String, Int) -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onResetScores: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    var newName by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf(AVAILABLE_AVATARS[0]) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGroupScoreDialog by remember { mutableStateOf(false) }
    var selectedGroupIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val sortedPlayers = remember(players) {
        players.sortedByDescending { it.score }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "بازیکن‌ها و امتیازها",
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
            // Add New Player Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "افزودن هم‌نشین جدید (${players.size.toFa()} از ۱۲)",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryLight,
                        )
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { if (it.length <= 18) newName = it },
                            label = { Text("اسم بازیکن") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.primary,
                                unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.5f),
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedLabelColor = palette.primaryLight,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_name_input"),
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(AVAILABLE_AVATARS) { emoji ->
                                val isSelected = emoji == selectedAvatar
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) palette.primary.copy(alpha = 0.28f)
                                            else palette.surfaceElevated
                                        )
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) palette.primary else palette.textSecondary.copy(alpha = 0.3f),
                                            shape = CircleShape,
                                        )
                                        .clickable { selectedAvatar = emoji },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, fontSize = 24.sp)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onAddPlayer(newName, selectedAvatar)
                                newName = ""
                                selectedAvatar = AVAILABLE_AVATARS[(AVAILABLE_AVATARS.indexOf(selectedAvatar) + 1) % AVAILABLE_AVATARS.size]
                            },
                            enabled = newName.isNotBlank() && players.size < 12,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_player_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ثبت در پاتوق", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // Leaderboard Header + Group Score + Reset
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "جدول امتیاز و لقب‌ها",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                        )
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            border = BorderStroke(1.dp, palette.dangerLight.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("reset_scores_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "صفر کردن امتیازها",
                                tint = palette.dangerLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("صفر کردن", color = palette.dangerLight)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            selectedGroupIds = emptySet()
                            showGroupScoreDialog = true
                        },
                        border = BorderStroke(1.5.dp, palette.secondaryLight),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_group_score_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = "ثبت امتیاز گروهی",
                            tint = palette.secondaryLight,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("ثبت امتیاز گروهی (انتخاب چند بازیکن)", color = palette.secondaryLight)
                    }
                }
            }

            itemsIndexed(sortedPlayers, key = { _, p -> p.id }) { idx, player ->
                val isTop = idx == 0 && player.score > 0
                val funTitle = getFunRankTitle(player.score, isTopScorer = isTop, rankIndex = idx)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isTop) palette.surfaceElevated else palette.surface,
                    border = BorderStroke(
                        width = if (isTop) 2.dp else 1.dp,
                        color = if (isTop) palette.primary else palette.borderAccent.copy(alpha = 0.35f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Tap avatar to cycle
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.14f))
                                .clickable {
                                    val nextIdx = (AVAILABLE_AVATARS.indexOf(player.avatar) + 1) % AVAILABLE_AVATARS.size
                                    onChangeAvatar(player.id, AVAILABLE_AVATARS[nextIdx])
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(player.avatar, fontSize = 26.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = funTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isTop) palette.primaryLight else palette.secondaryLight,
                            )
                        }

                        // Score controls (48dp touch targets!)
                        IconButton(onClick = { onAdjustScore(player.id, -1) }) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "کاهش امتیاز",
                                tint = palette.textSecondary,
                            )
                        }
                        Text(
                            text = player.score.toFa(),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primary,
                        )
                        IconButton(onClick = { onAdjustScore(player.id, 1) }) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "افزایش امتیاز",
                                tint = palette.success,
                            )
                        }
                        if (players.size > 2) {
                            IconButton(onClick = { onRemovePlayer(player.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف بازیکن",
                                    tint = palette.dangerLight,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("صفر کردن امتیازها", color = palette.textPrimary) },
            text = { Text("همه‌ی امتیازها به صفر برمی‌گردد؛ لیست بازیکن‌ها حفظ می‌شود.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetScores()
                        showResetDialog = false
                    }
                ) { Text("بله، صفر کن", color = palette.dangerLight) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }

    if (showGroupScoreDialog) {
        AlertDialog(
            onDismissRequest = { showGroupScoreDialog = false },
            containerColor = palette.surfaceElevated,
            title = {
                Text("ثبت امتیاز گروهی", color = palette.primaryLight)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "اعضای تیم برنده را انتخاب کنید و امتیاز گروهی بدهید:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        players.forEach { p ->
                            val selected = p.id in selectedGroupIds
                            Surface(
                                onClick = {
                                    selectedGroupIds = if (selected) {
                                        selectedGroupIds - p.id
                                    } else {
                                        selectedGroupIds + p.id
                                    }
                                },
                                shape = RoundedCornerShape(50.dp),
                                color = if (selected) palette.secondary.copy(alpha = 0.25f) else palette.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.35f),
                                ),
                            ) {
                                Text(
                                    text = "${p.avatar} ${p.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) palette.secondaryLight else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(5, 10, 15, -5).forEach { delta ->
                            Button(
                                onClick = {
                                    if (selectedGroupIds.isNotEmpty()) {
                                        onAddScores(selectedGroupIds.associateWith { delta })
                                        showGroupScoreDialog = false
                                    }
                                },
                                enabled = selectedGroupIds.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (delta > 0) palette.primary else palette.danger,
                                    contentColor = if (delta > 0) palette.backgroundDeep else palette.textPrimary,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (delta > 0) "+${delta.toFa()}" else delta.toFa(),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupScoreDialog = false }) {
                    Text("بستن", color = palette.textPrimary)
                }
            },
        )
    }
}
