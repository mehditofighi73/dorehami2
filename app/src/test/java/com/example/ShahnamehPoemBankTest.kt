package com.example

import com.example.data.GameId
import com.example.data.ShahnamehPoemBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShahnamehPoemBankTest {

    @Test
    fun bank_hasFortyAuthenticCardsAndFortyTwoQuestions() {
        val cards = ShahnamehPoemBank.cards
        assertEquals(40, cards.size)
        assertEquals((1..40).toList(), cards.map { it.id })
        assertEquals(42, cards.sumOf { it.questions.size })
        assertTrue(ShahnamehPoemBank.ATTRIBUTION.contains("ganjoor.net"))
        assertTrue(ShahnamehPoemBank.ATTRIBUTION.contains("github.com/ganjoor/ganjoor-data"))
        assertTrue(GameId.SHAHNAMEH_TONIGHT.subtitle.contains("گنجور"))
    }

    @Test
    fun everyCard_hasValidCoupletsTimersUrlsAndQuizOptions() {
        ShahnamehPoemBank.cards.forEach { card ->
            assertTrue("Card ${card.id} title blank", card.title.isNotBlank())
            assertTrue("Card ${card.id} source blank", card.source.isNotBlank())
            assertTrue("Card ${card.id} url invalid: ${card.url}", card.url.startsWith("https://ganjoor.net/"))
            assertTrue("Card ${card.id} couplets empty", card.couplets.isNotEmpty())
            card.couplets.forEachIndexed { idx, c ->
                assertTrue("Card ${card.id} couplet $idx first blank", c.first.isNotBlank())
                assertTrue("Card ${card.id} couplet $idx second blank", c.second.isNotBlank())
            }
            card.gapBefore.forEach { gapIdx ->
                assertTrue(
                    "Card ${card.id} gapBefore index out of bounds: $gapIdx",
                    gapIdx in 1 until card.couplets.size,
                )
            }
            assertTrue("Card ${card.id} silentSeconds <= 0", card.silentSeconds > 0)
            assertTrue("Card ${card.id} aloudSeconds <= 0", card.aloudSeconds > 0)
            assertTrue("Card ${card.id} questions empty", card.questions.isNotEmpty())
            card.questions.forEachIndexed { qIdx, q ->
                assertTrue("Card ${card.id} q$qIdx text blank", q.text.isNotBlank())
                assertEquals("Card ${card.id} q$qIdx must have 4 options", 4, q.options.size)
                assertEquals("Card ${card.id} q$qIdx options must be distinct", 4, q.options.distinct().size)
                assertTrue("Card ${card.id} q$qIdx blank option", q.options.all { it.isNotBlank() })
                assertTrue("Card ${card.id} q$qIdx invalid correctIndex", q.correctIndex in 0..3)
            }
        }
    }

    @Test
    fun specialCards_preserveMultiQuestionGapsAndScholarlyNotes() {
        assertEquals(2, ShahnamehPoemBank.cards.first { it.id == 1 }.questions.size)
        assertEquals(2, ShahnamehPoemBank.cards.first { it.id == 36 }.questions.size)

        listOf(4, 12, 35, 37, 38, 40).forEach { id ->
            assertTrue(
                "Card $id should preserve gapBefore markers",
                ShahnamehPoemBank.cards.first { it.id == id }.gapBefore.isNotEmpty(),
            )
        }

        assertTrue(ShahnamehPoemBank.cards.first { it.id == 15 }.note.contains("خالقی مطلق"))
        assertTrue(ShahnamehPoemBank.cards.first { it.id == 34 }.note.contains("نسخه‌ی مسکو"))
    }
}
