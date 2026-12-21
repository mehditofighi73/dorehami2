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

class LocalStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPlayers(): List<Player> {
        val raw = prefs.getString(KEY_PLAYERS, null) ?: return defaultPlayers()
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
        val themeStr = prefs.getString(KEY_THEME, AppThemeMode.GHAHVEKHANEH.name)
        val theme = runCatching { AppThemeMode.valueOf(themeStr ?: "") }
            .getOrDefault(AppThemeMode.GHAHVEKHANEH)
        return AppSettings(
            themeMode = theme,
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .apply()
    }

    fun loadMatchHistory(): List<MatchRecord> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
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

    private fun defaultPlayers(): List<Player> = listOf(
        Player(id = UUID.randomUUID().toString(), name = "سارا", avatar = "🌹", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "امیر", avatar = "🫖", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "نیما", avatar = "🍉", score = 0),
        Player(id = UUID.randomUUID().toString(), name = "مینا", avatar = "🧿", score = 0),
    )
}
