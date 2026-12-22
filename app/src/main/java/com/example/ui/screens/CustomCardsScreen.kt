package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.CustomCardPack
import com.example.core.QrCodeHelper
import com.example.core.toFa
import com.example.data.HaftSangCard
import com.example.data.LocationItem
import com.example.data.TaarofScenario
import com.example.ui.components.PatooghTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

private enum class CustomCardTab(val label: String, val emoji: String) {
    SHAHNAMEH("شاهنامه", "📜"),
    PANTOMIME("پانتومیم", "🎭"),
    HAFT_SANG("هفت‌سنگ", "🪨"),
    TAAROF("تعارف", "🫖"),
    UNINVITED("مهمون", "🕵️"),
}

@Composable
fun CustomCardsScreen(
    pack: CustomCardPack,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onAddShahnameh: (String) -> Unit,
    onRemoveShahnameh: (String) -> Unit,
    onAddProverb: (String) -> Unit,
    onRemoveProverb: (String) -> Unit,
    onAddHaftSang: (HaftSangCard) -> Unit,
    onRemoveHaftSang: (HaftSangCard) -> Unit,
    onAddTaarof: (TaarofScenario) -> Unit,
    onRemoveTaarof: (TaarofScenario) -> Unit,
    onAddLocation: (LocationItem) -> Unit,
    onRemoveLocation: (LocationItem) -> Unit,
    onImportPack: (CustomCardPack) -> Int,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = PatooghColors.current

    var selectedTab by remember { mutableStateOf(CustomCardTab.SHAHNAMEH) }

    // Draft fields
    var singleText by remember { mutableStateOf("") }
    var hsPhrase by remember { mutableStateOf("") }
    var hsTaboo by remember { mutableStateOf("") }
    var taarofTitle by remember { mutableStateOf("") }
    var taarofScenario by remember { mutableStateOf("") }
    var taarofOpener by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var locationHints by remember { mutableStateOf("") }

    var showShareDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importCodeDraft by remember { mutableStateOf("") }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    fun handleImportedCode(rawCode: String) {
        val decoded = QrCodeHelper.decodePackFromCode(rawCode)
        if (decoded == null) {
            importFeedback = "کد یا تصویر QR معتبر نیست. مطمئن شوید کد با PATOOGH1: شروع می‌شود."
            return
        }
        val addedCount = onImportPack(decoded)
        if (addedCount > 0) {
            Toast.makeText(context, "${addedCount.toFa()} کارت تازه اضافه شد!", Toast.LENGTH_LONG).show()
            importFeedback = null
            importCodeDraft = ""
            showImportDialog = false
        } else {
            importFeedback = "همه‌ی کارت‌های این بسته از قبل در گوشی شما وجود داشتند."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = decodeSoftwareBitmap(context, uri)
        if (bitmap == null) {
            importFeedback = "خواندن تصویر انتخاب‌شده ممکن نشد."
            return@rememberLauncherForActivityResult
        }
        val qrText = QrCodeHelper.decodeQrFromBitmap(bitmap)
        if (qrText.isNullOrBlank()) {
            importFeedback = "در این تصویر کد QR پاتوق ۲ پیدا نشد. یک اسکرین‌شات واضح‌تر انتخاب کنید."
        } else {
            handleImportedCode(qrText)
        }
    }

    val shareCode = remember(pack) {
        if (pack.totalCount > 0) QrCodeHelper.encodePackToCode(pack) else ""
    }
    val qrBitmap = remember(shareCode, showShareDialog) {
        if (showShareDialog && shareCode.isNotEmpty()) QrCodeHelper.generateQrBitmap(shareCode, 640) else null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.borderAccent.copy(alpha = 0.5f),
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.primaryLight,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PatooghTopBar(
            title = "کارت‌سازی و QR",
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
            // Summary + Share / Import QR Actions
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بانک کارت‌های شخصی (${pack.totalCount.toFa()})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryLight,
                                )
                                Text(
                                    text = "آفلاین، بدون اینترنت و قابل اشتراک با دوستان",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { showShareDialog = true },
                                enabled = pack.totalCount > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.backgroundDeep,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("custom_cards_share_qr_button"),
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اشتراک با QR")
                            }
                            OutlinedButton(
                                onClick = {
                                    importFeedback = null
                                    importCodeDraft = ""
                                    showImportDialog = true
                                },
                                border = BorderStroke(1.5.dp, palette.secondaryLight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("custom_cards_import_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = palette.secondaryLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("وارد کردن بسته", color = palette.secondaryLight)
                            }
                        }
                    }
                }
            }

            // Game Type Tabs
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(CustomCardTab.entries) { tab ->
                        val active = tab == selectedTab
                        val count = when (tab) {
                            CustomCardTab.SHAHNAMEH -> pack.shahnamehPrompts.size
                            CustomCardTab.PANTOMIME -> pack.proverbs.size
                            CustomCardTab.HAFT_SANG -> pack.haftSangCards.size
                            CustomCardTab.TAAROF -> pack.taarofCards.size
                            CustomCardTab.UNINVITED -> pack.locations.size
                        }
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(50.dp),
                            color = if (active) palette.secondary else palette.surface,
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) palette.secondaryLight else palette.borderAccent.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("custom_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = "${tab.emoji} ${tab.label} (${count.toFa()})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (active) palette.backgroundDeep else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // Create Card Form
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
                            text = "ساخت کارت تازه برای ${selectedTab.emoji} ${selectedTab.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryLight,
                        )

                        when (selectedTab) {
                            CustomCardTab.SHAHNAMEH -> {
                                OutlinedTextField(
                                    value = singleText,
                                    onValueChange = { if (it.length <= 120) singleText = it },
                                    label = { Text("سؤال خاطره‌محور شاهنامه") },
                                    placeholder = { Text("مثلاً: سوتیِ خاطره‌انگیز سفر آخرمون چی بود؟") },
                                    minLines = 2,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_shahnameh_input"),
                                )
                                SaveCustomCardButton(
                                    enabled = singleText.trim().length >= 4,
                                    onClick = {
                                        onAddShahnameh(singleText)
                                        singleText = ""
                                        Toast.makeText(context, "به سؤال‌های شاهنامه اضافه شد!", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }

                            CustomCardTab.PANTOMIME -> {
                                OutlinedTextField(
                                    value = singleText,
                                    onValueChange = { if (it.length <= 90) singleText = it },
                                    label = { Text("ضرب‌المثل یا تکیه‌کلام جمع") },
                                    placeholder = { Text("مثلاً: چای سردشده و گوشی تو دست") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_proverb_input"),
                                )
                                SaveCustomCardButton(
                                    enabled = singleText.trim().length >= 3,
                                    onClick = {
                                        onAddProverb(singleText)
                                        singleText = ""
                                        Toast.makeText(context, "به کارت‌های پانتومیم اضافه شد!", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }

                            CustomCardTab.HAFT_SANG -> {
                                OutlinedTextField(
                                    value = hsPhrase,
                                    onValueChange = { if (it.length <= 60) hsPhrase = it },
                                    label = { Text("عبارت یا خاطره") },
                                    placeholder = { Text("مثلاً: کباب‌سوزی در پارک") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_haftsang_phrase_input"),
                                )
                                OutlinedTextField(
                                    value = hsTaboo,
                                    onValueChange = { if (it.length <= 80) hsTaboo = it },
                                    label = { Text("کلمات ممنوعه (با ویرگول جدا کن)") },
                                    placeholder = { Text("ذغال، دود، سیخ") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                SaveCustomCardButton(
                                    enabled = hsPhrase.trim().length >= 2,
                                    onClick = {
                                        val taboos = hsTaboo.split("،", ",", "-")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .take(3)
                                        onAddHaftSang(
                                            HaftSangCard(
                                                phrase = hsPhrase.trim(),
                                                category = "شخصی",
                                                difficulty = 2,
                                                tabooWords = taboos,
                                            )
                                        )
                                        hsPhrase = ""
                                        hsTaboo = ""
                                        Toast.makeText(context, "به هفت‌سنگ اضافه شد!", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }

                            CustomCardTab.TAAROF -> {
                                OutlinedTextField(
                                    value = taarofTitle,
                                    onValueChange = { if (it.length <= 45) taarofTitle = it },
                                    label = { Text("عنوان سناریو") },
                                    placeholder = { Text("مثلاً: حساب‌کردن دُنگ پیتزا") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_taarof_title_input"),
                                )
                                OutlinedTextField(
                                    value = taarofScenario,
                                    onValueChange = { if (it.length <= 130) taarofScenario = it },
                                    label = { Text("شرح موقعیت") },
                                    minLines = 2,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = taarofOpener,
                                    onValueChange = { if (it.length <= 90) taarofOpener = it },
                                    label = { Text("جمله‌ی شروع (اختیاری)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                SaveCustomCardButton(
                                    enabled = taarofTitle.trim().isNotEmpty() && taarofScenario.trim().isNotEmpty(),
                                    onClick = {
                                        onAddTaarof(
                                            TaarofScenario(
                                                title = taarofTitle.trim(),
                                                scenario = taarofScenario.trim(),
                                                opener = taarofOpener.trim(),
                                            )
                                        )
                                        taarofTitle = ""
                                        taarofScenario = ""
                                        taarofOpener = ""
                                        Toast.makeText(context, "به نبرد تعارف اضافه شد!", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }

                            CustomCardTab.UNINVITED -> {
                                OutlinedTextField(
                                    value = locationName,
                                    onValueChange = { if (it.length <= 45) locationName = it },
                                    label = { Text("نام مکان اختصاصی") },
                                    placeholder = { Text("مثلاً: سلف دانشگاه، حیاط مامان‌بزرگ") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_location_name_input"),
                                )
                                OutlinedTextField(
                                    value = locationHints,
                                    onValueChange = { if (it.length <= 90) locationHints = it },
                                    label = { Text("سرنخ‌ها (با ویرگول جدا کن)") },
                                    placeholder = { Text("سینی، صف، قرمه‌سبزی") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                SaveCustomCardButton(
                                    enabled = locationName.trim().length >= 2,
                                    onClick = {
                                        val hints = locationHints.split("،", ",", "-")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .take(3)
                                        onAddLocation(LocationItem(locationName.trim(), hints))
                                        locationName = ""
                                        locationHints = ""
                                        Toast.makeText(context, "به مکان‌های مهمون ناخونده اضافه شد!", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Existing Custom Cards List
            when (selectedTab) {
                CustomCardTab.SHAHNAMEH -> {
                    if (pack.shahnamehPrompts.isEmpty()) {
                        item { EmptyCustomHint("هنوز سؤال شخصی برای شاهنامه نساخته‌اید.") }
                    } else {
                        items(pack.shahnamehPrompts.reversed(), key = { "sh_$it" }) { prompt ->
                            CustomCardRow(
                                title = prompt,
                                subtitle = "سؤال شاهنامه‌ی امشب",
                                onDelete = { onRemoveShahnameh(prompt) },
                            )
                        }
                    }
                }

                CustomCardTab.PANTOMIME -> {
                    if (pack.proverbs.isEmpty()) {
                        item { EmptyCustomHint("هنوز کارت شخصی برای پانتومیم نساخته‌اید.") }
                    } else {
                        items(pack.proverbs.reversed(), key = { "pr_$it" }) { item ->
                            CustomCardRow(
                                title = item,
                                subtitle = "کارت پانتومیم",
                                onDelete = { onRemoveProverb(item) },
                            )
                        }
                    }
                }

                CustomCardTab.HAFT_SANG -> {
                    if (pack.haftSangCards.isEmpty()) {
                        item { EmptyCustomHint("هنوز کارت شخصی برای هفت‌سنگ نساخته‌اید.") }
                    } else {
                        items(pack.haftSangCards.reversed(), key = { "hs_${it.phrase}" }) { card ->
                            val tabooDesc = if (card.tabooWords.isEmpty()) "بدون کلمه ممنوعه"
                            else "ممنوع: ${card.tabooWords.joinToString("، ")}"
                            CustomCardRow(
                                title = card.phrase,
                                subtitle = tabooDesc,
                                onDelete = { onRemoveHaftSang(card) },
                            )
                        }
                    }
                }

                CustomCardTab.TAAROF -> {
                    if (pack.taarofCards.isEmpty()) {
                        item { EmptyCustomHint("هنوز سناریوی شخصی برای تعارف نساخته‌اید.") }
                    } else {
                        items(pack.taarofCards.reversed(), key = { "tr_${it.title}" }) { card ->
                            CustomCardRow(
                                title = card.title,
                                subtitle = card.scenario,
                                onDelete = { onRemoveTaarof(card) },
                            )
                        }
                    }
                }

                CustomCardTab.UNINVITED -> {
                    if (pack.locations.isEmpty()) {
                        item { EmptyCustomHint("هنوز مکان شخصی برای مهمون ناخونده نساخته‌اید.") }
                    } else {
                        items(pack.locations.reversed(), key = { "lc_${it.name}" }) { loc ->
                            val desc = if (loc.hints.isEmpty()) "بدون سرنخ"
                            else "سرنخ: ${loc.hints.joinToString("، ")}"
                            CustomCardRow(
                                title = loc.name,
                                subtitle = desc,
                                onDelete = { onRemoveLocation(loc) },
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Share QR Dialog
    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    "اشتراک بسته‌ی کارت‌ها (${pack.totalCount.toFa()})",
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "کد QR بسته‌ی کارت‌های شخصی",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = "از این صفحه اسکرین‌شات بگیرید یا کد بسته را برای بقیه بفرستید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = "تعداد کارت‌ها برای تصویر QR زیاد است؛ از دکمه‌ی کپی یا ارسال کد استفاده کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerLight,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("کد بسته‌ی کارت پاتوق ۲", shareCode))
                                Toast.makeText(context, "کد بسته کپی شد!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_pack_code_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("کپی کد")
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareCode)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(intent, "ارسال بسته‌ی کارت‌های پاتوق ۲"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.secondary,
                                contentColor = palette.backgroundDeep,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_pack_code_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ارسال")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShareDialog = false }) {
                    Text("بستن", color = palette.textPrimary)
                }
            },
        )
    }

    // Import QR / Code Dialog (Zero-permission Photo Picker + paste field)
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("وارد کردن بسته‌ی کارت", color = palette.secondaryLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            importFeedback = null
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.5.dp, palette.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_qr_image_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.primaryLight)
                        Spacer(Modifier.width(8.dp))
                        Text("انتخاب عکس QR از گالری", color = palette.primaryLight)
                    }

                    Text(
                        text = "یا کد متنی بسته را اینجا جای‌گذاری کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = importCodeDraft,
                        onValueChange = { importCodeDraft = it },
                        placeholder = { Text("PATOOGH1:...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_pack_code_input"),
                    )

                    if (importFeedback != null) {
                        Text(
                            text = importFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dangerLight,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { handleImportedCode(importCodeDraft) },
                    enabled = importCodeDraft.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.backgroundDeep,
                    ),
                    modifier = Modifier.testTag("confirm_import_pack_button"),
                ) { Text("افزودن به بانک") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("انصراف", color = palette.textPrimary)
                }
            },
        )
    }
}

@Composable
private fun SaveCustomCardButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = PatooghColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.backgroundDeep,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("save_custom_card_button"),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("ذخیره در بانک آفلاین", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CustomCardRow(
    title: String,
    subtitle: String,
    onDelete: () -> Unit,
) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف کارت",
                    tint = palette.dangerLight,
                )
            }
        }
    }
}

@Composable
private fun EmptyCustomHint(text: String) {
    val palette = PatooghColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(18.dp),
        )
    }
}

@Suppress("DEPRECATION")
private fun decodeSoftwareBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
