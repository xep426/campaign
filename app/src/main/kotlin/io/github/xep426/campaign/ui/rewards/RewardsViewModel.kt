package io.github.xep426.campaign.ui.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.xep426.campaign.R
import io.github.xep426.campaign.domain.model.Ledger
import io.github.xep426.campaign.domain.model.Reward
import io.github.xep426.campaign.domain.repository.RewardRepository
import io.github.xep426.campaign.ui.UiMessage
import io.github.xep426.campaign.ui.uiMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RewardsUiState(
    val ledger: Ledger = Ledger(),
    val wanted: List<Reward> = emptyList(),
    val redeemed: List<Reward> = emptyList(),
)

/**
 * The half of the app that gives something back.
 *
 * It replaced History, which listed what you had ticked off. A list of
 * things you ticked off is a receipt; a list of things you earned is a
 * reason. Same events, and only one of them is worth opening.
 */
@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val rewards: RewardRepository,
) : ViewModel() {

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    val ui: StateFlow<RewardsUiState> = combine(
        rewards.ledger(),
        rewards.wanted(),
        rewards.redeemed(),
    ) { ledger, wanted, redeemed ->
        RewardsUiState(ledger = ledger, wanted = wanted, redeemed = redeemed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RewardsUiState(),
    )

    fun add(title: String, priceCents: Int) = viewModelScope.launch {
        rewards.add(title, priceCents, LocalDate.now())
    }

    fun redeem(reward: Reward) = viewModelScope.launch {
        val bought = rewards.redeem(reward.id, LocalDate.now())
        _messages.tryEmit(
            if (bought) uiMessage(R.string.msg_redeemed, reward.title)
            else uiMessage(R.string.msg_not_enough)
        )
    }

    fun unredeem(reward: Reward) = viewModelScope.launch {
        rewards.unredeem(reward.id)
    }

    fun delete(reward: Reward) = viewModelScope.launch {
        rewards.delete(reward.id)
    }
}
