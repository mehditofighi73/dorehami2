package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.GroupInviteHelper
import com.example.core.GroupInvitePayload
import com.example.core.QrCodeHelper
import com.example.core.toFa
import com.example.data.SavedGroup
import com.example.ui.theme.PatooghColors

@Composable
fun GroupInviteDialog(
    activeGroup: SavedGroup,
    onImportGroup: (GroupInvitePayload) -> Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = PatooghColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = share, 1 = import
    var includeScores by remember { mutableStateOf(true) }
    var pasteInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    val inviteCode = remember(activeGroup, includeScores) {
        GroupInviteHelper.encodeInvite(activeGroup, includeScores = includeScores)
    }
    val qrBitmap = remember(inviteCode) {
        QrCodeHelper.generateQrBitmap(inviteCode, sizePx = 520)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Invalid image")
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
                sampleSize *= 2
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize },
                )
            }
            val payload = try {
                val raw = bitmap?.let { QrCodeHelper.decodeQrFromBitmap(it) }
                raw?.let { GroupInviteHelper.decodeInvite(it) }
            } finally {
                bitmap?.recycle()
            }
            if (payload != null) {
                val ok = onImportGroup(payload)
                if (ok) {
                    Toast.makeText(
                        context,
                        "جمع «${payload.name}» با ${payload.players.size.toFa()} نفر وارد شد!",
                        Toast.LENGTH_SHORT,
                    ).show()
                    onDismiss()
                } else {
                    importError = "سقف جمع‌های ذخیره‌شده پر است (حداکثر ۲۰ جمع)."
                }
            } else {
                importError = "کد QR معتبری برای دعوت‌نامه جمع در این تصویر پیدا نشد."
            }
        } catch (_: Exception) {
            importError = "خواندن تصویر انتخاب‌شده ممکن نشد."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Text(
                text = "دعوت‌نامه و اشتراک جمع",
                color = palette.primaryLight,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("اشتراک این جمع", "وارد کردن جمع").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = {
                                activeTab = idx
                                importError = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.primary else palette.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.primaryLight else palette.borderAccent.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(if (idx == 0) "invite_tab_share" else "invite_tab_import"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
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
                }

                if (activeTab == 0) {
                    Text(
                        text = "جمع «${activeGroup.name}» (${activeGroup.players.size.toFa()} نفر) را با QR یا کد متنی به گوشی دیگر بفرستید. جواب‌های محرمانه‌ی شاهنامه هرگز به اشتراک گذاشته نمی‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeScores,
                            onCheckedChange = { includeScores = it },
                        )
                        Text(
                            text = "شامل امتیازهای فعلی هم بشود",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                    }
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, palette.primary.copy(alpha = 0.6f)),
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "کد QR دعوت‌نامه جمع",
                                    modifier = Modifier
                                        .size(190.dp)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("کد دعوت پاتوق ۲", inviteCode))
                                Toast.makeText(context, "کد دعوت کپی شد!", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.5.dp, palette.secondaryLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_group_invite_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.secondaryLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("کپی کد", color = palette.secondaryLight)
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "دعوت‌نامه جمع «${activeGroup.name}» در پاتوق ۲:\n$inviteCode",
                                    )
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "ارسال کد دعوت جمع"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.backgroundDeep,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_group_invite_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ارسال کد", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = "کد دعوت‌نامه‌ای که از دوستتان گرفتید را اینجا بچسبانید یا عکس QR آن را از گالری انتخاب کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = pasteInput,
                        onValueChange = {
                            pasteInput = it
                            importError = null
                        },
                        label = { Text("کد دعوت (شروع با PATOOGHGRP1:)") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_group_code_input"),
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.5.dp, palette.secondaryLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_group_qr_photo_button"),
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = palette.secondaryLight)
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب عکس QR از گالری", color = palette.secondaryLight)
                    }
                    Button(
                        onClick = {
                            val payload = GroupInviteHelper.decodeInvite(pasteInput)
                            if (payload == null) {
                                importError = "کد دعوت نامعتبر است. مطمئن شوید کد کامل و با پیشوند PATOOGHGRP1: است."
                            } else if (!onImportGroup(payload)) {
                                importError = "سقف جمع‌های ذخیره‌شده پر است (حداکثر ۲۰ جمع)."
                            } else {
                                Toast.makeText(
                                    context,
                                    "جمع «${payload.name}» با ${payload.players.size.toFa()} نفر وارد شد!",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                onDismiss()
                            }
                        },
                        enabled = pasteInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("confirm_import_group_button"),
                    ) {
                        Text("وارد کردن جمع", fontWeight = FontWeight.Bold)
                    }
                    if (importError != null) {
                        Text(
                            text = importError.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.dangerLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = palette.textPrimary)
            }
        },
    )
}
