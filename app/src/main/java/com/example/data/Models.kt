package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TripFocus(val label: String) {
    BALANCED("Balanced"),
    TOURISM("Tourism"),
    SPORTS("Youth Sports"),
    CULTURE("Culture");

    companion object {
        fun fromRaw(raw: String?): TripFocus =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: BALANCED
    }
}

enum class StopCategory(val label: String) {
    TOURISM("Tourism"),
    SPORTS("Sports"),
    CULTURE("Culture");

    companion object {
        fun fromRaw(raw: String?): StopCategory =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: TOURISM
    }
}

enum class ExpenseCategory(val label: String) {
    STAY("Stay"),
    TRANSPORT("Transport"),
    FOOD("Food"),
    SPORTS("Sports & Gear"),
    CULTURE("Culture & Entry"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: OTHER
    }
}

enum class GuideMode(val label: String, val shortHint: String) {
    TOUR_GUIDE("Tour Guide", "Routes, heritage stops & timing"),
    SPORTS_SCOUT("Sports Scout", "Treks, youth hubs & camps"),
    CULTURE_STORY("Culture Story", "Festivals, crafts & history"),
    BUDGET_COACH("Budget Coach", "INR savings & youth passes");

    companion object {
        fun fromRaw(raw: String?): GuideMode =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: TOUR_GUIDE
    }
}

@Keep
@IgnoreExtraProperties
data class ItineraryStop(
    val day: Int = 1,
    val title: String = "",
    val category: String = StopCategory.TOURISM.name,
    val location: String = "",
    val estimatedCostInr: Int = 0,
    val duration: String = "",
    val guidanceScript: String = "",
    val completed: Boolean = false
) {
    fun categoryEnum(): StopCategory = StopCategory.fromRaw(category)

    fun toMap(): Map<String, Any> = mapOf(
        "day" to day.coerceIn(1, 30),
        "title" to title.take(120),
        "category" to StopCategory.fromRaw(category).name,
        "location" to location.take(100),
        "estimatedCostInr" to estimatedCostInr.coerceIn(0, 10_000_000),
        "duration" to duration.take(60),
        "guidanceScript" to guidanceScript.take(800),
        "completed" to completed
    )
}

@Keep
@IgnoreExtraProperties
data class TripPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val region: String = "",
    val durationDays: Int = 3,
    val budgetLimitInr: Int = 15000,
    val estimatedCostInr: Int = 0,
    val focus: String = TripFocus.BALANCED.name,
    val summary: String = "",
    val youthNote: String = "",
    val itinerary: List<ItineraryStop> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun focusEnum(): TripFocus = TripFocus.fromRaw(focus)
}

@Keep
@IgnoreExtraProperties
data class BudgetExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amountInr: Int = 0,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class SavedGuide(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = GuideMode.TOUR_GUIDE.name,
    val script: String = "",
    val language: String = "English (IN)",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun modeEnum(): GuideMode = GuideMode.fromRaw(mode)
}

data class VoiceMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val mode: GuideMode = GuideMode.TOUR_GUIDE,
    val language: String = "English (IN)",
    val streaming: Boolean = false
)

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ActionState {
    data object Idle : ActionState
    data object Working : ActionState
    data class Error(val message: String) : ActionState
}
