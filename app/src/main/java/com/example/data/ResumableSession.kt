package com.example.data

import org.json.JSONObject

/**
 * One resumable in-progress round ("ادامهٔ دور قبلی").
 *
 * There is exactly ONE slot: starting a new resumable round replaces the
 * previous one as soon as the new round first persists meaningful state.
 * Games that are not resumable never touch the slot, so a saved round
 * survives playing something else in between.
 *
 * The payload is a game-owned JSON object string. It is stored only in the
 * `patoogh_local_storage` SharedPreferences file, which is excluded from
 * cloud backup (see res/xml/backup_rules.xml and data_extraction_rules.xml),
 * exactly like the secret-mission session. Secret material that lives in a
 * payload (mafia roles, Shahnameh Tonight answers, whisper chain texts)
 * therefore stays on-device, is never exported or shared, and is cleared
 * when the round finishes, when the player confirms leaving the game, or
 * when the saved round is discarded from Home.
 */
data class ResumableSession(
    val gameId: GameId,
    val payload: String,
    val savedAtMs: Long,
)

object ResumableSessionStore {
    const val SCHEMA_VERSION = 1
    const val MAX_PAYLOAD_CHARS = 200_000

    /** Games that persist a resumable round. SecretMission keeps its own store. */
    val resumableGames: Set<GameId> = setOf(
        GameId.MAFIA_NARRATOR,
        GameId.SHAHNAMEH_TONIGHT, // includes the Ganjoor poem-quiz mode
        GameId.TELEPHONE_WHISPER,
        GameId.TIME_BOMB,
        GameId.PATOGH_COURT,
    )

    fun isResumable(gameId: GameId): Boolean = gameId in resumableGames

    /** A confirmed exit only clears the slot when it belongs to that game. */
    fun shouldClearOnExit(sessionGameId: GameId?, exitingGameId: GameId): Boolean =
        sessionGameId != null && sessionGameId == exitingGameId

    fun encode(session: ResumableSession): String? {
        if (!isResumable(session.gameId)) return null
        if (session.payload.length > MAX_PAYLOAD_CHARS) return null
        // Payload must be a JSON object; never store anything else.
        val payloadObj = runCatching { JSONObject(session.payload) }.getOrNull() ?: return null
        return JSONObject()
            .put("version", SCHEMA_VERSION)
            .put("gameId", session.gameId.name)
            .put("savedAtMs", session.savedAtMs)
            .put("payload", payloadObj)
            .toString()
    }

    /**
     * Fail-safe decode: corrupt, oversized, old-schema or unknown-game data
     * returns null (the caller then clears the slot). Never throws.
     */
    fun decode(raw: String?): ResumableSession? {
        if (raw.isNullOrBlank() || raw.length > MAX_PAYLOAD_CHARS + 4096) return null
        return try {
            val root = JSONObject(raw)
            if (root.optInt("version", -1) != SCHEMA_VERSION) return null
            val gameId = runCatching { GameId.valueOf(root.optString("gameId")) }.getOrNull()
                ?: return null
            if (!isResumable(gameId)) return null
            val payloadObj = root.optJSONObject("payload") ?: return null
            val payload = payloadObj.toString()
            if (payload.length > MAX_PAYLOAD_CHARS) return null
            ResumableSession(
                gameId = gameId,
                payload = payload,
                savedAtMs = root.optLong("savedAtMs", 0L),
            )
        } catch (_: Exception) {
            null
        }
    }
}
