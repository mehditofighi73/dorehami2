package com.example.data

import com.example.core.toFa

/**
 * «تالار افتخار» — pure aggregation over a saved group's real data:
 * the players' current scores and the group's recorded match history
 * (newest first, capped at 20 records by the ViewModel).
 *
 * Nothing here invents honours: a win is only credited to a player when
 * the record's [MatchRecord.winnerLabel] actually names that player.
 * Team/collective labels («تیم فیروزه», «کل جمع (همکاری!)», «جمع میزبانان»…)
 * and labels naming people who are no longer in the group are counted as
 * unattributed instead of being guessed onto somebody.
 */
data class PlayerHonor(
    val player: Player,
    val wins: Int,
)

data class HallOfFameSummary(
    /** Total recorded matches for this group. */
    val totalMatches: Int,
    /** How many different games appear in the history. */
    val distinctGames: Int,
    /** Highest current score holders (all of them on a tie); empty when nobody has scored yet. */
    val champions: List<Player>,
    val championScore: Int,
    /** Players with the most recorded wins (all of them on a tie); empty when no win is attributable. */
    val mostWins: List<PlayerHonor>,
    /** Most-played game titles (all of them on a tie, most recent first). */
    val favoriteGames: List<String>,
    val favoriteGamePlays: Int,
    /** The most recent recorded match, if any. */
    val latest: MatchRecord?,
    /** Up to five most recent titles, newest first. */
    val recentTitles: List<MatchRecord>,
    /** Every current player, ranked by recorded wins, then score, then name. */
    val standings: List<PlayerHonor>,
    /** Records whose winner label names no current player (teams, the whole group, former members…). */
    val unattributedWins: Int,
) {
    val isEmpty: Boolean get() = totalMatches == 0 && champions.isEmpty()
}

object HallOfFame {

    /**
     * Does [winnerLabel] name [player]? Recorded labels come in a few shapes:
     * the bare name («مریم»), avatar + name («🍉 مریم»), or a role with the
     * name in parentheses («وزیر (مریم)», «مهمون (مریم)»). Substring matches
     * are deliberately not used, so «مریم» never steals a win from «مریمی».
     */
    fun winnerMatchesPlayer(winnerLabel: String, player: Player): Boolean {
        val label = winnerLabel.trim()
        val name = player.name.trim()
        if (label.isEmpty() || name.isEmpty()) return false
        return label == name ||
            label.endsWith(" $name") ||
            label.contains("($name)")
    }

    fun summarize(players: List<Player>, history: List<MatchRecord>): HallOfFameSummary {
        val winsByPlayerId = players.associate { it.id to 0 }.toMutableMap()
        var unattributed = 0
        history.forEach { record ->
            val winners = players.filter { winnerMatchesPlayer(record.winnerLabel, it) }
            if (winners.isEmpty()) {
                unattributed++
            } else {
                // Two current players sharing one name share the glory;
                // the label genuinely cannot tell them apart.
                winners.forEach { winner ->
                    winsByPlayerId[winner.id] = (winsByPlayerId[winner.id] ?: 0) + 1
                }
            }
        }

        val standings = players
            .map { PlayerHonor(player = it, wins = winsByPlayerId[it.id] ?: 0) }
            .sortedWith(
                compareByDescending<PlayerHonor> { it.wins }
                    .thenByDescending { it.player.score }
                    .thenBy { it.player.name },
            )

        val championScore = players.maxOfOrNull { it.score } ?: 0
        val champions = if (championScore > 0) {
            players.filter { it.score == championScore }
        } else {
            emptyList()
        }

        val topWins = standings.maxOfOrNull { it.wins } ?: 0
        val mostWins = if (topWins > 0) standings.filter { it.wins == topWins } else emptyList()

        val playsByGame = history.groupingBy { it.gameTitle }.eachCount()
        val favoritePlays = playsByGame.values.maxOrNull() ?: 0
        // History is newest-first, so first-seen order breaks ties by recency.
        val favoriteGames = if (favoritePlays > 0) {
            history.map { it.gameTitle }.distinct().filter { playsByGame[it] == favoritePlays }
        } else {
            emptyList()
        }

        return HallOfFameSummary(
            totalMatches = history.size,
            distinctGames = playsByGame.size,
            champions = champions,
            championScore = championScore,
            mostWins = mostWins,
            favoriteGames = favoriteGames,
            favoriteGamePlays = favoritePlays,
            latest = history.firstOrNull(),
            recentTitles = history.take(5),
            standings = standings,
            unattributedWins = unattributed,
        )
    }

    /** Lively Persian text summary, shared through the usual Android share sheet. */
    fun shareText(groupName: String, summary: HallOfFameSummary, starScoringEnabled: Boolean = true): String {
        val scoreLabel = if (starScoringEnabled) "ستاره" else "امتیاز"
        return buildString {
            appendLine("🏆 تالار افتخار «پاتوق ۲» — $groupName")
            if (summary.isEmpty) {
                appendLine("هنوز هیچ افتخاری ثبت نشده؛ اولین بازی را شروع کنید تا اسم‌تان این‌جا بدرخشد! 🫖")
            } else {
                if (summary.champions.isNotEmpty()) {
                    val names = summary.champions.joinToString(" و ") { "${it.avatar} ${it.name}" }
                    appendLine("👑 قهرمان کلی: $names (${summary.championScore.toFa()} $scoreLabel)")
                }
                if (summary.mostWins.isNotEmpty()) {
                    val names = summary.mostWins.joinToString(" و ") { "${it.player.avatar} ${it.player.name}" }
                    appendLine("🎖️ پرافتخارترین: $names (${summary.mostWins.first().wins.toFa()} برد ثبت‌شده)")
                }
                if (summary.favoriteGames.isNotEmpty()) {
                    appendLine(
                        "🎲 بازی محبوب جمع: ${summary.favoriteGames.joinToString(" و ")} " +
                            "(${summary.favoriteGamePlays.toFa()} بار بازی شده)",
                    )
                }
                summary.latest?.let { latest ->
                    appendLine("🔥 آخرین قهرمان: ${latest.winnerLabel} در «${latest.gameTitle}»")
                }
                if (summary.totalMatches > 0) {
                    appendLine(
                        "📜 تا امروز ${summary.totalMatches.toFa()} مسابقه در " +
                            "${summary.distinctGames.toFa()} بازی برای این جمع ثبت شده است.",
                    )
                }
            }
            appendLine()
            appendLine("شب‌نشینیِ توی گوشی — پاتوق ۲")
        }.trim()
    }
}
