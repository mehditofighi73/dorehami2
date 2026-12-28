package com.example

import com.example.core.CustomCardPack
import com.example.data.DeckManager
import com.example.data.HaftSangBank
import com.example.data.HaftSangCard
import com.example.data.LocalStorage
import com.example.data.LocationItem
import com.example.data.LocationsBank
import com.example.data.ProverbsBank
import com.example.data.TaarofBank
import com.example.data.TaarofScenario
import com.example.data.TraditionalGamesBank
import com.example.data.TwentyQItem

/**
 * Owns the user-created ("custom") cards extracted from [PatooghViewModel]:
 * the persisted lists, the session decks seeded with them, validation and
 * normalization on add/import, and persistence through [LocalStorage].
 *
 * The ViewModel keeps the single UI StateFlow and sound effects: mutating
 * methods here return whether anything changed (or how many cards were
 * imported) so the ViewModel can play the same sound and refresh state
 * exactly as before this extraction.
 */
class CustomCardsManager(private val storage: LocalStorage) {

    private val customShahnameh = storage.loadCustomShahnamehPrompts().toMutableList()
    private val customTaarof = storage.loadCustomTaarof().toMutableList()
    private val customProverbs = storage.loadCustomProverbs().toMutableList()
    private val customLocations = storage.loadCustomLocations().toMutableList()
    private val customHaftSang = storage.loadCustomHaftSang().toMutableList()
    private val customTwentyQ = storage.loadCustomTwentyQ().toMutableList()

    // No-repeat decks (seeded with persisted custom cards). Seen state is
    // persisted per stable deck id, so cards do not repeat across nights
    // until the whole bank has been dealt once.
    val locationsDeck = DeckManager(LocationsBank.items + customLocations, deckId = "locations", store = storage)
    val taarofDeck = DeckManager(TaarofBank.items + customTaarof, deckId = "taarof", store = storage)
    val proverbsDeck = DeckManager(ProverbsBank.items + customProverbs, deckId = "proverbs", store = storage)
    val haftSangDeck = DeckManager(HaftSangBank.items + customHaftSang, deckId = "haft_sang", store = storage)
    val twentyQDeck = DeckManager(TraditionalGamesBank.twentyQItems + customTwentyQ, deckId = "twenty_q", store = storage)

    fun buildCustomPack() = CustomCardPack(
        shahnamehPrompts = customShahnameh.toList(),
        proverbs = customProverbs.toList(),
        haftSangCards = customHaftSang.toList(),
        taarofCards = customTaarof.toList(),
        locations = customLocations.toList(),
    )

    fun countAllCustomCards() =
        customShahnameh.size + customTaarof.size + customProverbs.size +
            customLocations.size + customHaftSang.size + customTwentyQ.size

    fun twentyQItems(): List<TwentyQItem> = customTwentyQ.toList()

    /**
     * Replace every custom card list at once (full-backup import):
     * persist the new lists and resync the decks, keeping seen state for
     * cards that still exist.
     */
    fun replaceAllCustomCards(pack: CustomCardPack, twentyQ: List<TwentyQItem>) {
        customShahnameh.clear()
        customShahnameh.addAll(pack.shahnamehPrompts)
        customProverbs.clear()
        customProverbs.addAll(pack.proverbs)
        customHaftSang.clear()
        customHaftSang.addAll(pack.haftSangCards)
        customTaarof.clear()
        customTaarof.addAll(pack.taarofCards)
        customLocations.clear()
        customLocations.addAll(pack.locations)
        customTwentyQ.clear()
        customTwentyQ.addAll(twentyQ)

        storage.saveCustomShahnamehPrompts(customShahnameh)
        storage.saveCustomProverbs(customProverbs)
        storage.saveCustomHaftSang(customHaftSang)
        storage.saveCustomTaarof(customTaarof)
        storage.saveCustomLocations(customLocations)
        storage.saveCustomTwentyQ(customTwentyQ)

        locationsDeck.replaceItems(LocationsBank.items + customLocations)
        taarofDeck.replaceItems(TaarofBank.items + customTaarof)
        proverbsDeck.replaceItems(ProverbsBank.items + customProverbs)
        haftSangDeck.replaceItems(HaftSangBank.items + customHaftSang)
        twentyQDeck.replaceItems(TraditionalGamesBank.twentyQItems + customTwentyQ)
    }

    // AI-generated cards: deck first (front), then list + persistence,
    // preserving the order the ViewModel used before the extraction.
    fun addGeneratedTaarof(card: TaarofScenario) {
        taarofDeck.addFreshCard(card, toFront = true)
        customTaarof.add(card)
        storage.saveCustomTaarof(customTaarof)
    }

    fun addGeneratedProverb(proverb: String) {
        proverbsDeck.addFreshCard(proverb, toFront = true)
        customProverbs.add(proverb)
        storage.saveCustomProverbs(customProverbs)
    }

    fun addGeneratedLocation(card: LocationItem) {
        locationsDeck.addFreshCard(card, toFront = true)
        customLocations.add(card)
        storage.saveCustomLocations(customLocations)
    }

    fun addGeneratedHaftSang(card: HaftSangCard) {
        haftSangDeck.addFreshCard(card, toFront = true)
        customHaftSang.add(card)
        storage.saveCustomHaftSang(customHaftSang)
    }

    fun addGeneratedTwentyQ(card: TwentyQItem) {
        twentyQDeck.addFreshCard(card, toFront = true)
        customTwentyQ.add(card)
        storage.saveCustomTwentyQ(customTwentyQ)
    }

    fun addCustomShahnamehPrompt(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || customShahnameh.contains(cleaned)) return false
        customShahnameh.add(cleaned)
        storage.saveCustomShahnamehPrompts(customShahnameh)
        return true
    }

    fun removeCustomShahnamehPrompt(text: String): Boolean {
        if (!customShahnameh.remove(text)) return false
        storage.saveCustomShahnamehPrompts(customShahnameh)
        return true
    }

    fun addCustomProverb(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || customProverbs.contains(cleaned)) return false
        customProverbs.add(cleaned)
        proverbsDeck.addFreshCard(cleaned, toFront = true)
        storage.saveCustomProverbs(customProverbs)
        return true
    }

    fun removeCustomProverb(text: String): Boolean {
        if (!customProverbs.remove(text)) return false
        proverbsDeck.removeCard(text)
        storage.saveCustomProverbs(customProverbs)
        return true
    }

    fun addCustomHaftSang(card: HaftSangCard): Boolean {
        val phrase = card.phrase.trim()
        if (phrase.isEmpty() || customHaftSang.any { it.phrase == phrase }) return false
        val normalized = card.copy(
            phrase = phrase,
            category = card.category.trim().ifEmpty { "موقعیت" },
            difficulty = card.difficulty.coerceIn(1, 3),
            tabooWords = card.tabooWords.map { it.trim() }.filter { it.isNotEmpty() }.take(3),
        )
        customHaftSang.add(normalized)
        haftSangDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomHaftSang(customHaftSang)
        return true
    }

    fun removeCustomHaftSang(card: HaftSangCard): Boolean {
        if (!customHaftSang.remove(card)) return false
        haftSangDeck.removeCard(card)
        storage.saveCustomHaftSang(customHaftSang)
        return true
    }

    fun addCustomTaarof(card: TaarofScenario): Boolean {
        val title = card.title.trim()
        val scenario = card.scenario.trim()
        if (title.isEmpty() || scenario.isEmpty() || customTaarof.any { it.title == title }) return false
        val normalized = TaarofScenario(title, scenario, card.opener.trim())
        customTaarof.add(normalized)
        taarofDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomTaarof(customTaarof)
        return true
    }

    fun removeCustomTaarof(card: TaarofScenario): Boolean {
        if (!customTaarof.remove(card)) return false
        taarofDeck.removeCard(card)
        storage.saveCustomTaarof(customTaarof)
        return true
    }

    fun addCustomLocation(card: LocationItem): Boolean {
        val name = card.name.trim()
        if (name.isEmpty() || customLocations.any { it.name == name }) return false
        val normalized = LocationItem(name, card.hints.map { it.trim() }.filter { it.isNotEmpty() }.take(3))
        customLocations.add(normalized)
        locationsDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomLocations(customLocations)
        return true
    }

    fun removeCustomLocation(card: LocationItem): Boolean {
        if (!customLocations.remove(card)) return false
        locationsDeck.removeCard(card)
        storage.saveCustomLocations(customLocations)
        return true
    }

    fun importCustomPack(pack: CustomCardPack): Int {
        var added = 0
        pack.shahnamehPrompts.forEach { p ->
            val cleaned = p.trim()
            if (cleaned.isNotEmpty() && !customShahnameh.contains(cleaned)) {
                customShahnameh.add(cleaned)
                added++
            }
        }
        pack.proverbs.forEach { p ->
            val cleaned = p.trim()
            if (cleaned.isNotEmpty() && !customProverbs.contains(cleaned)) {
                customProverbs.add(cleaned)
                proverbsDeck.addFreshCard(cleaned, toFront = true)
                added++
            }
        }
        pack.haftSangCards.forEach { c ->
            val phrase = c.phrase.trim()
            if (phrase.isNotEmpty() && customHaftSang.none { it.phrase == phrase }) {
                val norm = c.copy(phrase = phrase, tabooWords = c.tabooWords.take(3))
                customHaftSang.add(norm)
                haftSangDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        pack.taarofCards.forEach { c ->
            val title = c.title.trim()
            val scenario = c.scenario.trim()
            if (title.isNotEmpty() && scenario.isNotEmpty() && customTaarof.none { it.title == title }) {
                val norm = TaarofScenario(title, scenario, c.opener.trim())
                customTaarof.add(norm)
                taarofDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        pack.locations.forEach { l ->
            val name = l.name.trim()
            if (name.isNotEmpty() && customLocations.none { it.name == name }) {
                val norm = LocationItem(name, l.hints.take(3))
                customLocations.add(norm)
                locationsDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        if (added > 0) {
            storage.saveCustomShahnamehPrompts(customShahnameh)
            storage.saveCustomProverbs(customProverbs)
            storage.saveCustomHaftSang(customHaftSang)
            storage.saveCustomTaarof(customTaarof)
            storage.saveCustomLocations(customLocations)
        }
        return added
    }
}
