package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.core.toFa
import com.example.ui.theme.AppThemeMode
import java.security.MessageDigest
import kotlin.random.Random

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
    val recommendedMax: Int = 12,
    val isAppendix: Boolean = false,
    val isFeatured: Boolean = false,
) {
    SHAHNAMEH_TONIGHT(
        title = "شاهنامه‌ی امشب",
        subtitle = "خاطره‌گویی دور کرسی + شاهنامه و گلستان گنجور",
        emoji = "📜",
        minPlayers = 2,
        ruleLines = listOf(
            "اول شب، مثل دور کرسی، گوشی دست‌به‌دست می‌شود و هر نفر مخفیانه به ۲ سؤال کوتاه جواب می‌دهد (سؤالی را دوست نداشتید، ردش کنید!).",
            "هر جواب به‌عنوان یک «فصل» پخش می‌شود و جمع حدس می‌زند خاطره مال کیست؛ لقب‌ها زنده عوض می‌شوند!",
            "آخر شب «طومار امشب» با قهرمان و رسواترین لحظه ساخته می‌شود و جواب‌ها با یک لمس از گوشی پاک می‌شوند."
        ),
        accentHex = 0xFFF59E0B,
        recommendedMax = 8,
        isFeatured = true,
    ),
    HAFT_SANG(
        title = "هفت‌سنگِ پیشرفته",
        subtitle = "سنگ روی سنگ؛ پانتومیم و کلمه‌های ممنوعه، تیمی",
        emoji = "🪨",
        minPlayers = 2,
        ruleLines = listOf(
            "بازیکن‌ها به ۲ تیم تقسیم می‌شوند؛ هر سنگ یک کارت دارد: پانتومیم، کلمه‌های ممنوعه یا راهنمایی یک‌کلمه‌ای، همراه با یک چالش حرکتی.",
            "با هر حدس درست یک سنگ می‌افتد و امتیازِ همان سنگ (۱ تا ۳) ثبت می‌شود؛ هر ۷ سنگ را بیندازید تا ۵ امتیاز اضافه، مثل ته‌دیگ طلایی، مال شما شود!",
            "در پایان هر نوبت می‌توانید داوری را اصلاح کنید و امتیازها را مستقیم برای اعضای تیم ثبت نمایید!"
        ),
        accentHex = 0xFF22D3EE,
        isFeatured = false,
    ),
    GOL_YA_POOCH(
        title = "گل یا پوچِ تیمی",
        subtitle = "خالی‌بازی و چشم‌خوانی؛ گل کجاست؟",
        emoji = "🤲",
        minPlayers = 2,
        ruleLines = listOf(
            "دو تیم تشکیل می‌شوند؛ استادِ گل، مخفیانه «گل» را در یکی از مشت‌ها پنهان می‌کند و با «خالی‌بازی» دست‌ها را جابه‌جا می‌کند تا چشم‌ها گول بخورند (شاه‌گل ۲ امتیاز دارد!).",
            "تیم مقابل یا با «پوچ‌گیری» دست‌های خالی را یکی‌یکی باز می‌کند، یا دل به دریا می‌زند و می‌گوید «گل اینجاست!»؛ اگر پوچ بود، گل به تیم حریف می‌رسد.",
            "در پایان مسابقه امتیازهای تیمی را مستقیم برای همه‌ی اعضای هر تیم در جدول اصلی ثبت کنید!"
        ),
        accentHex = 0xFF10B981,
        recommendedMax = 8,
    ),
    SHAH_DOZD_VAZIR(
        title = "شاه، دزد، وزیر",
        subtitle = "قرعه‌های کاغذیِ قدیمی؛ وزیر من کیست؟",
        emoji = "👑",
        minPlayers = 3,
        ruleLines = listOf(
            "هر بازیکن با نگه‌داشتن کارت، نقش مخفی‌اش (شاه، وزیر، دزد، جلاد، عسس یا رعیت) را می‌بیند.",
            "شاه می‌پرسد «وزیر من کیست؟» و وزیر خودش را معرفی می‌کند؛ بعد شاه فرمان می‌دهد: «دزد را از بین این دو پیدا کن» و وزیر با پرسیدن سؤال باید دزد را پیدا کند.",
            "اگر درست بگوید شاه حکمِ خنده‌دار را برای دزد صادر می‌کند؛ اگر اشتباه کند، خودش جریمه می‌شود!"
        ),
        accentHex = 0xFFF59E0B,
        recommendedMax = 10,
    ),
    TWENTY_QUESTIONS(
        title = "بیست‌سؤالی و چیستان",
        subtitle = "معمای اصیل ایرانی",
        emoji = "🏺",
        minPlayers = 2,
        ruleLines = listOf(
            "در حالت بیست‌سؤالی، یک نفر جواب مخفی را می‌بیند و به سؤال‌ها فقط «آره / نه / نصفه‌نیمه» جواب می‌دهد.",
            "هر ۵ سؤال یک سرنخ جدید باز می‌شود؛ هرچه زودتر حدس بزنید امتیاز بیشتری می‌گیرید!",
            "در حالت چیستان، مثل شب‌نشینی‌های قدیم معماهای منظوم ایرانی را حدس بزنید؛ امتیاز مال کسی است که زودتر جواب را پیدا کند."
        ),
        accentHex = 0xFF06B6D4,
    ),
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
        subtitle = "قابلی نداره!",
        emoji = "🫖",
        minPlayers = 2,
        ruleLines = listOf(
            "دو نفر روبه‌روی هم می‌نشینند و سر یک موقعیت ایرانی، مثل دمِ در یا سر سفره، تعارف را شروع می‌کنند: «بفرمایید، قابل نداره!»",
            "مکث بیشتر از ۴ ثانیه، تکرار جمله، یا «قبول کردن» یعنی باختِ فوری!",
            "جمع با «تعارف‌سنج» متحرک داوری می‌کند و برنده امتیاز می‌گیرد؛ سایه‌اش کم نشود!"
        ),
        accentHex = 0xFFF5B041,
        recommendedMax = 8,
    ),
    MOSHAREH(
        title = "مشاعره‌ی نبردی",
        subtitle = "بیت بزن و میدان را ببر!",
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
        subtitle = "سوت کتری و «استوپ!»",
        emoji = "💥",
        minPlayers = 2,
        ruleLines = listOf(
            "یک حرف شانسی و ۶ دسته‌ی عجیب‌وغریب (نصفش دیوانه!) روی صفحه می‌آید؛ مثل اسم‌وفامیل‌های دفتر مشق، ولی پرهیجان‌تر!",
            "روی کاغذ یا در ذهن بنویسید؛ زمان‌سنج آخرش سوت کتری می‌زند، یا سریع‌ترین نفر «استوپ!» می‌گوید و همه قلم‌ها را زمین می‌گذارند.",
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
            "دو تیم تشکیل بدهید؛ یک نفر فقط با اشاره و بدون حرف زدن ضرب‌المثلی مثل «شتر دیدی ندیدی» را اجرا می‌کند.",
            "هر نوبت ۶۰ ثانیه فرصت دارید و حداکثر ۲ بار می‌توانید کارت را رد کنید.",
            "برای هر ضرب‌المثل درست امتیاز بگیرید و قهرمان شب را معلوم کنید!"
        ),
        accentHex = 0xFFA855F7,
    ),
    NAQQALI(
        title = "نقالیِ دیوانه",
        subtitle = "طومار حماسه‌ی امشب را بنویسید!",
        emoji = "🔥",
        minPlayers = 2,
        ruleLines = listOf(
            "هر نفر ۳ کلمه‌ی تصادفی و بامزه می‌گیرد و در ۲۰ ثانیه ادامه‌ی داستان را به سبک نقالی می‌گوید.",
            "جمع به هر اجرای حماسی از ۱ تا ۵ امتیاز می‌دهد و جمله ذخیره می‌شود.",
            "در پایان «حماسه‌ی امشب» کامل نمایش داده می‌شود و می‌توانید کپی کنید!"
        ),
        accentHex = 0xFFF97316,
    ),
    SECRET_MISSION(
        title = "مأموریت مخفی",
        subtitle = "شتر دیدی ندیدی؛ مأموریت در دل دورهمی!",
        emoji = "🕵️‍♂️",
        minPlayers = 2,
        ruleLines = listOf(
            "اول شب گوشی دست‌به‌دست می‌شود و هر نفر یک مأموریت مخفی خنده‌دار می‌گیرد.",
            "این بازی می‌تواند هم‌زمان با همه‌ی بازی‌های دیگر در پس‌زمینه‌ی جمع ادامه پیدا کند!",
            "هرکس مأموریتش را بی‌سروصدا انجام دهد +۵ امتیاز می‌گیرد و اگر لو برود، امتیاز به کاشف می‌رسد!"
        ),
        accentHex = 0xFF0EA5E9,
        recommendedMax = 12,
        isFeatured = true,
    ),
    PATOGH_COURT(
        title = "دادگاه پاتوق",
        subtitle = "اتهام خنده‌دار، قاضی و هیئت منصفه!",
        emoji = "⚖️",
        minPlayers = 3,
        ruleLines = listOf(
            "یک نفر متهم، یک نفر قاضی و بقیه وکیل مدافع، دادستان و هیئت منصفه می‌شوند.",
            "اتهام بامزه نمایش داده می‌شود؛ در میانه‌ی دادگاه می‌توانید «مدرک غافلگیرکننده» رو کنید!",
            "در پایان هیئت منصفه رأی می‌دهد و حکم خنده‌دار برای متهم صادر می‌شود!"
        ),
        accentHex = 0xFFD97706,
        recommendedMax = 12,
    ),
    TIME_BOMB(
        title = "بمب ساعتی",
        subtitle = "سریع جواب بده، ردش کن!",
        emoji = "💣",
        minPlayers = 2,
        ruleLines = listOf(
            "یک بمب با تایمر مخفی روشن می‌شود و یک موضوع سریع روی صفحه می‌آید.",
            "هر بازیکن یک جواب غیرتکراری می‌دهد و فوری گوشی را دست‌به‌دست به نفر بعدی می‌رساند!",
            "هرکس هنگام انفجار مجازی گوشی دستش باشد یک جان از دست می‌دهد؛ آخرین بازمانده برنده است!"
        ),
        accentHex = 0xFFEF4444,
        recommendedMax = 12,
    ),
    TELEPHONE_WHISPER(
        title = "تلفن بی‌سیم ایرانی",
        subtitle = "جمله می‌چرخه و قاطی می‌شه!",
        emoji = "📞",
        minPlayers = 3,
        ruleLines = listOf(
            "نفر اول یک جمله‌ی بامزه انتخاب می‌کند یا می‌نویسد؛ فقط نفر بعدی آن را می‌بیند.",
            "هر بازیکن پشت پرده‌ی امنِ گوشی، جمله را با لحن خودش بازنویسی می‌کند و گوشی را دست‌به‌دست می‌کند؛ آخرش جمله مثل خبر دهان‌به‌دهان عوض شده!",
            "در پایان همه‌ی زنجیره رو می‌شود و جمع به بامزه‌ترین تغییر رأی می‌دهد!"
        ),
        accentHex = 0xFF8B5CF6,
        recommendedMax = 12,
        isFeatured = true,
    ),
    HAFT_SIN_COOP(
        title = "سفره‌ی هفت‌سین",
        subtitle = "سفره را با هم بچینید؛ کسی حذف نمی‌شود!",
        emoji = "🌱",
        minPlayers = 2,
        ruleLines = listOf(
            "هفت‌سین نوروزی باید به ترتیب درست روی سفره چیده شود؛ این بازی هم‌فکری است و هیچ بازیکنی حذف نمی‌شود!",
            "هر بازیکن فقط سرنخِ مخفی خودش را می‌بیند و نباید آن را کامل نشان بدهد.",
            "با هم‌فکری جای دو سین را جابه‌جا کنید تا همه‌ی سرنخ‌ها سبز شوند و جمع برنده شود!"
        ),
        accentHex = 0xFF22C55E,
        recommendedMax = 8,
        isFeatured = true,
    ),
    MAFIA_NARRATOR(
        title = "راوی مافیا",
        subtitle = "مافیای آفلاین با یک گوشی",
        emoji = "🕶️",
        minPlayers = 4,
        ruleLines = listOf(
            "سناریو را انتخاب کنید (سریع خانوادگی یا کلاسیک)؛ گوشی دست‌به‌دست می‌شود تا هر نفر نقش مخفی‌اش را ببیند.",
            "در مرحله‌ی شب، راوی روی گوشی قدم‌به‌قدم پیش می‌رود: انتخاب مافیا، نجات دکتر و استعلام کارآگاه با نتیجه‌ی فوری.",
            "در روز با تایمر بحث کنید و رأی خروج بدهید؛ بازی خودش شرط برد شهروند یا مافیا را تشخیص می‌دهد!"
        ),
        accentHex = 0xFFE11D48,
        recommendedMax = 12,
        isFeatured = true,
    ),
    HAFEZ_FAL(
        title = "فال حافظ",
        subtitle = "نیت کنید؛ فال شب‌نشینی",
        emoji = "🌹",
        minPlayers = 2,
        ruleLines = listOf(
            "مثل شب یلدا نیت کنید و یک بیت اصیل و مطمئن از دیوان حافظ برای خودتان باز کنید.",
            "بقیه‌ی جمع هرکدام یک «تعبیر خنده‌دار و خودمونی» از بیت می‌دهند.",
            "صاحب فال بهترین تعبیر را انتخاب می‌کند و به تعبیرگر جایزه می‌رسد!"
        ),
        accentHex = 0xFFE63946,
        isAppendix = true,
    );

    val accentColor: Color get() = Color(accentHex)
    val recommendedLabel: String
        get() = "${minPlayers.toFa()} تا ${recommendedMax.toFa()} نفر"
}

data class HaftSangCard(
    val phrase: String,
    val category: String,
    val difficulty: Int, // 1 = ساده (+1), 2 = متوسط (+2), 3 = سخت (+3)
    val tabooWords: List<String>,
)

data class MatchRecord(
    val id: String,
    val gameTitle: String,
    val winnerLabel: String,
    val scoreSummary: String,
    val timestampMs: Long,
)

data class SavedGroup(
    val id: String,
    val name: String,
    val players: List<Player>,
    val matchHistory: List<MatchRecord> = emptyList(),
)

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
    val aiFeaturesEnabled: Boolean = false,
    val starScoringEnabled: Boolean = true,
    val tonightStake: String = "",
    val goldenRoundEnabled: Boolean = false,
)

/**
 * Persistence for deck state: the keys of cards already drawn in the
 * current cycle, per stable deck id. Implemented by [LocalStorage].
 */
interface DeckStateStore {
    fun loadSeenDeckKeys(deckId: String): List<String>
    fun saveSeenDeckKeys(deckId: String, seenKeys: List<String>)
}

/**
 * Helper to deal items randomly without repeating until the full deck is exhausted.
 *
 * When a [deckId] and [store] are given, the drawn ("seen") cards of the
 * current cycle are persisted, so a card does not repeat across app
 * launches until the whole bank has been dealt once; only then does a new
 * shuffled cycle start. Seen state is keyed by a short hash of [keyOf]
 * (by default the item's `toString()`), so bank content changes are
 * tolerated: keys that no longer match any item are ignored, and new or
 * changed items simply enter the pool as unseen. Without a store the deck
 * behaves exactly as the original session-only deck.
 */
class DeckManager<T>(
    initialItems: List<T>,
    private val deckId: String? = null,
    private val store: DeckStateStore? = null,
    private val keyOf: (T) -> String = { it.toString() },
    private val random: Random = Random.Default,
) {
    private val masterItems = initialItems.toMutableList()
    private val seenKeys = mutableSetOf<String>()
    private val remaining = mutableListOf<T>()

    init {
        if (deckId != null && store != null) {
            val masterKeys = masterItems.map { itemKey(it) }.toSet()
            seenKeys += store.loadSeenDeckKeys(deckId).filter { it in masterKeys }
        }
        refillRemainingFromSeen()
    }

    // Short stable key for an item; hashing keeps persisted state small even
    // for cards whose text form is long (poems, scenarios).
    private fun itemKey(item: T): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(keyOf(item).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun persistSeen() {
        if (deckId != null && store != null) {
            store.saveSeenDeckKeys(deckId, seenKeys.toList())
        }
    }

    private fun refillRemainingFromSeen() {
        remaining.clear()
        remaining.addAll(masterItems.filter { itemKey(it) !in seenKeys }.shuffled(random))
        if (remaining.isEmpty() && masterItems.isNotEmpty()) {
            // The previous cycle was fully dealt (possibly in an earlier
            // session): start a fresh shuffled cycle.
            seenKeys.clear()
            remaining.addAll(masterItems.shuffled(random))
            persistSeen()
        }
    }

    fun draw(): T {
        if (remaining.isEmpty()) {
            seenKeys.clear()
            remaining.addAll(masterItems.shuffled(random))
        }
        val item = remaining.removeAt(0)
        seenKeys += itemKey(item)
        persistSeen()
        return item
    }

    fun drawMultiple(count: Int): List<T> {
        if (count <= 0 || masterItems.isEmpty()) return emptyList()
        val drawCount = count.coerceAtMost(masterItems.size)
        val result = mutableListOf<T>()
        repeat(drawCount) {
            if (remaining.isEmpty()) {
                // Start a new cycle only after exhausting the current deck, while
                // excluding items already selected in this same batch. Those
                // batch items count as seen in the new cycle, so they do not
                // repeat next session either.
                seenKeys.clear()
                seenKeys += result.map { itemKey(it) }
                remaining.addAll(masterItems.filterNot { item -> item in result }.shuffled(random))
            }
            if (remaining.isNotEmpty()) {
                val item = remaining.removeAt(0)
                result.add(item)
                seenKeys += itemKey(item)
            }
        }
        persistSeen()
        return result
    }

    fun addFreshCard(item: T, toFront: Boolean = true) {
        masterItems.add(item)
        // A freshly added card is unseen by definition, even if an equal
        // card was already dealt in this cycle.
        seenKeys.remove(itemKey(item))
        if (toFront) remaining.add(0, item) else remaining.add(item)
        persistSeen()
    }

    fun removeCard(item: T) {
        masterItems.remove(item)
        remaining.remove(item)
        val key = itemKey(item)
        if (masterItems.none { itemKey(it) == key }) {
            seenKeys.remove(key)
        }
        persistSeen()
    }

    /**
     * Swap the whole pool (e.g. after a backup import replaced the custom
     * cards). Seen keys that still match an item stay seen; removed items
     * are forgotten and new items enter the pool unseen.
     */
    fun replaceItems(newItems: List<T>) {
        masterItems.clear()
        masterItems.addAll(newItems)
        val masterKeys = masterItems.map { itemKey(it) }.toSet()
        seenKeys.retainAll(masterKeys)
        refillRemainingFromSeen()
        persistSeen()
    }

    fun allItems(): List<T> = masterItems.toList()
}

enum class MissionPhase { ASSIGN, BOARD, REVEAL }

enum class MissionOutcome { ACTIVE, COMPLETED, BUSTED }

data class ActiveMissionSession(
    val missions: Map<String, String> = emptyMap(),
    val outcomes: Map<String, MissionOutcome> = emptyMap(),
    val detectorMap: Map<String, String> = emptyMap(),
    val phase: MissionPhase = MissionPhase.ASSIGN,
    val assignIdx: Int = 0,
    val committed: Boolean = false,
)

object ScoreNormalization {
    /**
     * Converts raw cumulative scores to a fair 0–100 comparative scale
     * so games with large raw numbers don't visually dwarf smaller tactical games.
     */
    fun normalize(players: List<Player>): Map<String, Int> {
        val maxScore = players.maxOfOrNull { it.score } ?: 0
        if (maxScore <= 0) return players.associate { it.id to 0 }
        return players.associate { p ->
            val scaled = ((p.score.coerceAtLeast(0).toFloat() / maxScore.toFloat()) * 100f)
            p.id to kotlin.math.round(scaled).toInt().coerceIn(0, 100)
        }
    }
}

/**
 * Fair Star Scoring across wildly different game point scales (e.g., Esm-Famil 60 vs Time Bomb 8).
 * Ranks positive deltas inside a single match: 1st tier = 3⭐, 2nd tier = 2⭐, others who scored = 1⭐.
 * Ties in raw points always receive the same star award.
 */
object StarScoring {
    val presetStakes: List<String> = listOf(
        "ریختن چای قندپهلو برای جمع ☕",
        "شستن ظرف‌ها 🧽",
        "بستنی برای جمع 🍦",
        "شیرینی دورهمی 🍰",
        "انتخاب فیلم بعدی 🎬",
    )

    fun toStars(rawDeltas: Map<String, Int>): Map<String, Int> {
        val positive = rawDeltas.filterValues { it > 0 }
        if (positive.isEmpty()) return emptyMap()
        val distinctDesc = positive.values.distinct().sortedDescending()
        val firstScore = distinctDesc.getOrNull(0)
        val secondScore = distinctDesc.getOrNull(1)
        return positive.mapValues { (_, raw) ->
            when {
                raw == firstScore -> 3
                raw == secondScore -> 2
                else -> 1
            }
        }
    }

    /**
     * Optional one-round catch-up multiplier: doubles positive awards for the next match.
     */
    fun applyGoldenRound(
        appliedDeltas: Map<String, Int>,
        goldenRoundEnabled: Boolean,
    ): Map<String, Int> {
        if (!goldenRoundEnabled) return appliedDeltas
        return appliedDeltas.mapValues { (_, delta) -> if (delta > 0) delta * 2 else delta }
    }
}


