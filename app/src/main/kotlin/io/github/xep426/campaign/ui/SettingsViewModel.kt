package io.github.xep426.campaign.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.xep426.campaign.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val dark: Boolean = true,
    val weeklyBudget: Int = SettingsRepository.DEFAULT_BUDGET,
) {
    /**
     * What one undertaking earns.
     *
     * Derived, never stored. The budget is the number with an opinion
     * behind it; this one is arithmetic, and keeping it as a second
     * setting would only let the two disagree.
     */
    val perSlot: Double get() = weeklyBudget.toDouble() / SettingsRepository.SLOTS_PER_WEEK
}

/**
 * Everything the settings sheet shows, and the palette the whole app wears.
 *
 * This was ThemeViewModel. It still carries the theme, and still sits
 * above [io.github.xep426.campaign.ui.theme.CampaignTheme] rather than
 * inside a screen, because the palette has to be known before the first
 * frame is drawn.
 *
 * [SharingStarted.Eagerly] on purpose: WhileSubscribed would hand out the
 * dusk default for a frame before DataStore answers, which a user who
 * chose daylight sees as a black flash at every launch.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val ui: StateFlow<SettingsUiState> = combine(
        settings.darkTheme,
        settings.weeklyBudget,
    ) { dark, budget ->
        SettingsUiState(dark = dark, weeklyBudget = budget)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(),
    )

    fun setDark(dark: Boolean) = viewModelScope.launch {
        settings.setDarkTheme(dark)
    }

    fun setWeeklyBudget(euros: Int) = viewModelScope.launch {
        settings.setWeeklyBudget(euros)
    }
}
