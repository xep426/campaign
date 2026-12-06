package io.github.xep426.campaign.ui.questlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.xep426.campaign.R
import io.github.xep426.campaign.data.settings.SettingsRepository
import io.github.xep426.campaign.domain.model.Campaign
import io.github.xep426.campaign.domain.model.Step
import io.github.xep426.campaign.domain.model.Week
import io.github.xep426.campaign.domain.repository.CampaignRepository
import io.github.xep426.campaign.domain.repository.StepRepository
import io.github.xep426.campaign.ui.UiMessage
import io.github.xep426.campaign.ui.uiMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class WeekUiState(
    val weekStart: LocalDate = Week.startOf(LocalDate.now()),
    /** What is in the week, climbers first. */
    val slotted: List<Step> = emptyList(),
    /** Unfinished and unslotted, most-avoided first. */
    val pool: List<Step> = emptyList(),
    val campaigns: List<Campaign> = emptyList(),
    val weeklyBudget: Int = SettingsRepository.DEFAULT_BUDGET,
) {
    val usedSlots: Int get() = slotted.sumOf { it.slots }
    val freeSlots: Int get() = (Week.SLOTS - usedSlots).coerceAtLeast(0)
    val slotValueCents: Int get() = Week.slotValueCents(weeklyBudget)

    /** Earned so far this week, in cents. */
    val earnedCents: Int get() = slotted.filter { it.completed }.sumOf { it.earnedCents }

    /** Everything done — the week is paid out. */
    val isSpent: Boolean get() = slotted.isNotEmpty() && slotted.all { it.completed }

    fun valueOf(step: Step): Int = step.slots * slotValueCents
}

/**
 * The week: three slots, and what they are worth.
 *
 * It replaced a questlog of three pinned campaigns, which replaced a list
 * of three daily tasks. The number survived all three because three is
 * what fits in a head; what changed is that the slots now pay.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuestlogViewModel @Inject constructor(
    private val steps: StepRepository,
    private val campaigns: CampaignRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    init {
        // Nothing else is awake to notice that a Monday passed, so the
        // week advances on launch. Cheap and idempotent when there is
        // nothing stranded.
        viewModelScope.launch { steps.rollOver(today.value) }
    }

    val ui: StateFlow<WeekUiState> = combine(
        today.flatMapLatest { steps.week(Week.startOf(it)) },
        steps.pool(),
        campaigns.active(),
        settings.weeklyBudget,
        today,
    ) { slotted, pool, active, budget, day ->
        WeekUiState(
            weekStart = Week.startOf(day),
            slotted = slotted,
            pool = pool,
            campaigns = active,
            weeklyBudget = budget,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeekUiState(),
    )

    fun refreshDate() = viewModelScope.launch {
        today.value = LocalDate.now()
        steps.rollOver(today.value)
    }

    fun finish(step: Step) = viewModelScope.launch {
        steps.finish(step.id, today.value, ui.value.weeklyBudget)
        _messages.tryEmit(uiMessage(R.string.msg_step_done, step.title))
    }

    fun unfinish(step: Step) = viewModelScope.launch {
        steps.unfinish(step.id)
    }

    fun slot(step: Step) = viewModelScope.launch {
        val placed = steps.slot(step.id, Week.startOf(today.value))
        if (!placed) _messages.tryEmit(uiMessage(R.string.msg_week_full))
    }

    fun unslot(step: Step) = viewModelScope.launch {
        steps.unslot(step.id)
    }

    fun strike(step: Step) = viewModelScope.launch {
        steps.delete(step.id)
        _messages.tryEmit(uiMessage(R.string.msg_struck, step.title))
    }

    fun add(title: String, campaignId: Long?) = viewModelScope.launch {
        steps.add(title, campaignId)
    }
}
