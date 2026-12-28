package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.GameId
import com.example.ui.components.EslimiBackground
import com.example.ui.components.FirstRunOnboardingDialog
import com.example.ui.components.PatooghTopBar
import com.example.ui.components.RulesGateScreen
import com.example.ui.games.EsmFamilGame
import com.example.ui.games.GolYaPoochGame
import com.example.ui.games.HafezFalGame
import com.example.ui.games.HaftSangGame
import com.example.ui.games.HaftSinCoopGame
import com.example.ui.games.MafiaNarratorGame
import com.example.ui.games.MosharehGame
import com.example.ui.games.NaqqaliGame
import com.example.ui.games.PantomimeGame
import com.example.ui.games.PatoghCourtGame
import com.example.ui.games.SecretMissionGame
import com.example.ui.games.ShahDozdVazirGame
import com.example.ui.games.ShahnamehTonightGame
import com.example.ui.games.TaarofBattleGame
import com.example.ui.games.TelephoneWhisperGame
import com.example.ui.games.TimeBombGame
import com.example.ui.games.TwentyQuestionsGame
import com.example.ui.games.UninvitedGuestGame
import com.example.ui.screens.CustomCardsScreen
import com.example.ui.screens.AboutGameDialog
import com.example.ui.screens.GamesListScreen
import com.example.ui.screens.HallOfFameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NightReportScreen
import com.example.ui.screens.PartyPlannerScreen
import com.example.ui.screens.PenaltyWheelScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.theme.PatooghTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )

        setContent {
            val vm: PatooghViewModel = viewModel()
            PatooghApp(vm)
        }
    }
}

@Composable
private fun PatooghApp(vm: PatooghViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showExitGameDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val requestExitGame: () -> Unit = { showExitGameDialog = true }

    // Keep screen awake ONLY while inside an active game to conserve battery on menus.
    val view = LocalView.current
    val isInGame = state.screen is AppScreen.Playing
    DisposableEffect(view, isInGame) {
        view.keepScreenOn = isInGame
        onDispose { view.keepScreenOn = false }
    }

    PatooghTheme(mode = state.settings.themeMode) {
        EslimiBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                AnimatedContent(
                    targetState = state.screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen_transition",
                ) { screen ->
                    when (screen) {
                        is AppScreen.Home -> {
                            val activeGroupName = state.groups.firstOrNull { it.id == state.activeGroupId }?.name ?: "جمع امشب"
                            val hostPlayer = state.players.getOrNull(state.hostIndex % state.players.size.coerceAtLeast(1))
                            HomeScreen(
                                players = state.players,
                                activeGroupName = activeGroupName,
                                customCardCount = state.customPack.totalCount,
                                hostPlayer = hostPlayer,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                vibrationEnabled = state.settings.vibrationEnabled,
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                starScoringEnabled = state.settings.starScoringEnabled,
                                goldenRoundEnabled = state.settings.goldenRoundEnabled,
                                tonightStake = state.settings.tonightStake,
                                naqqalLine = state.naqqalLine,
                                sound = vm.sound,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onOpenAbout = { showAboutDialog = true },
                                onToggleVibration = vm::toggleVibration,
                                onToggleAiFeatures = vm::toggleAiFeatures,
                                onToggleStarScoring = vm::toggleStarScoring,
                                onToggleGoldenRound = vm::toggleGoldenRound,
                                onSetTonightStake = vm::setTonightStake,
                                onAdvanceHost = vm::advanceHost,
                                onQuickMatch = vm::startQuickMatch,
                                onOpenGamesList = { vm.navigateTo(AppScreen.GamesList) },
                                onOpenPartyPlanner = { vm.navigateTo(AppScreen.PartyPlanner) },
                                onCycleHostPersona = vm::cycleHostPersona,
                                hostBannerTitle = "${state.hostPersona.emoji} ${state.hostPersona.label} می‌گه: (لمس برای تغییر لحن)",
                                hasActivePartyPlan = state.activePartyPlan != null,
                                onOpenPlayers = { vm.navigateTo(AppScreen.Players) },
                                onOpenCustomCards = { vm.navigateTo(AppScreen.CustomCards) },
                                onOpenPenaltyWheel = { vm.navigateTo(AppScreen.PenaltyWheel()) },
                                onOpenNightReport = { vm.navigateTo(AppScreen.NightReport) },
                                onOpenHallOfFame = { vm.navigateTo(AppScreen.HallOfFame) },
                                onSelectGame = { game -> vm.navigateTo(AppScreen.Rules(game)) },
                                resumableGameTitle = state.resumableSession?.gameId?.title,
                                resumableGameEmoji = state.resumableSession?.gameId?.emoji ?: "▶️",
                                onResumeSession = vm::resumeResumableSession,
                                onDiscardSession = { vm.clearResumableSession() },
                            )
                        }

                        is AppScreen.GamesList -> GamesListScreen(
                            playerCount = state.players.size,
                            themeMode = state.settings.themeMode,
                            soundEnabled = state.settings.soundEnabled,
                            onBack = vm::navigateBack,
                            onToggleTheme = vm::toggleTheme,
                            onToggleSound = vm::toggleSound,
                            onQuickMatch = vm::startQuickMatch,
                            onSelectGame = { game -> vm.navigateTo(AppScreen.Rules(game)) },
                        )

                        is AppScreen.PartyPlanner -> PartyPlannerScreen(
                            players = state.players,
                            activePlan = state.activePartyPlan,
                            currentStageIndex = state.partyStageIndex,
                            recentGameTitles = state.matchHistory.map { it.gameTitle },
                            forbiddenWords = state.forbiddenWords,
                            sound = vm.sound,
                            themeMode = state.settings.themeMode,
                            soundEnabled = state.settings.soundEnabled,
                            onBack = vm::navigateBack,
                            onToggleTheme = vm::toggleTheme,
                            onToggleSound = vm::toggleSound,
                            onSavePlan = vm::savePartyPlan,
                            onClearPlan = vm::clearPartyPlan,
                            onAdvanceStage = vm::advancePartyStage,
                            onPlayGame = { gameId -> vm.navigateTo(AppScreen.Rules(gameId)) },
                            onRotateForbiddenWords = vm::rotateForbiddenWords,
                            onOpenNightReport = { vm.navigateTo(AppScreen.NightReport) },
                        )

                        is AppScreen.Players -> PlayersScreen(
                            players = state.players,
                            groups = state.groups,
                            activeGroupId = state.activeGroupId,
                            themeMode = state.settings.themeMode,
                            soundEnabled = state.settings.soundEnabled,
                            onBack = vm::navigateBack,
                            onToggleTheme = vm::toggleTheme,
                            onToggleSound = vm::toggleSound,
                            onSwitchGroup = vm::switchGroup,
                            onCreateGroup = vm::createGroup,
                            onImportGroup = vm::importGroupFromInvite,
                            onRenameActiveGroup = vm::renameActiveGroup,
                            onDeleteGroup = vm::deleteGroup,
                            onAddPlayer = vm::addPlayer,
                            onRemovePlayer = vm::removePlayer,
                            onChangeAvatar = vm::updatePlayerAvatar,
                            onAdjustScore = vm::addScore,
                            onAddScores = vm::addScores,
                            onResetScores = vm::resetAllScores,
                            onExportBackup = vm::exportBackupJson,
                            onImportBackup = vm::importBackup,
                        )

                        is AppScreen.CustomCards -> CustomCardsScreen(
                            pack = state.customPack,
                            themeMode = state.settings.themeMode,
                            soundEnabled = state.settings.soundEnabled,
                            onBack = vm::navigateBack,
                            onToggleTheme = vm::toggleTheme,
                            onToggleSound = vm::toggleSound,
                            onAddShahnameh = vm::addCustomShahnamehPrompt,
                            onRemoveShahnameh = vm::removeCustomShahnamehPrompt,
                            onAddProverb = vm::addCustomProverb,
                            onRemoveProverb = vm::removeCustomProverb,
                            onAddHaftSang = vm::addCustomHaftSang,
                            onRemoveHaftSang = vm::removeCustomHaftSang,
                            onAddTaarof = vm::addCustomTaarof,
                            onRemoveTaarof = vm::removeCustomTaarof,
                            onAddLocation = vm::addCustomLocation,
                            onRemoveLocation = vm::removeCustomLocation,
                            onImportPack = vm::importCustomPack,
                        )

                        is AppScreen.NightReport -> {
                            val activeGroupName = state.groups.firstOrNull { it.id == state.activeGroupId }?.name ?: "جمع امشب"
                            NightReportScreen(
                                players = state.players,
                                groupName = activeGroupName,
                                matchHistory = state.matchHistory,
                                freshCardCount = state.freshCardCount + state.freshCrazyCount,
                                tonightStake = state.settings.tonightStake,
                                starScoringEnabled = state.settings.starScoringEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = vm::navigateBack,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onClearHistory = vm::clearMatchHistory,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                                onOpenHallOfFame = { vm.navigateTo(AppScreen.HallOfFame) },
                            )
                        }

                        is AppScreen.HallOfFame -> {
                            val activeGroupName = state.groups.firstOrNull { it.id == state.activeGroupId }?.name ?: "جمع امشب"
                            HallOfFameScreen(
                                players = state.players,
                                groupName = activeGroupName,
                                matchHistory = state.matchHistory,
                                starScoringEnabled = state.settings.starScoringEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = vm::navigateBack,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onOpenGamesList = { vm.navigateTo(AppScreen.GamesList) },
                            )
                        }

                        is AppScreen.PenaltyWheel -> PenaltyWheelScreen(
                            players = state.players,
                            suggestedLoserId = screen.suggestedLoserId,
                            penalties = vm.getAllPenalties(),
                            sound = vm.sound,
                            themeMode = state.settings.themeMode,
                            soundEnabled = state.settings.soundEnabled,
                            naqqalLine = state.naqqalLine,
                            onBack = vm::navigateBack,
                            onToggleTheme = vm::toggleTheme,
                            onToggleSound = vm::toggleSound,
                            onAwardBravePoint = { id -> vm.addScore(id, 3) },
                        )

                        is AppScreen.Rules -> {
                            BackHandler { vm.navigateBack() }
                            val supportsGemini = screen.gameId == GameId.TAAROF_BATTLE ||
                                screen.gameId == GameId.PANTOMIME ||
                                screen.gameId == GameId.UNINVITED_GUEST ||
                                screen.gameId == GameId.ESM_FAMIL ||
                                screen.gameId == GameId.HAFT_SANG ||
                                screen.gameId == GameId.TWENTY_QUESTIONS
                            Column(modifier = Modifier.fillMaxSize()) {
                                PatooghTopBar(
                                    title = screen.gameId.title,
                                    themeMode = state.settings.themeMode,
                                    soundEnabled = state.settings.soundEnabled,
                                    onBack = vm::navigateBack,
                                    onToggleTheme = vm::toggleTheme,
                                    onToggleSound = vm::toggleSound,
                                )
                                RulesGateScreen(
                                    gameId = screen.gameId,
                                    playerCount = state.players.size,
                                    geminiStatus = state.geminiStatus,
                                    onGenerateFreshCard = if (supportsGemini && state.settings.aiFeaturesEnabled) {
                                        {
                                            if (screen.gameId == GameId.ESM_FAMIL) vm.generateFreshCrazyCategories()
                                            else vm.generateFreshCardFor(screen.gameId)
                                        }
                                    } else null,
                                    onStart = { vm.navigateTo(AppScreen.Playing(screen.gameId)) },
                                    onOpenPlayers = { vm.navigateTo(AppScreen.Players) },
                                )
                            }
                        }

                        is AppScreen.Playing -> when (screen.gameId) {
                            GameId.SHAHNAMEH_TONIGHT -> ShahnamehTonightGame(
                                players = state.players,
                                extraPrompts = state.customPack.shahnamehPrompts,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                savedSessionPayload = state.resumableSession?.takeIf { it.gameId == GameId.SHAHNAMEH_TONIGHT }?.payload,
                                onSaveSession = { payload -> vm.saveResumableSession(GameId.SHAHNAMEH_TONIGHT, payload) },
                                onClearSession = { vm.clearResumableSession(GameId.SHAHNAMEH_TONIGHT) },
                            )

                            GameId.GOL_YA_POOCH -> GolYaPoochGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.SHAH_DOZD_VAZIR -> ShahDozdVazirGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.TWENTY_QUESTIONS -> TwentyQuestionsGame(
                                players = state.players,
                                drawTwentyQ = vm::getRandomTwentyQ,
                                drawChistan = vm::getRandomChistan,
                                geminiStatus = state.geminiStatus,
                                freshCardCount = state.freshCardCount,
                                onGenerateFreshCard = { vm.generateFreshCardFor(GameId.TWENTY_QUESTIONS) },
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScore = vm::awardSingleMatchWinner,
                                onRecordMatch = vm::recordMatch,
                            )

                            GameId.HAFT_SANG -> HaftSangGame(
                                players = state.players,
                                drawCard = vm::getRandomHaftSangCard,
                                drawTwist = vm::getRandomHaftSangTwist,
                                geminiStatus = state.geminiStatus,
                                freshCardCount = state.freshCardCount,
                                onGenerateFreshCard = { vm.generateFreshCardFor(GameId.HAFT_SANG) },
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.UNINVITED_GUEST -> UninvitedGuestGame(
                                players = state.players,
                                drawLocation = vm::getRandomLocation,
                                drawWordPair = vm::getRandomSimilarWordPair,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.TAAROF_BATTLE -> TaarofBattleGame(
                                players = state.players,
                                drawScenario = vm::getRandomTaarof,
                                geminiStatus = state.geminiStatus,
                                freshCardCount = state.freshCardCount,
                                onGenerateFreshCard = { vm.generateFreshCardFor(GameId.TAAROF_BATTLE) },
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScore = vm::awardSingleMatchWinner,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.MOSHAREH -> MosharehGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { vm.navigateTo(AppScreen.PenaltyWheel()) },
                            )

                            GameId.ESM_FAMIL -> EsmFamilGame(
                                players = state.players,
                                drawLetter = vm::getRandomLetter,
                                geminiStatus = state.geminiStatus,
                                freshCrazyCategories = state.freshCrazyCategories,
                                freshCrazyCount = state.freshCrazyCount,
                                onGenerateCrazyCategories = vm::generateFreshCrazyCategories,
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                            )

                            GameId.PANTOMIME -> PantomimeGame(
                                players = state.players,
                                drawProverb = vm::getRandomProverb,
                                geminiStatus = state.geminiStatus,
                                freshCardCount = state.freshCardCount,
                                onGenerateFreshCard = { vm.generateFreshCardFor(GameId.PANTOMIME) },
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                onOpenPenaltyWheel = { vm.navigateTo(AppScreen.PenaltyWheel()) },
                            )

                            GameId.NAQQALI -> NaqqaliGame(
                                players = state.players,
                                drawThreeWords = vm::getThreeNaqqaliWords,
                                drawOpening = vm::getNaqqaliOpening,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScore = vm::addScore,
                                onRecordMatch = vm::recordMatch,
                            )

                            GameId.SECRET_MISSION -> SecretMissionGame(
                                players = state.players,
                                savedSession = state.activeMissionSession,
                                onSaveSession = vm::saveMissionSession,
                                onClearSession = vm::clearMissionSession,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                            )

                            GameId.PATOGH_COURT -> PatoghCourtGame(
                                players = state.players,
                                drawCase = vm::getRandomCourtCase,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                savedSessionPayload = state.resumableSession?.takeIf { it.gameId == GameId.PATOGH_COURT }?.payload,
                                onSaveSession = { payload -> vm.saveResumableSession(GameId.PATOGH_COURT, payload) },
                                onClearSession = { vm.clearResumableSession(GameId.PATOGH_COURT) },
                                onOpenPenaltyWheel = { loserId -> vm.navigateTo(AppScreen.PenaltyWheel(loserId)) },
                            )

                            GameId.TIME_BOMB -> TimeBombGame(
                                players = state.players,
                                drawCategory = vm::getRandomTimeBombCategory,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScore = vm::awardSingleMatchWinner,
                                onRecordMatch = vm::recordMatch,
                                savedSessionPayload = state.resumableSession?.takeIf { it.gameId == GameId.TIME_BOMB }?.payload,
                                onSaveSession = { payload -> vm.saveResumableSession(GameId.TIME_BOMB, payload) },
                                onClearSession = { vm.clearResumableSession(GameId.TIME_BOMB) },
                            )

                            GameId.TELEPHONE_WHISPER -> TelephoneWhisperGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                savedSessionPayload = state.resumableSession?.takeIf { it.gameId == GameId.TELEPHONE_WHISPER }?.payload,
                                onSaveSession = { payload -> vm.saveResumableSession(GameId.TELEPHONE_WHISPER, payload) },
                                onClearSession = { vm.clearResumableSession(GameId.TELEPHONE_WHISPER) },
                            )

                            GameId.HAFT_SIN_COOP -> HaftSinCoopGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                            )

                            GameId.MAFIA_NARRATOR -> MafiaNarratorGame(
                                players = state.players,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScores = vm::awardMatchScores,
                                onRecordMatch = vm::recordMatch,
                                savedSessionPayload = state.resumableSession?.takeIf { it.gameId == GameId.MAFIA_NARRATOR }?.payload,
                                onSaveSession = { payload -> vm.saveResumableSession(GameId.MAFIA_NARRATOR, payload) },
                                onClearSession = { vm.clearResumableSession(GameId.MAFIA_NARRATOR) },
                            )

                            GameId.HAFEZ_FAL -> HafezFalGame(
                                players = state.players,
                                drawHafez = vm::getRandomHafez,
                                hafezAiStatus = state.hafezAiStatus,
                                onGenerateInterpretation = vm::generateHafezInterpretation,
                                onClearInterpretation = vm::clearHafezAiStatus,
                                aiFeaturesEnabled = state.settings.aiFeaturesEnabled,
                                sound = vm.sound,
                                themeMode = state.settings.themeMode,
                                soundEnabled = state.settings.soundEnabled,
                                onBack = requestExitGame,
                                onToggleTheme = vm::toggleTheme,
                                onToggleSound = vm::toggleSound,
                                onAddScore = vm::awardSingleMatchWinner,
                                onRecordMatch = vm::recordMatch,
                            )
                        }
                    }
                }

                if (showExitGameDialog && state.screen is AppScreen.Playing) {
                    val palette = com.example.ui.theme.PatooghColors.current
                    AlertDialog(
                        onDismissRequest = { showExitGameDialog = false },
                        containerColor = palette.surfaceElevated,
                        title = { Text("از بازی خارج می‌شوی؟", color = palette.primaryLight) },
                        text = {
                            val activePlaying = state.screen as? AppScreen.Playing
                            Text(
                                text = when {
                                    activePlaying?.gameId == GameId.SECRET_MISSION ->
                                        "خیالتان راحت! مأموریت‌های مخفی ذخیره می‌مانند و می‌توانید در پس‌زمینه‌ی بازی‌های دیگر ادامه بدهید و هر وقت خواستید برگردید."
                                    state.resumableSession?.gameId == activePlaying?.gameId ->
                                        "دور نیمه‌کاره و اطلاعات مخفی آن از روی گوشی پاک می‌شود و دیگر «ادامهٔ دور قبلی» برایش نمی‌آید. امتیازهای ثبت‌شده در جدول می‌مانند."
                                    else ->
                                        "وضعیت فعلی این دور بسته می‌شود. امتیازهایی که تا الان ثبت شده‌اند در جدول باقی می‌مانند."
                                },
                                color = palette.textPrimary,
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showExitGameDialog = false
                                    // Confirmed exit clears this game's saved round.
                                    (state.screen as? AppScreen.Playing)?.let { playing ->
                                        vm.clearResumableSessionOnExit(playing.gameId)
                                    }
                                    vm.navigateBack()
                                }
                            ) {
                                Text("بله، خروج", color = palette.dangerLight)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExitGameDialog = false }) {
                                Text("ادامه‌ی بازی", color = palette.secondaryLight)
                            }
                        },
                    )
                }

                if (state.showOnboarding) {
                    FirstRunOnboardingDialog(onFinish = vm::dismissOnboarding)
                }

                if (showAboutDialog) {
                    AboutGameDialog(onDismiss = { showAboutDialog = false })
                }
            }
        }
    }
}
