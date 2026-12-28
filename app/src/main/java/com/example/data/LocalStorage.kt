package com.example.data

import android.content.Context
import com.example.ui.theme.AppThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val PREFS_NAME = "patoogh_local_storage"
private const val KEY_PLAYERS = "players_json"
private const val KEY_THEME = "theme_mode"
private const val KEY_SOUND = "sound_enabled"
private const val KEY_VIBRATION = "vibration_enabled"
private const val KEY_HISTORY = "match_history_json"
private const val KEY_GROUPS = "saved_groups_json"
private const val KEY_ACTIVE_GROUP_ID = "active_group_id"
private const val KEY_CUSTOM_SHAHNAMEH = "custom_shahnameh_prompts_json"
private const val KEY_ONBOARDING_SEEN = "has_seen_onboarding"
private const val KEY_HOST_INDEX = "host_rotation_index"
private const val KEY_ACTIVE_MISSIONS = "active_secret_missions_json"
private const val KEY_RESUMABLE_SESSION = "resumable_session_json"
private const val KEY_AI_ENABLED = "ai_features_enabled"
private const val KEY_STAR_SCORING = "star_scoring_enabled"
private const val KEY_TONIGHT_STAKE = "tonight_stake"
private const val KEY_GOLDEN_ROUND = "golden_round_enabled"
private const val KEY_SCHEMA_VERSION = "storage_schema_version"
private const val KEY_DECK_SEEN_PREFIX = "deck_seen_"
private const val MAX_DECK_SEEN_KEYS = 10_000

class LocalStorage(context: Context) : DeckStateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureSchemaVersion()
    }

    /**
     * The stored schema version, or [CURRENT_SCHEMA_VERSION] when the
     * marker is missing or unreadable. A marker from a newer app version
     * is reported (and left) as-is.
     */
    fun schemaVersion(): Int =
        (prefs.all[KEY_SCHEMA_VERSION] as? Int) ?: CURRENT_SCHEMA_VERSION

    private fun ensureSchemaVersion() {
        when (val raw = prefs.all[KEY_SCHEMA_VERSION]) {
            null -> {
                // Fresh install (no keys at all) starts at the current
                // version; data written before versioning existed is
                // legacy version 0 and goes through the migration hook.
                val from = if (prefs.all.isEmpty()) CURRENT_SCHEMA_VERSION else 0
                migrateSchema(from, CURRENT_SCHEMA_VERSION)
                writeSchemaVersion(CURRENT_SCHEMA_VERSION)
            }
            is Int -> if (raw < CURRENT_SCHEMA_VERSION) {
                migrateSchema(raw, CURRENT_SCHEMA_VERSION)
                writeSchemaVersion(CURRENT_SCHEMA_VERSION)
            }
            // Corrupt marker (wrong type): fail safe — keep all user data,
            // run the migration hook from legacy, and reset the marker
            // instead of crashing on startup.
            else -> {
                migrateSchema(0, CURRENT_SCHEMA_VERSION)
                writeSchemaVersion(CURRENT_SCHEMA_VERSION)
            }
        }
    }

    private fun writeSchemaVersion(version: Int) {
        prefs.edit().putInt(KEY_SCHEMA_VERSION, version).apply()
    }

    /**
     * Migration hook: apply one step per version so future schema changes
     * have a single, tested place to transform stored data.
     * v0 -> v1 is additive only (schema marker + deck seen-state keys);
     * existing groups, players, history, custom cards and settings are
     * already read defensively and need no transformation.
     */
    private fun migrateSchema(fromVersion: Int, toVersion: Int) {
        var version = fromVersion.coerceAtLeast(0)
        while (version < toVersion) {
            when (version) {
                0 -> Unit // additive keys only, nothing to transform
                else -> Unit
            }
            version++
        }
    }

    override fun loadSeenDeckKeys(deckId: String): List<String> {
        if (!isValidDeckId(deckId)) return emptyList()
        val raw = safeString(KEY_DECK_SEEN_PREFIX + deckId) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until minOf(arr.length(), MAX_DECK_SEEN_KEYS))
                .map { arr.optString(it).trim() }
                .filter { it.isNotEmpty() && it.length <= 64 }
                .distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun saveSeenDeckKeys(deckId: String, seenKeys: List<String>) {
        if (!isValidDeckId(deckId)) return
        val capped = seenKeys.filter { it.isNotBlank() }.distinct().take(MAX_DECK_SEEN_KEYS)
        prefs.edit()
            .putString(KEY_DECK_SEEN_PREFIX + deckId, JSONArray(capped).toString())
            .apply()
    }

    private fun isValidDeckId(deckId: String): Boolean =
        deckId.length in 1..40 && deckId.all { it in 'a'..'z' || it in '0'..'9' || it == '_' }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }

    fun loadPlayers(): List<Player> {
        val raw = safeString(KEY_PLAYERS) ?: return defaultPlayers()
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val name = obj.optString("name").trim()
                val avatar = obj.optString("avatar").ifBlank { AVAILABLE_AVATARS[i % AVAILABLE_AVATARS.size] }
                val score = obj.optInt("score", 0)
                if (name.isEmpty()) null else Player(id = id, name = name, avatar = avatar, score = score)
            }
            if (list.isEmpty()) defaultPlayers() else list
        } catch (_: Exception) {
            defaultPlayers()
        }
    }

    fun savePlayers(players: List<Player>) {
        val arr = JSONArray()
        players.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("avatar", p.avatar)
                    put("score", p.score)
                }
            )
        }
        prefs.edit().putString(KEY_PLAYERS, arr.toString()).apply()
    }

    fun loadSettings(): AppSettings {
        val themeStr = safeString(KEY_THEME) ?: AppThemeMode.GHAHVEKHANEH.name
        val theme = runCatching { AppThemeMode.valueOf(themeStr ?: "") }
            .getOrDefault(AppThemeMode.GHAHVEKHANEH)
        return AppSettings(
            themeMode = theme,
            soundEnabled = safeBoolean(KEY_SOUND, true),
            vibrationEnabled = safeBoolean(KEY_VIBRATION, true),
            aiFeaturesEnabled = safeBoolean(KEY_AI_ENABLED, false),
            starScoringEnabled = safeBoolean(KEY_STAR_SCORING, true),
            tonightStake = safeString(KEY_TONIGHT_STAKE) ?: "",
            goldenRoundEnabled = safeBoolean(KEY_GOLDEN_ROUND, false),
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_AI_ENABLED, settings.aiFeaturesEnabled)
            .putBoolean(KEY_STAR_SCORING, settings.starScoringEnabled)
            .putString(KEY_TONIGHT_STAKE, settings.tonightStake.trim().take(60))
            .putBoolean(KEY_GOLDEN_ROUND, settings.goldenRoundEnabled)
            .apply()
    }

    fun hasSeenOnboarding(): Boolean = safeBoolean(KEY_ONBOARDING_SEEN, false)
    fun markOnboardingSeen() {
        prefs.edit().putBoolean(KEY_ONBOARDING_SEEN, true).apply()
    }

    fun loadHostIndex(): Int = safeInt(KEY_HOST_INDEX, 0).coerceAtLeast(0)
    fun saveHostIndex(index: Int) {
        prefs.edit().putInt(KEY_HOST_INDEX, index.coerceAtLeast(0)).apply()
    }

    fun loadMatchHistory(): List<MatchRecord> {
        val raw = safeString(KEY_HISTORY) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val gameTitle = obj.optString("gameTitle").trim()
                if (gameTitle.isEmpty()) null
                else MatchRecord(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    gameTitle = gameTitle,
                    winnerLabel = obj.optString("winnerLabel"),
                    scoreSummary = obj.optString("scoreSummary"),
                    timestampMs = obj.optLong("timestampMs", 0L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveMatchHistory(records: List<MatchRecord>) {
        val arr = JSONArray()
        records.take(20).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("gameTitle", r.gameTitle)
                    put("winnerLabel", r.winnerLabel)
                    put("scoreSummary", r.scoreSummary)
                    put("timestampMs", r.timestampMs)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun loadSavedGroups(): List<SavedGroup> {
        val raw = safeString(KEY_GROUPS)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val parsed = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) return@mapNotNull null
                    val playersArr = o.optJSONArray("players") ?: JSONArray()
                    val players = (0 until playersArr.length()).mapNotNull { pi ->
                        val po = playersArr.optJSONObject(pi) ?: return@mapNotNull null
                        val pName = po.optString("name").trim()
                        if (pName.isEmpty()) null else Player(
                            id = po.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = pName,
                            avatar = po.optString("avatar").ifBlank { AVAILABLE_AVATARS[pi % AVAILABLE_AVATARS.size] },
                            score = po.optInt("score", 0),
                        )
                    }.ifEmpty { defaultPlayers() }
                    val histArr = o.optJSONArray("history") ?: JSONArray()
                    val history = (0 until histArr.length()).mapNotNull { hi ->
                        val ho = histArr.optJSONObject(hi) ?: return@mapNotNull null
                        val gameTitle = ho.optString("gameTitle").trim()
                        if (gameTitle.isEmpty()) null else MatchRecord(
                            id = ho.optString("id").ifBlank { UUID.randomUUID().toString() },
                            gameTitle = gameTitle,
                            winnerLabel = ho.optString("winnerLabel"),
                            scoreSummary = ho.optString("scoreSummary"),
                            timestampMs = ho.optLong("timestampMs", 0L),
                        )
                    }
                    SavedGroup(id = id, name = name, players = players, matchHistory = history)
                }
                if (parsed.isNotEmpty()) return parsed
            } catch (_: Exception) {
                // Fall through to legacy migration
            }
        }
        // Migrate existing single-group players & history seamlessly
        val migrated = SavedGroup(
            id = UUID.randomUUID().toString(),
            name = "جمع امشب",
            players = loadPlayers(),
            matchHistory = loadMatchHistory(),
        )
        saveSavedGroups(listOf(migrated))
        saveActiveGroupId(migrated.id)
        return listOf(migrated)
    }

    fun saveSavedGroups(groups: List<SavedGroup>) {
        val arr = JSONArray()
        groups.take(20).forEach { g ->
            val playersArr = JSONArray()
            g.players.forEach { p ->
                playersArr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("avatar", p.avatar)
                        .put("score", p.score)
                )
            }
            val histArr = JSONArray()
            g.matchHistory.take(20).forEach { r ->
                histArr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("gameTitle", r.gameTitle)
                        .put("winnerLabel", r.winnerLabel)
                        .put("scoreSummary", r.scoreSummary)
                        .put("timestampMs", r.timestampMs)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", g.id)
                    .put("name", g.name)
                    .put("players", playersArr)
                    .put("history", histArr)
            )
        }
        prefs.edit().putString(KEY_GROUPS, arr.toString()).apply()
    }

    fun loadActiveGroupId(): String? = safeString(KEY_ACTIVE_GROUP_ID)
    fun saveActiveGroupId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_GROUP_ID, id).apply()
    }

    fun loadCustomShahnamehPrompts(): List<String> = parseStringList(KEY_CUSTOM_SHAHNAMEH)
    fun saveCustomShahnamehPrompts(items: List<String>) = writeStringList(KEY_CUSTOM_SHAHNAMEH, items.takeLast(80))

    fun loadCustomTaarof(): List<TaarofScenario> = parseArray("custom_taarof_json") { o ->
        val t = o.optString("title").trim()
        val s = o.optString("scenario").trim()
        val op = o.optString("opener").trim()
        if (t.isEmpty() || s.isEmpty()) null else TaarofScenario(t, s, op)
    }

    fun saveCustomTaarof(items: List<TaarofScenario>) = writeArray("custom_taarof_json", items.takeLast(50)) { c ->
        JSONObject().put("title", c.title).put("scenario", c.scenario).put("opener", c.opener)
    }

    fun loadCustomProverbs(): List<String> = parseStringList("custom_proverbs_json")
    fun saveCustomProverbs(items: List<String>) = writeStringList("custom_proverbs_json", items.takeLast(80))

    fun loadCustomLocations(): List<LocationItem> = parseArray("custom_locations_json") { o ->
        val name = o.optString("name").trim()
        val hintsArr = o.optJSONArray("hints")
        val hints = if (hintsArr != null) (0 until hintsArr.length()).map { hintsArr.optString(it).trim() }.filter { it.isNotEmpty() } else emptyList()
        if (name.isEmpty()) null else LocationItem(name, hints)
    }

    fun saveCustomLocations(items: List<LocationItem>) = writeArray("custom_locations_json", items.takeLast(50)) { loc ->
        JSONObject().put("name", loc.name).put("hints", JSONArray(loc.hints))
    }

    fun loadCustomHaftSang(): List<HaftSangCard> = parseArray("custom_haftsang_json") { o ->
        val phrase = o.optString("phrase").trim()
        val category = o.optString("category", "موقعیت").trim().ifEmpty { "موقعیت" }
        val difficulty = o.optInt("difficulty", 2).coerceIn(1, 3)
        val tabooArr = o.optJSONArray("tabooWords")
        val taboo = if (tabooArr != null) (0 until tabooArr.length()).map { tabooArr.optString(it).trim() }.filter { it.isNotEmpty() } else emptyList()
        if (phrase.isEmpty()) null else HaftSangCard(phrase, category, difficulty, taboo)
    }

    fun saveCustomHaftSang(items: List<HaftSangCard>) = writeArray("custom_haftsang_json", items.takeLast(60)) { c ->
        JSONObject()
            .put("phrase", c.phrase)
            .put("category", c.category)
            .put("difficulty", c.difficulty)
            .put("tabooWords", JSONArray(c.tabooWords))
    }

    fun loadCustomTwentyQ(): List<TwentyQItem> = parseArray("custom_twentyq_json") { o ->
        val answer = o.optString("answer").trim()
        val category = o.optString("category", "اشیای ایرانی").trim().ifEmpty { "اشیای ایرانی" }
        val hintsArr = o.optJSONArray("hints")
        val hints = if (hintsArr != null) (0 until hintsArr.length()).map { hintsArr.optString(it).trim() }.filter { it.isNotEmpty() } else emptyList()
        if (answer.isEmpty() || hints.isEmpty()) null else TwentyQItem(answer, category, hints)
    }

    fun saveCustomTwentyQ(items: List<TwentyQItem>) = writeArray("custom_twentyq_json", items.takeLast(50)) { c ->
        JSONObject()
            .put("answer", c.answer)
            .put("category", c.category)
            .put("hints", JSONArray(c.hints))
    }

    fun loadCustomCrazyCategories(): List<String> = parseStringList("custom_crazy_cats_json")
    fun saveCustomCrazyCategories(items: List<String>) = writeStringList("custom_crazy_cats_json", items.take(6))

    fun loadActiveMissionSession(): ActiveMissionSession? {
        val raw = safeString(KEY_ACTIVE_MISSIONS) ?: return null
        return try {
            val obj = JSONObject(raw)
            val missionsObj = obj.optJSONObject("missions") ?: return null
            val missions = mutableMapOf<String, String>()
            val missionKeys = missionsObj.keys()
            while (missionKeys.hasNext()) {
                val k = missionKeys.next()
                val v = missionsObj.optString(k).trim()
                if (k.isNotBlank() && v.isNotEmpty()) missions[k] = v
            }
            if (missions.isEmpty()) return null

            val outcomes = mutableMapOf<String, MissionOutcome>()
            obj.optJSONObject("outcomes")?.let { outObj ->
                val keys = outObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = runCatching { MissionOutcome.valueOf(outObj.optString(k)) }.getOrNull()
                    if (v != null) outcomes[k] = v
                }
            }

            val detectorMap = mutableMapOf<String, String>()
            obj.optJSONObject("detectorMap")?.let { detObj ->
                val keys = detObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = detObj.optString(k).trim()
                    if (v.isNotEmpty()) detectorMap[k] = v
                }
            }

            val phase = runCatching { MissionPhase.valueOf(obj.optString("phase")) }
                .getOrDefault(MissionPhase.ASSIGN)
            ActiveMissionSession(
                missions = missions,
                outcomes = outcomes,
                detectorMap = detectorMap,
                phase = phase,
                assignIdx = obj.optInt("assignIdx", 0).coerceAtLeast(0),
                committed = obj.optBoolean("committed", false),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveActiveMissionSession(session: ActiveMissionSession) {
        val missionsObj = JSONObject()
        session.missions.forEach { (k, v) -> missionsObj.put(k, v) }
        val outcomesObj = JSONObject()
        session.outcomes.forEach { (k, v) -> outcomesObj.put(k, v.name) }
        val detectorObj = JSONObject()
        session.detectorMap.forEach { (k, v) -> detectorObj.put(k, v) }
        val root = JSONObject()
            .put("missions", missionsObj)
            .put("outcomes", outcomesObj)
            .put("detectorMap", detectorObj)
            .put("phase", session.phase.name)
            .put("assignIdx", session.assignIdx)
            .put("committed", session.committed)
        prefs.edit().putString(KEY_ACTIVE_MISSIONS, root.toString()).apply()
    }

    fun clearActiveMissionSession() {
        prefs.edit().remove(KEY_ACTIVE_MISSIONS).apply()
    }

    // ---- Resumable round ("ادامهٔ دور قبلی") ----
    // Same backup-excluded prefs file as the secret-mission session: mafia
    // roles and Shahnameh Tonight secret answers stay on this device only.

    fun loadResumableSession(): ResumableSession? {
        val raw = safeString(KEY_RESUMABLE_SESSION)
        if (raw == null) {
            // Present but unreadable (wrong stored type): clear it too.
            if (prefs.contains(KEY_RESUMABLE_SESSION)) clearResumableSession()
            return null
        }
        val session = ResumableSessionStore.decode(raw)
        if (session == null) {
            // Corrupt / old-schema / unknown-game data: ignore and clear it
            // so a bad slot can never crash or wedge the Home banner.
            clearResumableSession()
        }
        return session
    }

    fun saveResumableSession(session: ResumableSession) {
        val encoded = ResumableSessionStore.encode(session) ?: return
        prefs.edit().putString(KEY_RESUMABLE_SESSION, encoded).apply()
    }

    fun clearResumableSession() {
        prefs.edit().remove(KEY_RESUMABLE_SESSION).apply()
    }

    private inline fun <T> parseArray(key: String, mapper: (JSONObject) -> T?): List<T> {
        val raw = safeString(key) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> mapper(arr.getJSONObject(i)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private inline fun <T> writeArray(key: String, items: List<T>, toJson: (T) -> JSONObject) {
        val arr = JSONArray()
        items.forEach { arr.put(toJson(it)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun parseStringList(key: String): List<String> {
        val raw = safeString(key) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeStringList(key: String, items: List<String>) {
        prefs.edit().putString(key, JSONArray(items).toString()).apply()
    }


    // SharedPreferences getters throw ClassCastException when a stored value
    // has the wrong type (corrupted or hand-edited prefs, a future schema
    // change, a restored backup). Treat that like a missing value instead
    // of crashing on startup.
    private fun safeString(key: String): String? =
        try { prefs.getString(key, null) } catch (_: ClassCastException) { null }

    private fun safeBoolean(key: String, default: Boolean): Boolean =
        try { prefs.getBoolean(key, default) } catch (_: ClassCastException) { default }

    private fun safeInt(key: String, default: Int): Int =
        try { prefs.getInt(key, default) } catch (_: ClassCastException) { default }

    private fun defaultPlayers(): List<Player> = listOf(
        Player(id = UUID.randomUUID().toString(), name = "سارا", avatar = "🌹", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "امیر", avatar = "🫖", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "نیما", avatar = "🍉", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "مینا", avatar = "🧿", score = 0),
    )
}
