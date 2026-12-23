package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.GroupInviteHelper
import com.example.core.formatTimerFa
import com.example.core.getFunRankTitle
import com.example.core.toFa
import com.example.core.toPersianDigits
import com.example.data.DeckManager
import com.example.data.GameId
import com.example.data.Player
import com.example.data.SavedGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PatooghLogicTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun newVm(): PatooghViewModel {
        return PatooghViewModel(app).also {
            it.sound.soundEnabled = false
            it.sound.vibrationEnabled = false
        }
    }

    @Test
    fun `deck manager deals every item without repeat before reshuffling`() {
        val items = listOf("الف", "ب", "پ", "ت", "ث")
        val deck = DeckManager(items)
        val firstPass = List(items.size) { deck.draw() }
        assertEquals(items.toSet(), firstPass.toSet())
        val nextItem = deck.draw()
        assertTrue(nextItem in items)
    }

    @Test
    fun `deck manager keeps requested batch size without in-batch repeats across reshuffle`() {
        val items = listOf("الف", "ب", "پ", "ت")
        val deck = DeckManager(items)

        val firstPass = deck.drawMultiple(3)
        assertEquals(3, firstPass.size)
        assertEquals(3, firstPass.toSet().size)

        // Only one card remains in the current cycle. The next batch must still
        // contain three distinct cards after the deck is reshuffled.
        val nextBatch = deck.drawMultiple(3)
        assertEquals(3, nextBatch.size)
        assertEquals(3, nextBatch.toSet().size)

        assertEquals(4, deck.allItems().toSet().size)
        assertTrue(deck.drawMultiple(0).isEmpty())
    }

    @Test
    fun `deck manager supports inserting to front and removing cards`() {
        val deck = DeckManager(listOf("یک", "دو", "سه"))
        deck.addFreshCard("کارت تازه", toFront = true)
        assertEquals("کارت تازه", deck.draw())

        deck.removeCard("دو")
        assertFalse("دو" in deck.allItems())
    }

    @Test
    fun `persian utils convert digits timers and rank titles correctly`() {
        assertEquals("۱۲۳۴۵۶۷۸۹۰", "1234567890".toPersianDigits())
        assertEquals("۴۲", 42.toFa())
        assertEquals("۰۱:۳۰", formatTimerFa(90))
        assertEquals("۰۰:۰۰", formatTimerFa(-15))
        assertEquals("مهمون تازه‌وارد ☕", getFunRankTitle(0, isTopScorer = false, rankIndex = 0))
        assertEquals("سلطان ته‌دیگ 👑", getFunRankTitle(45, isTopScorer = true, rankIndex = 0))
        assertEquals("شاه‌تعارف ✨", getFunRankTitle(25, isTopScorer = true, rankIndex = 0))
        assertEquals("نقالِ اعظم 🎭", getFunRankTitle(12, isTopScorer = false, rankIndex = 1))
    }

    @Test
    fun `group invite payload round trips with and without scores`() {
        val group = SavedGroup(
            id = "g1",
            name = "بچه‌های دانشگاه",
            players = listOf(
                Player("p1", "سارا", "🌹", 18),
                Player("p2", "امیر", "🫖", 9),
                Player("p3", "نیما", "🍉", 4),
            ),
        )
        val withScores = GroupInviteHelper.decodeInvite(GroupInviteHelper.encodeInvite(group, includeScores = true))
        assertNotNull(withScores)
        assertEquals("بچه‌های دانشگاه", withScores!!.name)
        assertEquals(listOf("سارا", "امیر", "نیما"), withScores.players.map { it.name })
        assertEquals(listOf(18, 9, 4), withScores.players.map { it.score })

        val withoutScores = GroupInviteHelper.decodeInvite(GroupInviteHelper.encodeInvite(group, includeScores = false))
        assertNotNull(withoutScores)
        assertEquals(listOf(0, 0, 0), withoutScores!!.players.map { it.score })

        val invalidAvatarGroup = group.copy(
            players = group.players.mapIndexed { index, player ->
                if (index == 0) player.copy(avatar = "not-an-avatar") else player
            },
        )
        val sanitized = GroupInviteHelper.decodeInvite(GroupInviteHelper.encodeInvite(invalidAvatarGroup))
        assertEquals("🧿", sanitized!!.players.first().avatar)
    }

    @Test
    fun `group invite decoder rejects invalid prefix oversized code and single player`() {
        assertNull(GroupInviteHelper.decodeInvite("WRONG:abc"))
        assertNull(GroupInviteHelper.decodeInvite("PATOOGHGRP1:" + "A".repeat(50_001)))
        val soloGroup = SavedGroup("g2", "تنها", listOf(Player("p1", "تک", "🧿", 5)))
        assertNull(GroupInviteHelper.decodeInvite(GroupInviteHelper.encodeInvite(soloGroup)))
    }

    @Test
    fun `scoring clamps negative totals at zero and reset clears all scores`() {
        val vm = newVm()
        val first = vm.uiState.value.players[0]
        val second = vm.uiState.value.players[1]

        vm.addScore(first.id, 10)
        vm.addScore(first.id, -25)
        assertEquals(0, vm.uiState.value.players.first { it.id == first.id }.score)

        vm.addScores(mapOf(first.id to 7, second.id to 12))
        assertEquals(7, vm.uiState.value.players.first { it.id == first.id }.score)
        assertEquals(12, vm.uiState.value.players.first { it.id == second.id }.score)

        vm.resetAllScores()
        assertTrue(vm.uiState.value.players.all { it.score == 0 })
    }

    @Test
    fun `group switching renaming and deleting keep state consistent`() {
        val vm = newVm()
        val originalGroupId = vm.uiState.value.activeGroupId
        assertEquals(1, vm.uiState.value.groups.size)

        // Cannot delete the last remaining group
        vm.deleteGroup(originalGroupId)
        assertEquals(1, vm.uiState.value.groups.size)

        vm.createGroup("خانواده")
        val familyId = vm.uiState.value.activeGroupId
        assertEquals(2, vm.uiState.value.groups.size)

        vm.renameActiveGroup("جمع خانوادگی")
        assertEquals("جمع خانوادگی", vm.uiState.value.groups.first { it.id == familyId }.name)

        vm.switchGroup(originalGroupId)
        assertEquals(originalGroupId, vm.uiState.value.activeGroupId)

        vm.deleteGroup(familyId)
        assertEquals(1, vm.uiState.value.groups.size)
        assertEquals(originalGroupId, vm.uiState.value.activeGroupId)
    }

    @Test
    fun `host rotation wraps around and recordMatch appends history and rotates host`() {
        val vm = newVm()
        val playerCount = vm.uiState.value.players.size
        val startHost = vm.uiState.value.hostIndex

        repeat(playerCount) { vm.advanceHost() }
        assertEquals(startHost % playerCount, vm.uiState.value.hostIndex)

        vm.recordMatch("هفت‌سنگِ پیشرفته", "تیم الف", "۱۰ به ۷")
        val state = vm.uiState.value
        assertEquals(1, state.matchHistory.size)
        assertEquals("هفت‌سنگِ پیشرفته", state.matchHistory.first().gameTitle)
        assertEquals((startHost + 1) % playerCount, state.hostIndex)
    }

    @Test
    fun `quick match chooses a playable non-appendix game`() {
        val vm = newVm()
        vm.startQuickMatch()
        val screen = vm.uiState.value.screen
        assertTrue(screen is AppScreen.Rules)
        val game = (screen as AppScreen.Rules).gameId
        assertFalse(game.isAppendix)
        assertTrue(vm.uiState.value.players.size >= game.minPlayers)
    }

    @Test
    fun `importing group from invite respects player cap and max saved groups`() {
        val vm = newVm()
        val initialGroupCount = vm.uiState.value.groups.size
        assertFalse(
            vm.importGroupFromInvite(
                "جمع نامعتبر",
                listOf(Player("blank", "   ", "bad", 10), Player("valid", "معتبر", "bad", 10)),
            ),
        )
        assertEquals(initialGroupCount, vm.uiState.value.groups.size)

        val manyPlayers = (1..15).map { i -> Player("p$i", "بازیکن $i", "🧿", i) }
        val ok = vm.importGroupFromInvite("جمع مهمان", manyPlayers)
        assertTrue(ok)
        assertEquals(12, vm.uiState.value.players.size)
        assertEquals("جمع مهمان", vm.uiState.value.groups.first { it.id == vm.uiState.value.activeGroupId }.name)

        // Fill up to 20 groups
        while (vm.uiState.value.groups.size < 20) {
            vm.createGroup("جمع ${vm.uiState.value.groups.size}")
        }
        val rejected = vm.importGroupFromInvite(
            "جمع اضافه",
            listOf(Player("a", "الف", "🌹", 0), Player("b", "ب", "🫖", 0)),
        )
        assertFalse(rejected)
        assertEquals(20, vm.uiState.value.groups.size)

    }
}
