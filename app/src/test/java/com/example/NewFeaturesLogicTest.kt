package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameId
import com.example.data.HostPersona
import com.example.data.NaqqalComments
import com.example.data.NarrationStyle
import com.example.data.NewGamesBank
import com.example.data.PartyDuration
import com.example.data.PartyGroupType
import com.example.data.PartyMood
import com.example.data.PartyPlanner
import com.example.data.Player
import com.example.data.ShahnamehBank
import com.example.data.ShahnamehChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
class NewFeaturesLogicTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun `party planner generates valid unique stages matching duration and player count`() {
        val plan = PartyPlanner.buildPlan(
            groupType = PartyGroupType.CLOSE_FRIENDS,
            mood = PartyMood.LAUGH,
            duration = PartyDuration.MIN_60,
            playerCount = 4,
            recentGameTitles = emptyList(),
        )
        assertEquals(PartyDuration.MIN_60.stageCount, plan.stages.size)
        assertEquals(plan.stages.map { it.gameId }.toSet().size, plan.stages.size)
        assertTrue(plan.stages.all { !it.gameId.isAppendix && 4 >= it.gameId.minPlayers })
        assertTrue(plan.stages.none { it.gameId == GameId.SECRET_MISSION })
    }

    @Test
    fun `party planner deprioritizes recently played games and respects small groups`() {
        val plan = PartyPlanner.buildPlan(
            groupType = PartyGroupType.COUPLES,
            mood = PartyMood.WARM,
            duration = PartyDuration.MIN_15,
            playerCount = 2,
            recentGameTitles = listOf(GameId.PATOGH_COURT.title),
        )
        assertTrue(plan.stages.all { it.gameId.minPlayers <= 2 })
        assertEquals(PartyDuration.MIN_15.stageCount, plan.stages.size)
    }

    @Test
    fun `mirza patogh smart comments react to ties big leads and long sessions`() {
        val tied = listOf(Player("1", "سارا", "🌹", 12), Player("2", "امیر", "🫖", 12))
        val tieLine = NaqqalComments.pickSmartComment(tied, matchCount = 2)
        assertTrue(tieLine.contains("سارا") && tieLine.contains("امیر"))

        val blowout = listOf(Player("1", "نیما", "🍉", 25), Player("2", "مینا", "🧿", 5))
        val leadLine = NaqqalComments.pickSmartComment(blowout, matchCount = 2)
        assertTrue(leadLine.contains("نیما"))

        val longNight = listOf(Player("1", "سارا", "🌹", 8), Player("2", "امیر", "🫖", 3))
        val longLine = NaqqalComments.pickSmartComment(longNight, matchCount = 6)
        assertTrue(longLine.isNotBlank())
    }

    @Test
    fun `shahnameh 2 chapters and narration styles always produce valid output`() {
        ShahnamehChapter.entries.forEach { chapter ->
            val prompts = ShahnamehBank.promptsFor(chapter)
            assertTrue("Expected prompts for $chapter", prompts.isNotEmpty())
        }
        val sample = "یه بار با چای برنج دم کردم"
        NarrationStyle.entries.forEach { style ->
            val out = ShahnamehBank.narrateOffline(sample, style)
            assertTrue("Narration style $style lost memory text", out.contains(sample))
        }
    }

    @Test
    fun `new games banks contain rich offline content`() {
        assertTrue(NewGamesBank.secretMissions.size >= 20)
        assertTrue(NewGamesBank.forbiddenWordSets.size >= 10)
        assertTrue(NewGamesBank.courtCases.size >= 15)
        assertTrue(NewGamesBank.surpriseEvidencePool.size >= 8)
        assertTrue(NewGamesBank.timeBombCategories.size >= 20)
    }

    @Test
    fun `viewmodel manages party plan forbidden words and host personas`() {
        val vm = PatooghViewModel(app).also {
            it.sound.soundEnabled = false
            it.sound.vibrationEnabled = false
        }

        val startPersona = vm.uiState.value.hostPersona
        vm.cycleHostPersona()
        assertNotEquals(startPersona, vm.uiState.value.hostPersona)
        assertEquals(HostPersona.entries[1], vm.uiState.value.hostPersona)

        val startWords = vm.uiState.value.forbiddenWords
        vm.rotateForbiddenWords()
        assertNotEquals(startWords, vm.uiState.value.forbiddenWords)

        val plan = PartyPlanner.buildPlan(
            groupType = PartyGroupType.FAMILY,
            mood = PartyMood.MIX,
            duration = PartyDuration.MIN_30,
            playerCount = vm.uiState.value.players.size,
        )
        vm.savePartyPlan(plan)
        assertNotNull(vm.uiState.value.activePartyPlan)
        assertEquals(0, vm.uiState.value.partyStageIndex)

        vm.advancePartyStage()
        assertEquals(1, vm.uiState.value.partyStageIndex)

        vm.clearPartyPlan()
        assertNull(vm.uiState.value.activePartyPlan)
        assertEquals(0, vm.uiState.value.partyStageIndex)
    }

    @Test
    fun `rules screen navigates back to its origin screen`() {
        val vm = PatooghViewModel(app).also {
            it.sound.soundEnabled = false
            it.sound.vibrationEnabled = false
        }

        vm.navigateTo(AppScreen.GamesList)
        vm.navigateTo(AppScreen.Rules(GameId.TIME_BOMB))
        vm.navigateBack()
        assertEquals(AppScreen.GamesList, vm.uiState.value.screen)

        vm.navigateTo(AppScreen.PartyPlanner)
        vm.navigateTo(AppScreen.Rules(GameId.PATOGH_COURT))
        vm.navigateBack()
        assertEquals(AppScreen.PartyPlanner, vm.uiState.value.screen)

        vm.navigateTo(AppScreen.Home)
        vm.navigateTo(AppScreen.Rules(GameId.SHAHNAMEH_TONIGHT))
        vm.navigateBack()
        assertEquals(AppScreen.Home, vm.uiState.value.screen)
    }
}
