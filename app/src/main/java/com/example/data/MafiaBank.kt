package com.example.data

enum class MafiaTeam { CITIZEN, MAFIA }

enum class MafiaRole(
    val title: String,
    val familyTitle: String,
    val emoji: String,
    val team: MafiaTeam,
    val description: String,
    val familyDescription: String,
) {
    GODFATHER(
        title = "پدرخوانده",
        familyTitle = "رئیس شبروها",
        emoji = "🎩",
        team = MafiaTeam.MAFIA,
        description = "رئیس تیم مافیا؛ استعلام کارآگاه روی تو «شهروند» نشان داده می‌شود!",
        familyDescription = "سردسته‌ی گروه پنهان! اگر کارآگاه استعلامت را بگیرد، عادی به نظر می‌رسی.",
    ),
    MAFIA(
        title = "مافیا",
        familyTitle = "شبرو",
        emoji = "🕶️",
        team = MafiaTeam.MAFIA,
        description = "شب‌ها با هم‌تیمی‌هایت یک نفر را برای خروج انتخاب می‌کنی و روزها طبیعی بازی می‌کنی.",
        familyDescription = "شب‌ها با گروهت یک نفر را از دور خارج می‌کنی و روزها با جمع بحث می‌کنی.",
    ),
    DOCTOR(
        title = "دکتر",
        familyTitle = "پزشک محله",
        emoji = "🩺",
        team = MafiaTeam.CITIZEN,
        description = "هر شب یک نفر را نجات می‌دهی؛ اگر هدف مافیا را درست بزنی کسی خارج نمی‌شود.",
        familyDescription = "هر شب از یک نفر محافظت می‌کنی تا توی بازی بماند.",
    ),
    DETECTIVE(
        title = "کارآگاه",
        familyTitle = "بازرس دقیق",
        emoji = "🔍",
        team = MafiaTeam.CITIZEN,
        description = "هر شب نقش یک نفر را استعلام می‌گیری (به‌جز پدرخوانده که سفید نشان می‌دهد).",
        familyDescription = "هر شب می‌تونی از راوی بپرسی یک نفر عضو گروه پنهان هست یا نه!",
    ),
    SNIPER(
        title = "تک‌تیرانداز",
        familyTitle = "نگهبان شب",
        emoji = "🎯",
        team = MafiaTeam.CITIZEN,
        description = "فقط یک تیر در کل بازی داری؛ اگر مافیا را بزنی حذف می‌شود، ولی اگر به شهروند بزنی خودت حذف می‌شوی!",
        familyDescription = "یک فرصت انتخاب در کل بازی داری؛ اگر شبرو را بزنی خارج می‌شود، وگرنه خودت از بازی بیرون می‌روی.",
    ),
    ARMOR(
        title = "زره‌پوش",
        familyTitle = "سپردار",
        emoji = "🛡️",
        team = MafiaTeam.CITIZEN,
        description = "اولین شلیک مافیا به تو را زره دفع می‌کند و داخل بازی می‌مانی؛ بعد از آن آسیب‌پذیر می‌شوی.",
        familyDescription = "بار اول که گروه پنهان انتخابت کند سپرت تو را نجات می‌دهد و توی بازی می‌مانی.",
    ),
    MAYOR(
        title = "شهردار",
        familyTitle = "بزرگ محله",
        emoji = "🏛️",
        team = MafiaTeam.CITIZEN,
        description = "یک بار در کل بازی می‌توانی هنگام رأی‌گیری روز، اخراج یک نفر را لغو (وتو) کنی!",
        familyDescription = "یک بار در کل بازی می‌توانی تصمیم خروجِ روز را لغو کنی و جمع را به شب بعدی بفرستی.",
    ),
    CITIZEN(
        title = "شهروند",
        familyTitle = "همسایه‌ی محله",
        emoji = "🏡",
        team = MafiaTeam.CITIZEN,
        description = "با دقت به حرف‌ها گوش بده و در رأی‌گیری روز، گروه مافیا را پیدا کن!",
        familyDescription = "با سؤال پرسیدن و چشم‌خوانی کمک کن تا جمع برنده بشه!",
    ),
    ;

    fun displayTitle(gentleFamily: Boolean): String = if (gentleFamily) familyTitle else title
    fun displayDescription(gentleFamily: Boolean): String = if (gentleFamily) familyDescription else description
}

enum class MafiaScenario(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val discussSeconds: Int,
    val gentleDefault: Boolean,
) {
    FAMILY_FAST(
        title = "سریع خانوادگی (۱۰ دقیقه)",
        subtitle = "۴ تا ۱۲ نفر • لحن ملایم و صمیمی",
        emoji = "☕",
        minPlayers = 4,
        maxPlayers = 12,
        discussSeconds = 90,
        gentleDefault = true,
    ),
    CLASSIC(
        title = "مافیای کلاسیک شب‌نشینی",
        subtitle = "۴ تا ۱۲ نفر • پدرخوانده + دکتر + کارآگاه + شهروند",
        emoji = "🕶️",
        minPlayers = 4,
        maxPlayers = 12,
        discussSeconds = 120,
        gentleDefault = false,
    ),
    PRO(
        title = "مافیای حرفه‌ای (۸ تا ۱۲ نفر)",
        subtitle = "پدرخوانده + تک‌تیرانداز + زره‌پوش + شهردار + دکتر + کارآگاه",
        emoji = "🎯",
        minPlayers = 8,
        maxPlayers = 12,
        discussSeconds = 150,
        gentleDefault = false,
    ),
    YALDA_NIGHT(
        title = "شب یلدای فامیلی",
        subtitle = "۵ تا ۱۰ نفر • دور کرسی، لحن ملایم و صمیمی",
        emoji = "🍉",
        minPlayers = 5,
        maxPlayers = 10,
        discussSeconds = 100,
        gentleDefault = true,
    ),
    MAHALLEH_CLASSIC(
        title = "مافیای محله‌ی قدیمی",
        subtitle = "۶ تا ۱۲ نفر • پدرخوانده + دکتر + کارآگاه، مثل شب‌نشینی‌های قدیم",
        emoji = "🏘️",
        minPlayers = 6,
        maxPlayers = 12,
        discussSeconds = 120,
        gentleDefault = false,
    ),
}

enum class MafiaWinner { ONGOING, CITIZEN_WIN, MAFIA_WIN }

data class MafiaNightResult(
    val eliminatedId: String?,
    val wasSaved: Boolean,
)

data class MafiaProNightResult(
    val eliminatedIds: List<String>,
    val wasSavedByDoctor: Boolean,
    val armorBroken: Boolean,
    val sniperBackfired: Boolean,
    val sniperHitMafia: Boolean,
)

object MafiaLogic {

    /**
     * Checks whether the player count fits the default Mafia range (4–12).
     */
    fun supportsPlayerCount(count: Int): Boolean = count in 4..12

    fun supportsScenario(scenario: MafiaScenario, count: Int): Boolean =
        count in scenario.minPlayers..scenario.maxPlayers

    fun dealRoles(players: List<Player>, scenario: MafiaScenario): Map<String, MafiaRole> {
        val count = players.size
        if (!supportsScenario(scenario, count)) return emptyMap()

        val roles = mutableListOf<MafiaRole>()
        if (scenario == MafiaScenario.PRO) {
            val mafiaCount = when {
                count <= 8 -> 2
                count <= 10 -> 3
                else -> 4
            }
            roles.add(MafiaRole.GODFATHER)
            repeat(mafiaCount - 1) { roles.add(MafiaRole.MAFIA) }
            roles.add(MafiaRole.DOCTOR)
            roles.add(MafiaRole.DETECTIVE)
            roles.add(MafiaRole.SNIPER)
            roles.add(MafiaRole.ARMOR)
            roles.add(MafiaRole.MAYOR)
            while (roles.size < count) {
                roles.add(MafiaRole.CITIZEN)
            }
        } else {
            val mafiaCount = when {
                count <= 5 -> 1
                count <= 7 -> 2
                count <= 10 -> 3
                else -> 4
            }

            if ((scenario == MafiaScenario.CLASSIC || scenario == MafiaScenario.MAHALLEH_CLASSIC) && mafiaCount >= 2) {
                roles.add(MafiaRole.GODFATHER)
                repeat(mafiaCount - 1) { roles.add(MafiaRole.MAFIA) }
            } else {
                repeat(mafiaCount) { roles.add(MafiaRole.MAFIA) }
            }

            if (count >= 4) roles.add(MafiaRole.DOCTOR)
            if (count >= 5) roles.add(MafiaRole.DETECTIVE)

            while (roles.size < count) {
                roles.add(MafiaRole.CITIZEN)
            }
        }

        val shuffledRoles = roles.take(count).shuffled()
        return players.mapIndexed { idx, player ->
            player.id to shuffledRoles[idx]
        }.toMap()
    }

    /**
     * Resolves whether the night target was saved by the doctor (classic/family modes).
     */
    fun resolveNight(mafiaTargetId: String?, doctorSaveId: String?): MafiaNightResult {
        if (mafiaTargetId == null) return MafiaNightResult(eliminatedId = null, wasSaved = false)
        return if (mafiaTargetId == doctorSaveId) {
            MafiaNightResult(eliminatedId = null, wasSaved = true)
        } else {
            MafiaNightResult(eliminatedId = mafiaTargetId, wasSaved = false)
        }
    }

    /**
     * Resolves night actions including Armor shield and Sniper shot for the Pro scenario.
     */
    fun resolveProNight(
        mafiaTargetId: String?,
        doctorSaveId: String?,
        sniperTargetId: String?,
        roleMap: Map<String, MafiaRole>,
        armorIntact: Boolean,
    ): MafiaProNightResult {
        val eliminated = linkedSetOf<String>()
        var wasSavedByDoctor = false
        var armorBroken = false
        var sniperBackfired = false
        var sniperHitMafia = false

        if (mafiaTargetId != null) {
            when {
                mafiaTargetId == doctorSaveId -> wasSavedByDoctor = true
                roleMap[mafiaTargetId] == MafiaRole.ARMOR && armorIntact -> armorBroken = true
                else -> eliminated.add(mafiaTargetId)
            }
        }

        if (sniperTargetId != null) {
            val sniperId = roleMap.entries.firstOrNull { it.value == MafiaRole.SNIPER }?.key
            val targetTeam = roleMap[sniperTargetId]?.team
            if (targetTeam == MafiaTeam.MAFIA) {
                sniperHitMafia = true
                eliminated.add(sniperTargetId)
            } else {
                sniperBackfired = true
                if (sniperId != null) eliminated.add(sniperId)
            }
        }

        return MafiaProNightResult(
            eliminatedIds = eliminated.toList(),
            wasSavedByDoctor = wasSavedByDoctor,
            armorBroken = armorBroken,
            sniperBackfired = sniperBackfired,
            sniperHitMafia = sniperHitMafia,
        )
    }

    /**
     * Detective inquiry check: Godfather appears innocent (false) in classic/pro modes.
     */
    fun isSuspiciousForDetective(role: MafiaRole?): Boolean = role == MafiaRole.MAFIA

    /**
     * Evaluates win condition based on living players only.
     * - Citizens win when 0 Mafia/Godfather remain.
     * - Mafia wins when living Mafia >= living Citizens.
     */
    fun evaluateWinner(alivePlayerIds: Set<String>, roleMap: Map<String, MafiaRole>): MafiaWinner {
        val aliveRoles = alivePlayerIds.mapNotNull { roleMap[it] }
        val mafiaAlive = aliveRoles.count { it.team == MafiaTeam.MAFIA }
        val citizenAlive = aliveRoles.count { it.team == MafiaTeam.CITIZEN }
        return when {
            mafiaAlive == 0 -> MafiaWinner.CITIZEN_WIN
            mafiaAlive >= citizenAlive -> MafiaWinner.MAFIA_WIN
            else -> MafiaWinner.ONGOING
        }
    }
}
