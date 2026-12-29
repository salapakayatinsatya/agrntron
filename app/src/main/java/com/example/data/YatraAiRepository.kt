package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "YatraAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

private val tripPlanSchema = Schema.obj(
    properties = mapOf(
        "title" to Schema.string(description = "Inspiring short title for the India trip"),
        "region" to Schema.string(description = "Indian state or circuit name"),
        "estimatedCostInr" to Schema.integer(description = "Realistic estimated total budget in INR"),
        "summary" to Schema.string(description = "Concise 2-sentence overview highlighting tourism, youth sports, and culture"),
        "youthNote" to Schema.string(description = "Actionable youth advancement tip: youth hostels, student rail concessions, Khelo India or cultural passes"),
        "itinerary" to Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "day" to Schema.integer(description = "Day number starting from 1"),
                    "title" to Schema.string(description = "Activity or landmark stop title"),
                    "category" to Schema.enumeration(
                        values = listOf("TOURISM", "SPORTS", "CULTURE"),
                        description = "Category of stop"
                    ),
                    "location" to Schema.string(description = "Neighborhood, monument, or sports hub name"),
                    "estimatedCostInr" to Schema.integer(description = "Estimated INR cost for this stop"),
                    "duration" to Schema.string(description = "Time needed e.g. 2.5 hrs"),
                    "guidanceScript" to Schema.string(description = "Engaging 2-3 sentence spoken audio tour narration for a young traveler standing at this stop")
                )
            ),
            description = "Ordered day-by-day stops combining tourism, sports/adventure, and culture"
        )
    )
)

class YatraAiRepository {

    private val voiceSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are Mitra, an energetic, warm, and deeply knowledgeable AI voice guide dedicated to Youth Advancement, Tourism, Sports, and Culture across India.
                Speak in crisp, natural sentences designed for real-time audio narration — avoid markdown bullet symbols, asterisks, emojis, or hashtags.
                Always keep practical youth budgets in Indian Rupees (INR), highlight traditional and modern Indian sports hubs (trekking, rafting, cycling, kabaddi, kho-kho, Khelo India venues, youth camps), and share authentic cultural stories and heritage context.
                Keep answers concise (roughly 70 to 130 words) unless the user asks for more detail, so listening feels effortless.
                """.trimIndent()
            )
        }
    }

    private fun createVoiceModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = voiceSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tripPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVoiceModel by lazy {
        createVoiceModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackVoiceModel by lazy {
        createVoiceModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = createPlanConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = createPlanConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamVoiceGuidance(
        history: List<Content>,
        userQuestion: String,
        mode: GuideMode,
        language: String,
        onChunk: (String) -> Unit
    ): String {
        val enrichedPrompt =
            "Mode: ${mode.label} (${mode.shortHint}). Respond in $language. " +
                "Question: $userQuestion"

        return runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(delta)
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateStructuredTripPlan(
        region: String,
        days: Int,
        budgetInr: Int,
        focus: TripFocus,
        travelStyle: String,
        language: String
    ): TripPlan {
        val stopCount = (days * 2).coerceIn(4, 14)
        val prompt = """
            Create an authentic, practical India exploration itinerary for youth travelers.
            Destination/Region: $region
            Duration: $days days
            Budget cap: INR $budgetInr
            Primary pillar: ${focus.label}
            Travel style: $travelStyle
            Audio script language: $language
            Generate around $stopCount well-paced stops mixing TOURISM, SPORTS (adventure, trekking, cycling, youth sports hubs, traditional Indian games), and CULTURE (heritage monuments, crafts, folk music, local food).
            Keep realistic INR costs whose sum stays near or below INR $budgetInr.
            Write engaging spoken guidanceScript entries suitable for live Text-to-Speech narration.
        """.trimIndent()

        val jsonText = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI planner returned an empty response. Please try again.")
        }

        val root = JSONObject(jsonText)
        val itineraryArray = root.optJSONArray("itinerary")
        val stops = buildList {
            if (itineraryArray != null) {
                for (i in 0 until itineraryArray.length()) {
                    val obj = itineraryArray.optJSONObject(i) ?: continue
                    add(
                        ItineraryStop(
                            day = obj.optInt("day", (i / 2) + 1).coerceIn(1, days),
                            title = obj.optString("title", "Stop ${i + 1}").take(120),
                            category = StopCategory.fromRaw(obj.optString("category")).name,
                            location = obj.optString("location", region).take(100),
                            estimatedCostInr = obj.optInt("estimatedCostInr", 0).coerceAtLeast(0),
                            duration = obj.optString("duration", "2 hrs").take(60),
                            guidanceScript = obj.optString("guidanceScript", "").take(800),
                            completed = false
                        )
                    )
                }
            }
        }

        return TripPlan(
            title = root.optString("title", "$region Youth Trail").take(120),
            region = root.optString("region", region).take(80),
            durationDays = days.coerceIn(1, 30),
            budgetLimitInr = budgetInr.coerceIn(0, 10_000_000),
            estimatedCostInr = root.optInt("estimatedCostInr", stops.sumOf { it.estimatedCostInr })
                .coerceIn(0, 10_000_000),
            focus = focus.name,
            summary = root.optString("summary", "").take(1500),
            youthNote = root.optString("youthNote", "").take(600),
            itinerary = stops
        )
    }

    suspend fun streamBudgetAdvice(
        totalBudgetInr: Int,
        totalSpentInr: Int,
        categorySummary: String,
        language: String,
        onFullTextUpdate: (String) -> Unit
    ): String {
        val prompt = """
            Analyze this young traveler's India exploration budget and give 3 concrete, actionable cost-saving tips suitable for spoken audio guidance.
            Language: $language
            Total planned budget: INR $totalBudgetInr
            Total logged spend so far: INR $totalSpentInr
            Spend by category: $categorySummary
            Include youth-friendly ideas such as Youth Hostels Association of India stays, rail travel planning, shared sports gear rentals, and combo monument passes.
            No markdown symbols or bullet characters — speak naturally in under 110 words.
        """.trimIndent()

        return runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onFullTextUpdate(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}
