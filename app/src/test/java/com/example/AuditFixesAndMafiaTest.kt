package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.data.GameId
import com.example.data.HafezBank
import com.example.data.HaftSangBank
import com.example.data.LocalStorage
import com.example.data.LocationsBank
import com.example.data.MafiaLogic
import com.example.data.MafiaRole
import com.example.data.MafiaScenario
import com.example.data.MafiaTeam
import com.example.data.MafiaWinner
import com.example.data.Player
import com.example.data.ProverbsBank
import com.example.data.StarScoring
import com.example.data.TraditionalGamesBank
import com.example.ui.theme.AppThemeMode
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
class AuditFixesAndMafiaTest {

    @Test
    fun textAuditFixes_areAppliedAccurately() {
        assertEquals("قابلی نداره!", GameId.TAAROF_BATTLE.subtitle)
        assertFalse(GameId.TAAROF_BATTLE.subtitle.contains("قابله"))

        assertTrue(HafezBank.items.any { it.firstLine == "به خلق و لطف توان کرد صید اهل نظر" })
        assertFalse(HafezBank.items.any { it.firstLine.contains("به حسن خلق") })

        assertTrue(TraditionalGamesBank.chistanItems.any { it.riddle.contains("بشوید") })
        assertFalse(TraditionalGamesBank.chistanItems.any { it.riddle.contains("بشویش") })

        assertFalse(LocationsBank.items.any { loc -> loc.hints.any { it.contains("لیوان کیک هویج") } })
        assertFalse(HaftSangBank.twists.any { it.contains("درِ آبِ استخر") })
        assertFalse(HaftSangBank.items.any { it.phrase.contains("فرو بردنِ انگشت") })

        val bannedNonProverbs = listOf("دلیل موجه", "طنز تلخ", "عنکبوت روی دیوار", "صداقت در کلام", "فانوس دریایی")
        bannedNonProverbs.forEach { bad ->
            assertFalse("Non-proverb should be removed: $bad", ProverbsBank.items.contains(bad))
        }
        assertEquals(ProverbsBank.items.size, ProverbsBank.items.distinct().size)
    }

    @Test
    fun starScoring_normalizesRawScalesAndPreservesTies() {
        val esmFamilRaw = mapOf("a" to 60, "b" to 60, "c" to 40, "d" to 15, "e" to 0)
        val esmStars = StarScoring.toStars(esmFamilRaw)
        assertEquals(3, esmStars["a"])
        assertEquals(3, esmStars["b"])
        assertEquals(2, esmStars["c"])
        assertEquals(1, esmStars["d"])
        assertNull(esmStars["e"])

        val timeBombStars = StarScoring.toStars(mapOf("winner" to 8))
        assertEquals(3, timeBombStars["winner"])
    }

    @Test
    fun mafiaLogic_dealsBalancedRolesAndEvaluatesWinConditions() {
        val sixPlayers = (1..6).map { Player(id = "p$it", name = "بازیکن $it", avatar = "🧿") }
        val thirteenPlayers = (1..13).map {
            Player(id = "p$it", name = "بازیکن $it", avatar = "🧿")
        }
        assertTrue(MafiaLogic.supportsPlayerCount(4))
        assertTrue(MafiaLogic.supportsPlayerCount(12))
        assertFalse(MafiaLogic.supportsPlayerCount(3))
        assertFalse(MafiaLogic.supportsPlayerCount(13))
        assertTrue(MafiaLogic.dealRoles(sixPlayers.take(3), MafiaScenario.CLASSIC).isEmpty())
        assertTrue(MafiaLogic.dealRoles(thirteenPlayers, MafiaScenario.CLASSIC).isEmpty())

        val roles = MafiaLogic.dealRoles(sixPlayers, MafiaScenario.CLASSIC)

        assertEquals(6, roles.size)
        assertEquals(1, roles.values.count { it == MafiaRole.GODFATHER })
        assertEquals(1, roles.values.count { it == MafiaRole.MAFIA })
        assertEquals(1, roles.values.count { it == MafiaRole.DOCTOR })
        assertEquals(1, roles.values.count { it == MafiaRole.DETECTIVE })
        assertEquals(2, roles.values.count { it == MafiaRole.CITIZEN })

        assertTrue(MafiaLogic.resolveNight("p1", "p1").wasSaved)
        assertNull(MafiaLogic.resolveNight("p1", "p1").eliminatedId)
        assertEquals("p1", MafiaLogic.resolveNight("p1", "p2").eliminatedId)

        // Godfather appears innocent to detective
        assertFalse(MafiaLogic.isSuspiciousForDetective(MafiaRole.GODFATHER))
        assertTrue(MafiaLogic.isSuspiciousForDetective(MafiaRole.MAFIA))

        val mafiaIds = roles.filterValues { it.team == MafiaTeam.MAFIA }.keys
        val citizenIds = roles.filterValues { it.team == MafiaTeam.CITIZEN }.keys

        assertEquals(MafiaWinner.CITIZEN_WIN, MafiaLogic.evaluateWinner(citizenIds, roles))
        assertEquals(MafiaWinner.MAFIA_WIN, MafiaLogic.evaluateWinner(mafiaIds + citizenIds.take(2), roles))
        assertEquals(MafiaWinner.ONGOING, MafiaLogic.evaluateWinner(sixPlayers.map { it.id }.toSet(), roles))
    }

    @Test
    fun localStorage_persistsBlackoutThemeAiToggleStarScoringAndStake() {
        val storage = LocalStorage(ApplicationProvider.getApplicationContext())
        val original = AppSettings(
            themeMode = AppThemeMode.BLACKOUT,
            soundEnabled = false,
            vibrationEnabled = true,
            aiFeaturesEnabled = true,
            starScoringEnabled = false,
            tonightStake = "ریختن چای امشب ☕",
        )
        storage.saveSettings(original)
        val loaded = storage.loadSettings()

        assertEquals(AppThemeMode.BLACKOUT, loaded.themeMode)
        assertFalse(loaded.soundEnabled)
        assertTrue(loaded.aiFeaturesEnabled)
        assertFalse(loaded.starScoringEnabled)
        assertEquals("ریختن چای امشب ☕", loaded.tonightStake)
        assertNotNull(GameId.entries.find { it == GameId.MAFIA_NARRATOR })
    }
}
