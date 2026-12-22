package com.example.core

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.example.data.HaftSangCard
import com.example.data.LocationItem
import com.example.data.TaarofScenario
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val PACK_PREFIX = "PATOOGH1:"
private const val MAX_PACK_CODE_LENGTH = 100_000

data class CustomCardPack(
    val shahnamehPrompts: List<String> = emptyList(),
    val proverbs: List<String> = emptyList(),
    val haftSangCards: List<HaftSangCard> = emptyList(),
    val taarofCards: List<TaarofScenario> = emptyList(),
    val locations: List<LocationItem> = emptyList(),
) {
    val totalCount: Int
        get() = shahnamehPrompts.size + proverbs.size + haftSangCards.size + taarofCards.size + locations.size
}

object QrCodeHelper {

    fun encodePackToCode(pack: CustomCardPack): String {
        val json = JSONObject().apply {
            put("sh", JSONArray(pack.shahnamehPrompts.take(30)))
            put("pr", JSONArray(pack.proverbs.take(30)))
            put("hs", JSONArray().apply {
                pack.haftSangCards.take(25).forEach { c ->
                    put(
                        JSONObject()
                            .put("p", c.phrase)
                            .put("c", c.category)
                            .put("d", c.difficulty.coerceIn(1, 3))
                            .put("t", JSONArray(c.tabooWords.take(3)))
                    )
                }
            })
            put("tr", JSONArray().apply {
                pack.taarofCards.take(20).forEach { c ->
                    put(JSONObject().put("t", c.title).put("s", c.scenario).put("o", c.opener))
                }
            })
            put("lc", JSONArray().apply {
                pack.locations.take(20).forEach { l ->
                    put(JSONObject().put("n", l.name).put("h", JSONArray(l.hints.take(3))))
                }
            })
        }
        val rawBytes = json.toString().toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(rawBytes) }
        val b64 = Base64.encodeToString(bos.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$PACK_PREFIX$b64"
    }

    fun decodePackFromCode(raw: String): CustomCardPack? {
        if (raw.length > MAX_PACK_CODE_LENGTH) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith(PACK_PREFIX)) return null
        return try {
            val b64 = trimmed.removePrefix(PACK_PREFIX)
            val compressed = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val jsonStr = GZIPInputStream(ByteArrayInputStream(compressed)).use { gis ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val n = gis.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > 64_000) return null // zip-bomb safety cap
                    out.write(buf, 0, n)
                }
                out.toString("UTF-8")
            }
            val o = JSONObject(jsonStr)
            val sh = readStringArray(o.optJSONArray("sh"))
            val pr = readStringArray(o.optJSONArray("pr"))
            val hs = o.optJSONArray("hs")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val c = arr.optJSONObject(i) ?: return@mapNotNull null
                    val phrase = c.optString("p").trim()
                    if (phrase.isEmpty()) null
                    else HaftSangCard(
                        phrase = phrase,
                        category = c.optString("c", "موقعیت").trim().ifEmpty { "موقعیت" },
                        difficulty = c.optInt("d", 2).coerceIn(1, 3),
                        tabooWords = readStringArray(c.optJSONArray("t")).take(3),
                    )
                }
            }.orEmpty()
            val tr = o.optJSONArray("tr")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val c = arr.optJSONObject(i) ?: return@mapNotNull null
                    val title = c.optString("t").trim()
                    val scenario = c.optString("s").trim()
                    if (title.isEmpty() || scenario.isEmpty()) null
                    else TaarofScenario(title, scenario, c.optString("o").trim())
                }
            }.orEmpty()
            val lc = o.optJSONArray("lc")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val c = arr.optJSONObject(i) ?: return@mapNotNull null
                    val name = c.optString("n").trim()
                    if (name.isEmpty()) null
                    else LocationItem(name, readStringArray(c.optJSONArray("h")).take(3))
                }
            }.orEmpty()
            val pack = CustomCardPack(sh, pr, hs, tr, lc)
            if (pack.totalCount == 0) null else pack
        } catch (_: Exception) {
            null
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2,
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            val scaled = if (bitmap.width > 1200 || bitmap.height > 1200) {
                val ratio = minOf(1200f / bitmap.width, 1200f / bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else bitmap
            val w = scaled.width
            val h = scaled.height
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val binary = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.CHARACTER_SET to "UTF-8",
            )
            MultiFormatReader().decode(binary, hints).text
        } catch (_: Exception) {
            null
        }
    }

    private fun readStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }
    }
}
