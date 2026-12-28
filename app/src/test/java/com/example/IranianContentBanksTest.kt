package com.example

import com.example.data.EsmFamilBank
import com.example.data.LocationsBank
import com.example.data.MafiaLogic
import com.example.data.MafiaRole
import com.example.data.MafiaScenario
import com.example.data.MosharehBank
import com.example.data.NaqqaliBank
import com.example.data.NewGamesBank
import com.example.data.PenaltiesBank
import com.example.data.Player
import com.example.data.TaarofBank
import com.example.data.TelephoneWhisperBank
import com.example.data.TraditionalGamesBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the Iranianized content banks (v2.2.0 package A2): minimum sizes,
 * no duplicate items, and every item playable (non-blank fields/hints).
 */
class IranianContentBanksTest {

    @Test
    fun taarofBank_hasAtLeast45UniquePlayableScenarios() {
        val items = TaarofBank.items
        assertTrue("TaarofBank shrank: ${items.size}", items.size >= 45)
        assertEquals(items.size, items.map { it.title }.distinct().size)
        items.forEach {
            assertTrue(it.title.isNotBlank())
            assertTrue(it.scenario.isNotBlank())
            assertTrue(it.opener.isNotBlank())
        }
    }

    @Test
    fun locationsBank_hasAtLeast60UniquePlacesWithHints() {
        val items = LocationsBank.items
        assertTrue("LocationsBank shrank: ${items.size}", items.size >= 60)
        assertEquals(items.size, items.map { it.name }.distinct().size)
        items.forEach { loc ->
            assertTrue(loc.name.isNotBlank())
            assertTrue("${loc.name} needs hints", loc.hints.size >= 2)
            assertTrue(loc.hints.all { it.isNotBlank() })
            assertEquals(loc.hints.size, loc.hints.distinct().size)
        }
    }

    @Test
    fun penaltiesBank_hasAtLeast52UniqueFamilySafeItems() {
        val items = PenaltiesBank.items
        assertTrue("PenaltiesBank shrank: ${items.size}", items.size >= 52)
        assertEquals(items.size, items.map { it.text }.distinct().size)
        assertTrue(items.count { it.type == "جرئت" } >= 26)
        assertTrue(items.count { it.type == "حقیقت" } >= 26)
        assertTrue(items.all { it.text.isNotBlank() })
    }

    @Test
    fun naqqaliAndTelephoneBanks_areLargeUniqueAndPlayable() {
        assertTrue(NaqqaliBank.words.size >= 100)
        assertEquals(NaqqaliBank.words.size, NaqqaliBank.words.distinct().size)
        assertTrue(NaqqaliBank.words.all { it.isNotBlank() })

        assertTrue(NaqqaliBank.openingLines.size >= 12)
        assertEquals(
            NaqqaliBank.openingLines.size,
            NaqqaliBank.openingLines.distinct().size,
        )

        assertTrue(MosharehBank.starterCouplets.size >= 14)
        MosharehBank.starterCouplets.forEach { (couplet, lastLetter) ->
            val secondLine = couplet.lines().last().trim()
            assertTrue(
                "Couplet must end with $lastLetter: $secondLine",
                secondLine.endsWith(lastLetter),
            )
        }

        val sentences = TelephoneWhisperBank.starterSentences
        assertTrue(sentences.size >= 26)
        assertEquals(sentences.size, sentences.distinct().size)
        assertTrue(sentences.all { it.isNotBlank() })
    }

    @Test
    fun esmFamilBank_categoriesAreIranianUniqueAndDrawable() {
        assertTrue(EsmFamilBank.classicCategories.size >= 28)
        assertTrue(EsmFamilBank.crazyCategories.size >= 38)
        val all = EsmFamilBank.classicCategories + EsmFamilBank.crazyCategories
        assertEquals(all.size, all.distinct().size)
        assertTrue(all.all { it.isNotBlank() })
        val drawn = EsmFamilBank.drawSixMixedCategories()
        assertEquals(6, drawn.size)
        assertEquals(6, drawn.distinct().size)
    }

    @Test
    fun newGamesBank_allSubBanksAreLargeAndDuplicateFree() {
        assertTrue(NewGamesBank.secretMissions.size >= 30)
        assertEquals(
            NewGamesBank.secretMissions.size,
            NewGamesBank.secretMissions.distinct().size,
        )

        assertTrue(NewGamesBank.forbiddenWordSets.size >= 16)
        NewGamesBank.forbiddenWordSets.forEach { set ->
            assertEquals(3, set.size)
            assertEquals(3, set.distinct().size)
            assertTrue(set.all { it.isNotBlank() })
        }
        assertEquals(
            NewGamesBank.forbiddenWordSets.size,
            NewGamesBank.forbiddenWordSets.map { it.toSet() }.distinct().size,
        )

        assertTrue(NewGamesBank.courtCases.size >= 20)
        assertEquals(
            NewGamesBank.courtCases.size,
            NewGamesBank.courtCases.map { it.charge }.distinct().size,
        )
        NewGamesBank.courtCases.forEach { case ->
            assertTrue(case.charge.isNotBlank())
            assertTrue(case.funnyPunishment.isNotBlank())
            assertTrue(case.sampleEvidence.isNotEmpty())
            assertTrue(case.sampleEvidence.all { it.isNotBlank() })
        }

        assertTrue(NewGamesBank.surpriseEvidencePool.size >= 14)
        assertEquals(
            NewGamesBank.surpriseEvidencePool.size,
            NewGamesBank.surpriseEvidencePool.distinct().size,
        )

        assertTrue(NewGamesBank.timeBombCategories.size >= 32)
        assertEquals(
            NewGamesBank.timeBombCategories.size,
            NewGamesBank.timeBombCategories.distinct().size,
        )

        assertTrue(NewGamesBank.similarWordPairs.size >= 18)
        assertEquals(
            NewGamesBank.similarWordPairs.size,
            NewGamesBank.similarWordPairs.map { it.citizenWord }.distinct().size,
        )
        NewGamesBank.similarWordPairs.forEach { pair ->
            assertTrue(pair.citizenWord.isNotBlank())
            assertTrue(pair.impostorWord.isNotBlank())
            assertTrue(pair.category.isNotBlank())
            assertFalse(pair.citizenWord == pair.impostorWord)
        }
    }

    @Test
    fun mafiaScenarios_includeFamilyAndNeighborhoodVariants() {
        val scenarios = MafiaScenario.entries
        assertTrue(scenarios.size >= 5)
        assertEquals(scenarios.size, scenarios.map { it.title }.distinct().size)
        scenarios.forEach { scenario ->
            assertTrue(scenario.minPlayers in 4..12)
            assertTrue(scenario.maxPlayers in scenario.minPlayers..12)
            assertTrue(scenario.discussSeconds > 0)
        }

        assertTrue(MafiaScenario.YALDA_NIGHT.gentleDefault)
        val six = (1..6).map { Player(id = "p$it", name = "بازیکن $it", avatar = "🧿") }
        val yaldaRoles = MafiaLogic.dealRoles(six, MafiaScenario.YALDA_NIGHT)
        assertEquals(6, yaldaRoles.size)
        assertFalse(yaldaRoles.values.contains(MafiaRole.GODFATHER))

        assertFalse(MafiaScenario.MAHALLEH_CLASSIC.gentleDefault)
        val eight = (1..8).map { Player(id = "p$it", name = "بازیکن $it", avatar = "🧿") }
        val mahallehRoles = MafiaLogic.dealRoles(eight, MafiaScenario.MAHALLEH_CLASSIC)
        assertEquals(8, mahallehRoles.size)
        assertEquals(1, mahallehRoles.values.count { it == MafiaRole.GODFATHER })
        assertTrue(MafiaLogic.dealRoles(six.take(5), MafiaScenario.MAHALLEH_CLASSIC).isEmpty())
    }

    @Test
    fun traditionalGamesBank_vocabularyIsLargeAndDuplicateFree() {
        assertTrue(TraditionalGamesBank.royalDecrees.size >= 12)
        assertEquals(
            TraditionalGamesBank.royalDecrees.size,
            TraditionalGamesBank.royalDecrees.distinct().size,
        )
        assertTrue(TraditionalGamesBank.vazirQuestions.size >= 10)
        assertEquals(
            TraditionalGamesBank.vazirQuestions.size,
            TraditionalGamesBank.vazirQuestions.distinct().size,
        )
        assertTrue(TraditionalGamesBank.golYaPoochQuips.size >= 8)
        assertEquals(
            TraditionalGamesBank.golYaPoochQuips.size,
            TraditionalGamesBank.golYaPoochQuips.distinct().size,
        )

        assertTrue(TraditionalGamesBank.twentyQItems.size >= 48)
        assertEquals(
            TraditionalGamesBank.twentyQItems.size,
            TraditionalGamesBank.twentyQItems.map { it.answer }.distinct().size,
        )
        TraditionalGamesBank.twentyQItems.forEach { item ->
            assertTrue(item.answer.isNotBlank())
            assertTrue(item.category.isNotBlank())
            assertTrue(item.hints.size >= 2)
            assertTrue(item.hints.all { it.isNotBlank() })
        }
        // Traditional Iranian games vocabulary must stay in the bank.
        val answers = TraditionalGamesBank.twentyQItems.map { it.answer }
        listOf("یک‌قل‌دوقل", "الک‌دولک", "وسطی", "گرگم‌به‌هوا", "دوز").forEach {
            assertTrue("Missing traditional game: $it", answers.contains(it))
        }

        assertTrue(TraditionalGamesBank.chistanItems.size >= 24)
        assertEquals(
            TraditionalGamesBank.chistanItems.size,
            TraditionalGamesBank.chistanItems.map { it.riddle }.distinct().size,
        )
        TraditionalGamesBank.chistanItems.forEach { item ->
            assertTrue(item.riddle.isNotBlank())
            assertTrue(item.answer.isNotBlank())
            assertTrue(item.hint.isNotBlank())
        }
    }
}
