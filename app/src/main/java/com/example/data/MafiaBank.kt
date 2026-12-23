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
    val discussSeconds: Int,
    val gentleDefault: Boolean,
) {
    FAMILY_FAST(
        title = "سریع خانوادگی (۱۰ دقیقه)",
        subtitle = "لحن ملایم و صمیمی • بدون واژه‌ی خشن",
        emoji = "☕",
        discussSeconds = 90,
        gentleDefault = true,
    ),
    CLASSIC(
        title = "مافیای کلاسیک شب‌نشینی",
        subtitle = "پدرخوانده + دکتر + کارآگاه + شهروند",
        emoji = "🕶️",
        discussSeconds = 120,
        gentleDefault = false,
    ),
}

enum class MafiaWinner { ONGOING, CITIZEN_WIN, MAFIA_WIN }

data class MafiaNightResult(
    val eliminatedId: String?,
    val wasSaved: Boolean,
)

object MafiaLogic {

    /**
     * Builds a balanced role list for 4–12 players and assigns them randomly.
     */
    fun supportsPlayerCount(count: Int): Boolean = count in 4..12

    fun dealRoles(players: List<Player>, scenario: MafiaScenario): Map<String, MafiaRole> {
        val count = players.size
        if (!supportsPlayerCount(count)) return emptyMap()

        val roles = mutableListOf<MafiaRole>()
        val mafiaCount = when {
            count <= 5 -> 1
            count <= 7 -> 2
            count <= 10 -> 3
            else -> 4
        }

        if (scenario == MafiaScenario.CLASSIC && mafiaCount >= 2) {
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

        val shuffledRoles = roles.take(count).shuffled()
        return players.mapIndexed { idx, player ->
            player.id to shuffledRoles[idx]
        }.toMap()
    }

    /**
     * Resolves whether the night target was saved by the doctor.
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
     * Detective inquiry check: Godfather appears innocent (false) in classic mode.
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
