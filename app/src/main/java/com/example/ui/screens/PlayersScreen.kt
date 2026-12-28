package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BackupHelper
import com.example.core.PatoghBackup
import com.example.core.getFunRankTitle
import com.example.core.toFa
import com.example.data.AVAILABLE_AVATARS
import com.example.core.GroupInvitePayload
import com.example.data.Player
import com.example.data.SavedGroup
import com.example.ui.components.GroupInviteDialog
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayersScreen(
    players: List<Player>,
    groups: List<SavedGroup>,
    activeGroupId: String,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onSwitchGroup: (String) -> Unit,
    onCreateGroup: (name: String, copyCurrentNames: Boolean) -> Unit,
    onImportGroup: (name: String, players: List<Player>) -> Boolean,
    onRenameActiveGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onAddPlayer: (String, String) -> Unit,
    onRemovePlayer: (String) -> Unit,
    onChangeAvatar: (String, String) -> Unit,
    onAdjustScore: (String, Int) -> Unit,
    onAddScores: (Map<String, Int>) -> Unit,
    onResetScores: () -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (PatoghBackup) -> Boolean,
) {
    BackHandler { onBack() }
    val palette = PatooghColors.current
    var newName by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf(AVAILABLE_AVATARS[0]) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGroupScoreDialog by remember { mutableStateOf(false) }
    var selectedGroupIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var copyNamesIntoNewGroup by remember { mutableStateOf(false) }
    var showRenameGroupDialog by remember { mutableStateOf(false) }
    var renameGroupDraft by remember { mutableStateOf("") }
    var showDeleteGroupDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var pendingBackup by remember { mutableStateOf<PatoghBackup?>(null) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val parsed = BackupHelper.readBackupText(context, uri)
                ?.let { BackupHelper.decode(it) }
            if (parsed == null) {
                backupMessage =
                    "این فایل پشتیبان معتبر پاتوق ۲ نیست یا خراب شده است؛ داده‌ی فعلی دست‌نخورده ماند."
            } else {
                backupMessage = null
                pendingBackup = parsed
            }
        }
    }

    val activeGroup = remember(groups, activeGroupId) {
        groups.firstOrNull { it.id == activeGroupId } ?: groups.firstOrNull()
    }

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
            // Saved Groups Switcher Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, palette.secondary.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "جمع‌های ذخیره‌شده",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryLight,
                                )
                                Text(
                                    text = "هر جمع جدول امتیاز و گزارش شب خودش را دارد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showInviteDialog = true },
                                    modifier = Modifier.testTag("open_group_invite_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = "اشتراک و کد دعوت جمع",
                                        tint = palette.secondaryLight,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        renameGroupDraft = activeGroup?.name.orEmpty()
                                        showRenameGroupDialog = true
                                    },
                                    modifier = Modifier.testTag("rename_group_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "تغییر نام جمع",
                                        tint = palette.primaryLight,
                                    )
                                }
                                if (groups.size > 1) {
                                    IconButton(
                                        onClick = { showDeleteGroupDialog = true },
                                        modifier = Modifier.testTag("delete_group_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف این جمع",
                                            tint = palette.dangerLight,
                                        )
                                    }
                                }
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(groups, key = { it.id }) { g ->
                                val isActive = g.id == activeGroupId
                                Surface(
                                    onClick = { if (!isActive) onSwitchGroup(g.id) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isActive) palette.primary else palette.surface,
                                    border = BorderStroke(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) palette.primaryLight else palette.borderAccent.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics { selected = isActive }
                                        .testTag("group_chip_${g.name}"),
                                ) {
                                    Text(
                                        text = "${g.name} (${g.players.size.toFa()})",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isActive) palette.backgroundDeep else palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                            item {
                                Surface(
                                    onClick = {
                                        newGroupName = ""
                                        copyNamesIntoNewGroup = false
                                        showCreateGroupDialog = true
                                    },
                                    shape = RoundedCornerShape(50.dp),
                                    color = palette.secondary.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, palette.secondaryLight),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("create_group_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "ساخت جمع جدید",
                                            tint = palette.secondaryLight,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "جمع جدید",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.secondaryLight,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full Backup Export / Import Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "پشتیبان‌گیری از داده‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryLight,
                        )
                        Text(
                            text = "جمع‌ها، امتیازها، گزارش شب، کارت‌های سفارشی و تنظیمات در یک فایل ذخیره می‌شود تا روی گوشی دیگری بازیابی کنید. مأموریت‌های مخفی و جواب‌های خصوصی هرگز در فایل پشتیبان نیستند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    val shared = BackupHelper.shareBackupFile(
                                        context,
                                        onExportBackup(),
                                    )
                                    backupMessage = if (shared) {
                                        null
                                    } else {
                                        "ساختن فایل پشتیبان نشد؛ دوباره تلاش کنید."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.backgroundDeep,
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_backup_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ساختن فایل پشتیبان")
                            }
                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(arrayOf("*/*"))
                                },
                                border = BorderStroke(1.5.dp, palette.secondaryLight),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("import_backup_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = palette.secondaryLight,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("بازیابی از فایل", color = palette.secondaryLight)
                            }
                        }
                        backupMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("backup_message"),
                            )
                        }
                    }
                }
            }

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
                                        .semantics {
                                            contentDescription = "انتخاب آواتار $emoji"
                                            selected = isSelected
                                        }
                                        .clickable(role = Role.RadioButton) { selectedAvatar = emoji },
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
                            Text("ثبت در پاتوق ۲", style = MaterialTheme.typography.titleMedium)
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
                                .semantics {
                                    contentDescription = "تغییر آواتار ${player.name}"
                                }
                                .clickable(role = Role.Button) {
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
                                contentDescription = "کاهش امتیاز ${player.name}",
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
                                contentDescription = "افزایش امتیاز ${player.name}",
                                tint = palette.success,
                            )
                        }
                        if (players.size > 2) {
                            IconButton(onClick = { onRemovePlayer(player.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف بازیکن ${player.name}",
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

    if (showCreateGroupDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("ساخت جمع جدید", color = palette.primaryLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "مثلاً «خانواده»، «بچه‌های دانشگاه» یا «سفر شمال»:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { if (it.length <= 22) newGroupName = it },
                        label = { Text("نام جمع") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_group_name_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { copyNamesIntoNewGroup = !copyNamesIntoNewGroup },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = copyNamesIntoNewGroup,
                            onCheckedChange = { copyNamesIntoNewGroup = it },
                        )
                        Text(
                            text = "کپی اسم‌های همین جمع (با امتیاز صفر)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGroup(newGroupName, copyNamesIntoNewGroup)
                        showCreateGroupDialog = false
                    },
                    enabled = newGroupName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    modifier = Modifier.testTag("confirm_create_group_button"),
                ) { Text("ساختن") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }

    if (showRenameGroupDialog) {
        AlertDialog(
            onDismissRequest = { showRenameGroupDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("تغییر نام جمع", color = palette.primaryLight) },
            text = {
                OutlinedTextField(
                    value = renameGroupDraft,
                    onValueChange = { if (it.length <= 22) renameGroupDraft = it },
                    label = { Text("نام جدید جمع") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_group_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameActiveGroup(renameGroupDraft)
                        showRenameGroupDialog = false
                    },
                    enabled = renameGroupDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    modifier = Modifier.testTag("confirm_rename_group_button"),
                ) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameGroupDialog = false }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }

    if (showDeleteGroupDialog && activeGroup != null && groups.size > 1) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("حذف جمع «${activeGroup.name}»؟", color = palette.dangerLight) },
            text = {
                Text(
                    "بازیکن‌ها و گزارش شب این جمع پاک می‌شوند. سایر جمع‌ها دست‌نخورده می‌مانند.",
                    color = palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGroup(activeGroup.id)
                        showDeleteGroupDialog = false
                    },
                    modifier = Modifier.testTag("confirm_delete_group_button"),
                ) { Text("بله، حذف کن", color = palette.dangerLight) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGroupDialog = false }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }

    if (showInviteDialog && activeGroup != null) {
        GroupInviteDialog(
            activeGroup = activeGroup,
            onImportGroup = { payload: GroupInvitePayload ->
                onImportGroup(payload.name, payload.players)
            },
            onDismiss = { showInviteDialog = false },
        )
    }

    pendingBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            containerColor = palette.surfaceElevated,
            title = { Text("بازیابی پشتیبان؟", color = palette.primaryLight) },
            text = {
                Text(
                    "این فایل ${backup.groups.size.toFa()} جمع و " +
                        "${backup.customCardCount.toFa()} کارت سفارشی دارد.\n\n" +
                        "با بازیابی، جمع‌ها، امتیازها، گزارش شب، کارت‌های سفارشی و تنظیمات فعلی " +
                        "با داده‌های این فایل جایگزین و داده‌ی فعلی پاک می‌شود؛ این کار برگشت‌پذیر نیست. " +
                        "نشست مأموریت مخفی فعلی هم پاک می‌شود.",
                    color = palette.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val restored = onImportBackup(backup)
                        pendingBackup = null
                        backupMessage = if (restored) {
                            "پشتیبان با موفقیت بازیابی شد؛ جمع‌ها و کارت‌ها برگشتند."
                        } else {
                            "بازیابی پشتیبان نشد؛ داده‌ی فعلی دست‌نخورده ماند."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    modifier = Modifier.testTag("confirm_import_backup_button"),
                ) { Text("بله، جایگزین کن") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackup = null }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }
}
