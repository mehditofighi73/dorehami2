package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameId
import com.example.data.LocalStorage
import com.example.data.ResumableSession
import com.example.data.ResumableSessionStore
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
 * The single resumable-round slot ("ادامهٔ دور قبلی"): save/restore/clear
 * round-trips, single-slot replacement, and fail-safe handling of corrupt
 * or old-schema data. Secret payloads must stay in the backup-excluded
 * prefs file and be clearable.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResumableSessionTest {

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
    fun saveRestoreClearRoundTripForEveryResumableGame() {
        for (gameId in ResumableSessionStore.resumableGames) {
            val payload = """{"phase":"SOME_PHASE","note":"دور نیمه‌کاره"}"""
            storage.saveResumableSession(ResumableSession(gameId, payload, 1234L))
            val loaded = storage.loadResumableSession()
            assertEquals(gameId, loaded?.gameId)
            assertEquals(1234L, loaded?.savedAtMs)
            assertTrue(loaded!!.payload.contains("SOME_PHASE"))
            storage.clearResumableSession()
            assertNull(storage.loadResumableSession())
            assertFalse(prefs.contains("resumable_session_json"))
        }
    }

    @Test
    fun onlyOneSlotStartingAnotherGameReplacesPrevious() {
        storage.saveResumableSession(
            ResumableSession(GameId.MAFIA_NARRATOR, """{"phase":"NIGHT_MAFIA"}""", 1L)
        )
        storage.saveResumableSession(
            ResumableSession(GameId.TIME_BOMB, """{"phase":"BOOM"}""", 2L)
        )
        val loaded = storage.loadResumableSession()
        assertEquals(GameId.TIME_BOMB, loaded?.gameId)
        assertTrue(loaded!!.payload.contains("BOOM"))
    }

    @Test
    fun corruptDataIsIgnoredAndClearedNeverCrashes() {
        val corruptValues = listOf(
            "{not json",
            "",
            "42",
            """{"version":99,"gameId":"MAFIA_NARRATOR","payload":{}}""",
            """{"version":1,"gameId":"NO_SUCH_GAME","payload":{}}""",
            // A real game that is not resumable must not occupy the slot.
            """{"version":1,"gameId":"PANTOMIME","payload":{}}""",
            """{"version":1,"gameId":"MAFIA_NARRATOR","payload":"not-an-object"}""",
            """{"version":1,"gameId":"MAFIA_NARRATOR"}""",
        )
        for (raw in corruptValues) {
            prefs.edit().putString("resumable_session_json", raw).commit()
            assertNull("expected null for: $raw", storage.loadResumableSession())
            assertFalse("corrupt slot must be cleared: $raw", prefs.contains("resumable_session_json"))
        }
    }

    @Test
    fun wrongStoredTypeIsIgnoredAndCleared() {
        prefs.edit().putInt("resumable_session_json", 7).commit()
        assertNull(storage.loadResumableSession())
    }

    @Test
    fun encodeRejectsNonResumableGamesAndBadPayloads() {
        assertNull(
            ResumableSessionStore.encode(
                ResumableSession(GameId.SECRET_MISSION, """{"phase":"BOARD"}""", 1L)
            )
        )
        assertNull(
            ResumableSessionStore.encode(
                ResumableSession(GameId.MAFIA_NARRATOR, "not json", 1L)
            )
        )
        assertNull(
            ResumableSessionStore.encode(
                ResumableSession(
                    GameId.MAFIA_NARRATOR,
                    """{"blob":"${"x".repeat(ResumableSessionStore.MAX_PAYLOAD_CHARS)}"}""",
                    1L,
                )
            )
        )
        // Saving a rejected session leaves any existing slot untouched.
        storage.saveResumableSession(
            ResumableSession(GameId.PATOGH_COURT, """{"phase":"TRIAL"}""", 5L)
        )
        storage.saveResumableSession(
            ResumableSession(GameId.PANTOMIME, """{"phase":"X"}""", 6L)
        )
        assertEquals(GameId.PATOGH_COURT, storage.loadResumableSession()?.gameId)
    }

    @Test
    fun confirmedExitClearsOnlyThatGamesSlot() {
        assertTrue(
            ResumableSessionStore.shouldClearOnExit(GameId.MAFIA_NARRATOR, GameId.MAFIA_NARRATOR)
        )
        // Playing a non-resumable game in between must not lose the round.
        assertFalse(
            ResumableSessionStore.shouldClearOnExit(GameId.MAFIA_NARRATOR, GameId.PANTOMIME)
        )
        assertFalse(ResumableSessionStore.shouldClearOnExit(null, GameId.MAFIA_NARRATOR))
    }

    @Test
    fun priorityGamesAreResumable() {
        // ShahnamehPoemQuiz rides inside SHAHNAMEH_TONIGHT as its POEM_QUIZ mode.
        assertEquals(
            setOf(
                GameId.MAFIA_NARRATOR,
                GameId.SHAHNAMEH_TONIGHT,
                GameId.TELEPHONE_WHISPER,
                GameId.TIME_BOMB,
                GameId.PATOGH_COURT,
            ),
            ResumableSessionStore.resumableGames,
        )
    }
}
