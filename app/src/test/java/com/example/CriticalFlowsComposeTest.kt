package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.SoundEngine
import com.example.data.GameId
import com.example.data.Player
import com.example.data.SavedGroup
import com.example.ui.components.RulesGateScreen
import com.example.ui.screens.GamesListScreen
import com.example.ui.screens.HallOfFameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PatooghTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Critical-flow Compose UI tests running on the JVM via Robolectric
 * (the harness already ships ui-test-junit4 + ui-test-manifest).
 * A tall qualifier keeps LazyColumn items composed without scrolling games.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1200dp")
class CriticalFlowsComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun silentSound(): SoundEngine {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return SoundEngine(context).apply {
            soundEnabled = false
            vibrationEnabled = false
        }
    }

    private val samplePlayers = listOf(
        Player(id = "1", name = "مریم", avatar = "🍉", score = 12),
        Player(id = "2", name = "علی", avatar = "🫖", score = 7),
        Player(id = "3", name = "سارا", avatar = "🌹", score = 7),
        Player(id = "4", name = "رضا", avatar = "🧿", score = 3),
    )

    @Test
    fun `home renders and hall of fame entry opens`() {
        // The samovar steam is an infinite animation; freeze the test clock
        // so waitForIdle is not held hostage by it.
        composeRule.mainClock.autoAdvance = false
        var hallOpened = false
        composeRule.setContent {
            PatooghTheme {
                HomeScreen(
                    players = samplePlayers,
                    activeGroupName = "خانواده",
                    themeMode = AppThemeMode.GHAHVEKHANEH,
                    soundEnabled = false,
                    vibrationEnabled = false,
                    naqqalLine = "امشب چه شبیه!",
                    sound = silentSound(),
                    onToggleTheme = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onOpenPlayers = {},
                    onOpenCustomCards = {},
                    onOpenPenaltyWheel = {},
                    onOpenNightReport = {},
                    onOpenHallOfFame = { hallOpened = true },
                    onSelectGame = {},
                )
            }
        }
        composeRule.onNodeWithText("پاتوق ۲").assertIsDisplayed()
        composeRule.onNodeWithTag("home_open_games_list_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hall_of_fame_button")
            .performScrollTo()
            .performClick()
        assertTrue(hallOpened)
    }

    @Test
    fun `games list search opens the game rules screen`() {
        var selected by mutableStateOf<GameId?>(null)
        composeRule.setContent {
            PatooghTheme {
                val game = selected
                if (game == null) {
                    GamesListScreen(
                        playerCount = samplePlayers.size,
                        themeMode = AppThemeMode.GHAHVEKHANEH,
                        soundEnabled = false,
                        onBack = {},
                        onToggleTheme = {},
                        onToggleSound = {},
                        onQuickMatch = {},
                        onSelectGame = { selected = it },
                    )
                } else {
                    RulesGateScreen(
                        gameId = game,
                        playerCount = samplePlayers.size,
                        geminiStatus = GeminiStatus.Idle,
                        onGenerateFreshCard = null,
                        onStart = {},
                        onOpenPlayers = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("games_search_input").performTextInput("مافیا")
        composeRule.onNodeWithTag("game_tile_mafia_narrator")
            .performScrollTo()
            .performClick()
        assertEquals(GameId.MAFIA_NARRATOR, selected)
        composeRule.onNodeWithText(GameId.MAFIA_NARRATOR.title).assertIsDisplayed()
        composeRule.onNodeWithTag("start_game_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `players add flow reports the new player`() {
        var addedName: String? = null
        var addedAvatar: String? = null
        composeRule.setContent {
            PatooghTheme {
                PlayersScreen(
                    players = samplePlayers,
                    groups = listOf(
                        SavedGroup(id = "g1", name = "خانواده", players = samplePlayers),
                    ),
                    activeGroupId = "g1",
                    themeMode = AppThemeMode.GHAHVEKHANEH,
                    soundEnabled = false,
                    onBack = {},
                    onToggleTheme = {},
                    onToggleSound = {},
                    onSwitchGroup = {},
                    onCreateGroup = { _, _ -> },
                    onImportGroup = { _, _ -> true },
                    onRenameActiveGroup = {},
                    onDeleteGroup = {},
                    onAddPlayer = { name, avatar ->
                        addedName = name
                        addedAvatar = avatar
                    },
                    onRemovePlayer = {},
                    onChangeAvatar = { _, _ -> },
                    onAdjustScore = { _, _ -> },
                    onAddScores = {},
                    onResetScores = {},
                    onExportBackup = { "" },
                    onImportBackup = { false },
                )
            }
        }
        composeRule.onNodeWithTag("player_name_input")
            .performScrollTo()
            .performTextInput("نگار")
        composeRule.onNodeWithTag("add_player_button")
            .performScrollTo()
            .performClick()
        assertEquals("نگار", addedName)
        assertTrue(!addedAvatar.isNullOrBlank())
    }

    @Test
    fun `hall of fame empty state invites the first game`() {
        var gamesOpened = false
        composeRule.setContent {
            PatooghTheme {
                HallOfFameScreen(
                    players = samplePlayers.map { it.copy(score = 0) },
                    groupName = "خانواده",
                    matchHistory = emptyList(),
                    sound = silentSound(),
                    themeMode = AppThemeMode.GHAHVEKHANEH,
                    soundEnabled = false,
                    onBack = {},
                    onToggleTheme = {},
                    onToggleSound = {},
                    onOpenGamesList = { gamesOpened = true },
                )
            }
        }
        composeRule.onNodeWithTag("hall_of_fame_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_start_game_button").performClick()
        assertTrue(gamesOpened)
    }
}
