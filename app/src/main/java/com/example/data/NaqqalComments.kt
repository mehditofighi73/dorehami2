package com.example.data

object NaqqalComments {
    val homeGreetings = listOf(
        "بفرمایید چای تازه دم کشیده، پاتوق گرمه!",
        "سماور داره قل‌قل می‌کنه، کدوم کاشی رو انتخاب می‌کنید؟",
        "امشب قراره از خنده اشک تو چشممون جمع بشه!",
        "هیچ‌کس از این پاتوق بدون لقب جدید بیرون نمی‌ره!",
        "گوشی رو بذارید رو حالت بی‌وقفه؛ نقال آماده‌ست!",
    )

    val roundStart = listOf(
        "بزنید به تخته، این دور خیلی دیدنی می‌شه!",
        "وای چه دورهمیِ توپی شد، بسم‌الله!",
        "نقلِ امشب تازه داغ شده، حواستون باشه!",
        "تعارف رو بذارید کنار، میدون بازه!",
    )

    val winLines = listOf(
        "دمتون گرم! کل قهوه‌خونه ریخت به‌هم!",
        "ای‌ول! ته‌دیگ طلایی امشب می‌رسه به شما!",
        "چه بردِ شیرینی، استکان چای‌ها رو ببرید بالا!",
        "ماشاالله به این هوش و حاضرجوابی!",
    )

    val penaltyLines = listOf(
        "چرخ تقدیر چرخید و نوبت جریمه‌ی شیرین رسید!",
        "نترس، جریمه‌ها بی‌خطره ولی خنده‌ش حتمیه!",
        "یه چای قندپهلو بدهید تا جریمه را اجرا کند!",
    )

    fun pickHomeGreeting(): String = homeGreetings.random()
    fun pickRoundStart(): String = roundStart.random()
    fun pickWinLine(): String = winLines.random()
    fun pickPenaltyLine(): String = penaltyLines.random()

    /**
     * «میرزا پاتوق» — Score- and session-aware offline host commentary.
     * Avoids unnecessary Gemini calls while making the party feel alive.
     */
    fun pickSmartComment(
        players: List<Player>,
        matchCount: Int,
        persona: HostPersona = HostPersona.MIRZA,
    ): String {
        val sorted = players.sortedByDescending { it.score }
        val top = sorted.firstOrNull()
        val second = sorted.getOrNull(1)
        val hasScores = top != null && top.score > 0
        val isTie = hasScores && second != null && top.score == second.score
        val isBigLead = hasScores && second != null && (top.score - second.score) >= 10

        val pool = when {
            isTie -> listOf(
                "اوضاع حساس‌تر از دقیقه‌ی نود دربی شده! ${top.name} و ${second.name} سرِ یه امتیاز می‌جنگند!",
                "رقابت شونه‌به‌شونه بین ${top.name} و ${second.name}! یه دور دیگه همه چی رو زیر و رو می‌کنه!",
            )
            isBigLead -> listOf(
                "دوستان، ظاهراً ${top.name} نیومده دورهمی، اومده جام جهانی!",
                "${top.name} با فاصله صدرنشینه؛ کسی هست جلوش رو بگیره؟!",
            )
            matchCount >= 5 -> listOf(
                "ماشاالله چه شبِ پرباری شد! یه استکان چای تازه دم کنید، هنوز راه داریم!",
                "تا الان ${matchCount} دور بازی کردید؛ امشب می‌ره توی تاریخ این جمع!",
            )
            !hasScores -> when (persona) {
                HostPersona.MIRZA -> homeGreetings
                HostPersona.EPIC -> listOf(
                    "بشنوید ای پهلوانان! میدانِ پاتوق گشوده و سماور در جوش است!",
                    "کدام دلیر امشب جامِ قهرمانیِ دورهمی را بر سر می‌گذارد؟",
                )
                HostPersona.SPORTS -> listOf(
                    "سلام و عرض ادب خدمت بینندگان عزیز! همه‌چیز برای یه شب‌نشینیِ طوفانی آماده‌ست!",
                    "بازیکنان گرم کردن؛ فقط یه کلیک تا شروع سوتِ اول فاصله داریم!",
                )
                HostPersona.COMEDY -> listOf(
                    "تذکر مهم: هرکس اینجا الکی تعارف کنه، مستقیم می‌ره چرخ جریمه!",
                    "وای‌فای رو ول کنید، گوشی‌ها رو بذارید کنار؛ فقط همین یکی کافیه!",
                )
                HostPersona.SHIRAZI -> listOf(
                    "ها جونم! بشین زیر سایه‌ی نارنج، عجله نکن؛ بازیِ خوب با حوصله می‌چسبه!",
                    "یه استکان فالوده و چای دم‌کرده بیارید که شبِ شیرازیِ ما تازه شروع شده!",
                )
                HostPersona.SHOMALI -> listOf(
                    "بفرمایید لبِ دریا! نسیم میاد، بخندید و دل بسپارید به دورهمیِ گرممون!",
                    "یه چای لاهیجانِ تازه بریزید که این جمع قراره بترکونه!",
                )
            }
            else -> listOf(
                "فعلاً ${top.avatar} ${top.name} با ${top.score} امتیاز جلوئه؛ ولی پاتوق هنوز داغه!",
                "آفرین به این انرژی! نوبت بازی بعدیه — یا بزنید «امشب با پاتوق»!",
            )
        }
        return pool.random()
    }
}

enum class HostPersona(val label: String, val emoji: String) {
    MIRZA("میرزا پاتوق", "🫖"),
    EPIC("نقالِ حماسی", "📜"),
    SPORTS("گزارشگر داغ", "🎙️"),
    COMEDY("عمو طنزپرداز", "😂"),
    SHIRAZI("دایی‌جان شیرازی", "🌸"),
    SHOMALI("عمو شمالی", "🌿"),
}


