package com.example.core

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "GeminiCardGen"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiCardResult<out T> {
    data class Success<T>(val data: T) : AiCardResult<T>
    data class Error(val messageFa: String) : AiCardResult<Nothing>
}

data class GeneratedTaarofCard(val title: String, val scenario: String, val opener: String)
data class GeneratedLocationCard(val name: String, val hints: List<String>)
data class GeneratedHaftSangCard(
    val phrase: String,
    val category: String,
    val difficulty: Int,
    val tabooWords: List<String>,
)
data class GeneratedTwentyQCard(
    val answer: String,
    val category: String,
    val hints: List<String>,
)

class GeminiCardGenerator {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if (
                "app check" in msg ||
                "attestation" in msg ||
                "recaptcha" in msg ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)
            ) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun formatGeminiError(e: Exception, offlineFallback: String): String {
        val raw = e.message.orEmpty().lowercase()
        val detail = when {
            e is ResponseStoppedException || "max_tokens" in raw || "maxoutputtokens" in raw ->
                "پاسخ مدل نیمه‌تمام ماند (سقف توکن)؛ دوباره تلاش کنید."
            e is PromptBlockedException || "safety" in raw || "blocked" in raw ->
                "درخواست توسط فیلتر ایمنی متوقف شد؛ دوباره امتحان کنید."
            e is JSONException ->
                "پاسخ دریافتی قالب JSON معتبر نداشت؛ دوباره تلاش کنید."
            "app check" in raw || "403" in raw || "attestation" in raw || "recaptcha" in raw ->
                "خطای App Check (۴۰۳): کلید reCAPTCHA Android با این نسخه هم‌خوان نیست."
            "401" in raw || "unauthenticated" in raw ->
                "خطای احراز هویت (۴۰۱): پیکربندی Firebase یا App Check را بررسی کنید."
            "429" in raw || e is QuotaExceededException || "quota" in raw ->
                "محدودیت سهمیه (۴۲۹)؛ کمی بعد دوباره امتحان کنید."
            "503" in raw || "504" in raw || "overloaded" in raw || "unavailable" in raw ->
                "سرور شلوغ است (۵۰۳)؛ لحظه‌ای دیگر دوباره تلاش کنید."
            "400" in raw ->
                "درخواست نامعتبر (۴۰۰)."
            "unknownhost" in raw || "unable to resolve" in raw || "network" in raw || "connect" in raw || "ssl" in raw ->
                "اتصال به سرورهای Google برقرار نشد (اینترنت یا محدودیت شبکه را بررسی کنید)."
            else -> {
                val typeName = e::class.simpleName.orEmpty().ifBlank { "Error" }
                val snippet = e.localizedMessage?.trim()?.take(90)?.takeIf { it.isNotBlank() }
                if (snippet != null) "خطا ($typeName): $snippet"
                else "اتصال به Gemini برقرار نشد ($typeName)."
            }
        }
        return "$detail $offlineFallback"
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private val taarofSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short funny Persian title (2-4 words)"),
            "scenario" to Schema.string(description = "Funny clean Iranian taarof situation in colloquial Persian"),
            "opener" to Schema.string(description = "A witty colloquial Persian opening line to start the taarof battle"),
        )
    )

    private fun taarofConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = taarofSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTaarof by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = taarofConfig(ThinkingLevel.LOW))
    }
    private val fallbackTaarof by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = taarofConfig(ThinkingLevel.MINIMAL))
    }

    private val proverbSchema = Schema.obj(
        properties = mapOf(
            "phrase" to Schema.string(description = "A famous, clean Iranian proverb or colloquial idiom suitable for pantomime"),
        )
    )

    private fun proverbConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = proverbSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryProverb by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = proverbConfig(ThinkingLevel.LOW))
    }
    private val fallbackProverb by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = proverbConfig(ThinkingLevel.MINIMAL))
    }

    private val locationSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "A recognizable Iranian everyday place for a spyfall-style party game"),
            "hints" to Schema.array(
                items = Schema.string(),
                description = "3 short clean subtle clues about this place in Persian"
            ),
        )
    )

    private fun locationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = locationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryLocation by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = locationConfig(ThinkingLevel.LOW))
    }
    private val fallbackLocation by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = locationConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateTaarofScenario(): AiCardResult<GeneratedTaarofCard> {
        val prompt = """
            یک سناریوی جدید، بامزه و کاملاً ایرانی برای بازی دورهمی «نبرد تعارف» بساز.
            قواعد: طنز دوستانه و محاوره‌ای، کاملاً بی‌خطر، بدون هیچ شوخی قومی، مذهبی، سیاسی، جنسی یا الکل.
            خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryTaarof, fallbackTaarof) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ می‌توانید با کارت‌های آفلاین ادامه دهید.")
            }
            val obj = JSONObject(jsonText)
            AiCardResult.Success(
                GeneratedTaarofCard(
                    title = obj.getString("title").trim(),
                    scenario = obj.getString("scenario").trim(),
                    opener = obj.getString("opener").trim(),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Taarof generation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ بازی آفلاین آماده است.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating taarof card", e)
            AiCardResult.Error(formatGeminiError(e, "از بانک کارت‌های داخلی استفاده کنید."))
        }
    }

    suspend fun generateProverb(existingSamples: List<String>): AiCardResult<String> {
        val avoid = existingSamples.takeLast(12).joinToString("، ")
        val prompt = """
            یک ضرب‌المثل یا اصطلاح اصیل و بامزه ایرانی که برای پانتومیم مناسب و قابل اجرا باشد پیشنهاد بده.
            تکراری نباشد و شبیه این‌ها نباشد: $avoid
            بدون هیچ شوخی قومی، مذهبی، سیاسی، جنسی یا الکل.
            خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryProverb, fallbackProverb) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ کارت‌های آفلاین در دسترس‌اند.")
            }
            val phrase = JSONObject(jsonText).getString("phrase").trim()
            if (phrase.isEmpty()) AiCardResult.Error("متن خالی برگشت؛ دوباره تلاش کنید.")
            else AiCardResult.Success(phrase)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Proverb generation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ می‌توانید آفلاین ادامه دهید.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating proverb card", e)
            AiCardResult.Error(formatGeminiError(e, "بازی آفلاین فعال است."))
        }
    }

    suspend fun generateLocation(): AiCardResult<GeneratedLocationCard> {
        val prompt = """
            یک مکان روزمره و کاملاً ایرانی و خنده‌دار برای بازی «مهمون ناخونده» (شبیه اسپای‌فال) بساز که همه بشناسند.
            سه سرنخ کوتاه و غیرمستقیم هم بده. بدون شوخی قومی، مذهبی، سیاسی، جنسی یا الکل.
            خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryLocation, fallbackLocation) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ کارت‌های آفلاین آماده‌اند.")
            }
            val obj = JSONObject(jsonText)
            val name = obj.getString("name").trim()
            val arr = obj.getJSONArray("hints")
            val hints = (0 until arr.length()).map { arr.getString(it).trim() }.filter { it.isNotEmpty() }
            AiCardResult.Success(GeneratedLocationCard(name = name, hints = hints))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Location generation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ بازی آفلاین آماده است.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating location card", e)
            AiCardResult.Error(formatGeminiError(e, "بانک آفلاین فعال است."))
        }
    }

    private val hafezSchema = Schema.obj(
        properties = mapOf(
            "interpretation" to Schema.string(
                description = "A witty, warm, clean, colloquial Persian humorous interpretation (2-3 short sentences) of this Hafez couplet"
            ),
        )
    )

    private fun hafezConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = hafezSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryHafez by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = hafezConfig(ThinkingLevel.LOW))
    }
    private val fallbackHafez by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = hafezConfig(ThinkingLevel.MINIMAL))
    }

    private val crazyCatsSchema = Schema.obj(
        properties = mapOf(
            "categories" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 hilarious, original, clean Iranian Esm-Famil crazy categories in colloquial Persian"
            ),
        )
    )

    private fun crazyCatsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = crazyCatsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCrazyCats by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = crazyCatsConfig(ThinkingLevel.LOW))
    }
    private val fallbackCrazyCats by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = crazyCatsConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateHafezInterpretation(firstLine: String, secondLine: String): AiCardResult<String> {
        val prompt = """
            برای این بیت اصیل حافظ یک «تعبیر طنز و خودمونیِ دورهمی» در ۲ تا ۳ جمله‌ی کوتاه و بانمک به فارسی محاوره‌ای بنویس:
            $firstLine
            $secondLine
            بدون هیچ شوخی قومی، مذهبی، سیاسی، جنسی یا الکل. خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryHafez, fallbackHafez) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ می‌توانید خودتان تعبیر خنده‌دار بگویید.")
            }
            val interpretation = JSONObject(jsonText).getString("interpretation").trim()
            if (interpretation.isEmpty()) AiCardResult.Error("متن تعبیر خالی برگشت؛ دوباره تلاش کنید.")
            else AiCardResult.Success(interpretation)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Hafez interpretation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ فال و بازی آفلاین آماده است.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating Hafez interpretation", e)
            AiCardResult.Error(formatGeminiError(e, "تعبیر خنده‌دار را جمع بگوید!"))
        }
    }

    suspend fun generateCrazyCategories(): AiCardResult<List<String>> {
        val prompt = """
            دقیقاً ۳ دسته‌ی جدید، عجیب، بامزه و کاملاً ایرانی برای بازی «اسم‌وفامیل انفجاری» بساز (شبیه «بهانه‌ی دیر رسیدن به مهمونی» یا «چیزی که ته کیف مامان پیدا می‌شه»).
            بدون شوخی قومی، مذهبی، سیاسی، جنسی یا الکل. خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryCrazyCats, fallbackCrazyCats) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ دسته‌های آفلاین فعال‌اند.")
            }
            val arr = JSONObject(jsonText).getJSONArray("categories")
            val list = (0 until arr.length()).map { arr.getString(it).trim() }.filter { it.isNotEmpty() }.take(3)
            if (list.size < 3) AiCardResult.Error("تعداد دسته‌ها کامل نبود؛ دوباره امتحان کنید.")
            else AiCardResult.Success(list)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Crazy categories timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ دسته‌های داخلی در دسترس‌اند.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating crazy categories", e)
            AiCardResult.Error(formatGeminiError(e, "بازی آفلاین آماده است."))
        }
    }

    private val haftSangSchema = Schema.obj(
        properties = mapOf(
            "phrase" to Schema.string(description = "A hilarious, clean Iranian word/phrase/idiom/scene great for pantomime or taboo"),
            "category" to Schema.string(description = "One short Persian category: غذا، مکان، اشیا، شغل، موقعیت، فیلم و هنر، یا ضرب‌المثل"),
            "difficulty" to Schema.integer(description = "1 for easy, 2 for medium, 3 for hard"),
            "tabooWords" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 forbidden single words in Persian related to the phrase"
            ),
        )
    )

    private fun haftSangConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = haftSangSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryHaftSang by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = haftSangConfig(ThinkingLevel.LOW))
    }
    private val fallbackHaftSang by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = haftSangConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateHaftSangCard(): AiCardResult<GeneratedHaftSangCard> {
        val prompt = """
            یک کارت جدید، بامزه و کاملاً ایرانی برای بازی دورهمی «هفت‌سنگِ پیشرفته» (ترکیب پانتومیم و تابو) بساز.
            شامل عبارت، دسته‌بندی، سختی (۱ تا ۳) و دقیقاً ۳ کلمه‌ی ممنوعه باشد.
            کاملاً بی‌خطر، بدون شوخی قومی، مذهبی، سیاسی، جنسی یا الکل. خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryHaftSang, fallbackHaftSang) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ کارت‌های آفلاین هفت‌سنگ آماده‌اند.")
            }
            val obj = JSONObject(jsonText)
            val phrase = obj.getString("phrase").trim()
            val category = obj.optString("category", "موقعیت").trim().ifEmpty { "موقعیت" }
            val difficulty = obj.optInt("difficulty", 2).coerceIn(1, 3)
            val arr = obj.getJSONArray("tabooWords")
            val tabooWords = (0 until arr.length()).map { arr.getString(it).trim() }.filter { it.isNotEmpty() }.take(3)
            if (phrase.isEmpty()) AiCardResult.Error("متن کارت خالی برگشت؛ دوباره تلاش کنید.")
            else AiCardResult.Success(GeneratedHaftSangCard(phrase, category, difficulty, tabooWords))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "HaftSang generation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ بازی آفلاین آماده است.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating HaftSang card", e)
            AiCardResult.Error(formatGeminiError(e, "از بانک کارت‌های داخلی استفاده کنید."))
        }
    }

    private val twentyQSchema = Schema.obj(
        properties = mapOf(
            "answer" to Schema.string(description = "A recognizable Iranian everyday object, food, place, or traditional item for 20 Questions"),
            "category" to Schema.string(description = "Short Persian category like غذا، اشیای ایرانی، مکان ایرانی، وسایل خانه، سوغات"),
            "hints" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 progressive hints from subtle to easier in colloquial Persian"
            ),
        )
    )

    private fun twentyQConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = twentyQSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTwentyQ by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = twentyQConfig(ThinkingLevel.LOW))
    }
    private val fallbackTwentyQ by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = twentyQConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateTwentyQItem(): AiCardResult<GeneratedTwentyQCard> {
        val prompt = """
            یک مورد جدید، بامزه و کاملاً ایرانی برای بازی «بیست‌سؤالی» بساز (غذا، شیء خانگی، مکان یا سنت ایرانی).
            شامل جواب، دسته‌بندی و دقیقاً ۳ سرنخِ مرحله‌ای (از سخت به آسان) باشد.
            کاملاً بی‌خطر، بدون شوخی قومی، مذهبی، سیاسی، جنسی یا الکل. خروجی فقط JSON مطابق اسکیما باشد.
        """.trimIndent()
        return try {
            val jsonText = runWithFallback(primaryTwentyQ, fallbackTwentyQ) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonText.isBlank()) {
                return AiCardResult.Error("پاسخی دریافت نشد؛ کارت‌های آفلاین آماده‌اند.")
            }
            val obj = JSONObject(jsonText)
            val answer = obj.getString("answer").trim()
            val category = obj.optString("category", "اشیای ایرانی").trim().ifEmpty { "اشیای ایرانی" }
            val arr = obj.getJSONArray("hints")
            val hints = (0 until arr.length()).map { arr.getString(it).trim() }.filter { it.isNotEmpty() }.take(3)
            if (answer.isEmpty() || hints.isEmpty()) AiCardResult.Error("کارت ناقص برگشت؛ دوباره تلاش کنید.")
            else AiCardResult.Success(GeneratedTwentyQCard(answer, category, hints))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "20Q generation timed out", e)
            AiCardResult.Error("زمان درخواست تمام شد؛ بانک داخلی فعال است.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating 20Q card", e)
            AiCardResult.Error(formatGeminiError(e, "بازی آفلاین آماده است."))
        }
    }
}
