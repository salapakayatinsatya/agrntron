package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AudioGuidanceManager
import com.example.core.AudioStatus
import com.example.data.ActionState
import com.example.data.BudgetExpense
import com.example.data.DataUiState
import com.example.data.ExpenseCategory
import com.example.data.GuideMode
import com.example.data.ItineraryStop
import com.example.data.SavedGuide
import com.example.data.TripFocus
import com.example.data.TripPlan
import com.example.data.VoiceMessage
import com.example.data.YatraAiRepository
import com.example.data.YatraRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "YatraViewModel"

class YatraViewModel(
    private val repository: YatraRepository,
    private val aiRepository: YatraAiRepository,
    val audioManager: AudioGuidanceManager
) : ViewModel() {

    val audioStatus: StateFlow<AudioStatus> = audioManager.status

    val tripsState: StateFlow<DataUiState<List<TripPlan>>> = repository.observeTrips()
        .map<List<TripPlan>, DataUiState<List<TripPlan>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Unable to load trips right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val expensesState: StateFlow<DataUiState<List<BudgetExpense>>> = repository.observeExpenses()
        .map<List<BudgetExpense>, DataUiState<List<BudgetExpense>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Unable to load expenses right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val guidesState: StateFlow<DataUiState<List<SavedGuide>>> = repository.observeGuides()
        .map<List<SavedGuide>, DataUiState<List<SavedGuide>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Unable to load saved guides right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private val _voiceMessages = MutableStateFlow(
        listOf(
            VoiceMessage(
                id = "welcome",
                fromUser = false,
                text = "Namaste! I am Mitra, your AI voice guide for India. Tap the mic or type to plan tourism, youth sports trails, cultural experiences, and smart INR budgets with live audio guidance.",
                mode = GuideMode.TOUR_GUIDE
            )
        )
    )
    val voiceMessages: StateFlow<List<VoiceMessage>> = _voiceMessages.asStateFlow()

    private val _voiceMode = MutableStateFlow(GuideMode.TOUR_GUIDE)
    val voiceMode: StateFlow<GuideMode> = _voiceMode.asStateFlow()

    private val _selectedLanguage = MutableStateFlow("English (IN)")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _planActionState = MutableStateFlow<ActionState>(ActionState.Idle)
    val planActionState: StateFlow<ActionState> = _planActionState.asStateFlow()

    private val _selectedTripId = MutableStateFlow<String?>(null)
    val selectedTripId: StateFlow<String?> = _selectedTripId.asStateFlow()

    private val _budgetAdvice = MutableStateFlow("")
    val budgetAdvice: StateFlow<String> = _budgetAdvice.asStateFlow()

    private val _budgetAdviceState = MutableStateFlow<ActionState>(ActionState.Idle)
    val budgetAdviceState: StateFlow<ActionState> = _budgetAdviceState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    fun setVoiceMode(mode: GuideMode) {
        _voiceMode.value = mode
    }

    fun setLanguage(language: String) {
        _selectedLanguage.value = language
        audioManager.setLanguage(language)
    }

    fun selectTrip(tripId: String?) {
        _selectedTripId.value = tripId
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearVoiceError() {
        _voiceError.value = null
        audioManager.clearError()
    }

    fun clearPlanActionError() {
        if (_planActionState.value is ActionState.Error) {
            _planActionState.value = ActionState.Idle
        }
    }

    fun startVoiceListening() {
        _voiceError.value = null
        audioManager.startListening(
            languageLabel = _selectedLanguage.value,
            onFinalResult = { spokenText ->
                sendVoicePrompt(spokenText)
            },
            onError = { err ->
                _voiceError.value = err
            }
        )
    }

    fun stopVoiceListening() {
        audioManager.stopListening()
    }

    fun sendVoicePrompt(rawPrompt: String) {
        val question = rawPrompt.trim()
        if (question.isBlank() || _isAiThinking.value) return

        val mode = _voiceMode.value
        val language = _selectedLanguage.value
        _voiceError.value = null
        audioManager.stopSpeaking()

        val userMsg = VoiceMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = question,
            mode = mode,
            language = language
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = VoiceMessage(
            id = assistantMsgId,
            fromUser = false,
            text = "",
            mode = mode,
            language = language,
            streaming = true
        )

        _voiceMessages.value = _voiceMessages.value + userMsg + assistantPlaceholder
        _isAiThinking.value = true

        viewModelScope.launch {
            val sentenceBuffer = StringBuilder()
            try {
                val reply = aiRepository.streamVoiceGuidance(
                    history = chatHistory.toList(),
                    userQuestion = question,
                    mode = mode,
                    language = language,
                    onChunk = { delta ->
                        _isAiThinking.value = false
                        _voiceMessages.value = _voiceMessages.value.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = msg.text + delta, streaming = true)
                            } else msg
                        }
                        sentenceBuffer.append(delta)
                        val flushed = flushCompleteSentences(sentenceBuffer)
                        flushed.forEach { sentence ->
                            audioManager.enqueueSentence(sentence, title = mode.label)
                        }
                    }
                )
                val remainder = sentenceBuffer.toString().trim()
                if (remainder.isNotBlank()) {
                    audioManager.enqueueSentence(remainder, title = mode.label)
                }

                if (reply.isBlank()) {
                    _voiceMessages.value = _voiceMessages.value.filterNot { it.id == assistantMsgId }
                    _voiceError.value = "The voice guide returned an empty response. Please try again."
                } else {
                    _voiceMessages.value = _voiceMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = reply, streaming = false) else msg
                    }
                    chatHistory.add(content("user") { text(question) })
                    chatHistory.add(content("model") { text(reply) })
                    if (chatHistory.size > 16) {
                        chatHistory.removeAt(0)
                        chatHistory.removeAt(0)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI timed out", e)
                _voiceMessages.value = _voiceMessages.value.filterNot { it.id == assistantMsgId }
                _voiceError.value = "Voice response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI failed", e)
                _voiceMessages.value = _voiceMessages.value.filterNot { it.id == assistantMsgId }
                _voiceError.value = e.localizedMessage ?: "Unable to reach Mitra AI right now."
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    private fun flushCompleteSentences(buffer: StringBuilder): List<String> {
        val ready = mutableListOf<String>()
        while (true) {
            val content = buffer.toString()
            val match = Regex("[.!?।]\\s").find(content) ?: break
            val end = match.range.last + 1
            val sentence = content.substring(0, end).trim()
            if (sentence.length >= 12) {
                ready.add(sentence)
                buffer.delete(0, end)
            } else {
                break
            }
        }
        return ready
    }

    fun generateAndSaveTrip(
        region: String,
        days: Int,
        budgetInr: Int,
        focus: TripFocus,
        travelStyle: String,
        speakOverview: Boolean = true,
        onSaved: (String) -> Unit = {}
    ) {
        if (_planActionState.value is ActionState.Working) return
        val cleanRegion = region.trim()
        if (cleanRegion.isBlank()) {
            _planActionState.value = ActionState.Error("Please enter an Indian city, state, or circuit.")
            return
        }

        _planActionState.value = ActionState.Working
        viewModelScope.launch {
            try {
                val plan = aiRepository.generateStructuredTripPlan(
                    region = cleanRegion,
                    days = days,
                    budgetInr = budgetInr,
                    focus = focus,
                    travelStyle = travelStyle,
                    language = _selectedLanguage.value
                )
                val saveResult = repository.saveTrip(plan)
                saveResult.fold(
                    onSuccess = { tripId ->
                        _planActionState.value = ActionState.Idle
                        _selectedTripId.value = tripId
                        _toastMessage.value = "Saved \"${plan.title}\""
                        if (speakOverview) {
                            audioManager.speakNow(
                                text = "Your plan ${plan.title} for ${plan.durationDays} days is ready. ${plan.summary} Estimated cost is ${plan.estimatedCostInr} rupees.",
                                title = plan.title
                            )
                        }
                        onSaved(tripId)
                    },
                    onFailure = { error ->
                        _planActionState.value = ActionState.Error(
                            error.localizedMessage ?: "Generated plan could not be saved."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Trip planning timed out", e)
                _planActionState.value = ActionState.Error("Planning timed out. Try a shorter duration or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trip planning failed", e)
                _planActionState.value = ActionState.Error(
                    e.localizedMessage ?: "Could not generate trip plan right now."
                )
            }
        }
    }

    fun toggleStopCompleted(trip: TripPlan, stopIndex: Int) {
        val updated = trip.itinerary.mapIndexed { idx, stop ->
            if (idx == stopIndex) stop.copy(completed = !stop.completed) else stop
        }
        viewModelScope.launch {
            repository.updateTripItinerary(trip.id, updated).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not update stop status."
            }
        }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            repository.deleteTrip(tripId).fold(
                onSuccess = {
                    if (_selectedTripId.value == tripId) _selectedTripId.value = null
                    _toastMessage.value = "Trip removed."
                },
                onFailure = { err ->
                    _toastMessage.value = err.localizedMessage ?: "Could not delete trip."
                }
            )
        }
    }

    fun addExpense(
        tripId: String,
        title: String,
        category: ExpenseCategory,
        amountInr: Int,
        note: String?
    ) {
        viewModelScope.launch {
            repository.addExpense(tripId, title, category, amountInr, note).fold(
                onSuccess = { _toastMessage.value = "Logged ₹$amountInr for $title." },
                onFailure = { err -> _toastMessage.value = err.localizedMessage ?: "Could not log expense." }
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not remove expense."
            }
        }
    }

    fun saveGuideTip(message: VoiceMessage) {
        val snippetTitle = message.text
            .split(Regex("[.!?]"))
            .firstOrNull()
            ?.trim()
            ?.take(60)
            ?.ifBlank { "${message.mode.label} Tip" }
            ?: "${message.mode.label} Tip"
        viewModelScope.launch {
            repository.saveGuide(snippetTitle, message.mode, message.text, message.language).fold(
                onSuccess = { _toastMessage.value = "Saved tip to your audio library." },
                onFailure = { err -> _toastMessage.value = err.localizedMessage ?: "Could not save tip." }
            )
        }
    }

    fun deleteGuide(guideId: String) {
        viewModelScope.launch {
            repository.deleteGuide(guideId).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not delete guide."
            }
        }
    }

    fun generateBudgetAdvice(totalBudgetInr: Int, expenses: List<BudgetExpense>) {
        if (_budgetAdviceState.value is ActionState.Working) return
        val totalSpent = expenses.sumOf { it.amountInr }
        val summary = if (expenses.isEmpty()) {
            "No expenses logged yet."
        } else {
            expenses.groupBy { it.categoryEnum().label }
                .entries
                .joinToString(", ") { (label, list) -> "$label: INR ${list.sumOf { it.amountInr }}" }
        }

        _budgetAdviceState.value = ActionState.Working
        _budgetAdvice.value = ""
        viewModelScope.launch {
            try {
                val advice = aiRepository.streamBudgetAdvice(
                    totalBudgetInr = totalBudgetInr,
                    totalSpentInr = totalSpent,
                    categorySummary = summary,
                    language = _selectedLanguage.value,
                    onFullTextUpdate = { text -> _budgetAdvice.value = text }
                )
                if (advice.isNotBlank()) {
                    _budgetAdviceState.value = ActionState.Idle
                    audioManager.speakNow(advice, title = "Budget Coach")
                } else {
                    _budgetAdviceState.value = ActionState.Error("No advice returned. Please retry.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Budget advice timed out", e)
                _budgetAdviceState.value = ActionState.Error("Budget analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Budget advice failed", e)
                _budgetAdviceState.value = ActionState.Error(
                    e.localizedMessage ?: "Could not analyze budget right now."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
