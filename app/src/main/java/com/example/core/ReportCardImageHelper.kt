package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.ui.theme.PatooghPalette
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a shareable 1080x1350 Persian Night Report PNG card using Android Canvas
 * and shares it via FileProvider with zero storage permissions.
 */
object ReportCardImageHelper {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun renderReportBitmap(
        context: Context,
        groupName: String,
        players: List<Player>,
        matchHistory: List<MatchRecord>,
        freshCardCount: Int,
        palette: PatooghPalette,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgDeep = palette.backgroundDeep.toArgb()
        val bgMain = palette.background.toArgb()
        val surface = palette.surface.toArgb()
        val surfaceElevated = palette.surfaceElevated.toArgb()
        val primary = palette.primary.toArgb()
        val primaryLight = palette.primaryLight.toArgb()
        val secondary = palette.secondary.toArgb()
        val secondaryLight = palette.secondaryLight.toArgb()
        val textPrimary = palette.textPrimary.toArgb()
        val textSecondary = palette.textSecondary.toArgb()
        val borderAccent = palette.borderAccent.toArgb()

        val displayFont = runCatching { ResourcesCompat.getFont(context, R.font.lalezar) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val bodyFont = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        // 1. Background gradient
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, CARD_HEIGHT.toFloat(),
                intArrayOf(bgMain, bgDeep, bgMain),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Decorative subtle corner circles
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            alpha = 26
        }
        canvas.drawCircle(110f, 110f, 220f, decoPaint)
        decoPaint.color = secondary
        decoPaint.alpha = 24
        canvas.drawCircle(CARD_WIDTH - 90f, CARD_HEIGHT - 120f, 260f, decoPaint)

        // 2. Outer ornate frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = borderAccent
            alpha = 180
        }
        canvas.drawRoundRect(RectF(40f, 40f, CARD_WIDTH - 40f, CARD_HEIGHT - 40f), 48f, 48f, framePaint)

        val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = secondaryLight
            alpha = 90
        }
        canvas.drawRoundRect(RectF(56f, 56f, CARD_WIDTH - 56f, CARD_HEIGHT - 56f), 40f, 40f, innerFrame)

        // 3. Header title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 78f
            color = primary
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("کارنامه‌ی شب‌نشینی پاتوق ۲", CARD_WIDTH / 2f, 152f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 34f
            color = secondaryLight
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("جمع: $groupName  •  ${players.size.toFa()} هم‌نشین", CARD_WIDTH / 2f, 208f, subtitlePaint)

        // 4. Champion Hero Box
        val ranked = players.sortedByDescending { it.score }
        val champion = ranked.firstOrNull()
        val totalPoints = players.sumOf { it.score }

        val heroRect = RectF(92f, 250f, CARD_WIDTH - 92f, 520f)
        val heroBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfaceElevated
        }
        canvas.drawRoundRect(heroRect, 36f, 36f, heroBg)

        val heroBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = primary
        }
        canvas.drawRoundRect(heroRect, 36f, 36f, heroBorder)

        val trophyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 86f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("👑", CARD_WIDTH / 2f, 355f, trophyPaint)

        val champNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 62f
            color = primaryLight
            textAlign = Paint.Align.CENTER
        }
        val champLine = if (champion != null && champion.score > 0) {
            "قهرمان امشب: ${champion.avatar} ${champion.name}"
        } else {
            "شروع یک دورهمی تازه!"
        }
        canvas.drawText(champLine, CARD_WIDTH / 2f, 434f, champNamePaint)

        val champSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 30f
            color = textSecondary
            textAlign = Paint.Align.CENTER
        }
        val champSub = if (champion != null && champion.score > 0) {
            val rankTitle = getFunRankTitle(champion.score, isTopScorer = true, rankIndex = 0)
            "$rankTitle  •  ${champion.score.toFa()} امتیاز"
        } else {
            "امتیازهای امشب هنوز ثبت نشده‌اند"
        }
        canvas.drawText(champSub, CARD_WIDTH / 2f, 486f, champSubPaint)

        // 5. Stat Pills Row
        val pillY = 556f
        val pillH = 104f
        val pillGap = 24f
        val pillW = (CARD_WIDTH - 184f - pillGap * 2) / 3f
        val stats = listOf(
            "کل امتیازها" to totalPoints.toFa(),
            "بازی‌های ثبت‌شده" to matchHistory.size.toFa(),
            "کارت‌های ویژه" to freshCardCount.toFa(),
        )
        stats.forEachIndexed { i, (label, value) ->
            val left = 92f + i * (pillW + pillGap)
            val rect = RectF(left, pillY, left + pillW, pillY + pillH)
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface }
            canvas.drawRoundRect(rect, 24f, 24f, pillFill)
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = borderAccent
                alpha = 110
            }
            canvas.drawRoundRect(rect, 24f, 24f, pillStroke)

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 44f
                color = primaryLight
                textAlign = Paint.Align.CENTER
            }
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyFont
                textSize = 23f
                color = textSecondary
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(value, rect.centerX(), rect.top + 52f, valPaint)
            canvas.drawText(label, rect.centerX(), rect.top + 88f, lblPaint)
        }

        // 6. Leaderboard rows (up to 6)
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 32f
            color = secondaryLight
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("رده‌بندی نهایی جمع:", CARD_WIDTH - 96f, 720f, sectionPaint)

        var rowTop = 746f
        val rowHeight = 76f
        val rowGap = 14f
        ranked.take(6).forEachIndexed { idx, player ->
            val rowRect = RectF(92f, rowTop, CARD_WIDTH - 92f, rowTop + rowHeight)
            val rowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (idx == 0) surfaceElevated else surface
            }
            canvas.drawRoundRect(rowRect, 20f, 20f, rowFill)
            if (idx == 0) {
                val topStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = primary
                }
                canvas.drawRoundRect(rowRect, 20f, 20f, topStroke)
            }

            val medal = when (idx) {
                0 -> "🥇"
                1 -> "🥈"
                2 -> "🥉"
                else -> (idx + 1).toFa()
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyFont
                textSize = 32f
                color = textPrimary
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(
                "$medal  ${player.avatar} ${player.name}",
                rowRect.right - 28f,
                rowRect.centerY() + 11f,
                namePaint,
            )

            val rankTitle = getFunRankTitle(player.score, isTopScorer = idx == 0 && player.score > 0, rankIndex = idx)
            val titleSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyFont
                textSize = 23f
                color = secondaryLight
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(rankTitle, rowRect.centerX() - 40f, rowRect.centerY() + 8f, titleSmall)

            val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 38f
                color = primary
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("${player.score.toFa()} امتیاز", rowRect.left + 28f, rowRect.centerY() + 12f, scorePaint)

            rowTop += rowHeight + rowGap
        }

        // 7. Footer branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 28f
            color = textSecondary
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("پاتوق ۲ • شب‌نشینیِ توی گوشی 🫖", CARD_WIDTH / 2f, CARD_HEIGHT - 86f, footerPaint)

        return bitmap
    }

    fun shareReportImage(
        context: Context,
        groupName: String,
        players: List<Player>,
        matchHistory: List<MatchRecord>,
        freshCardCount: Int,
        palette: PatooghPalette,
    ): Boolean {
        var reportFile: File? = null
        return try {
            val bitmap = renderReportBitmap(
                context = context,
                groupName = groupName,
                players = players,
                matchHistory = matchHistory,
                freshCardCount = freshCardCount,
                palette = palette,
            )
            try {
                val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
                val file = File(dir, "patoogh_report_${System.currentTimeMillis()}_${System.nanoTime()}.png")
                reportFile = file
                val compressed = FileOutputStream(file).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                if (!compressed || !file.isFile || file.length() == 0L) {
                    file.delete()
                    return false
                }
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "کارنامه‌ی شب‌نشینی «$groupName» در پاتوق ۲ 🫖")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "اشتراک تصویر کارنامه‌ی پاتوق ۲"))
                true
            } finally {
                bitmap.recycle()
            }
        } catch (_: Exception) {
            reportFile?.delete()
            false
        }
    }
}
