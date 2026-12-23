package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActiveMissionSession
import com.example.data.GameId
import com.example.data.HaftSinCoopEngine
import com.example.data.HostPersona
import com.example.data.LocalStorage
import com.example.data.MissionOutcome
import com.example.data.MissionPhase
import com.example.data.NaqqalComments
import com.example.data.NewGamesBank
import com.example.data.PartyDuration
import com.example.data.PartyGroupType
import com.example.data.PartyMood
import com.example.data.PartyPlanner
import com.example.data.Player
import com.example.data.ScoreNormalization
import com.example.data.ShahnamehBank
import com.example.data.ShahnamehChapter
import com.example.data.ShahnamehTone
import com.example.data.TelephoneWhisperBank
import com.example.ui.games.assignCourtRoles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpgradeLogicTest {

    @Test
    fun activeMissionSessionPersistsAndClearsProperly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val storage = LocalStorage(app)
        storage.clearActiveMissionSession()
        assertNull(storage.loadActiveMissionSession())

        val sample = ActiveMissionSession(
            missions = mapOf("p1" to "کاری کن کسی بخندد", "p2" to "تعارف چای"),
            outcomes = mapOf("p1" to MissionOutcome.COMPLETED, "p2" to MissionOutcome.BUSTED),
            detectorMap = mapOf("p2" to "p1"),
            phase = MissionPhase.BOARD,
            assignIdx = 1,
            committed = false,
        )
        storage.saveActiveMissionSession(sample)
        val loaded = storage.loadActiveMissionSession()
        assertNotNull(loaded)
        assertEquals(sample, loaded)

        val vm = PatooghViewModel(app)
        assertEquals(MissionPhase.BOARD, vm.uiState.value.activeMissionSession?.phase)
        vm.clearMissionSession()
        assertNull(vm.uiState.value.activeMissionSession)
        assertNull(storage.loadActiveMissionSession())
    }

    @Test
    fun courtRolesMergeJudgeAndProsecutorForThreePlayersOnly() {
        val p1 = Player("1", "سارا", "🌹")
        val p2 = Player("2", "امیر", "🫖")
        val p3 = Player("3", "نیما", "🍉")
        val p4 = Player("4", "مینا", "🧿")

        val three = assignCourtRoles(listOf(p1, p2, p3))
        assertTrue(three.mergedJudgeProsecutor)
        assertEquals(p2, three.judge)
        assertEquals(p2, three.prosecutor)
        assertEquals(p3, three.lawyer)

        val four = assignCourtRoles(listOf(p1, p2, p3, p4))
        assertFalse(four.mergedJudgeProsecutor)
        assertEquals(p2, four.judge)
        assertEquals(p4, four.prosecutor)
        assertEquals(p3, four.lawyer)
    }

    @Test
    fun shahnamehToneFilteringReturnsPromptsForEveryTone() {
        ShahnamehTone.entries.forEach { tone ->
            val all = ShahnamehBank.promptsFor(ShahnamehChapter.ALL, tone)
            assertTrue("Expected prompts for tone=$tone", all.isNotEmpty())
            val school = ShahnamehBank.promptsFor(ShahnamehChapter.SCHOOL, tone)
            assertTrue("Expected prompts for SCHOOL + tone=$tone", school.isNotEmpty())
        }
    }

    @Test
    fun haftSinCoopEngineAlwaysGeneratesSolvableUnsolvedInitiallyPuzzles() {
        for (seed in 1L..20L) {
            val puzzle = HaftSinCoopEngine.generatePuzzle(constraintCount = 5, seed = seed)
            assertEquals(7, puzzle.targetArrangement.size)
            assertEquals(7, puzzle.initialArrangement.size)
            assertTrue(
                "Target must satisfy all constraints for seed=$seed",
                HaftSinCoopEngine.isSolved(puzzle.targetArrangement, puzzle.constraints),
            )
            assertFalse(
                "Initial arrangement should not already be solved for seed=$seed",
                HaftSinCoopEngine.isSolved(puzzle.initialArrangement, puzzle.constraints),
            )
        }
    }

    @Test
    fun scoreNormalizationScalesProportionallyAndHandlesZeros() {
        val zeros = listOf(Player("a", "سارا", "🌹", 0), Player("b", "امیر", "🫖", 0))
        val normZero = ScoreNormalization.normalize(zeros)
        assertEquals(0, normZero["a"])
        assertEquals(0, normZero["b"])

        val scored = listOf(
            Player("a", "سارا", "🌹", 40),
            Player("b", "امیر", "🫖", 20),
            Player("c", "نیما", "🍉", 10),
        )
        val norm = ScoreNormalization.normalize(scored)
        assertEquals(100, norm["a"])
        assertEquals(50, norm["b"])
        assertEquals(25, norm["c"])
    }

    @Test
    fun newBanksAndPersonasAndPlannerWorkCleanly() {
        assertTrue(TelephoneWhisperBank.starterSentences.size >= 15)
        assertTrue(NewGamesBank.similarWordPairs.size >= 10)
        assertTrue(GameId.entries.contains(GameId.TELEPHONE_WHISPER))
        assertTrue(GameId.entries.contains(GameId.HAFT_SIN_COOP))

        HostPersona.entries.forEach { persona ->
            val comment = NaqqalComments.pickSmartComment(emptyList(), matchCount = 0, persona = persona)
            assertTrue(comment.isNotBlank())
        }

        val plan = PartyPlanner.buildPlan(
            groupType = PartyGroupType.FAMILY,
            mood = PartyMood.BRAIN,
            duration = PartyDuration.MIN_60,
            playerCount = 4,
        )
        assertTrue(plan.stages.isNotEmpty())
    }
}
