package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.AVAILABLE_AVATARS
import com.example.data.AppSettings
import com.example.data.HaftSangCard
import com.example.data.LocationItem
import com.example.data.MatchRecord
import com.example.data.Player
import com.example.data.SavedGroup
import com.example.data.TaarofScenario
import com.example.data.TwentyQItem
import com.example.ui.theme.AppThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * A full, user-initiated backup of Patogh 2 data: saved groups (players,
 * scores and match history), settings and every custom card list.
 *
 * The active secret-mission session and any private answers are
 * deliberately NOT part of a backup, so a shared backup file can never
 * leak them.
 */
data class PatoghBackup(
    val groups: List<SavedGroup>,
    val activeGroupId: String?,
    val settings: AppSettings,
    val customPack: CustomCardPack,
    val customTwentyQ: List<TwentyQItem> = emptyList(),
    val customCrazyCategories: List<String> = emptyList(),
    val hostIndex: Int = 0,
    val exportedAtMs: Long = 0L,
) {
    val customCardCount: Int
        get() = customPack.totalCount + customTwentyQ.size + customCrazyCategories.size
}

object BackupHelper {

    const val BACKUP_VERSION = 1

    /** Hard cap for an imported backup file, checked before parsing. */
    const val MAX_BACKUP_BYTES = 1_000_000

    private const val APP_MARKER = "patogh2"
    private const val KIND_MARKER = "full-backup"

    // Count caps mirror the storage caps in LocalStorage / the ViewModel,
    // so a valid backup from the app always fits and anything beyond them
    // is rejected instead of silently truncated.
    private const val MAX_GROUPS = 20
    private const val MAX_PLAYERS_PER_GROUP = 12
    private const val MIN_PLAYERS_PER_GROUP = 2
    private const val MAX_HISTORY_PER_GROUP = 20
    private const val MAX_CUSTOM_SHAHNAMEH = 80
    private const val MAX_CUSTOM_PROVERBS = 80
    private const val MAX_CUSTOM_TAAROF = 50
    private const val MAX_CUSTOM_LOCATIONS = 50
    private const val MAX_CUSTOM_HAFT_SANG = 60
    private const val MAX_CUSTOM_TWENTY_Q = 50
    private const val MAX_CUSTOM_CRAZY_CATEGORIES = 6
    private const val MAX_TEXT_LENGTH = 1_000
    private const val MAX_HINTS = 5

    fun encode(backup: PatoghBackup): String {
        val root = JSONObject().apply {
            put("app", APP_MARKER)
            put("kind", KIND_MARKER)
            put("backupVersion", BACKUP_VERSION)
            put("exportedAtMs", backup.exportedAtMs)
            put("activeGroupId", backup.activeGroupId ?: JSONObject.NULL)
            put("hostIndex", backup.hostIndex.coerceAtLeast(0))
            put("settings", JSONObject().apply {
                put("themeMode", backup.settings.themeMode.name)
                put("soundEnabled", backup.settings.soundEnabled)
                put("vibrationEnabled", backup.settings.vibrationEnabled)
                put("aiFeaturesEnabled", backup.settings.aiFeaturesEnabled)
                put("starScoringEnabled", backup.settings.starScoringEnabled)
                put("tonightStake", backup.settings.tonightStake.take(60))
                put("goldenRoundEnabled", backup.settings.goldenRoundEnabled)
            })
            put("groups", JSONArray().apply {
                backup.groups.take(MAX_GROUPS).forEach { group ->
                    put(JSONObject().apply {
                        put("id", group.id)
                        put("name", group.name)
                        put("players", JSONArray().apply {
                            group.players.take(MAX_PLAYERS_PER_GROUP).forEach { p ->
                                put(JSONObject()
                                    .put("id", p.id)
                                    .put("name", p.name)
                                    .put("avatar", p.avatar)
                                    .put("score", p.score))
                            }
                        })
                        put("history", JSONArray().apply {
                            group.matchHistory.take(MAX_HISTORY_PER_GROUP).forEach { r ->
                                put(JSONObject()
                                    .put("id", r.id)
                                    .put("gameTitle", r.gameTitle)
                                    .put("winnerLabel", r.winnerLabel)
                                    .put("scoreSummary", r.scoreSummary)
                                    .put("timestampMs", r.timestampMs))
                            }
                        })
                    })
                }
            })
            put("custom", JSONObject().apply {
                put("shahnamehPrompts", JSONArray(backup.customPack.shahnamehPrompts.take(MAX_CUSTOM_SHAHNAMEH)))
                put("proverbs", JSONArray(backup.customPack.proverbs.take(MAX_CUSTOM_PROVERBS)))
                put("taarof", JSONArray().apply {
                    backup.customPack.taarofCards.take(MAX_CUSTOM_TAAROF).forEach { c ->
                        put(JSONObject()
                            .put("title", c.title)
                            .put("scenario", c.scenario)
                            .put("opener", c.opener))
                    }
                })
                put("locations", JSONArray().apply {
                    backup.customPack.locations.take(MAX_CUSTOM_LOCATIONS).forEach { l ->
                        put(JSONObject().put("name", l.name).put("hints", JSONArray(l.hints.take(MAX_HINTS))))
                    }
                })
                put("haftSang", JSONArray().apply {
                    backup.customPack.haftSangCards.take(MAX_CUSTOM_HAFT_SANG).forEach { c ->
                        put(JSONObject()
                            .put("phrase", c.phrase)
                            .put("category", c.category)
                            .put("difficulty", c.difficulty.coerceIn(1, 3))
                            .put("tabooWords", JSONArray(c.tabooWords.take(MAX_HINTS))))
                    }
                })
                put("twentyQ", JSONArray().apply {
                    backup.customTwentyQ.take(MAX_CUSTOM_TWENTY_Q).forEach { c ->
                        put(JSONObject()
                            .put("answer", c.answer)
                            .put("category", c.category)
                            .put("hints", JSONArray(c.hints.take(MAX_HINTS))))
                    }
                })
                put("crazyCategories", JSONArray(backup.customCrazyCategories.take(MAX_CUSTOM_CRAZY_CATEGORIES)))
            })
        }
        return root.toString(2)
    }

    /**
     * Parse and validate a backup. Returns null for anything oversized,
     * corrupt, from another app/kind, from a newer backup version, or
     * beyond the count caps — never throws.
     */
    fun decode(raw: String): PatoghBackup? {
        if (raw.length > MAX_BACKUP_BYTES) return null
        return try {
            val root = JSONObject(raw.trim())
            if (root.optString("app") != APP_MARKER) return null
            if (root.optString("kind") != KIND_MARKER) return null
            val version = root.optInt("backupVersion", -1)
            if (version < 1 || version > BACKUP_VERSION) return null

            val groupsArr = root.optJSONArray("groups") ?: return null
            if (groupsArr.length() == 0 || groupsArr.length() > MAX_GROUPS) return null
            val usedGroupIds = mutableSetOf<String>()
            val groups = (0 until groupsArr.length()).map { gi ->
                val g = groupsArr.optJSONObject(gi) ?: return null
                val name = g.optString("name").trim().take(22)
                if (name.isEmpty()) return null
                val playersArr = g.optJSONArray("players") ?: return null
                if (playersArr.length() < MIN_PLAYERS_PER_GROUP ||
                    playersArr.length() > MAX_PLAYERS_PER_GROUP
                ) return null
                val usedPlayerIds = mutableSetOf<String>()
                val players = (0 until playersArr.length()).map { pi ->
                    val p = playersArr.optJSONObject(pi) ?: return null
                    val playerName = p.optString("name").trim().take(18)
                    if (playerName.isEmpty()) return null
                    val avatarCandidate = p.optString("avatar").trim()
                    Player(
                        id = uniqueId(p.optString("id"), usedPlayerIds),
                        name = playerName,
                        avatar = avatarCandidate.takeIf { it in AVAILABLE_AVATARS }
                            ?: AVAILABLE_AVATARS[pi % AVAILABLE_AVATARS.size],
                        score = p.optInt("score", 0).coerceIn(0, 999_999),
                    )
                }
                val historyArr = g.optJSONArray("history") ?: JSONArray()
                if (historyArr.length() > MAX_HISTORY_PER_GROUP) return null
                val usedHistoryIds = mutableSetOf<String>()
                val history = (0 until historyArr.length()).mapNotNull { hi ->
                    val h = historyArr.optJSONObject(hi) ?: return@mapNotNull null
                    val gameTitle = h.optString("gameTitle").trim().take(MAX_TEXT_LENGTH)
                    if (gameTitle.isEmpty()) null else MatchRecord(
                        id = uniqueId(h.optString("id"), usedHistoryIds),
                        gameTitle = gameTitle,
                        winnerLabel = h.optString("winnerLabel").trim().take(MAX_TEXT_LENGTH),
                        scoreSummary = h.optString("scoreSummary").trim().take(MAX_TEXT_LENGTH),
                        timestampMs = h.optLong("timestampMs", 0L).coerceAtLeast(0L),
                    )
                }
                SavedGroup(
                    id = uniqueId(g.optString("id"), usedGroupIds),
                    name = name,
                    players = players,
                    matchHistory = history,
                )
            }

            val settingsObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = AppSettings(
                themeMode = runCatching {
                    AppThemeMode.valueOf(settingsObj.optString("themeMode"))
                }.getOrDefault(AppThemeMode.GHAHVEKHANEH),
                soundEnabled = settingsObj.optBoolean("soundEnabled", true),
                vibrationEnabled = settingsObj.optBoolean("vibrationEnabled", true),
                aiFeaturesEnabled = settingsObj.optBoolean("aiFeaturesEnabled", false),
                starScoringEnabled = settingsObj.optBoolean("starScoringEnabled", true),
                tonightStake = settingsObj.optString("tonightStake").trim().take(60),
                goldenRoundEnabled = settingsObj.optBoolean("goldenRoundEnabled", false),
            )

            val custom = root.optJSONObject("custom") ?: JSONObject()
            val shahnameh = readStringList(custom.optJSONArray("shahnamehPrompts"), MAX_CUSTOM_SHAHNAMEH)
                ?: return null
            val proverbs = readStringList(custom.optJSONArray("proverbs"), MAX_CUSTOM_PROVERBS)
                ?: return null
            val crazyCategories = readStringList(
                custom.optJSONArray("crazyCategories"), MAX_CUSTOM_CRAZY_CATEGORIES,
            ) ?: return null

            val taarofArr = custom.optJSONArray("taarof") ?: JSONArray()
            if (taarofArr.length() > MAX_CUSTOM_TAAROF) return null
            val taarof = (0 until taarofArr.length()).mapNotNull { i ->
                val c = taarofArr.optJSONObject(i) ?: return@mapNotNull null
                val title = c.optString("title").trim().take(MAX_TEXT_LENGTH)
                val scenario = c.optString("scenario").trim().take(MAX_TEXT_LENGTH)
                if (title.isEmpty() || scenario.isEmpty()) null
                else TaarofScenario(title, scenario, c.optString("opener").trim().take(MAX_TEXT_LENGTH))
            }

            val locationsArr = custom.optJSONArray("locations") ?: JSONArray()
            if (locationsArr.length() > MAX_CUSTOM_LOCATIONS) return null
            val locations = (0 until locationsArr.length()).mapNotNull { i ->
                val l = locationsArr.optJSONObject(i) ?: return@mapNotNull null
                val name = l.optString("name").trim().take(MAX_TEXT_LENGTH)
                if (name.isEmpty()) null
                else LocationItem(name, readHints(l.optJSONArray("hints")))
            }

            val haftSangArr = custom.optJSONArray("haftSang") ?: JSONArray()
            if (haftSangArr.length() > MAX_CUSTOM_HAFT_SANG) return null
            val haftSang = (0 until haftSangArr.length()).mapNotNull { i ->
                val c = haftSangArr.optJSONObject(i) ?: return@mapNotNull null
                val phrase = c.optString("phrase").trim().take(MAX_TEXT_LENGTH)
                if (phrase.isEmpty()) null else HaftSangCard(
                    phrase = phrase,
                    category = c.optString("category", "موقعیت").trim()
                        .take(MAX_TEXT_LENGTH).ifEmpty { "موقعیت" },
                    difficulty = c.optInt("difficulty", 2).coerceIn(1, 3),
                    tabooWords = readHints(c.optJSONArray("tabooWords")),
                )
            }

            val twentyQArr = custom.optJSONArray("twentyQ") ?: JSONArray()
            if (twentyQArr.length() > MAX_CUSTOM_TWENTY_Q) return null
            val twentyQ = (0 until twentyQArr.length()).mapNotNull { i ->
                val c = twentyQArr.optJSONObject(i) ?: return@mapNotNull null
                val answer = c.optString("answer").trim().take(MAX_TEXT_LENGTH)
                val hints = readHints(c.optJSONArray("hints"))
                if (answer.isEmpty() || hints.isEmpty()) null else TwentyQItem(
                    answer = answer,
                    category = c.optString("category", "اشیای ایرانی").trim()
                        .take(MAX_TEXT_LENGTH).ifEmpty { "اشیای ایرانی" },
                    hints = hints,
                )
            }

            val activeGroupId = root.optString("activeGroupId").trim()
                .takeIf { id -> groups.any { it.id == id } }
                ?: groups.first().id

            PatoghBackup(
                groups = groups,
                activeGroupId = activeGroupId,
                settings = settings,
                customPack = CustomCardPack(
                    shahnamehPrompts = shahnameh,
                    proverbs = proverbs,
                    haftSangCards = haftSang,
                    taarofCards = taarof,
                    locations = locations,
                ),
                customTwentyQ = twentyQ,
                customCrazyCategories = crazyCategories,
                hostIndex = root.optInt("hostIndex", 0).coerceIn(0, MAX_PLAYERS_PER_GROUP - 1),
                exportedAtMs = root.optLong("exportedAtMs", 0L).coerceAtLeast(0L),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun uniqueId(candidate: String, used: MutableSet<String>): String {
        val cleaned = candidate.trim().take(64)
        val id = if (cleaned.isNotEmpty() && cleaned !in used) {
            cleaned
        } else {
            UUID.randomUUID().toString()
        }
        used += id
        return id
    }

    /** Null when the array is present but beyond its cap; empty when absent. */
    private fun readStringList(arr: JSONArray?, maxItems: Int): List<String>? {
        if (arr == null) return emptyList()
        if (arr.length() > maxItems) return null
        return (0 until arr.length())
            .map { arr.optString(it).trim().take(MAX_TEXT_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun readHints(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until minOf(arr.length(), MAX_HINTS))
            .map { arr.optString(it).trim().take(MAX_TEXT_LENGTH) }
            .filter { it.isNotEmpty() }
    }

    /**
     * Write the backup JSON to the app cache and share it as a file via
     * the existing FileProvider (zero storage permissions).
     */
    fun shareBackupFile(context: Context, backupJson: String): Boolean {
        var backupFile: File? = null
        return try {
            val dir = File(context.cacheDir, "shared_backups").apply { mkdirs() }
            val file = File(dir, "patogh2_backup_${System.currentTimeMillis()}.json")
            backupFile = file
            FileOutputStream(file).use { it.write(backupJson.toByteArray(Charsets.UTF_8)) }
            if (!file.isFile || file.length() == 0L) {
                file.delete()
                return false
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "فایل پشتیبان پاتوق ۲ 🫖")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "اشتراک فایل پشتیبان پاتوق ۲"))
            true
        } catch (_: Exception) {
            backupFile?.delete()
            false
        }
    }

    /**
     * Read a picked backup file with a hard byte cap; null when the file
     * is unreadable or larger than [MAX_BACKUP_BYTES].
     */
    fun readBackupText(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BACKUP_BYTES) return null
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        }
    }
}
