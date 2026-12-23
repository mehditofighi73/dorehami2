package com.example.data

/**
 * «امشب رو بسپر به پاتوق» — Pure offline party night conductor.
 * Generates a balanced multi-stage playlist based on group type, mood,
 * available time, player count, and recent match history.
 */
enum class PartyGroupType(val label: String, val emoji: String) {
    FAMILY("خانوادگی", "👨‍👩‍👧‍👦"),
    CLOSE_FRIENDS("رفقای صمیمی", "🍕"),
    COUPLES("زوج‌ها", "💕"),
    UNIVERSITY("دانشجویی", "🎓"),
    COWORKERS("همکاران", "🏢"),
    ICEBREAKER("آشنایی اولیه", "👋"),
    BIRTHDAY("تولد", "🎂"),
    TRIP("سفر", "🏕️"),
}

enum class PartyMood(val label: String, val emoji: String) {
    LAUGH("فقط بخندیم", "😂"),
    BRAIN("رقابت فکری", "🧠"),
    EXCITEMENT("هیجان و چالش", "🔥"),
    WARM("صمیمی و احساسی", "❤️"),
    PLAYFUL("شیطنت و سرگرمی", "🤪"),
    MIX("همه‌چی قاطی", "🎲"),
}

enum class PartyDuration(val label: String, val minutes: Int, val stageCount: Int) {
    MIN_15("۱۵ دقیقه", 15, 2),
    MIN_30("۳۰ دقیقه", 30, 3),
    MIN_60("۱ ساعت", 60, 4),
    MIN_120("۲ ساعت", 120, 6),
    ENDLESS("تا وقتی خسته بشیم!", 180, 7),
}

data class PartyStage(
    val stepNumber: Int,
    val gameId: GameId,
    val estimatedMinutes: Int,
    val stageRole: String,
    val tip: String,
)

data class PartyNightPlan(
    val groupType: PartyGroupType,
    val mood: PartyMood,
    val duration: PartyDuration,
    val headline: String,
    val backgroundGameHint: String,
    val stages: List<PartyStage>,
)

object PartyPlanner {

    private val roleLabels = listOf(
        "یخ‌شکن و گرم کردن جمع",
        "اوجِ خنده و هیجان",
        "چالشِ اصلی دورهمی",
        "رقابت داغِ میانه شب",
        "غافلگیری و پیچش جمع",
        "دورِ تعیین قهرمان",
        "حسنِ ختامِ خاطره‌انگیز",
    )

    fun buildPlan(
        groupType: PartyGroupType,
        mood: PartyMood,
        duration: PartyDuration,
        playerCount: Int,
        recentGameTitles: List<String> = emptyList(),
    ): PartyNightPlan {
        val eligible = GameId.entries.filter {
            !it.isAppendix && playerCount >= it.minPlayers && it != GameId.SECRET_MISSION
        }.ifEmpty {
            listOf(GameId.PANTOMIME, GameId.TIME_BOMB, GameId.TWENTY_QUESTIONS)
        }

        val scored = eligible.map { game ->
            var score = 0
            score += moodScore(game, mood)
            score += groupScore(game, groupType)
            if (game.title in recentGameTitles.take(4)) score -= 5
            if (playerCount <= game.recommendedMax) score += 2
            game to score
        }.sortedByDescending { it.second }

        val targetCount = duration.stageCount.coerceAtMost(scored.size.coerceAtLeast(1))
        val selected = mutableListOf<GameId>()

        // Ensure a warm/memorable opener or closer when appropriate
        if (mood == PartyMood.WARM || groupType == PartyGroupType.FAMILY || groupType == PartyGroupGroupHint.ICEBREAKER_TYPE) {
            scored.firstOrNull { it.first == GameId.SHAHNAMEH_TONIGHT }?.let {
                selected.add(it.first)
            }
        }

        for ((game, _) in scored) {
            if (selected.size >= targetCount) break
            if (game !in selected) selected.add(game)
        }

        val perStage = (duration.minutes / selected.size.coerceAtLeast(1)).coerceIn(5, 25)
        val stages = selected.mapIndexed { idx, game ->
            val role = when {
                idx == selected.lastIndex && selected.size > 1 -> roleLabels.last()
                else -> roleLabels[idx % (roleLabels.size - 1)]
            }
            PartyStage(
                stepNumber = idx + 1,
                gameId = game,
                estimatedMinutes = perStage,
                stageRole = role,
                tip = tipFor(game),
            )
        }

        val headline = "برنامه‌ی «${groupType.label}» • حال‌وهوای ${mood.label} (${duration.label})"
        val bgHint = "پیشنهاد میرزا پاتوق: برای جذابیت دوچندان، «مأموریت مخفی» یا «کلمه‌ی ممنوعه» را کنار کل این برنامه روشن نگه دارید!"

        return PartyNightPlan(
            groupType = groupType,
            mood = mood,
            duration = duration,
            headline = headline,
            backgroundGameHint = bgHint,
            stages = stages,
        )
    }

    private object PartyGroupGroupHint {
        val ICEBREAKER_TYPE = PartyGroupType.ICEBREAKER
    }

    private fun moodScore(game: GameId, mood: PartyMood): Int = when (mood) {
        PartyMood.LAUGH -> when (game) {
            GameId.PATOGH_COURT, GameId.PANTOMIME, GameId.NAQQALI, GameId.TAAROF_BATTLE, GameId.TELEPHONE_WHISPER -> 6
            GameId.SHAHNAMEH_TONIGHT, GameId.TIME_BOMB -> 4
            else -> 2
        }
        PartyMood.BRAIN -> when (game) {
            GameId.MAFIA_NARRATOR, GameId.TWENTY_QUESTIONS, GameId.UNINVITED_GUEST, GameId.ESM_FAMIL, GameId.MOSHAREH, GameId.HAFT_SIN_COOP -> 6
            GameId.SHAH_DOZD_VAZIR, GameId.HAFT_SANG -> 4
            else -> 1
        }
        PartyMood.EXCITEMENT -> when (game) {
            GameId.MAFIA_NARRATOR, GameId.TIME_BOMB, GameId.HAFT_SANG, GameId.GOL_YA_POOCH, GameId.ESM_FAMIL -> 6
            GameId.UNINVITED_GUEST, GameId.PATOGH_COURT, GameId.TELEPHONE_WHISPER -> 4
            else -> 2
        }
        PartyMood.WARM -> when (game) {
            GameId.SHAHNAMEH_TONIGHT, GameId.MOSHAREH, GameId.TWENTY_QUESTIONS, GameId.HAFT_SIN_COOP -> 6
            GameId.TAAROF_BATTLE, GameId.NAQQALI, GameId.TELEPHONE_WHISPER -> 4
            else -> 2
        }
        PartyMood.PLAYFUL -> when (game) {
            GameId.PATOGH_COURT, GameId.SHAH_DOZD_VAZIR, GameId.GOL_YA_POOCH, GameId.TIME_BOMB, GameId.TELEPHONE_WHISPER -> 6
            GameId.TAAROF_BATTLE, GameId.UNINVITED_GUEST, GameId.MAFIA_NARRATOR -> 5
            else -> 2
        }
        PartyMood.MIX -> when (game) {
            GameId.MAFIA_NARRATOR, GameId.SHAHNAMEH_TONIGHT, GameId.PATOGH_COURT, GameId.TIME_BOMB, GameId.HAFT_SANG, GameId.TELEPHONE_WHISPER -> 5
            GameId.PANTOMIME, GameId.GOL_YA_POOCH, GameId.UNINVITED_GUEST, GameId.HAFT_SIN_COOP -> 4
            else -> 3
        }
    }

    private fun groupScore(game: GameId, group: PartyGroupType): Int = when (group) {
        PartyGroupType.FAMILY -> when (game) {
            GameId.SHAHNAMEH_TONIGHT, GameId.PANTOMIME, GameId.ESM_FAMIL, GameId.TWENTY_QUESTIONS, GameId.GOL_YA_POOCH -> 5
            else -> 2
        }
        PartyGroupType.CLOSE_FRIENDS -> when (game) {
            GameId.PATOGH_COURT, GameId.SHAHNAMEH_TONIGHT, GameId.TIME_BOMB, GameId.UNINVITED_GUEST -> 5
            else -> 3
        }
        PartyGroupType.COUPLES -> when (game) {
            GameId.SHAHNAMEH_TONIGHT, GameId.TAAROF_BATTLE, GameId.MOSHAREH, GameId.TWENTY_QUESTIONS -> 5
            else -> 2
        }
        PartyGroupType.UNIVERSITY -> when (game) {
            GameId.PATOGH_COURT, GameId.UNINVITED_GUEST, GameId.TIME_BOMB, GameId.HAFT_SANG -> 5
            else -> 3
        }
        PartyGroupType.COWORKERS -> when (game) {
            GameId.TWENTY_QUESTIONS, GameId.ESM_FAMIL, GameId.PANTOMIME, GameId.TAAROF_BATTLE -> 5
            else -> 2
        }
        PartyGroupType.ICEBREAKER -> when (game) {
            GameId.SHAHNAMEH_TONIGHT, GameId.TWENTY_QUESTIONS, GameId.TIME_BOMB, GameId.PANTOMIME -> 5
            else -> 2
        }
        PartyGroupType.BIRTHDAY -> when (game) {
            GameId.PATOGH_COURT, GameId.TIME_BOMB, GameId.PANTOMIME, GameId.NAQQALI -> 5
            else -> 3
        }
        PartyGroupType.TRIP -> when (game) {
            GameId.TIME_BOMB, GameId.GOL_YA_POOCH, GameId.SHAH_DOZD_VAZIR, GameId.UNINVITED_GUEST -> 5
            else -> 3
        }
    }

    private fun tipFor(game: GameId): String = when (game) {
        GameId.SHAHNAMEH_TONIGHT -> "گوشی دست‌به‌دست می‌چرخه و خاطره‌ها رو بدون ذخیره نگه می‌داره!"
        GameId.PATOGH_COURT -> "برای خنده‌دارتر شدن، جدی‌ترین نفر جمع رو قاضی کنید!"
        GameId.TIME_BOMB -> "تایمر مخفیه؛ قبل از اینکه دستتون بترکه سریع جواب بدید!"
        GameId.UNINVITED_GUEST -> "سؤال‌های غیرمستقیم بپرسید تا مهمون ناخونده مکان رو نفهمه."
        GameId.GOL_YA_POOCH -> "دو تیم بسازید و با «شاه‌گل» هیجان رو دوبرابر کنید."
        GameId.TAAROF_BATTLE -> "مکث بیشتر از ۴ ثانیه یعنی باختِ فوری!"
        GameId.PANTOMIME -> "بدون هیچ حرفی و فقط با اشاره اجرا کنید!"
        GameId.HAFT_SANG -> "ترکیب پانتومیم، تابو و امتیاز تیمی."
        GameId.SHAH_DOZD_VAZIR -> "وزیر باید با سؤال پرسیدن دزد رو پیدا کنه!"
        GameId.TWENTY_QUESTIONS -> "سرنخ‌ها رو یکی‌یکی باز کنید."
        GameId.MOSHAREH -> "حرف آخر بیت قبلی رو روی صفحه بزنید."
        GameId.ESM_FAMIL -> "قبل از سوت کتری همه‌ی دسته‌ها رو پر کنید!"
        GameId.NAQQALI -> "سه کلمه‌ی تصادفی رو به سبک شاهنامه به هم بچسبونید!"
        GameId.TELEPHONE_WHISPER -> "جمله رو پشت پرده‌ی امن بخونید و با لحن خودتون عوضش کنید!"
        GameId.HAFT_SIN_COOP -> "هیچ‌کس حذف نمی‌شه؛ با هم‌فکری همه سرنخ‌ها رو سبز کنید!"
        GameId.MAFIA_NARRATOR -> "سناریوی سریع خانوادگی یا کلاسیک؛ گوشی خودش راویِ تمام‌آفلاین شبه!"
        else -> "با لبخند و حوصله شروع کنید!"
    }
}
