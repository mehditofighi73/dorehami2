package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.CustomCardPack
import com.example.data.HaftSangCard
import com.example.data.LocalStorage
import com.example.data.LocationItem
import com.example.data.TaarofScenario
import com.example.data.TwentyQItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * CustomCardsManager was extracted from PatooghViewModel without behavior
 * change: same validation, normalization, deck updates and persistence.
 * These tests pin that behavior down directly on the manager, plus one
 * ViewModel-level check that the public API still delegates to it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomCardsManagerTest {

    private lateinit var app: Application
    private lateinit var storage: LocalStorage

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        storage = LocalStorage(app)
    }

    private fun newManager() = CustomCardsManager(storage)

    @Test
    fun `shahnameh and proverb adds trim reject blank and duplicates and persist`() {
        val manager = newManager()
        assertTrue(manager.addCustomShahnamehPrompt("  رستم و سهراب آزمایشی  "))
        assertFalse(manager.addCustomShahnamehPrompt("رستم و سهراب آزمایشی"))
        assertFalse(manager.addCustomShahnamehPrompt("   "))
        assertTrue(manager.addCustomProverb("ضرب‌المثل آزمایشی یکتا"))
        assertFalse(manager.addCustomProverb(" ضرب‌المثل آزمایشی یکتا "))

        assertEquals(2, manager.countAllCustomCards())
        assertEquals(listOf("رستم و سهراب آزمایشی"), manager.buildCustomPack().shahnamehPrompts)
        assertEquals(listOf("ضرب‌المثل آزمایشی یکتا"), manager.buildCustomPack().proverbs)

        // A fresh manager over the same storage sees the persisted cards.
        val reloaded = newManager()
        assertEquals(2, reloaded.countAllCustomCards())
        assertEquals(manager.buildCustomPack(), reloaded.buildCustomPack())
    }

    @Test
    fun `added proverb goes to front of deck and removal takes it out`() {
        val manager = newManager()
        assertTrue(manager.addCustomProverb("کارت جلوی دسته"))
        // addFreshCard(toFront = true) puts it first, so the next draw is it.
        assertEquals("کارت جلوی دسته", manager.proverbsDeck.draw())

        assertTrue(manager.removeCustomProverb("کارت جلوی دسته"))
        assertFalse(manager.proverbsDeck.allItems().contains("کارت جلوی دسته"))
        assertEquals(0, manager.countAllCustomCards())
        assertTrue(manager.buildCustomPack().proverbs.isEmpty())
    }

    @Test
    fun `haft sang add normalizes category difficulty and taboo words`() {
        val manager = newManager()
        val card = HaftSangCard(
            phrase = "  عبارت آزمایشی  ",
            category = "  ",
            difficulty = 9,
            tabooWords = listOf(" یک ", "", "دو", "سه", "چهار"),
        )
        assertTrue(manager.addCustomHaftSang(card))
        // Same phrase again is a duplicate even with different other fields.
        assertFalse(manager.addCustomHaftSang(card.copy(category = "دیگر", difficulty = 1)))
        assertFalse(manager.addCustomHaftSang(card.copy(phrase = "   ")))

        val stored = manager.buildCustomPack().haftSangCards.single()
        assertEquals("عبارت آزمایشی", stored.phrase)
        assertEquals("موقعیت", stored.category)
        assertEquals(3, stored.difficulty)
        assertEquals(listOf("یک", "دو", "سه"), stored.tabooWords)
        assertEquals(stored, manager.haftSangDeck.draw())
    }

    @Test
    fun `taarof and location adds validate and normalize`() {
        val manager = newManager()
        assertFalse(manager.addCustomTaarof(TaarofScenario("  ", "سناریو", "آغاز")))
        assertFalse(manager.addCustomTaarof(TaarofScenario("عنوان", "  ", "آغاز")))
        assertTrue(manager.addCustomTaarof(TaarofScenario(" عنوان آزمایشی ", " سناریوی آزمایشی ", " بفرمایید ")))
        assertFalse(manager.addCustomTaarof(TaarofScenario("عنوان آزمایشی", "سناریوی دیگر", "")))
        assertEquals(
            TaarofScenario("عنوان آزمایشی", "سناریوی آزمایشی", "بفرمایید"),
            manager.buildCustomPack().taarofCards.single(),
        )

        assertFalse(manager.addCustomLocation(LocationItem("  ", listOf("نشانه"))))
        assertTrue(
            manager.addCustomLocation(
                LocationItem(" مکان آزمایشی ", listOf(" یک ", "", "دو", "سه", "چهار")),
            ),
        )
        assertFalse(manager.addCustomLocation(LocationItem("مکان آزمایشی", emptyList())))
        assertEquals(
            LocationItem("مکان آزمایشی", listOf("یک", "دو", "سه")),
            manager.buildCustomPack().locations.single(),
        )
        assertEquals(2, manager.countAllCustomCards())
    }

    @Test
    fun `removing a card that does not exist reports no change`() {
        val manager = newManager()
        assertFalse(manager.removeCustomShahnamehPrompt("نیست"))
        assertFalse(manager.removeCustomProverb("نیست"))
        assertFalse(manager.removeCustomHaftSang(HaftSangCard("نیست", "موقعیت", 1, emptyList())))
        assertFalse(manager.removeCustomTaarof(TaarofScenario("نیست", "سناریو", "")))
        assertFalse(manager.removeCustomLocation(LocationItem("نیست", emptyList())))
        assertEquals(0, manager.countAllCustomCards())
    }

    @Test
    fun `import counts only new valid cards and is idempotent`() {
        val manager = newManager()
        assertTrue(manager.addCustomProverb("از قبل هست"))
        val pack = CustomCardPack(
            shahnamehPrompts = listOf("شاهنامهٔ وارداتی", " شاهنامهٔ وارداتی ", "  "),
            proverbs = listOf("از قبل هست", "ضرب‌المثل وارداتی"),
            haftSangCards = listOf(
                HaftSangCard("هفت‌سنگ وارداتی", "دسته", 2, listOf("الف", "ب", "ج", "د")),
                HaftSangCard("هفت‌سنگ وارداتی", "دسته", 2, emptyList()),
            ),
            taarofCards = listOf(
                TaarofScenario("تعارف وارداتی", "سناریو", "آغاز"),
                TaarofScenario("بدون سناریو", " ", ""),
            ),
            locations = listOf(LocationItem("مکان وارداتی", listOf("۱", "۲", "۳", "۴"))),
        )

        // 1 shahnameh + 1 proverb + 1 haft sang + 1 taarof + 1 location.
        assertEquals(5, manager.importCustomPack(pack))
        assertEquals(6, manager.countAllCustomCards())
        // Import keeps at most three taboo words / hints, as before.
        assertEquals(
            listOf("الف", "ب", "ج"),
            manager.buildCustomPack().haftSangCards.single().tabooWords,
        )
        assertEquals(
            listOf("۱", "۲", "۳"),
            manager.buildCustomPack().locations.single().hints,
        )

        // Importing the same pack again adds nothing.
        assertEquals(0, manager.importCustomPack(pack))
        assertEquals(6, manager.countAllCustomCards())

        // Imported cards were persisted.
        assertEquals(6, newManager().countAllCustomCards())
    }

    @Test
    fun `generated cards join decks and count but twenty questions stay out of pack`() {
        val manager = newManager()
        manager.addGeneratedTwentyQ(TwentyQItem("پاسخ آزمایشی", "اشیای ایرانی", listOf("نشانه")))
        assertEquals(1, manager.countAllCustomCards())
        assertEquals(0, manager.buildCustomPack().totalCount)
        assertEquals("پاسخ آزمایشی", manager.twentyQDeck.draw().answer)

        val taarof = TaarofScenario("تعارف تولیدی", "سناریو", "آغاز")
        manager.addGeneratedTaarof(taarof)
        assertEquals(2, manager.countAllCustomCards())
        assertEquals(listOf(taarof), manager.buildCustomPack().taarofCards)
        assertEquals(taarof, manager.taarofDeck.draw())
    }

    @Test
    fun `manager seeds decks and pack from persisted custom cards`() {
        storage.saveCustomProverbs(listOf("ضرب‌المثل ذخیره‌شده"))
        storage.saveCustomLocations(listOf(LocationItem("مکان ذخیره‌شده", listOf("نشانه"))))

        val manager = newManager()
        assertEquals(2, manager.countAllCustomCards())
        assertTrue(manager.proverbsDeck.allItems().contains("ضرب‌المثل ذخیره‌شده"))
        assertTrue(manager.locationsDeck.allItems().any { it.name == "مکان ذخیره‌شده" })
        assertEquals(listOf("ضرب‌المثل ذخیره‌شده"), manager.buildCustomPack().proverbs)
    }

    @Test
    fun `viewmodel custom card api still updates ui state through manager`() {
        val vm = PatooghViewModel(app).also {
            it.sound.soundEnabled = false
            it.sound.vibrationEnabled = false
        }
        assertEquals(0, vm.uiState.value.freshCardCount)

        vm.addCustomProverb("ضرب‌المثل از راه ویومدل")
        assertEquals(1, vm.uiState.value.freshCardCount)
        assertEquals(
            listOf("ضرب‌المثل از راه ویومدل"),
            vm.uiState.value.customPack.proverbs,
        )
        // The deck exposed on the ViewModel is the manager's deck.
        assertEquals("ضرب‌المثل از راه ویومدل", vm.getRandomProverb())

        val added = vm.importCustomPack(
            CustomCardPack(shahnamehPrompts = listOf("شاهنامه از راه ویومدل")),
        )
        assertEquals(1, added)
        assertEquals(2, vm.uiState.value.freshCardCount)

        vm.removeCustomProverb("ضرب‌المثل از راه ویومدل")
        assertEquals(1, vm.uiState.value.freshCardCount)
        assertTrue(vm.uiState.value.customPack.proverbs.isEmpty())
    }
}
