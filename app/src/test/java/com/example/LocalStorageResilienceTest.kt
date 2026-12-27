package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.data.HaftSangCard
import com.example.data.LocalStorage
import com.example.data.LocationItem
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.data.SavedGroup
import com.example.data.TaarofScenario
import com.example.data.TwentyQItem
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * LocalStorage must never crash on corrupted on-device data: broken JSON,
 * or values stored with the wrong type, fall back to safe defaults.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalStorageResilienceTest {

    private lateinit var prefs: SharedPreferences
    private lateinit var storage: LocalStorage

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        prefs = app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        storage = LocalStorage(app)
    }

    @Test
    fun corruptedJsonReturnsSafeDefaultsInsteadOfCrashing() {
        prefs.edit()
            .putString("players_json", "{not json")
            .putString("match_history_json", "[{\"gameTitle\":")
            .putString("custom_shahnameh_prompts_json", "###")
            .putString("custom_proverbs_json", "{\"not\":\"an array\"}")
            .putString("custom_taarof_json", "[1,2")
            .putString("custom_locations_json", "null-ish")
            .putString("custom_haftsang_json", "][")
            .putString("custom_twentyq_json", "{broken")
            .putString("custom_crazy_cats_json", "42")
            .putString("active_secret_missions_json", "{missions:")
            .commit()

        // Players fall back to the four defaults.
        val players = storage.loadPlayers()
        assertEquals(listOf("سارا", "امیر", "نیما", "مینا"), players.map { it.name })

        assertTrue(storage.loadMatchHistory().isEmpty())
        assertTrue(storage.loadCustomShahnamehPrompts().isEmpty())
        assertTrue(storage.loadCustomProverbs().isEmpty())
        assertTrue(storage.loadCustomTaarof().isEmpty())
        assertTrue(storage.loadCustomLocations().isEmpty())
        assertTrue(storage.loadCustomHaftSang().isEmpty())
        assertTrue(storage.loadCustomTwentyQ().isEmpty())
        assertTrue(storage.loadCustomCrazyCategories().isEmpty())
        assertNull(storage.loadActiveMissionSession())
    }

    @Test
    fun corruptedSavedGroupsFallsBackToMigratedDefaultGroup() {
        prefs.edit()
            .putString("saved_groups_json", "[{\"name\":")
            .putString("players_json", "{broken")
            .putString("match_history_json", "{broken")
            .commit()

        val groups = storage.loadSavedGroups()
        assertEquals(1, groups.size)
        assertEquals("جمع امشب", groups.first().name)
        assertEquals(4, groups.first().players.size)
        assertTrue(groups.first().matchHistory.isEmpty())
        assertEquals(groups.first().id, storage.loadActiveGroupId())
    }

    @Test
    fun wrongTypedValuesReturnDefaultsInsteadOfCrashing() {
        // SharedPreferences getters throw ClassCastException on type
        // mismatch; every reader must treat that as a missing value.
        prefs.edit()
            .putString("players_json", "unused")
            .putInt("theme_mode", 123)
            .putString("sound_enabled", "yes")
            .putString("vibration_enabled", "yes")
            .putString("ai_features_enabled", "yes")
            .putString("star_scoring_enabled", "yes")
            .putBoolean("tonight_stake", true)
            .putString("golden_round_enabled", "yes")
            .putString("has_seen_onboarding", "yes")
            .putString("host_rotation_index", "3")
            .putInt("active_group_id", 42)
            .commit()
        // players_json with a wrong type, written separately for clarity.
        prefs.edit().putInt("players_json", 7).commit()

        val settings = storage.loadSettings()
        assertEquals(AppThemeMode.GHAHVEKHANEH, settings.themeMode)
        assertTrue(settings.soundEnabled)
        assertTrue(settings.vibrationEnabled)
        assertFalse(settings.aiFeaturesEnabled)
        assertTrue(settings.starScoringEnabled)
        assertEquals("", settings.tonightStake)
        assertFalse(settings.goldenRoundEnabled)

        assertFalse(storage.hasSeenOnboarding())
        assertEquals(0, storage.loadHostIndex())
        assertNull(storage.loadActiveGroupId())
        assertEquals(4, storage.loadPlayers().size)
    }

    @Test
    fun groupsPlayersHistoryAndCustomCardsRoundTrip() {
        val players = listOf(
            Player(id = "p1", name = "سارا", avatar = "🌹", score = 12),
            Player(id = "p2", name = "امیر", avatar = "🫖", score = 7),
        )
        val history = listOf(
            MatchRecord(
                id = "m1",
                gameTitle = "گل یا پوچِ تیمی",
                winnerLabel = "سارا",
                scoreSummary = "سارا ۱۲",
                timestampMs = 123_456L,
            )
        )
        val groups = listOf(
            SavedGroup(id = "g1", name = "خانواده", players = players, matchHistory = history)
        )

        storage.savePlayers(players)
        assertEquals(players, storage.loadPlayers())

        storage.saveMatchHistory(history)
        assertEquals(history, storage.loadMatchHistory())

        storage.saveSavedGroups(groups)
        assertEquals(groups, storage.loadSavedGroups())

        storage.saveCustomProverbs(listOf("ضرب‌المثل یک", "ضرب‌المثل دو"))
        assertEquals(listOf("ضرب‌المثل یک", "ضرب‌المثل دو"), storage.loadCustomProverbs())

        val taarof = listOf(TaarofScenario("تعارف چای", "سناریو", "شروع"))
        storage.saveCustomTaarof(taarof)
        assertEquals(taarof, storage.loadCustomTaarof())

        val locations = listOf(LocationItem("رشت", listOf("باران", "شمال")))
        storage.saveCustomLocations(locations)
        assertEquals(locations, storage.loadCustomLocations())

        val haftSang = listOf(HaftSangCard("یک عبارت", "موقعیت", 2, listOf("ممنوع")))
        storage.saveCustomHaftSang(haftSang)
        assertEquals(haftSang, storage.loadCustomHaftSang())

        val twentyQ = listOf(TwentyQItem("سماور", "اشیای ایرانی", listOf("چای", "برنجی")))
        storage.saveCustomTwentyQ(twentyQ)
        assertEquals(twentyQ, storage.loadCustomTwentyQ())
    }
}
