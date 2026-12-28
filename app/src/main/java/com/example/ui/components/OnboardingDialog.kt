package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.PatooghColors

private data class OnboardingStep(
    val emoji: String,
    val title: String,
    val description: String,
)

private val onboardingSteps = listOf(
    OnboardingStep(
        emoji = "📱",
        title = "یه گوشی، یه جمع، یه سماور!",
        description = "برای کل دورهمی فقط یک گوشی کافی است؛ مثل استکان چای دست‌به‌دستش کنید، هر نفر در نوبت خودش کارت را ببیند و بدهد به نفر بعدی. قدم‌تون رو چشم!",
    ),
    OnboardingStep(
        emoji = "🤫",
        title = "شتر دیدی ندیدی!",
        description = "در بازی‌های مخفی مثل «مهمون ناخونده» یا «شاهنامه‌ی امشب»، کارت فقط وقتی نگهش داری دیده می‌شود و هیچ خاطره‌ای از این پاتوق بیرون نمی‌رود؛ همه‌چیز آفلاین و توی همین گوشی است.",
    ),
    OnboardingStep(
        emoji = "🏆",
        title = "هر جمعی، بساط خودش!",
        description = "برای «خانواده» و «دوستان» جمع جدا بسازید، با کد QR کارت‌های خودتان را ردوبدل کنید و آخر شب کارنامه‌ی تصویری را بفرستید توی گروه تا جای غایب‌ها سبز شود!",
    ),
)

@Composable
fun FirstRunOnboardingDialog(
    onFinish: () -> Unit,
) {
    val palette = PatooghColors.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = onboardingSteps[stepIndex]
    val isLast = stepIndex == onboardingSteps.lastIndex

    Dialog(onDismissRequest = onFinish) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(2.dp, palette.primary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedContent(targetState = step, label = "onboarding_step") { current ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(current.emoji, fontSize = 42.sp)
                        }
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryLight,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = current.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Step indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    onboardingSteps.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (i == stepIndex) 24.dp else 8.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(
                                    if (i == stepIndex) palette.primary else palette.textSecondary.copy(alpha = 0.4f)
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("onboarding_skip_button"),
                    ) {
                        Text("فعلاً رد کن، برو بازی", color = palette.textSecondary)
                    }
                    Button(
                        onClick = {
                            if (isLast) onFinish() else stepIndex++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.backgroundDeep,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_next_button"),
                    ) {
                        Text(
                            text = if (isLast) "سماور روشنه، بزن بریم!" else "قدم بعدی",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
