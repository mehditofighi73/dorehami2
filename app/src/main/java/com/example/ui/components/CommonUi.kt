package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GeminiStatus
import com.example.core.formatTimerFa
import com.example.core.toFa
import com.example.data.GameId
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghColors

@Composable
fun PatooghTopBar(
    title: String,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    onBack: (() -> Unit)?,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
    onAbout: (() -> Unit)? = null,
) {
    val palette = PatooghColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = palette.primary,
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (onAbout != null) {
            IconButton(
                onClick = onAbout,
                modifier = Modifier
                    .semantics { contentDescription = "درباره‌ی پاتوق ۲" }
                    .testTag("about_button"),
            ) {
                Text("ⓘ", fontSize = 21.sp, color = palette.primary)
            }
        }

        IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("sound_toggle_button"),
        ) {
            Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = if (soundEnabled) "قطع صدا" else "وصل صدا",
                tint = if (soundEnabled) palette.secondaryLight else palette.textSecondary,
            )
        }

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .semantics {
                    contentDescription = "تغییر تم (تم فعلی: ${themeMode.persianTitle})"
                }
                .testTag("theme_toggle_button"),
        ) {
            Text(
                text = themeMode.emoji,
                fontSize = 20.sp,
            )
        }
    }
}

@Composable
fun NaqqalBanner(
    text: String,
    hostTitle: String = "میرزا پاتوق می‌گه:",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mirza_host_banner"),
        color = palette.surfaceElevated.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "میرزا پاتوق",
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hostTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primaryLight,
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
            }
        }
    }
}

/**
 * Press-and-hold secret card: secret content is ONLY visible while actively pressed!
 */
@Composable
fun HoldToRevealCard(
    hiddenTitle: String,
    hiddenHint: String = "دکمه را نگه دارید تا دیده شود",
    accentColor: Color,
    modifier: Modifier = Modifier,
    revealedContent: @Composable () -> Unit,
) {
    val palette = PatooghColors.current
    var isHolding by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isHolding) 0.97f else 1f,
        animationSpec = spring(),
        label = "reveal_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isHolding) palette.surfaceElevated else palette.surface,
        label = "reveal_bg",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .testTag("hold_to_reveal_card")
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        isHolding = true
                        waitForUpOrCancellation()
                        isHolding = false
                    }
                }
            },
        shape = RoundedCornerShape(24.dp),
        color = bgColor,
        border = BorderStroke(
            width = 2.dp,
            color = if (isHolding) accentColor else palette.borderAccent.copy(alpha = 0.55f),
        ),
        shadowElevation = if (isHolding) 10.dp else 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isHolding) {
                revealedContent()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f))
                            .border(1.5.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "کارت مخفی",
                            tint = accentColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        text = hiddenTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = hiddenHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimerPill(
    secondsLeft: Int,
    urgentThreshold: Int = 10,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val urgent = secondsLeft <= urgentThreshold
    val borderColor = if (urgent) palette.dangerLight else palette.primary
    val bgColor = if (urgent) palette.danger.copy(alpha = 0.25f) else palette.surfaceElevated
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Text(
            text = formatTimerFa(secondsLeft),
            style = MaterialTheme.typography.headlineLarge,
            color = if (urgent) palette.dangerLight else palette.primaryLight,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun RulesGateScreen(
    gameId: GameId,
    playerCount: Int,
    geminiStatus: GeminiStatus,
    onGenerateFreshCard: (() -> Unit)?,
    onStart: () -> Unit,
    onOpenPlayers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val needsMorePlayers = playerCount < gameId.minPlayers

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        // Ornate emblem
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            gameId.accentColor.copy(alpha = 0.35f),
                            palette.surfaceElevated,
                        )
                    )
                )
                .border(2.dp, gameId.accentColor, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = gameId.emoji, fontSize = 44.sp)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = gameId.title,
                style = MaterialTheme.typography.displayMedium,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "${gameId.subtitle} • بهترین برای ${gameId.recommendedLabel}",
                style = MaterialTheme.typography.titleMedium,
                color = gameId.accentColor,
                textAlign = TextAlign.Center,
            )
        }

        // 3-line Rules Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, palette.borderAccent.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "قوانین کوتاه (۳ خط):",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primary,
                )
                gameId.ruleLines.forEachIndexed { idx, line ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(gameId.accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (idx + 1).toFa(),
                                style = MaterialTheme.typography.titleMedium,
                                color = gameId.accentColor,
                            )
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (needsMorePlayers) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.danger.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, palette.dangerLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "این بازی حداقل ${gameId.minPlayers.toFa()} بازیکن نیاز دارد (الان ${playerCount.toFa()} نفر ثبت شده‌اند).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(
                        onClick = onOpenPlayers,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rules_add_players_button"),
                    ) {
                        Text("رفتن به لیست بازیکن‌ها")
                    }
                }
            }
        }

        if (onGenerateFreshCard != null) {
            GeminiFreshCardButton(
                status = geminiStatus,
                onClick = onGenerateFreshCard,
            )
        }

        Button(
            onClick = onStart,
            enabled = !needsMorePlayers,
            colors = ButtonDefaults.buttonColors(
                containerColor = gameId.accentColor,
                contentColor = palette.backgroundDeep,
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(58.dp)
                .testTag("start_game_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "شروع بازی",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun GeminiFreshCardButton(
    status: GeminiStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = status !is GeminiStatus.Loading,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, palette.secondaryLight.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("gemini_fresh_card_button"),
        ) {
            if (status is GeminiStatus.Loading) {
                CircularProgressIndicator(
                    color = palette.secondaryLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("در حال ساخت کارت تازه...", color = palette.secondaryLight)
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.secondaryLight,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "کارت تازه با Gemini (اختیاری)",
                    color = palette.secondaryLight,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        when (status) {
            is GeminiStatus.Success -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "✨ ${status.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.success,
                    textAlign = TextAlign.Center,
                )
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, palette.primaryLight.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("gemini_regenerate_card_button"),
                ) {
                    Text(
                        text = "این کارت خوب نبود؟ دوباره بساز ↻",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primaryLight,
                    )
                }
            }
            is GeminiStatus.Error -> Text(
                text = status.message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryLight,
                textAlign = TextAlign.Center,
            )
            else -> Unit
        }
    }
}

/**
 * Reusable «پاس‌دادن امن گوشی» privacy shield for pass-and-play games.
 * Keeps previous player's content hidden until the next player explicitly taps ready.
 */
@Composable
fun SafeHandoffCard(
    targetPlayerName: String,
    targetPlayerAvatar: String,
    subtitle: String,
    progressLabel: String,
    buttonLabel: String,
    accentColor: Color,
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "safe_handoff_ready_button",
) {
    val palette = PatooghColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = accentColor.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
        ) {
            Text(
                text = progressLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(2.dp, accentColor),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(accentColor.copy(alpha = 0.18f), palette.surfaceElevated)
                        )
                    )
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.5.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "پرده امن گوشی",
                        tint = accentColor,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Text(
                    text = "گوشی را امن بدهید به:",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSecondary,
                )
                Text(
                    text = "$targetPlayerAvatar $targetPlayerName",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.primaryLight,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Button(
            onClick = onReady,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = palette.backgroundDeep,
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag(testTag),
        ) {
            Icon(Icons.Rounded.Visibility, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

