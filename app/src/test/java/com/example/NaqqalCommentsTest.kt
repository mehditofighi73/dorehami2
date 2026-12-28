package com.example

import com.example.data.GameId
import com.example.data.HostPersona
import com.example.data.NaqqalComments
import com.example.data.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NaqqalCommentsTest {

    private fun assertPool(name: String, pool: List<String>, minSize: Int) {
        assertTrue("$name too small: ${pool.size} < $minSize", pool.size >= minSize)
        assertEquals("$name has duplicate lines", pool.size, pool.toSet().size)
        assertTrue("$name has a blank line", pool.all { it.isNotBlank() })
    }

    @Test
    fun hostPools_areAtLeastTripleTheOriginalSizes() {
        // Original pools: 5 greetings / 4 round starts / 4 win lines / 3 penalty lines.
        assertPool("homeGreetings", NaqqalComments.homeGreetings, 15)
        assertPool("roundStart", NaqqalComments.roundStart, 12)
        assertPool("winLines", NaqqalComments.winLines, 12)
        assertPool("penaltyLines", NaqqalComments.penaltyLines, 9)
    }

    @Test
    fun everyPersona_hasAtLeastSixWarmLines() {
        assertEquals(HostPersona.entries.toSet(), NaqqalComments.personaLines.keys)
        HostPersona.entries.forEach { persona ->
            val pool = NaqqalComments.personaLines.getValue(persona)
            assertPool("personaLines[$persona]", pool, 6)
        }
    }

    @Test
    fun smartCommentPools_areExpandedAndNameThePlayers() {
        val tie = NaqqalComments.tieLines("سارا", "امیر")
        assertPool("tieLines", tie, 4)
        assertTrue(tie.all { it.contains("سارا") && it.contains("امیر") })

        val bigLead = NaqqalComments.bigLeadLines("نیما")
        assertPool("bigLeadLines", bigLead, 4)
        assertTrue(bigLead.all { it.contains("نیما") })

        assertPool("longNightLines", NaqqalComments.longNightLines(7), 4)

        val lead = NaqqalComments.leadLines(Player("1", "مینا", "🧿", 9))
        assertPool("leadLines", lead, 4)
        assertTrue(lead.all { it.contains("مینا") })
    }

    @Test
    fun pickFunctions_returnLinesFromTheirPools() {
        assertTrue(NaqqalComments.pickHomeGreeting() in NaqqalComments.homeGreetings)
        assertTrue(NaqqalComments.pickRoundStart() in NaqqalComments.roundStart)
        assertTrue(NaqqalComments.pickWinLine() in NaqqalComments.winLines)
        assertTrue(NaqqalComments.pickPenaltyLine() in NaqqalComments.penaltyLines)
        HostPersona.entries.forEach { persona ->
            val comment = NaqqalComments.pickSmartComment(emptyList(), matchCount = 0, persona = persona)
            assertTrue(comment in NaqqalComments.personaLines.getValue(persona))
        }
    }

    @Test
    fun hostVoice_hasNoReligiousFraming() {
        val allLines = NaqqalComments.homeGreetings +
            NaqqalComments.roundStart +
            NaqqalComments.winLines +
            NaqqalComments.penaltyLines +
            NaqqalComments.personaLines.values.flatten()
        val banned = listOf("بسم‌الله", "ماشاالله", "ان‌شاالله", "الحمدلله")
        banned.forEach { phrase ->
            assertTrue("host line contains '$phrase'", allLines.none { it.contains(phrase) })
        }
    }

    @Test
    fun traditionalRules_keepTheirRitualDialogue() {
        val golRules = GameId.GOL_YA_POOCH.ruleLines.joinToString(" ")
        assertTrue(golRules.contains("خالی‌بازی"))
        assertTrue(golRules.contains("گل اینجاست"))

        val shahRules = GameId.SHAH_DOZD_VAZIR.ruleLines.joinToString(" ")
        assertTrue(shahRules.contains("وزیر من کیست؟"))
        assertTrue(shahRules.contains("دزد را از بین این دو پیدا کن"))
    }

    @Test
    fun allEighteenGames_keepTheirTitlesForSavedData() {
        assertEquals(18, GameId.entries.size)
        val titles = GameId.entries.map { it.title }
        assertEquals(titles.size, titles.toSet().size)
        assertTrue(titles.contains("گل یا پوچِ تیمی"))
        assertTrue(titles.contains("شاه، دزد، وزیر"))
        GameId.entries.forEach { game ->
            assertTrue("${game.name} subtitle blank", game.subtitle.isNotBlank())
            assertTrue("${game.name} rules blank", game.ruleLines.all { it.isNotBlank() })
        }
    }
}
