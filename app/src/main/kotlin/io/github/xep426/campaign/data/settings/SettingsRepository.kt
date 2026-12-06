package io.github.xep426.campaign.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "campaign_settings")

/**
 * What little the app stores that is not a campaign.
 *
 * It used to hold the hour the day turned, which was also the hour the
 * notification fired — one number doing two jobs on purpose. Both jobs
 * are gone: campaigns do not roll over, and without a rollover there is
 * nothing for an evening prompt to announce.
 *
 * What is left is the theme.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val store get() = context.settingsDataStore

    /**
     * Dusk or daylight.
     *
     * Stored rather than read from the system night flag, and that is the
     * point: the app has an opinion about which it wants (see
     * [io.github.xep426.campaign.ui.theme.CampaignTheme]) and a user who
     * runs their phone in light mode has not thereby asked this screen to
     * be white at night. Defaults to dusk.
     */
    val darkTheme: Flow<Boolean> = store.data.map { it[Keys.KEY_DARK] ?: true }

    suspend fun setDarkTheme(dark: Boolean) {
        store.edit { it[Keys.KEY_DARK] = dark }
    }

    /**
     * What a full week of this app is worth to you, in whole euros.
     *
     * THE ONE NUMBER YOU SET, and everything else falls out of it. A week
     * holds three slots, so a slot — one ordinary undertaking — is worth a
     * third of this. Storing the slot value instead would mean two numbers
     * that can contradict each other, and the budget is the one you
     * actually have an opinion about: it is money you are willing to spend
     * on yourself.
     *
     * 50 by default. Set it to what a good week is honestly worth; the app
     * cannot know, and guessing low makes the whole ledger feel like
     * pocket change.
     */
    val weeklyBudget: Flow<Int> = store.data.map { it[Keys.KEY_BUDGET] ?: DEFAULT_BUDGET }

    suspend fun setWeeklyBudget(euros: Int) {
        // Clamped rather than validated at the call site: a budget of zero
        // makes every reward unreachable, and the upper bound is only
        // there to stop a stray keystroke turning a week into a fortune.
        store.edit { it[Keys.KEY_BUDGET] = euros.coerceIn(3, 1000) }
    }

    companion object {
        const val DEFAULT_BUDGET = 50

        /** A week holds three slots; one slot is one ordinary undertaking. */
        const val SLOTS_PER_WEEK = 3
    }

    private object Keys {
        val KEY_DARK = booleanPreferencesKey("dark_theme")
        val KEY_BUDGET = intPreferencesKey("weekly_budget")
        // The end-of-day keys are gone with the notification. Their rows
        // may still sit in the store on an upgraded install; DataStore
        // ignores keys nothing reads, and clearing them would be a
        // migration written to tidy bytes nobody can see.
    }
}
