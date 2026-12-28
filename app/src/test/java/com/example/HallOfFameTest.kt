package com.example

import com.example.data.HallOfFame
import com.example.data.MatchRecord
import com.example.data.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HallOfFameTest {

    private fun player(id: String, name: String, score: Int = 0) =
        Player(id = id, name = name, avatar = "🍉", score = score)

    private fun record(game: String, winner: String, at: Long = 0L) = MatchRecord(
        id = "$game-$winner-$at",
        gameTitle = game,
        winnerLabel = winner,
        scoreSummary = "",
        timestampMs = at,
    )

    @Test
    fun `empty history and no scores is a graceful empty hall`() {
        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم"), player("2", "علی")),
            history = emptyList(),
        )
        assertTrue(summary.isEmpty)
        assertEquals(0, summary.totalMatches)
        assertEquals(0, summary.distinctGames)
        assertTrue(summary.champions.isEmpty())
        assertTrue(summary.mostWins.isEmpty())
        assertTrue(summary.favoriteGames.isEmpty())
        assertNull(summary.latest)
        assertEquals(2, summary.standings.size)
        assertTrue(summary.standings.all { it.wins == 0 })
    }

    @Test
    fun `no players and no history does not crash`() {
        val summary = HallOfFame.summarize(emptyList(), emptyList())
        assertTrue(summary.isEmpty)
        assertTrue(summary.standings.isEmpty())
    }

    @Test
    fun `single player with one win is champion and most decorated`() {
        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم", score = 8)),
            history = listOf(record("بمب ساعتی", "مریم")),
        )
        assertFalse(summary.isEmpty)
        assertEquals(listOf("مریم"), summary.champions.map { it.name })
        assertEquals(8, summary.championScore)
        assertEquals(listOf("مریم"), summary.mostWins.map { it.player.name })
        assertEquals(1, summary.mostWins.first().wins)
        assertEquals(listOf("بمب ساعتی"), summary.favoriteGames)
        assertEquals("مریم", summary.latest?.winnerLabel)
    }

    @Test
    fun `tied champions and tied win counts are all honoured`() {
        val summary = HallOfFame.summarize(
            players = listOf(
                player("1", "مریم", score = 20),
                player("2", "علی", score = 20),
                player("3", "سارا", score = 5),
            ),
            history = listOf(
                record("نبرد تعارف", "علی", at = 3),
                record("بمب ساعتی", "مریم", at = 2),
                record("نبرد تعارف", "سارا", at = 1),
            ),
        )
        assertEquals(setOf("مریم", "علی"), summary.champions.map { it.name }.toSet())
        // Everyone has exactly one recorded win, so all three share the honour.
        assertEquals(3, summary.mostWins.size)
        assertTrue(summary.mostWins.all { it.wins == 1 })
        assertEquals(listOf("نبرد تعارف"), summary.favoriteGames)
        assertEquals(2, summary.favoriteGamePlays)
    }

    @Test
    fun `favorite game ties list every tied game most recent first`() {
        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم", score = 3)),
            history = listOf(
                record("مشاعره‌ی نبردی", "مریم", at = 4),
                record("بمب ساعتی", "مریم", at = 3),
                record("مشاعره‌ی نبردی", "مریم", at = 2),
                record("بمب ساعتی", "مریم", at = 1),
            ),
        )
        assertEquals(listOf("مشاعره‌ی نبردی", "بمب ساعتی"), summary.favoriteGames)
        assertEquals(2, summary.favoriteGamePlays)
        assertEquals(2, summary.distinctGames)
    }

    @Test
    fun `avatar-prefixed and role labels credit the named player`() {
        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم"), player("2", "علی")),
            history = listOf(
                record("بیست‌سؤالی", "🍉 مریم", at = 3),
                record("شاه، دزد، وزیر", "وزیر (علی)", at = 2),
                record("مهمون ناخونده", "مهمون (مریم)", at = 1),
            ),
        )
        val wins = summary.standings.associate { it.player.name to it.wins }
        assertEquals(2, wins["مریم"])
        assertEquals(1, wins["علی"])
        assertEquals(0, summary.unattributedWins)
        assertEquals(listOf("مریم"), summary.mostWins.map { it.player.name })
    }

    @Test
    fun `team and collective labels are not guessed onto a player`() {
        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم", score = 4), player("2", "علی", score = 4)),
            history = listOf(
                record("سفره‌ی هفت‌سین", "کل جمع (همکاری!)", at = 3),
                record("پانتومیم ضرب‌المثلی", "تیم فیروزه", at = 2),
                record("مهمون ناخونده", "جمع میزبانان", at = 1),
            ),
        )
        assertTrue(summary.standings.all { it.wins == 0 })
        assertTrue(summary.mostWins.isEmpty())
        assertEquals(3, summary.unattributedWins)
        assertEquals(3, summary.totalMatches)
    }

    @Test
    fun `a name never steals a win from a longer similar name`() {
        assertFalse(HallOfFame.winnerMatchesPlayer("مریمی", player("1", "مریم")))
        assertFalse(HallOfFame.winnerMatchesPlayer("🍉 مریمی", player("1", "مریم")))
        assertTrue(HallOfFame.winnerMatchesPlayer("مریم", player("1", "مریم")))
        assertTrue(HallOfFame.winnerMatchesPlayer("وزیر (مریم)", player("1", "مریم")))
        assertFalse(HallOfFame.winnerMatchesPlayer("", player("1", "مریم")))
        assertFalse(HallOfFame.winnerMatchesPlayer("مریم", player("1", " ")))
    }

    @Test
    fun `standings rank by wins then score and recent titles cap at five`() {
        val history = (1..7).map { i ->
            record("بازی $i", if (i % 2 == 0) "علی" else "مریم", at = i.toLong())
        }.reversed()
        val summary = HallOfFame.summarize(
            players = listOf(
                player("1", "مریم", score = 10),
                player("2", "علی", score = 30),
                player("3", "سارا", score = 99),
            ),
            history = history,
        )
        // مریم 4 wins, علی 3 wins, سارا leads on score but has no recorded win.
        assertEquals(listOf("مریم", "علی", "سارا"), summary.standings.map { it.player.name })
        assertEquals(listOf("سارا"), summary.champions.map { it.name })
        assertEquals(5, summary.recentTitles.size)
        assertEquals(history.first(), summary.latest)
    }

    @Test
    fun `share text names the honours and handles the empty hall`() {
        val empty = HallOfFame.shareText(
            groupName = "خانواده",
            summary = HallOfFame.summarize(listOf(player("1", "مریم")), emptyList()),
        )
        assertTrue(empty.contains("تالار افتخار"))
        assertTrue(empty.contains("خانواده"))

        val summary = HallOfFame.summarize(
            players = listOf(player("1", "مریم", score = 12), player("2", "علی", score = 3)),
            history = listOf(record("بمب ساعتی", "مریم")),
        )
        val text = HallOfFame.shareText("خانواده", summary)
        assertTrue(text.contains("قهرمان کلی"))
        assertTrue(text.contains("مریم"))
        assertTrue(text.contains("بمب ساعتی"))
    }
}
