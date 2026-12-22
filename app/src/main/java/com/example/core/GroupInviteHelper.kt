package com.example.core

import android.util.Base64
import com.example.data.AVAILABLE_AVATARS
import com.example.data.Player
import com.example.data.SavedGroup
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val GROUP_INVITE_PREFIX = "PATOOGHGRP1:"
private const val MAX_INVITE_CODE_LENGTH = 50_000
private const val MAX_INVITE_JSON_BYTES = 32_000
private const val MAX_GROUP_PLAYERS = 12

data class GroupInvitePayload(
    val name: String,
    val players: List<Player>,
)

/**
 * Offline encoder/decoder for sharing a saved group (name, players, avatars, scores)
 * via compact text code or QR image. Private Shahnameh answers are never included.
 */
object GroupInviteHelper {

    fun encodeInvite(group: SavedGroup, includeScores: Boolean = true): String {
        val json = JSONObject().apply {
            put("n", group.name.trim().take(22))
            put("p", JSONArray().apply {
                group.players.take(MAX_GROUP_PLAYERS).forEach { p ->
                    put(
                        JSONObject()
                            .put("n", p.name.trim().take(18))
                            .put("a", p.avatar.takeIf { it in AVAILABLE_AVATARS } ?: AVAILABLE_AVATARS.first())
                            .put("s", if (includeScores) p.score.coerceAtLeast(0) else 0)
                    )
                }
            })
        }
        val rawBytes = json.toString().toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(rawBytes) }
        val b64 = Base64.encodeToString(
            bos.toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return "$GROUP_INVITE_PREFIX$b64"
    }

    fun decodeInvite(raw: String): GroupInvitePayload? {
        if (raw.length > MAX_INVITE_CODE_LENGTH) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith(GROUP_INVITE_PREFIX)) return null
        return try {
            val b64 = trimmed.removePrefix(GROUP_INVITE_PREFIX)
            val compressed = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val jsonStr = GZIPInputStream(ByteArrayInputStream(compressed)).use { gis ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val n = gis.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_INVITE_JSON_BYTES) return null // zip-bomb safety cap
                    out.write(buf, 0, n)
                }
                out.toString("UTF-8")
            }
            val obj = JSONObject(jsonStr)
            val groupName = obj.optString("n").trim().take(22)
            if (groupName.isEmpty()) return null
            val arr = obj.optJSONArray("p") ?: return null
            val players = (0 until arr.length()).mapNotNull { idx ->
                val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                val playerName = item.optString("n").trim().take(18)
                if (playerName.isEmpty()) return@mapNotNull null
                val fallbackAvatar = AVAILABLE_AVATARS[idx % AVAILABLE_AVATARS.size]
                val avatarCandidate = item.optString("a").trim()
                val avatar = avatarCandidate.takeIf { it in AVAILABLE_AVATARS } ?: fallbackAvatar
                val score = item.optInt("s", 0).coerceIn(0, 99_999)
                Player(
                    id = UUID.randomUUID().toString(),
                    name = playerName,
                    avatar = avatar,
                    score = score,
                )
            }.take(MAX_GROUP_PLAYERS)
            if (players.size < 2) return null
            GroupInvitePayload(name = groupName, players = players)
        } catch (_: Exception) {
            null
        }
    }
}
