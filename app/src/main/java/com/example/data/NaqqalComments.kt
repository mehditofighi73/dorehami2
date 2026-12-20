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
}
