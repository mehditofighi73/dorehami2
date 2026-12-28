package com.example.data

/**
 * Pure offline banks & deterministic puzzle engine for:
 * - «تلفن بی‌سیم ایرانی» (Pass-the-phone rumor chain)
 * - «سفره‌ی هفت‌سین (همکاری)» (Zero-elimination cooperative deduction puzzle)
 */
object TelephoneWhisperBank {
    val starterSentences: List<String> = listOf(
        "گربه‌ی همسایه کلید ماشین دایی رو قورت داد و رفت پشت‌بوم!",
        "ته‌دیگ زعفرانیِ دیشب بدون اجازه از قابلمه فرار کرد.",
        "سماور قهوه‌خونه با چای‌ساز برقی سرِ قوری دعواشون شد.",
        "قرار بود ۵ دقیقه دیر برسم ولی توی ترافیکِ آشپزخونه موندم.",
        "پیرمرد سرِ کوچه گفت تا سه روز دیگه بارونِ قرمه‌سبزی میاد!",
        "گوشیِ من از بس عکس غذا گرفتم درخواست رژیم داد.",
        "دمپاییِ راستِ خونه خودش رفت دم در و منتظر مهمون نشست.",
        "توی مهمونیِ دیشب، همه با هم به شوخیِ تعریف‌نشده خندیدیم.",
        "عمو که می‌گفت من هیچ‌وقت گم نمی‌شم، سه بار دور میدون چرخید.",
        "فقط قرار بود یه استکان چای بخوریم، الان ساعت دو نصف‌شبه!",
        "کاسه‌ی آجیل خودش خالی شد و پوست پسته‌ها موندن به‌عنوان مدرک.",
        "مامان گفت اگه تا پنج دقیقه دیگه بلند نشی، بالشت‌ها رو جمع می‌کنم.",
        "آقا ما اومدیم کباب سفارش بدیم، آخرش همه نون و پنیر خوردیم.",
        "کنترل تلویزیون زیر کوسنِ سمت چپ داره استراحت مطلق می‌کنه.",
        "چراغ یخچال انقدر باز و بسته شد که از کار استعفا داد!",
        "دو نفر با اعتمادبه‌نفس گفتن بلدن، الان توی کوچه‌ی بن‌بستیم.",
        "گنجشک لب پنجره کل داستانِ ما رو شنید و رفت به محله گفت.",
        "این بار واقعاً آخرِ شبه و دیگه تعارف نمی‌کنیم… یا می‌کنیم؟",
        "دایی گفت فقط یه چای می‌خورم، الان داره ته‌دیگ دوم رو می‌خوره!",
        "گربه‌ی حیاط کلید انباری رو قایم کرده و خودش رفته لب بوم نشسته.",
        "قرار بود سیزده‌بدر زود برگردیم، ولی سبزه هنوز توی ماشینه!",
        "مادربزرگ گفت این قابلمه مال جهیزیه‌مه، کسی بهش دست نزنه!",
        "صف نان سنگکی انقدر طولانی بود که با نفر جلویی فامیل شدیم.",
        "کنترل کولر گم شده و همه دارن با بادبزن مذاکره می‌کنن.",
        "عمه خانم برای سومین بار داستان خواستگاریش رو تعریف کرد.",
        "هندوانه‌ی یلدا انقدر بزرگ بود که براش صندلی جدا گذاشتیم!",
    )
}

data class TelephoneChainEntry(
    val playerId: String,
    val playerName: String,
    val playerAvatar: String,
    val text: String,
)

enum class HaftSinItem(val title: String, val emoji: String) {
    SABZEH("سبزه", "🌱"),
    SAMANU("سمنو", "🥣"),
    SENJED("سنجد", "🌰"),
    SIR("سیر", "🧄"),
    SIB("سیب", "🍎"),
    SOMAQ("سماق", "🧂"),
    SERKEH("سرکه", "🫙"),
}

sealed interface HaftSinConstraint {
    val description: String
    fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean
}

data class AdjacentConstraint(val a: HaftSinItem, val b: HaftSinItem) : HaftSinConstraint {
    override val description: String = "«${a.emoji} ${a.title}» باید دقیقاً کنارِ «${b.emoji} ${b.title}» باشد."
    override fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean {
        val ia = arrangement.indexOf(a)
        val ib = arrangement.indexOf(b)
        return ia >= 0 && ib >= 0 && kotlin.math.abs(ia - ib) == 1
    }
}

data class BeforeConstraint(val first: HaftSinItem, val second: HaftSinItem) : HaftSinConstraint {
    override val description: String = "«${first.emoji} ${first.title}» باید قبل از «${second.emoji} ${second.title}» (سمت راست‌تر/جلوتر) باشد."
    override fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean {
        val i1 = arrangement.indexOf(first)
        val i2 = arrangement.indexOf(second)
        return i1 >= 0 && i2 >= 0 && i1 < i2
    }
}

data class ExactSlotConstraint(val item: HaftSinItem, val slotIndex: Int) : HaftSinConstraint {
    override val description: String = "«${item.emoji} ${item.title}» حتماً در جایگاه شماره‌ی ${slotIndex + 1} قرار می‌گیرد."
    override fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean {
        return arrangement.getOrNull(slotIndex) == item
    }
}

data class NotAtEdgeConstraint(val item: HaftSinItem) : HaftSinConstraint {
    override val description: String = "«${item.emoji} ${item.title}» نباید در خانه‌ی اول (۱) یا آخر (۷) باشد."
    override fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean {
        val idx = arrangement.indexOf(item)
        return idx in 1..(arrangement.lastIndex - 1)
    }
}

data class NotAdjacentConstraint(val a: HaftSinItem, val b: HaftSinItem) : HaftSinConstraint {
    override val description: String = "«${a.emoji} ${a.title}» نباید کنارِ «${b.emoji} ${b.title}» بنشیند."
    override fun isSatisfiedBy(arrangement: List<HaftSinItem>): Boolean {
        val ia = arrangement.indexOf(a)
        val ib = arrangement.indexOf(b)
        return ia >= 0 && ib >= 0 && kotlin.math.abs(ia - ib) > 1
    }
}

data class HaftSinPuzzle(
    val targetArrangement: List<HaftSinItem>,
    val initialArrangement: List<HaftSinItem>,
    val constraints: List<HaftSinConstraint>,
)

object HaftSinCoopEngine {
    /**
     * Generates a solvable Haft-Sin puzzle guaranteed to be satisfied by [targetArrangement].
     */
    fun generatePuzzle(constraintCount: Int, seed: Long = System.nanoTime()): HaftSinPuzzle {
        val rng = kotlin.random.Random(seed)
        val items = HaftSinItem.entries.toList()
        val target = items.shuffled(rng)
        val desiredCount = constraintCount.coerceIn(3, 8)

        val candidates = mutableListOf<HaftSinConstraint>()
        // 1. Exact anchor slot (always helpful to ground deduction)
        val anchorPos = rng.nextInt(target.size)
        candidates.add(ExactSlotConstraint(target[anchorPos], anchorPos))

        // 2. Adjacent pairs from target
        val adjIndices = (0 until target.lastIndex).shuffled(rng)
        for (i in adjIndices.take(3)) {
            candidates.add(AdjacentConstraint(target[i], target[i + 1]))
        }

        // 3. Before constraints
        val pairCandidates = listOf(0 to 2, 1 to 4, 2 to 5, 3 to 6, 0 to 4).shuffled(rng)
        for ((i, j) in pairCandidates.take(3)) {
            candidates.add(BeforeConstraint(target[i], target[j]))
        }

        // 4. Not at edge
        candidates.add(NotAtEdgeConstraint(target[rng.nextInt(1, target.lastIndex)]))

        // 5. Not adjacent
        if (target.size >= 5) {
            candidates.add(NotAdjacentConstraint(target[0], target[target.lastIndex]))
            candidates.add(NotAdjacentConstraint(target[1], target[4]))
        }

        val chosen = candidates
            .filter { it.isSatisfiedBy(target) }
            .distinctBy { it.description }
            .take(desiredCount)

        // Ensure initial table is NOT already solved
        var initial = items.shuffled(rng)
        var tries = 0
        while (chosen.all { it.isSatisfiedBy(initial) } && tries < 10) {
            initial = items.shuffled(rng)
            tries++
        }
        if (chosen.all { it.isSatisfiedBy(initial) }) {
            initial = target.reversed()
        }

        return HaftSinPuzzle(
            targetArrangement = target,
            initialArrangement = initial,
            constraints = chosen,
        )
    }

    fun satisfiedCount(arrangement: List<HaftSinItem>, constraints: List<HaftSinConstraint>): Int =
        constraints.count { it.isSatisfiedBy(arrangement) }

    fun isSolved(arrangement: List<HaftSinItem>, constraints: List<HaftSinConstraint>): Boolean =
        constraints.isNotEmpty() && constraints.all { it.isSatisfiedBy(arrangement) }
}
