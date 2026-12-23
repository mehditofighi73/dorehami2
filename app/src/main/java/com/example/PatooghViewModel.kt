package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiCardResult
import com.example.core.CustomCardPack
import com.example.core.GeminiCardGenerator
import com.example.core.SoundEngine
import com.example.data.AVAILABLE_AVATARS
import com.example.data.AppSettings
import com.example.data.DeckManager
import com.example.data.EsmFamilBank
import com.example.data.GameId
import com.example.data.HafezBank
import com.example.data.HafezCouplet
import com.example.data.HaftSangBank
import com.example.data.HaftSangCard
import com.example.data.LocalStorage
import com.example.data.LocationItem
import com.example.data.LocationsBank
import com.example.data.MatchRecord
import com.example.data.NaqqalComments
import com.example.data.NaqqaliBank
import com.example.data.PenaltiesBank
import com.example.data.PenaltyItem
import com.example.data.Player
import com.example.data.ProverbsBank
import com.example.data.SavedGroup
import com.example.data.TaarofBank
import com.example.data.TaarofScenario
import com.example.data.TraditionalGamesBank
import com.example.data.TwentyQItem
import com.example.data.ChistanItem
import com.example.data.HostPersona
import com.example.data.NewGamesBank
import com.example.data.PartyNightPlan
import com.example.data.StarScoring
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppScreen {
    data object Home : AppScreen
    data object GamesList : AppScreen
    data object Players : AppScreen
    data object CustomCards : AppScreen
    data object PartyPlanner : AppScreen
    data object NightReport : AppScreen
    data class PenaltyWheel(val suggestedLoserId: String? = null) : AppScreen
    data class Rules(val gameId: GameId) : AppScreen
    data class Playing(val gameId: GameId) : AppScreen
}

sealed interface GeminiStatus {
    data object Idle : GeminiStatus
    data object Loading : GeminiStatus
    data class Success(val message: String) : GeminiStatus
    data class Error(val message: String) : GeminiStatus
}

data class PatooghUiState(
    val screen: AppScreen = AppScreen.Home,
    val players: List<Player> = emptyList(),
    val groups: List<SavedGroup> = emptyList(),
    val activeGroupId: String = "",
    val settings: AppSettings = AppSettings(),
    val naqqalLine: String = NaqqalComments.pickHomeGreeting(),
    val geminiStatus: GeminiStatus = GeminiStatus.Idle,
    val freshCardCount: Int = 0,
    val hafezAiStatus: GeminiStatus = GeminiStatus.Idle,
    val freshCrazyCategories: List<String>? = null,
    val freshCrazyCount: Int = 0,
    val matchHistory: List<MatchRecord> = emptyList(),
    val customPack: CustomCardPack = CustomCardPack(),
    val showOnboarding: Boolean = false,
    val hostIndex: Int = 0,
    val hostPersona: HostPersona = HostPersona.MIRZA,
    val activePartyPlan: PartyNightPlan? = null,
    val partyStageIndex: Int = 0,
    val forbiddenWords: List<String> = NewGamesBank.forbiddenWordSets.first(),
    val activeMissionSession: com.example.data.ActiveMissionSession? = null,
)

private const val MAX_SAVED_GROUPS = 20

class PatooghViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = LocalStorage(application)
    val sound = SoundEngine(application)
    private val gemini = GeminiCardGenerator()

    private val customShahnameh = storage.loadCustomShahnamehPrompts().toMutableList()
    private val customTaarof = storage.loadCustomTaarof().toMutableList()
    private val customProverbs = storage.loadCustomProverbs().toMutableList()
    private val customLocations = storage.loadCustomLocations().toMutableList()
    private val customHaftSang = storage.loadCustomHaftSang().toMutableList()
    private val customTwentyQ = storage.loadCustomTwentyQ().toMutableList()
    private val savedCrazyCats = storage.loadCustomCrazyCategories()

    private val initialGroups: List<SavedGroup> = storage.loadSavedGroups()
    private val initialActiveGroup: SavedGroup = run {
        val savedId = storage.loadActiveGroupId()
        initialGroups.firstOrNull { it.id == savedId } ?: initialGroups.first()
    }

    // Session-scoped no-repeat decks (seeded with persisted custom cards)
    val locationsDeck = DeckManager(LocationsBank.items + customLocations)
    val taarofDeck = DeckManager(TaarofBank.items + customTaarof)
    val proverbsDeck = DeckManager(ProverbsBank.items + customProverbs)
    val naqqaliWordsDeck = DeckManager(NaqqaliBank.words)
    val naqqaliOpeningsDeck = DeckManager(NaqqaliBank.openingLines)
    val hafezDeck = DeckManager(HafezBank.items)
    val penaltiesDeck = DeckManager(PenaltiesBank.items)
    val lettersDeck = DeckManager(EsmFamilBank.letters)
    val haftSangDeck = DeckManager(HaftSangBank.items + customHaftSang)
    val haftSangTwistsDeck = DeckManager(HaftSangBank.twists)
    val twentyQDeck = DeckManager(TraditionalGamesBank.twentyQItems + customTwentyQ)
    val chistanDeck = DeckManager(TraditionalGamesBank.chistanItems)
    val courtCasesDeck = DeckManager(NewGamesBank.courtCases)
    val timeBombCategoriesDeck = DeckManager(NewGamesBank.timeBombCategories)
    val similarWordPairsDeck = DeckManager(NewGamesBank.similarWordPairs)

    private fun buildCustomPack() = CustomCardPack(
        shahnamehPrompts = customShahnameh.toList(),
        proverbs = customProverbs.toList(),
        haftSangCards = customHaftSang.toList(),
        taarofCards = customTaarof.toList(),
        locations = customLocations.toList(),
    )

    private fun countAllCustomCards() =
        customShahnameh.size + customTaarof.size + customProverbs.size +
            customLocations.size + customHaftSang.size + customTwentyQ.size

    private val _uiState = MutableStateFlow(
        PatooghUiState(
            players = initialActiveGroup.players,
            groups = initialGroups,
            activeGroupId = initialActiveGroup.id,
            settings = storage.loadSettings(),
            matchHistory = initialActiveGroup.matchHistory,
            freshCrazyCategories = savedCrazyCats.takeIf { it.size >= 3 },
            freshCardCount = countAllCustomCards(),
            customPack = buildCustomPack(),
            showOnboarding = !storage.hasSeenOnboarding(),
            hostIndex = storage.loadHostIndex(),
            activeMissionSession = storage.loadActiveMissionSession(),
        )
    )
    val uiState: StateFlow<PatooghUiState> = _uiState.asStateFlow()

    init {
        val s = _uiState.value.settings
        sound.soundEnabled = s.soundEnabled
        sound.vibrationEnabled = s.vibrationEnabled
    }

    private var lastRulesOrigin: AppScreen = AppScreen.Home

    fun navigateTo(screen: AppScreen) {
        sound.playTombak()
        val state = _uiState.value
        if (screen is AppScreen.Rules && state.screen !is AppScreen.Playing && state.screen !is AppScreen.Rules) {
            lastRulesOrigin = state.screen
        }
        val line = when (screen) {
            is AppScreen.Home -> NaqqalComments.pickSmartComment(state.players, state.matchHistory.size, state.hostPersona)
            is AppScreen.PenaltyWheel -> NaqqalComments.pickPenaltyLine()
            is AppScreen.Playing -> NaqqalComments.pickRoundStart()
            is AppScreen.PartyPlanner -> "بگو چه جمعی و چقدر وقت دارید تا برنامه‌ی امشب رو بچینم!"
            else -> state.naqqalLine
        }
        _uiState.update {
            it.copy(
                screen = screen,
                naqqalLine = line,
                geminiStatus = GeminiStatus.Idle,
                hafezAiStatus = GeminiStatus.Idle,
            )
        }
    }

    fun cycleHostPersona() {
        sound.playTick()
        _uiState.update { state ->
            val all = HostPersona.entries
            val next = all[(all.indexOf(state.hostPersona) + 1) % all.size]
            val line = NaqqalComments.pickSmartComment(state.players, state.matchHistory.size, next)
            state.copy(hostPersona = next, naqqalLine = line)
        }
    }

    fun savePartyPlan(plan: PartyNightPlan) {
        _uiState.update {
            it.copy(
                activePartyPlan = plan,
                partyStageIndex = 0,
                naqqalLine = "برنامه‌ی امشب آماده‌ست! از مرحله‌ی اول شروع کنید ✨",
            )
        }
    }

    fun clearPartyPlan() {
        _uiState.update { it.copy(activePartyPlan = null, partyStageIndex = 0) }
    }

    fun advancePartyStage() {
        _uiState.update { state ->
            val max = state.activePartyPlan?.stages?.size ?: 0
            val next = (state.partyStageIndex + 1).coerceAtMost(max)
            state.copy(partyStageIndex = next)
        }
    }

    fun rotateForbiddenWords() {
        _uiState.update { state ->
            val nextSet = NewGamesBank.forbiddenWordSets.filter { it != state.forbiddenWords }.randomOrNull()
                ?: NewGamesBank.forbiddenWordSets.first()
            state.copy(forbiddenWords = nextSet)
        }
    }

    fun saveMissionSession(session: com.example.data.ActiveMissionSession) {
        storage.saveActiveMissionSession(session)
        _uiState.update { it.copy(activeMissionSession = session) }
    }

    fun clearMissionSession() {
        storage.clearActiveMissionSession()
        _uiState.update { it.copy(activeMissionSession = null) }
    }

    fun navigateBack() {
        val current = _uiState.value.screen
        when (current) {
            is AppScreen.Home -> Unit
            is AppScreen.Playing -> navigateTo(AppScreen.Rules(current.gameId))
            is AppScreen.Rules -> navigateTo(lastRulesOrigin)
            else -> navigateTo(AppScreen.Home)
        }
    }

    fun setNaqqalLine(line: String) {
        _uiState.update { it.copy(naqqalLine = line) }
    }

    fun dismissOnboarding() {
        storage.markOnboardingSeen()
        sound.playWin()
        _uiState.update { it.copy(showOnboarding = false) }
    }

    fun advanceHost() {
        sound.playTick()
        _uiState.update { state ->
            val size = state.players.size.coerceAtLeast(1)
            val next = (state.hostIndex + 1) % size
            storage.saveHostIndex(next)
            val host = state.players.getOrNull(next)
            val line = if (host != null) {
                "نوبت میزبانی افتاد به ${host.avatar} ${host.name}! چای رو آماده کنید!"
            } else {
                state.naqqalLine
            }
            state.copy(hostIndex = next, naqqalLine = line)
        }
    }

    fun startQuickMatch() {
        val count = _uiState.value.players.size
        val candidates = GameId.entries.filter {
            !it.isAppendix && count >= it.minPlayers && count <= it.recommendedMax
        }.ifEmpty {
            GameId.entries.filter { !it.isAppendix && count >= it.minPlayers }
        }.ifEmpty { listOf(GameId.PANTOMIME) }
        val picked = candidates.random()
        navigateTo(AppScreen.Rules(picked))
    }

    fun toggleTheme() {
        sound.playTick()
        _uiState.update { state ->
            val modes = AppThemeMode.entries
            val next = modes[(modes.indexOf(state.settings.themeMode) + 1) % modes.size]
            val newSettings = state.settings.copy(themeMode = next)
            storage.saveSettings(newSettings)
            val line = when (next) {
                AppThemeMode.YALDA -> "هندوانه قاچ شد و انارها دونه! یلداتون مبارک!"
                AppThemeMode.NOWRUZ -> "بوی سبزه و سنبل میاد! نوروزتون پیروز!"
                AppThemeMode.SADEH -> "آتش سده روشن شد؛ شب‌نشینی گرم‌تر شد!"
                AppThemeMode.BLACKOUT -> "حالت شب خاموشی فعال شد؛ باتری‌نگهدار و مخصوص قطع برق 🕯️"
                AppThemeMode.GHAHVEKHANEH -> "برگشتیم به قهوه‌خانه‌ی شبانه؛ استکان چای‌ها رو بچینید!"
            }
            state.copy(settings = newSettings, naqqalLine = line)
        }
    }

    fun toggleSound() {
        _uiState.update { state ->
            val enabled = !state.settings.soundEnabled
            sound.soundEnabled = enabled
            val newSettings = state.settings.copy(soundEnabled = enabled)
            storage.saveSettings(newSettings)
            if (enabled) sound.playTick()
            state.copy(settings = newSettings)
        }
    }

    fun toggleVibration() {
        _uiState.update { state ->
            val enabled = !state.settings.vibrationEnabled
            sound.vibrationEnabled = enabled
            val newSettings = state.settings.copy(vibrationEnabled = enabled)
            storage.saveSettings(newSettings)
            if (enabled) sound.vibrateLight()
            state.copy(settings = newSettings)
        }
    }

    fun toggleAiFeatures() {
        sound.playTick()
        _uiState.update { state ->
            val enabled = !state.settings.aiFeaturesEnabled
            val newSettings = state.settings.copy(aiFeaturesEnabled = enabled)
            storage.saveSettings(newSettings)
            val line = if (enabled) {
                "دکمه‌های اختیاری هوش مصنوعی (نیازمند اینترنت بدون محدودیت منطقه‌ای) نمایش داده شدند."
            } else {
                "حالت تمام‌آفلاین فعال شد؛ دکمه‌های هوش مصنوعی پنهان شدند."
            }
            state.copy(settings = newSettings, naqqalLine = line)
        }
    }

    fun toggleStarScoring() {
        sound.playTick()
        _uiState.update { state ->
            val enabled = !state.settings.starScoringEnabled
            val newSettings = state.settings.copy(starScoringEnabled = enabled)
            storage.saveSettings(newSettings)
            val line = if (enabled) {
                "امتیازدهی ستاره‌ای عادلانه فعال شد! (اول ۳⭐، دوم ۲⭐، بقیه ۱⭐)"
            } else {
                "امتیازدهی عددی خام فعال شد."
            }
            state.copy(settings = newSettings, naqqalLine = line)
        }
    }

    fun toggleGoldenRound() {
        sound.playWin()
        _uiState.update { state ->
            val enabled = !state.settings.goldenRoundEnabled
            val newSettings = state.settings.copy(goldenRoundEnabled = enabled)
            storage.saveSettings(newSettings)
            val line = if (enabled) {
                "✨ دور طلایی فعال شد! بازی بعدی ۲ برابر امتیاز/ستاره می‌دهد."
            } else {
                "دور طلایی خاموش شد و امتیازدهی به حالت عادی برگشت."
            }
            state.copy(settings = newSettings, naqqalLine = line)
        }
    }

    fun setTonightStake(stake: String) {
        sound.playTick()
        val cleaned = stake.trim().take(60)
        _uiState.update { state ->
            val newSettings = state.settings.copy(tonightStake = cleaned)
            storage.saveSettings(newSettings)
            val line = if (cleaned.isNotEmpty()) {
                "شرط امشب ثبت شد: «$cleaned»!"
            } else {
                "شرط امشب برداشته شد؛ امشب فقط برای خنده بازی می‌کنیم!"
            }
            state.copy(settings = newSettings, naqqalLine = line)
        }
    }

    private fun persistActiveGroupPlayers(state: PatooghUiState, updatedPlayers: List<Player>): List<SavedGroup> {
        storage.savePlayers(updatedPlayers)
        val updatedGroups = state.groups.map { g ->
            if (g.id == state.activeGroupId) g.copy(players = updatedPlayers) else g
        }
        storage.saveSavedGroups(updatedGroups)
        return updatedGroups
    }

    private fun persistActiveGroupHistory(state: PatooghUiState, updatedHistory: List<MatchRecord>): List<SavedGroup> {
        storage.saveMatchHistory(updatedHistory)
        val updatedGroups = state.groups.map { g ->
            if (g.id == state.activeGroupId) g.copy(matchHistory = updatedHistory) else g
        }
        storage.saveSavedGroups(updatedGroups)
        return updatedGroups
    }

    fun switchGroup(groupId: String) {
        sound.playTombak()
        _uiState.update { state ->
            val target = state.groups.firstOrNull { it.id == groupId } ?: return@update state
            storage.saveActiveGroupId(target.id)
            storage.savePlayers(target.players)
            storage.saveMatchHistory(target.matchHistory)
            state.copy(
                activeGroupId = target.id,
                players = target.players,
                matchHistory = target.matchHistory,
                naqqalLine = "وارد جمع «${target.name}» شدید!",
            )
        }
    }

    fun createGroup(name: String, copyCurrentNames: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            if (state.groups.size >= MAX_SAVED_GROUPS) {
                return@update state.copy(naqqalLine = "حداکثر ۲۰ جمع قابل ذخیره است؛ برای ساخت جمع تازه یکی را حذف کنید.")
            }
            sound.playWin()
            val newPlayers = if (copyCurrentNames && state.players.isNotEmpty()) {
                state.players.map { it.copy(id = UUID.randomUUID().toString(), score = 0) }
            } else {
                listOf(
                    Player(id = UUID.randomUUID().toString(), name = "سارا", avatar = "🌹", score = 0),
                    Player(id = UUID.randomUUID().toString(), name = "امیر", avatar = "🫖", score = 0),
                    Player(id = UUID.randomUUID().toString(), name = "نیما", avatar = "🍉", score = 0),
                    Player(id = UUID.randomUUID().toString(), name = "مینا", avatar = "🧿", score = 0),
                )
            }
            val newGroup = SavedGroup(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                players = newPlayers,
                matchHistory = emptyList(),
            )
            val updatedGroups = (state.groups + newGroup).take(MAX_SAVED_GROUPS)
            storage.saveSavedGroups(updatedGroups)
            storage.saveActiveGroupId(newGroup.id)
            storage.savePlayers(newPlayers)
            storage.saveMatchHistory(emptyList())
            state.copy(
                groups = updatedGroups,
                activeGroupId = newGroup.id,
                players = newPlayers,
                matchHistory = emptyList(),
                naqqalLine = "جمع تازه «$trimmed» ساخته شد!",
            )
        }
    }

    fun importGroupFromInvite(name: String, players: List<Player>): Boolean {
        val trimmed = name.trim().take(22)
        if (trimmed.isEmpty() || players.size < 2) return false
        var imported = false
        _uiState.update { state ->
            if (state.groups.size >= MAX_SAVED_GROUPS) {
                return@update state.copy(naqqalLine = "حداکثر ۲۰ جمع قابل ذخیره است؛ برای وارد کردن جمع تازه یکی را حذف کنید.")
            }
            val normalizedPlayers = players.take(12).mapNotNull { p ->
                val safeName = p.name.trim().take(18)
                if (safeName.isEmpty()) return@mapNotNull null
                p.copy(
                    id = UUID.randomUUID().toString(),
                    name = safeName,
                    avatar = p.avatar.takeIf { it in AVAILABLE_AVATARS } ?: AVAILABLE_AVATARS.first(),
                    score = p.score.coerceIn(0, 99_999),
                )
            }
            if (normalizedPlayers.size < 2) return@update state
            val newGroup = SavedGroup(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                players = normalizedPlayers,
                matchHistory = emptyList(),
            )
            val updatedGroups = (state.groups + newGroup).take(MAX_SAVED_GROUPS)
            storage.saveSavedGroups(updatedGroups)
            storage.saveActiveGroupId(newGroup.id)
            storage.savePlayers(normalizedPlayers)
            storage.saveMatchHistory(emptyList())
            sound.playWin()
            imported = true
            state.copy(
                groups = updatedGroups,
                activeGroupId = newGroup.id,
                players = normalizedPlayers,
                matchHistory = emptyList(),
                naqqalLine = "جمع «$trimmed» از کد دعوت وارد شد!",
            )
        }
        return imported
    }

    fun renameActiveGroup(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        sound.playTick()
        _uiState.update { state ->
            val updatedGroups = state.groups.map { g ->
                if (g.id == state.activeGroupId) g.copy(name = trimmed) else g
            }
            storage.saveSavedGroups(updatedGroups)
            state.copy(groups = updatedGroups)
        }
    }

    fun deleteGroup(groupId: String) {
        sound.playTick()
        _uiState.update { state ->
            if (state.groups.size <= 1) return@update state
            val updatedGroups = state.groups.filterNot { it.id == groupId }
            val nextActive = if (state.activeGroupId == groupId) {
                updatedGroups.first()
            } else {
                updatedGroups.firstOrNull { it.id == state.activeGroupId } ?: updatedGroups.first()
            }
            storage.saveSavedGroups(updatedGroups)
            storage.saveActiveGroupId(nextActive.id)
            storage.savePlayers(nextActive.players)
            storage.saveMatchHistory(nextActive.matchHistory)
            state.copy(
                groups = updatedGroups,
                activeGroupId = nextActive.id,
                players = nextActive.players,
                matchHistory = nextActive.matchHistory,
            )
        }
    }

    fun addPlayer(name: String, avatar: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            if (state.players.size >= 12) return@update state
            val updated = state.players + Player(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                avatar = avatar.ifBlank { AVAILABLE_AVATARS[state.players.size % AVAILABLE_AVATARS.size] },
                score = 0,
            )
            val groups = persistActiveGroupPlayers(state, updated)
            sound.playTombak()
            state.copy(players = updated, groups = groups)
        }
    }

    fun removePlayer(playerId: String) {
        _uiState.update { state ->
            if (state.players.size <= 2) return@update state
            val updated = state.players.filterNot { it.id == playerId }
            val groups = persistActiveGroupPlayers(state, updated)
            sound.playTick()
            state.copy(players = updated, groups = groups)
        }
    }

    fun updatePlayerAvatar(playerId: String, avatar: String) {
        _uiState.update { state ->
            val updated = state.players.map {
                if (it.id == playerId) it.copy(avatar = avatar) else it
            }
            val groups = persistActiveGroupPlayers(state, updated)
            sound.playTick()
            state.copy(players = updated, groups = groups)
        }
    }

    fun addScore(playerId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.players.map {
                if (it.id == playerId) it.copy(score = (it.score + delta).coerceAtLeast(0)) else it
            }
            val groups = persistActiveGroupPlayers(state, updated)
            state.copy(players = updated, groups = groups)
        }
    }

    fun addScores(deltas: Map<String, Int>) {
        if (deltas.isEmpty()) return
        _uiState.update { state ->
            val updated = state.players.map { p ->
                val d = deltas[p.id] ?: 0
                if (d == 0) p else p.copy(score = (p.score + d).coerceAtLeast(0))
            }
            val groups = persistActiveGroupPlayers(state, updated)
            state.copy(players = updated, groups = groups)
        }
    }

    fun awardMatchScores(deltas: Map<String, Int>) {
        if (deltas.isEmpty()) return
        val settings = _uiState.value.settings
        val baseApplied = if (settings.starScoringEnabled) {
            StarScoring.toStars(deltas)
        } else {
            deltas
        }
        val goldenActive = settings.goldenRoundEnabled
        val finalApplied = StarScoring.applyGoldenRound(baseApplied, goldenActive)
        addScores(finalApplied)
        if (goldenActive && finalApplied.values.any { it > 0 }) {
            _uiState.update { state ->
                val resetSettings = state.settings.copy(goldenRoundEnabled = false)
                storage.saveSettings(resetSettings)
                state.copy(
                    settings = resetSettings,
                    naqqalLine = "✨ امتیاز دور طلایی (×۲) ثبت شد! بازی بعدی دوباره عادی است.",
                )
            }
        }
    }

    fun awardSingleMatchWinner(playerId: String, rawDelta: Int) {
        // Positive single-winner awards must pass through the shared scoring pipeline so
        // the one-shot Golden Round multiplier also works when star scoring is disabled.
        if (rawDelta > 0) {
            awardMatchScores(mapOf(playerId to rawDelta))
        } else {
            addScore(playerId, rawDelta)
        }
    }

    fun resetAllScores() {
        sound.playTick()
        _uiState.update { state ->
            val updated = state.players.map { it.copy(score = 0) }
            val groups = persistActiveGroupPlayers(state, updated)
            state.copy(players = updated, groups = groups, naqqalLine = "صفحه امتیازها پاک شد! رقابت از صفر شروع شد!")
        }
    }

    fun clearGeminiStatus() {
        _uiState.update { it.copy(geminiStatus = GeminiStatus.Idle) }
    }

    fun generateFreshCardFor(gameId: GameId) {
        if (_uiState.value.geminiStatus is GeminiStatus.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(geminiStatus = GeminiStatus.Loading) }
            when (gameId) {
                GameId.TAAROF_BATTLE -> {
                    when (val res = gemini.generateTaarofScenario()) {
                        is AiCardResult.Success -> {
                            val card = TaarofScenario(res.data.title, res.data.scenario, res.data.opener)
                            taarofDeck.addFreshCard(card, toFront = true)
                            customTaarof.add(card)
                            storage.saveCustomTaarof(customTaarof)
                            sound.playWin()
                            _uiState.update {
                                it.copy(
                                    geminiStatus = GeminiStatus.Success("کارت تازه «${res.data.title}» ذخیره و به ابتدای دسته اضافه شد!"),
                                    freshCardCount = countAllCustomCards(),
                                    customPack = buildCustomPack(),
                                )
                            }
                        }
                        is AiCardResult.Error -> {
                            _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                        }
                    }
                }
                GameId.PANTOMIME -> {
                    when (val res = gemini.generateProverb(proverbsDeck.allItems())) {
                        is AiCardResult.Success -> {
                            proverbsDeck.addFreshCard(res.data, toFront = true)
                            customProverbs.add(res.data)
                            storage.saveCustomProverbs(customProverbs)
                            sound.playWin()
                            _uiState.update {
                                it.copy(
                                    geminiStatus = GeminiStatus.Success("ضرب‌المثل تازه «${res.data}» ذخیره و اضافه شد!"),
                                    freshCardCount = countAllCustomCards(),
                                    customPack = buildCustomPack(),
                                )
                            }
                        }
                        is AiCardResult.Error -> {
                            _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                        }
                    }
                }
                GameId.UNINVITED_GUEST -> {
                    when (val res = gemini.generateLocation()) {
                        is AiCardResult.Success -> {
                            val card = LocationItem(res.data.name, res.data.hints)
                            locationsDeck.addFreshCard(card, toFront = true)
                            customLocations.add(card)
                            storage.saveCustomLocations(customLocations)
                            sound.playWin()
                            _uiState.update {
                                it.copy(
                                    geminiStatus = GeminiStatus.Success("مکان تازه «${res.data.name}» ذخیره و اضافه شد!"),
                                    freshCardCount = countAllCustomCards(),
                                    customPack = buildCustomPack(),
                                )
                            }
                        }
                        is AiCardResult.Error -> {
                            _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                        }
                    }
                }
                GameId.HAFT_SANG -> {
                    when (val res = gemini.generateHaftSangCard()) {
                        is AiCardResult.Success -> {
                            val card = HaftSangCard(
                                phrase = res.data.phrase,
                                category = res.data.category,
                                difficulty = res.data.difficulty.coerceIn(1, 3),
                                tabooWords = res.data.tabooWords,
                            )
                            haftSangDeck.addFreshCard(card, toFront = true)
                            customHaftSang.add(card)
                            storage.saveCustomHaftSang(customHaftSang)
                            sound.playWin()
                            _uiState.update {
                                it.copy(
                                    geminiStatus = GeminiStatus.Success("کارت هفت‌سنگ تازه «${res.data.phrase}» ذخیره و اضافه شد!"),
                                    freshCardCount = countAllCustomCards(),
                                    customPack = buildCustomPack(),
                                )
                            }
                        }
                        is AiCardResult.Error -> {
                            _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                        }
                    }
                }
                GameId.TWENTY_QUESTIONS -> {
                    when (val res = gemini.generateTwentyQItem()) {
                        is AiCardResult.Success -> {
                            val card = TwentyQItem(
                                answer = res.data.answer,
                                category = res.data.category,
                                hints = res.data.hints,
                            )
                            twentyQDeck.addFreshCard(card, toFront = true)
                            customTwentyQ.add(card)
                            storage.saveCustomTwentyQ(customTwentyQ)
                            sound.playWin()
                            _uiState.update {
                                it.copy(
                                    geminiStatus = GeminiStatus.Success("کارت بیست‌سؤالی تازه ذخیره شد! (مخفی نگهش داشتیم تا لو نره 😉)"),
                                    freshCardCount = countAllCustomCards(),
                                )
                            }
                        }
                        is AiCardResult.Error -> {
                            _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                        }
                    }
                }
                else -> {
                    _uiState.update { it.copy(geminiStatus = GeminiStatus.Idle) }
                }
            }
        }
    }

    fun clearHafezAiStatus() {
        _uiState.update { it.copy(hafezAiStatus = GeminiStatus.Idle) }
    }

    fun generateHafezInterpretation(couplet: HafezCouplet) {
        if (_uiState.value.hafezAiStatus is GeminiStatus.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(hafezAiStatus = GeminiStatus.Loading) }
            when (val res = gemini.generateHafezInterpretation(couplet.firstLine, couplet.secondLine)) {
                is AiCardResult.Success -> {
                    sound.playWin()
                    _uiState.update { it.copy(hafezAiStatus = GeminiStatus.Success(res.data)) }
                }
                is AiCardResult.Error -> {
                    _uiState.update { it.copy(hafezAiStatus = GeminiStatus.Error(res.messageFa)) }
                }
            }
        }
    }

    fun generateFreshCrazyCategories() {
        if (_uiState.value.geminiStatus is GeminiStatus.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(geminiStatus = GeminiStatus.Loading) }
            when (val res = gemini.generateCrazyCategories()) {
                is AiCardResult.Success -> {
                    storage.saveCustomCrazyCategories(res.data)
                    sound.playWin()
                    _uiState.update {
                        it.copy(
                            geminiStatus = GeminiStatus.Success("۳ دسته‌ی دیوانه‌ی تازه ذخیره شد!"),
                            freshCrazyCategories = res.data,
                            freshCrazyCount = it.freshCrazyCount + 1,
                        )
                    }
                }
                is AiCardResult.Error -> {
                    _uiState.update { it.copy(geminiStatus = GeminiStatus.Error(res.messageFa)) }
                }
            }
        }
    }

    private fun refreshCustomCardsState() {
        _uiState.update {
            it.copy(
                freshCardCount = countAllCustomCards(),
                customPack = buildCustomPack(),
            )
        }
    }

    fun addCustomShahnamehPrompt(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || customShahnameh.contains(cleaned)) return
        customShahnameh.add(cleaned)
        storage.saveCustomShahnamehPrompts(customShahnameh)
        sound.playWin()
        refreshCustomCardsState()
    }

    fun removeCustomShahnamehPrompt(text: String) {
        if (customShahnameh.remove(text)) {
            storage.saveCustomShahnamehPrompts(customShahnameh)
            sound.playTick()
            refreshCustomCardsState()
        }
    }

    fun addCustomProverb(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || customProverbs.contains(cleaned)) return
        customProverbs.add(cleaned)
        proverbsDeck.addFreshCard(cleaned, toFront = true)
        storage.saveCustomProverbs(customProverbs)
        sound.playWin()
        refreshCustomCardsState()
    }

    fun removeCustomProverb(text: String) {
        if (customProverbs.remove(text)) {
            proverbsDeck.removeCard(text)
            storage.saveCustomProverbs(customProverbs)
            sound.playTick()
            refreshCustomCardsState()
        }
    }

    fun addCustomHaftSang(card: HaftSangCard) {
        val phrase = card.phrase.trim()
        if (phrase.isEmpty() || customHaftSang.any { it.phrase == phrase }) return
        val normalized = card.copy(
            phrase = phrase,
            category = card.category.trim().ifEmpty { "موقعیت" },
            difficulty = card.difficulty.coerceIn(1, 3),
            tabooWords = card.tabooWords.map { it.trim() }.filter { it.isNotEmpty() }.take(3),
        )
        customHaftSang.add(normalized)
        haftSangDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomHaftSang(customHaftSang)
        sound.playWin()
        refreshCustomCardsState()
    }

    fun removeCustomHaftSang(card: HaftSangCard) {
        if (customHaftSang.remove(card)) {
            haftSangDeck.removeCard(card)
            storage.saveCustomHaftSang(customHaftSang)
            sound.playTick()
            refreshCustomCardsState()
        }
    }

    fun addCustomTaarof(card: TaarofScenario) {
        val title = card.title.trim()
        val scenario = card.scenario.trim()
        if (title.isEmpty() || scenario.isEmpty() || customTaarof.any { it.title == title }) return
        val normalized = TaarofScenario(title, scenario, card.opener.trim())
        customTaarof.add(normalized)
        taarofDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomTaarof(customTaarof)
        sound.playWin()
        refreshCustomCardsState()
    }

    fun removeCustomTaarof(card: TaarofScenario) {
        if (customTaarof.remove(card)) {
            taarofDeck.removeCard(card)
            storage.saveCustomTaarof(customTaarof)
            sound.playTick()
            refreshCustomCardsState()
        }
    }

    fun addCustomLocation(card: LocationItem) {
        val name = card.name.trim()
        if (name.isEmpty() || customLocations.any { it.name == name }) return
        val normalized = LocationItem(name, card.hints.map { it.trim() }.filter { it.isNotEmpty() }.take(3))
        customLocations.add(normalized)
        locationsDeck.addFreshCard(normalized, toFront = true)
        storage.saveCustomLocations(customLocations)
        sound.playWin()
        refreshCustomCardsState()
    }

    fun removeCustomLocation(card: LocationItem) {
        if (customLocations.remove(card)) {
            locationsDeck.removeCard(card)
            storage.saveCustomLocations(customLocations)
            sound.playTick()
            refreshCustomCardsState()
        }
    }

    fun importCustomPack(pack: CustomCardPack): Int {
        var added = 0
        pack.shahnamehPrompts.forEach { p ->
            val cleaned = p.trim()
            if (cleaned.isNotEmpty() && !customShahnameh.contains(cleaned)) {
                customShahnameh.add(cleaned)
                added++
            }
        }
        pack.proverbs.forEach { p ->
            val cleaned = p.trim()
            if (cleaned.isNotEmpty() && !customProverbs.contains(cleaned)) {
                customProverbs.add(cleaned)
                proverbsDeck.addFreshCard(cleaned, toFront = true)
                added++
            }
        }
        pack.haftSangCards.forEach { c ->
            val phrase = c.phrase.trim()
            if (phrase.isNotEmpty() && customHaftSang.none { it.phrase == phrase }) {
                val norm = c.copy(phrase = phrase, tabooWords = c.tabooWords.take(3))
                customHaftSang.add(norm)
                haftSangDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        pack.taarofCards.forEach { c ->
            val title = c.title.trim()
            val scenario = c.scenario.trim()
            if (title.isNotEmpty() && scenario.isNotEmpty() && customTaarof.none { it.title == title }) {
                val norm = TaarofScenario(title, scenario, c.opener.trim())
                customTaarof.add(norm)
                taarofDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        pack.locations.forEach { l ->
            val name = l.name.trim()
            if (name.isNotEmpty() && customLocations.none { it.name == name }) {
                val norm = LocationItem(name, l.hints.take(3))
                customLocations.add(norm)
                locationsDeck.addFreshCard(norm, toFront = true)
                added++
            }
        }
        if (added > 0) {
            storage.saveCustomShahnamehPrompts(customShahnameh)
            storage.saveCustomProverbs(customProverbs)
            storage.saveCustomHaftSang(customHaftSang)
            storage.saveCustomTaarof(customTaarof)
            storage.saveCustomLocations(customLocations)
            sound.playWin()
            refreshCustomCardsState()
        }
        return added
    }

    fun recordMatch(gameTitle: String, winnerLabel: String, scoreSummary: String) {
        val rec = MatchRecord(
            id = UUID.randomUUID().toString(),
            gameTitle = gameTitle,
            winnerLabel = winnerLabel,
            scoreSummary = scoreSummary,
            timestampMs = System.currentTimeMillis(),
        )
        _uiState.update { state ->
            val updated = (listOf(rec) + state.matchHistory).take(20)
            val groups = persistActiveGroupHistory(state, updated)
            val nextHost = (state.hostIndex + 1) % state.players.size.coerceAtLeast(1)
            storage.saveHostIndex(nextHost)
            state.copy(matchHistory = updated, groups = groups, hostIndex = nextHost)
        }
    }

    fun clearMatchHistory() {
        sound.playTick()
        _uiState.update { state ->
            val groups = persistActiveGroupHistory(state, emptyList())
            state.copy(matchHistory = emptyList(), groups = groups)
        }
    }

    fun getAllPenalties(): List<PenaltyItem> = PenaltiesBank.items
    fun getRandomLocation(): LocationItem = locationsDeck.draw()
    fun getRandomTaarof(): TaarofScenario = taarofDeck.draw()
    fun getRandomProverb(): String = proverbsDeck.draw()
    fun getThreeNaqqaliWords(): List<String> = naqqaliWordsDeck.drawMultiple(3)
    fun getNaqqaliOpening(): String = naqqaliOpeningsDeck.draw()
    fun getRandomHafez(): HafezCouplet = hafezDeck.draw()
    fun getRandomLetter(): String = lettersDeck.draw()
    fun getRandomHaftSangCard(): HaftSangCard = haftSangDeck.draw()
    fun getRandomHaftSangTwist(): String = haftSangTwistsDeck.draw()
    fun getRandomTwentyQ(): TwentyQItem = twentyQDeck.draw()
    fun getRandomChistan(): ChistanItem = chistanDeck.draw()
    fun getRandomCourtCase() = courtCasesDeck.draw()
    fun getRandomTimeBombCategory(): String = timeBombCategoriesDeck.draw()
    fun getRandomSimilarWordPair(): com.example.data.SimilarWordPair = similarWordPairsDeck.draw()
}
