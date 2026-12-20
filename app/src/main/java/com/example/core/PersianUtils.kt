package com.example.core

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') sb.append(PERSIAN_DIGITS[ch - '0'])
        else sb.append(ch)
    }
    return sb.toString()
}

fun Int.toFa(): String = toString().toPersianDigits()

fun formatTimerFa(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val min = safe / 60
    val sec = safe % 60
    val raw = "%02d:%02d".format(min, sec)
    return raw.toPersianDigits()
}

fun getFunRankTitle(score: Int, isTopScorer: Boolean, rankIndex: Int): String {
    if (score <= 0) return "مهمون تازه‌وارد ☕"
    if (isTopScorer && score >= 40) return "سلطان ته‌دیگ 👑"
    if (isTopScorer && score >= 20) return "شاه‌تعارف ✨"
    return when (rankIndex) {
        0 -> "پادشاه پاتوق 👑"
        1 -> "نقالِ اعظم 🎭"
        2 -> "استاد چای‌ریزی 🫖"
        else -> when {
            score >= 30 -> "خوش‌مشربِ مجلس 🌟"
            score >= 15 -> "شیرین‌سخن 😊"
            score >= 8 -> "پامهره‌ی دورهمی 🧿"
            else -> "چای‌شیرینِ جمع 🍬"
        }
    }
}
