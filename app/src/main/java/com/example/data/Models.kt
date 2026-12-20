package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemeMode

val AVAILABLE_AVATARS = listOf("🧿", "🍉", "🫖", "🐟", "🥖", "🚗", "🌹", "🍋")

data class Player(
    val id: String,
    val name: String,
    val avatar: String,
    val score: Int = 0,
)

enum class GameId(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val minPlayers: Int,
    val ruleLines: List<String>,
    val accentHex: Long,
    val isAppendix: Boolean = false,
) {
    UNINVITED_GUEST(
        title = "مهمون ناخونده",
        subtitle = "کی لو می‌ره؟",
        emoji = "🕵️",
        minPlayers = 3,
        ruleLines = listOf(
            "گوشی را دست‌به‌دست کنید؛ هرکس دکمه را نگه دارد تا مکان مشترک را ببیند (جز یک مهمون ناخونده!).",
            "۵ دقیقه سؤال‌های غیرمستقیم بپرسید تا ناخونده لو برود، بدون اینکه اسم مکان را لو بدهید.",
            "در پایان رأی بدهید؛ اگر ناخونده گیر بیفتد، یک شانس برای حدس زدن مکان دارد!"
        ),
        accentHex = 0xFF14B8A6,
    ),
    TAAROF_BATTLE(
        title = "نبرد تعارف",
        subtitle = "قابله‌تان نیست!",
        emoji = "🫖",
        minPlayers = 2,
        ruleLines = listOf(
            "دو نفر روبه‌روی هم می‌نشینند و روی یک سناریوی ایرانی تعارف را شروع می‌کنند.",
            "مکث بیشتر از ۴ ثانیه، تکرار جمله، یا «قبول کردن» یعنی باختِ فوری!",
            "جمع با «تعارف‌سنج» انیمیشنی داوری می‌کند و برنده امتیاز می‌گیرد."
        ),
        accentHex = 0xFFF5B041,
    ),
    MOSHAREH(
        title = "مشاعره‌ی نبردی",
        subtitle = "بیت بزن ببر!",
        emoji = "📜",
        minPlayers = 2,
        ruleLines = listOf(
            "دو تیم با ۳ جان روبه‌روی هم می‌نشینند و هر نوبت ۲۰ ثانیه برای خواندن بیت فرصت دارند.",
            "حرف آخر بیتِ قبلی را با یک لمس از شبکه‌ی حروف فارسی انتخاب کنید تا حرف شروع تیم بعد شود.",
            "با دکمه‌ی «اعتراض»، جمع رأی می‌دهد که بیت واقعی بوده یا من‌درآوردی!"
        ),
        accentHex = 0xFF38BDF8,
    ),
    ESM_FAMIL(
        title = "اسم‌وفامیلِ انفجاری",
        subtitle = "سوت کتری و استپ!",
        emoji = "💥",
        minPlayers = 2,
        ruleLines = listOf(
            "یک حرف تصادفی و ۶ دسته‌ی عجیب و غریب (نصفش دیوانه!) روی صفحه می‌آید.",
            "روی کاغذ یا در ذهن بنویسید؛ تایمر آخرش سوت کتری می‌زند یا سریع‌ترین نفر «استپ!» می‌زند.",
            "جمع امتیاز می‌دهد: ۱۰ امتیاز برای جواب یکتا و ۵ امتیاز برای جواب تکراری!"
        ),
        accentHex = 0xFFEC4899,
    ),
    PANTOMIME(
        title = "پانتومیم ضرب‌المثلی",
        subtitle = "بی‌صدا اجرا کن!",
        emoji = "🎭",
        minPlayers = 2,
        ruleLines = listOf(
            "دو تیم تشکیل بدهید؛ یک نفر فقط با اشاره و بدون حرف زدن ضرب‌المثل را اجرا می‌کند.",
            "هر نوبت ۶۰ ثانیه فرصت دارید و حداکثر ۲ بار می‌توانید کارت را رد کنید.",
            "برای هر ضرب‌المثل درست امتیاز بگیرید و قهرمان شب را معلوم کنید!"
        ),
        accentHex = 0xFFA855F7,
    ),
    NAQQALI(
        title = "نقالیِ دیوانه",
        subtitle = "حماسه‌ی امشب!",
        emoji = "🔥",
        minPlayers = 2,
        ruleLines = listOf(
            "هر نفر ۳ کلمه‌ی تصادفی و بامزه می‌گیرد و در ۲۰ ثانیه ادامه‌ی داستان را به سبک نقالی می‌گوید.",
            "جمع به هر اجرای حماسی از ۱ تا ۵ امتیاز می‌دهد و جمله ذخیره می‌شود.",
            "در پایان «حماسه‌ی امشب» کامل نمایش داده می‌شود و می‌توانید کپی کنید!"
        ),
        accentHex = 0xFFF97316,
    ),
    HAFEZ_FAL(
        title = "فال حافظ",
        subtitle = "ضمیمه‌ی شب‌نشینی",
        emoji = "🌹",
        minPlayers = 2,
        ruleLines = listOf(
            "نیت کنید و یک بیت اصیل و مطمئن از دیوان حافظ برای خودتان باز کنید.",
            "بقیه‌ی جمع هرکدام یک «تعبیر خنده‌دار و خودمونی» از بیت می‌دهند.",
            "صاحب فال بهترین تعبیر را انتخاب می‌کند و به تعبیرگر جایزه می‌رسد!"
        ),
        accentHex = 0xFFE63946,
        isAppendix = true,
    );

    val accentColor: Color get() = Color(accentHex)
}

data class LocationItem(
    val name: String,
    val hints: List<String>,
)

data class TaarofScenario(
    val title: String,
    val scenario: String,
    val opener: String,
)

data class HafezCouplet(
    val firstLine: String,
    val secondLine: String,
    val themeHint: String,
)

data class PenaltyItem(
    val type: String, // "جرئت" or "حقیقت"
    val text: String,
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.GHAHVEKHANEH,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
)

/**
 * Helper to deal items randomly without repeating until the full deck is exhausted.
 */
class DeckManager<T>(initialItems: List<T>) {
    private val masterItems = initialItems.toMutableList()
    private val remaining = initialItems.shuffled().toMutableList()

    fun draw(): T {
        if (remaining.isEmpty()) {
            remaining.addAll(masterItems.shuffled())
        }
        return remaining.removeAt(0)
    }

    fun drawMultiple(count: Int): List<T> {
        val result = mutableListOf<T>()
        repeat(count.coerceAtMost(masterItems.size.coerceAtLeast(1))) {
            result.add(draw())
        }
        return result
    }

    fun addFreshCard(item: T, toFront: Boolean = true) {
        masterItems.add(item)
        if (toFront) remaining.add(0, item) else remaining.add(item)
    }

    fun allItems(): List<T> = masterItems.toList()
}
