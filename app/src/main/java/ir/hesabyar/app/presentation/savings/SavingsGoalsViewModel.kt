package ir.hesabyar.app.presentation.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.SavingsGoalCalculator
import ir.hesabyar.app.domain.analytics.SavingsGoalStatus
import ir.hesabyar.app.domain.analytics.SavingsSummary
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.SavingsGoalRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One savings goal, already reduced to what the list renders. */
data class SavingsGoalRow(
    val id: Long,
    val title: String,
    val targetRials: Long,
    val currentRials: Long,
    val remainingRials: Long,
    val progressPercent: Int,
    val progressFraction: Float,
    val deadline: JalaliDate?,
    val daysLeft: Long?,
    val weeklySuggestionRials: Long?,
    val isComplete: Boolean,
    val isOverdue: Boolean,
    val hasDeadline: Boolean,
)

data class SavingsGoalsUiState(
    val isLoading: Boolean = true,
    val goals: List<SavingsGoalRow> = emptyList(),
    val summary: SavingsSummary = SavingsSummary(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val privacyMode: Boolean = false,
)

/**
 * Savings goals ("قلک") with a weekly saving hint.
 *
 * Progress and the weekly suggestion are derived in [SavingsGoalCalculator]; the view model only
 * maps persisted goals to rows and forwards edits. Deadline is optional and stored as the start
 * of the chosen Jalali day.
 */
@HiltViewModel
class SavingsGoalsViewModel @Inject constructor(
    private val savingsGoalRepository: SavingsGoalRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<SavingsGoalsUiState> = combine(
        savingsGoalRepository.observeAll(),
        preferencesRepository.amountUnit,
        preferencesRepository.privacyMode,
    ) { goals, amountUnit, privacyMode ->
        val today = JalaliDate.today()
        val rows = goals
            .sortedBy { it.id }
            .map { goal -> goal.toRow(today) }
        SavingsGoalsUiState(
            isLoading = false,
            goals = rows,
            summary = SavingsGoalCalculator.summarize(goals),
            amountUnit = amountUnit,
            privacyMode = privacyMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavingsGoalsUiState(),
    )

    /** A zero [id] creates a goal; a positive id edits it. Deadline is optional. */
    fun saveGoal(
        id: Long,
        title: String,
        targetRials: Long,
        currentRials: Long,
        deadline: JalaliDate?,
    ) {
        val cleanTitle = title.trim()
        when {
            cleanTitle.isEmpty() -> {
                viewModelScope.launch { eventsFlow.emit("نام قلک را وارد کنید.") }
                return
            }
            targetRials <= 0L -> {
                viewModelScope.launch { eventsFlow.emit("مبلغ هدف باید بیشتر از صفر باشد.") }
                return
            }
            currentRials < 0L -> {
                viewModelScope.launch { eventsFlow.emit("مبلغ پس‌انداز نمی‌تواند منفی باشد.") }
                return
            }
            deadline != null && deadline < JalaliDate.today() -> {
                viewModelScope.launch { eventsFlow.emit("مهلت نمی‌تواند قبل از امروز باشد.") }
                return
            }
        }

        viewModelScope.launch {
            savingsGoalRepository.upsert(
                SavingsGoal(
                    id = id,
                    title = cleanTitle,
                    targetAmountRials = targetRials,
                    currentAmountRials = currentRials,
                    deadlineTimestamp = deadline?.startOfDayMillis(),
                ),
            )
            eventsFlow.emit(if (id == 0L) "قلک ساخته شد." else "قلک به‌روزرسانی شد.")
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            savingsGoalRepository.deleteById(id)
            eventsFlow.emit("قلک حذف شد.")
        }
    }

    /**
     * Adds [amountRials] on top of the goal's current savings — the quick presets
     * (100,000 / 1,000,000 Toman) and the free-form amount all come through here. Non-positive
     * values are rejected instead of silently moving the goal backwards.
     */
    fun addContribution(id: Long, amountRials: Long) {
        if (amountRials <= 0L) {
            viewModelScope.launch { eventsFlow.emit("مبلغ باید بیشتر از صفر باشد.") }
            return
        }
        viewModelScope.launch {
            savingsGoalRepository.addContribution(id, amountRials)
            eventsFlow.emit("مبلغ به قلک اضافه شد.")
        }
    }

    private fun SavingsGoal.toRow(today: JalaliDate): SavingsGoalRow {
        val status = SavingsGoalCalculator.status(this, today)
        return status.toRow()
    }

    private fun SavingsGoalStatus.toRow(): SavingsGoalRow = SavingsGoalRow(
        id = goal.id,
        title = goal.title,
        targetRials = goal.targetAmountRials,
        currentRials = goal.currentAmountRials,
        remainingRials = remainingRials,
        progressPercent = progressPercent,
        progressFraction = if (goal.targetAmountRials <= 0L) {
            0f
        } else {
            (goal.currentAmountRials.toDouble() / goal.targetAmountRials.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
        },
        deadline = goal.deadlineTimestamp?.let { JalaliDate.fromEpochMillis(it) },
        daysLeft = daysLeft,
        weeklySuggestionRials = weeklySuggestionRials,
        isComplete = isComplete,
        isOverdue = isOverdue,
        hasDeadline = goal.deadlineTimestamp != null,
    )
}
