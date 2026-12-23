package com.example

import com.example.data.GolestanBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GolestanBankTest {

    @Test
    fun bank_hasTwelveAuthenticGolestanCards() {
        val cards = GolestanBank.cards
        assertEquals(12, cards.size)
        assertEquals((1..12).toList(), cards.map { it.id })
        assertTrue(GolestanBank.ATTRIBUTION.contains("ganjoor.net"))
        assertTrue(GolestanBank.ATTRIBUTION.contains("گلستان سعدی"))
    }

    @Test
    fun everyCard_hasValidProseOrCoupletsUrlsTimersAndOptions() {
        GolestanBank.cards.forEach { card ->
            assertTrue("Golestan card ${card.id} title blank", card.title.isNotBlank())
            assertTrue("Golestan card ${card.id} source blank", card.source.isNotBlank())
            assertTrue(
                "Golestan card ${card.id} url invalid: ${card.url}",
                card.url.startsWith("https://ganjoor.net/saadi/golestan/"),
            )
            assertTrue("Golestan card ${card.id} prose empty", card.prose.isNotEmpty())
            assertTrue("Golestan card ${card.id} prose blank line", card.prose.all { it.isNotBlank() })
            assertTrue("Golestan card ${card.id} silentSeconds <= 0", card.silentSeconds > 0)
            assertTrue("Golestan card ${card.id} aloudSeconds <= 0", card.aloudSeconds > 0)
            assertTrue("Golestan card ${card.id} aloud < silent", card.aloudSeconds >= card.silentSeconds)
            assertTrue("Golestan card ${card.id} questions empty", card.questions.isNotEmpty())
            card.questions.forEachIndexed { qIdx, q ->
                assertTrue("Golestan card ${card.id} q$qIdx text blank", q.text.isNotBlank())
                assertEquals("Golestan card ${card.id} q$qIdx must have 4 options", 4, q.options.size)
                assertEquals("Golestan card ${card.id} q$qIdx options must be distinct", 4, q.options.distinct().size)
                assertTrue("Golestan card ${card.id} q$qIdx blank option", q.options.all { it.isNotBlank() })
                assertTrue("Golestan card ${card.id} q$qIdx invalid correctIndex", q.correctIndex in 0..3)
            }
        }
    }
}
