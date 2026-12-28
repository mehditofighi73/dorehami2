package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.core.BackupHelper
import com.example.core.CustomCardPack
import com.example.core.PatoghBackup
import com.example.data.ActiveMissionSession
import com.example.data.AppSettings
import com.example.data.DeckManager
import com.example.data.DeckStateStore
import com.example.data.HaftSangCard
import com.example.data.LocalStorage
import com.example.data.LocationItem
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.data.SavedGroup
import com.example.data.TaarofScenario
import com.example.data.TwentyQItem
import com.example.ui.theme.AppThemeMode
import org.json.JSONArray
import org.json.JSONObject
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

/**
 * Deck seen-state persistence across sessions, storage schema versioning,
 * and full-backup export/import validation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeckPersistenceAndBackupTest {

    private lateinit var app: Application
    private lateinit var prefs: SharedPreferences

    private class FakeDeckStore : DeckStateStore {
        val data = mutableMapOf<String, List<String>>()
        override fun loadSeenDeckKeys(deckId: String): List<String> = data[deckId].orEmpty()
        override fun saveSeenDeckKeys(deckId: String, seenKeys: List<String>) {
            data[deckId] = seenKeys
        }
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        prefs = app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    private fun newVm(): PatooghViewModel = PatooghViewModel(app).also {
        it.sound.soundEnabled = false
        it.sound.vibrationEnabled = false
    }

    @Test
    fun `deck does not repeat across sessions until bank is exhausted`() {
        val store = FakeDeckStore()
        val items = listOf("الف", "ب", "پ", "ت", "ث", "ج")

        val firstNight = DeckManager(items, deckId = "test", store = store)
        val drawnFirst = List(4) { firstNight.draw() }

        // A new launch over the same store must deal only the unseen rest.
        val secondNight = DeckManager(items, deckId = "test", store = store)
        val drawnSecond = List(2) { secondNight.draw() }

        assertEquals(items.toSet(), (drawnFirst + drawnSecond).toSet())
        assertEquals(items.size, (drawnFirst + drawnSecond).size)
    }

    @Test
    fun `exhausted deck reshuffles into a fresh cycle across sessions`() {
        val store = FakeDeckStore()
        val items = listOf("یک", "دو", "سه")

        val first = DeckManager(items, deckId = "test", store = store)
        assertEquals(items.toSet(), List(3) { first.draw() }.toSet())

        // The whole bank was dealt last session: a new cycle starts and
        // again deals every card exactly once.
        val second = DeckManager(items, deckId = "test", store = store)
        assertEquals(items.toSet(), List(3) { second.draw() }.toSet())
    }

    @Test
    fun `batch draw keeps in-batch no-repeat across the reshuffle boundary`() {
        val store = FakeDeckStore()
        val items = listOf("الف", "ب", "پ", "ت")

        val first = DeckManager(items, deckId = "test", store = store)
        val firstBatch = first.drawMultiple(3)
        assertEquals(3, firstBatch.toSet().size)

        // Only one unseen card remains; the next batch crosses into a new
        // cycle but must still contain three distinct cards, and those
        // cards must not repeat in the following session either.
        val second = DeckManager(items, deckId = "test", store = store)
        val secondBatch = second.drawMultiple(3)
        assertEquals(3, secondBatch.size)
        assertEquals(3, secondBatch.toSet().size)

        val third = DeckManager(items, deckId = "test", store = store)
        val rest = third.draw()
        assertFalse(rest in secondBatch)
    }

    @Test
    fun `bank content changes are tolerated and new items enter the pool`() {
        val store = FakeDeckStore()

        // Deal the only card of the old bank.
        val oldDeck = DeckManager(listOf("قدیمی"), deckId = "test", store = store)
        assertEquals("قدیمی", oldDeck.draw())

        // New bank keeps the seen card and adds a fresh one: the fresh
        // card is dealt before any repeat.
        val grownDeck = DeckManager(listOf("قدیمی", "تازه"), deckId = "test", store = store)
        assertEquals("تازه", grownDeck.draw())

        // Bank replaced entirely: unknown seen keys are ignored.
        val replacedDeck = DeckManager(listOf("کاملاً جدید"), deckId = "test", store = store)
        assertEquals("کاملاً جدید", replacedDeck.draw())
    }

    @Test
    fun `custom card added mid-cycle enters pool and removed card is forgotten`() {
        val store = FakeDeckStore()
        val deck = DeckManager(listOf("بانک"), deckId = "test", store = store)
        assertEquals("بانک", deck.draw())
        deck.addFreshCard("سفارشی", toFront = true)

        // Next session the custom card is the only unseen one.
        val next = DeckManager(listOf("بانک", "سفارشی"), deckId = "test", store = store)
        assertEquals("سفارشی", next.draw())

        // Removing it forgets its seen state, so re-adding it later deals
        // it again instead of treating it as already seen.
        next.removeCard("سفارشی")
        val readded = DeckManager(listOf("بانک", "سفارشی"), deckId = "test", store = store)
        assertEquals("سفارشی", readded.draw())
    }

    @Test
    fun `deck seen state persists through LocalStorage and corrupt state is ignored`() {
        val storage = LocalStorage(app)
        val items = listOf("الف", "ب", "پ")
        val first = DeckManager(items, deckId = "test_deck", store = storage)
        val drawn = mutableListOf(first.draw(), first.draw())
        assertTrue(prefs.contains("deck_seen_test_deck"))

        val second = DeckManager(items, deckId = "test_deck", store = LocalStorage(app))
        drawn += second.draw()
        assertEquals(items.toSet(), drawn.toSet())

        // Corrupt persisted state falls back to a full shuffled deck.
        prefs.edit().putString("deck_seen_test_deck", "{broken").commit()
        val third = DeckManager(items, deckId = "test_deck", store = LocalStorage(app))
        assertEquals(items.toSet(), List(3) { third.draw() }.toSet())
    }

    @Test
    fun `schema version is written on fresh install`() {
        val storage = LocalStorage(app)
        assertEquals(LocalStorage.CURRENT_SCHEMA_VERSION, storage.schemaVersion())
        assertEquals(
            LocalStorage.CURRENT_SCHEMA_VERSION,
            prefs.getInt("storage_schema_version", -1),
        )
    }

    @Test
    fun `legacy data without schema version migrates safely`() {
        prefs.edit()
            .putString(
                "players_json",
                """[{"id":"p1","name":"سارا","avatar":"🌹","score":5}]""",
            )
            .putString("custom_proverbs_json", """["ضرب‌المثل قدیمی"]""")
            .commit()

        val storage = LocalStorage(app)
        assertEquals(LocalStorage.CURRENT_SCHEMA_VERSION, storage.schemaVersion())
        assertEquals(listOf("سارا"), storage.loadPlayers().map { it.name })
        assertEquals(5, storage.loadPlayers().first().score)
        assertEquals(listOf("ضرب‌المثل قدیمی"), storage.loadCustomProverbs())
    }

    @Test
    fun `corrupt schema version fails safe and future version is left alone`() {
        prefs.edit()
            .putString(
                "players_json",
                """[{"id":"p1","name":"امیر","avatar":"🫖","score":3}]""",
            )
            .putString("storage_schema_version", "خراب")
            .commit()

        val storage = LocalStorage(app)
        assertEquals(LocalStorage.CURRENT_SCHEMA_VERSION, storage.schemaVersion())
        assertEquals(listOf("امیر"), storage.loadPlayers().map { it.name })

        // A marker from a newer app version must not be downgraded.
        prefs.edit().putInt("storage_schema_version", 999).commit()
        val futureStorage = LocalStorage(app)
        assertEquals(999, futureStorage.schemaVersion())
        assertEquals(listOf("امیر"), futureStorage.loadPlayers().map { it.name })
    }

    private fun sampleBackup(): PatoghBackup = PatoghBackup(
        groups = listOf(
            SavedGroup(
                id = "g1",
                name = "خانواده",
                players = listOf(
                    Player("p1", "سارا", "🌹", 18),
                    Player("p2", "امیر", "🫖", 9),
                ),
                matchHistory = listOf(
                    MatchRecord("m1", "گل یا پوچِ تیمی", "سارا", "سارا ۱۲", 123_456L),
                ),
            ),
            SavedGroup(
                id = "g2",
                name = "دانشگاه",
                players = listOf(
                    Player("p3", "نیما", "🍉", 4),
                    Player("p4", "مینا", "🧿", 2),
                ),
            ),
        ),
        activeGroupId = "g2",
        settings = AppSettings(
            themeMode = AppThemeMode.YALDA,
            soundEnabled = false,
            vibrationEnabled = true,
            aiFeaturesEnabled = true,
            starScoringEnabled = false,
            tonightStake = "بستنی برای جمع 🍦",
            goldenRoundEnabled = true,
        ),
        customPack = CustomCardPack(
            shahnamehPrompts = listOf("خاطره‌ی سفر شمال"),
            proverbs = listOf("ضرب‌المثل سفارشی"),
            haftSangCards = listOf(HaftSangCard("عبارت سفارشی", "موقعیت", 2, listOf("ممنوع"))),
            taarofCards = listOf(TaarofScenario("تعارف چای", "سناریو", "شروع")),
            locations = listOf(LocationItem("رشت", listOf("باران", "شمال"))),
        ),
        customTwentyQ = listOf(TwentyQItem("سماور", "اشیای ایرانی", listOf("چای"))),
        customCrazyCategories = listOf("دسته‌ی دیوانه"),
        hostIndex = 1,
        exportedAtMs = 987_654L,
    )

    @Test
    fun `full backup round trips groups scores history custom cards and settings`() {
        val backup = sampleBackup()
        val decoded = BackupHelper.decode(BackupHelper.encode(backup))
        assertNotNull(decoded)
        assertEquals(backup, decoded)
    }

    @Test
    fun `backup decode rejects corrupt oversized foreign and over-cap input`() {
        assertNull(BackupHelper.decode("{not json"))
        assertNull(BackupHelper.decode(""))
        assertNull(BackupHelper.decode("x".repeat(BackupHelper.MAX_BACKUP_BYTES + 1)))

        val valid = JSONObject(BackupHelper.encode(sampleBackup()))
        assertNull(BackupHelper.decode(JSONObject(valid.toString()).put("app", "other").toString()))
        assertNull(BackupHelper.decode(JSONObject(valid.toString()).put("kind", "group-invite").toString()))
        assertNull(BackupHelper.decode(JSONObject(valid.toString()).put("backupVersion", 99).toString()))
        assertNull(BackupHelper.decode(JSONObject(valid.toString()).put("groups", JSONArray()).toString()))

        // More groups than the storage cap is rejected, not truncated.
        val manyGroups = JSONObject(valid.toString())
        val groups = JSONArray()
        repeat(21) { i ->
            groups.put(
                JSONObject()
                    .put("id", "g$i")
                    .put("name", "جمع $i")
                    .put(
                        "players",
                        JSONArray()
                            .put(JSONObject().put("name", "الف").put("avatar", "🌹").put("score", 0))
                            .put(JSONObject().put("name", "ب").put("avatar", "🫖").put("score", 0)),
                    )
            )
        }
        manyGroups.put("groups", groups)
        assertNull(BackupHelper.decode(manyGroups.toString()))
    }

    @Test
    fun `exported backup never contains the secret mission session`() {
        val vm = newVm()
        val playerId = vm.uiState.value.players.first().id
        vm.saveMissionSession(
            ActiveMissionSession(missions = mapOf(playerId to "مأموریت خیلی مخفی آزمایشی"))
        )

        val json = vm.exportBackupJson()
        assertFalse(json.contains("مأموریت خیلی مخفی آزمایشی"))
        assertFalse(json.contains("secret", ignoreCase = true))
        assertFalse(json.contains("mission", ignoreCase = true))
        assertNotNull(BackupHelper.decode(json))

        // Exporting does not disturb the live session.
        assertNotNull(LocalStorage(app).loadActiveMissionSession())
    }

    @Test
    fun `importing a backup overwrites data clears mission and persists`() {
        val vm = newVm()
        val playerId = vm.uiState.value.players.first().id
        vm.saveMissionSession(
            ActiveMissionSession(missions = mapOf(playerId to "مأموریت قبلی"))
        )
        vm.addCustomProverb("ضرب‌المثل قبل از بازیابی")

        val backup = sampleBackup()
        assertTrue(vm.importBackup(backup))

        val state = vm.uiState.value
        assertEquals(listOf("خانواده", "دانشگاه"), state.groups.map { it.name })
        assertEquals("g2", state.activeGroupId)
        assertEquals(listOf("نیما", "مینا"), state.players.map { it.name })
        assertEquals(AppThemeMode.YALDA, state.settings.themeMode)
        assertEquals(listOf("ضرب‌المثل سفارشی"), state.customPack.proverbs)
        assertNull(state.activeMissionSession)
        assertNull(LocalStorage(app).loadActiveMissionSession())
        assertTrue(vm.proverbsDeck.allItems().contains("ضرب‌المثل سفارشی"))
        assertFalse(vm.proverbsDeck.allItems().contains("ضرب‌المثل قبل از بازیابی"))

        // A fresh ViewModel over the same storage sees the restored data.
        val reloaded = newVm()
        assertEquals(listOf("خانواده", "دانشگاه"), reloaded.uiState.value.groups.map { it.name })
        assertEquals("g2", reloaded.uiState.value.activeGroupId)
        assertEquals(listOf("ضرب‌المثل سفارشی"), reloaded.uiState.value.customPack.proverbs)
    }
}
