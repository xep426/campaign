package io.github.xep426.campaign.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.xep426.campaign.data.settings.SettingsRepository
import io.github.xep426.campaign.domain.model.Campaign
import io.github.xep426.campaign.domain.repository.StepRepository
import io.github.xep426.campaign.domain.model.Week
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * One row of the widget: a pinned campaign and what it wants next.
 *
 * [stepId] is what makes the row actionable — [ToggleTaskAction] gets
 * nothing but an ActionParameters bundle across the process boundary, so
 * the row has to carry the identity of the thing it will write to. It is
 * null when the campaign has no open step, and the row then opens the app
 * instead, because there is nothing to tick.
 */
data class WidgetSlot(
    val stepId: Long,
    val stepTitle: String,
    val campaignTitle: String?,
    val slots: Int,
    val completed: Boolean,
    val valueCents: Int,
)

/**
 * Hilt cannot inject a Glance widget — it is constructed by the framework,
 * not by us — so the graph is reached through an entry point instead.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun stepRepository(): StepRepository
    fun settingsRepository(): SettingsRepository
}

/**
 * This week, positioned.
 *
 * Index is the place, so a free one still draws as a gap — the card shows
 * the same three places the app does, or the two surfaces disagree about
 * how much of the week is spent.
 *
 * An undertaking that has climbed the ladder occupies more than one
 * place, and takes them here too. A card that showed it as one row would
 * be hiding exactly the thing the escalation is for.
 */
fun weekSlotsFlow(context: Context, today: LocalDate): Flow<List<WidgetSlot?>> {
    val entry = EntryPointAccessors
        .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

    return combine(
        entry.stepRepository().week(Week.startOf(today)),
        entry.settingsRepository().weeklyBudget,
    ) { steps, budget ->
        val slotValue = Week.slotValueCents(budget)
        val places = ArrayList<WidgetSlot?>(Week.SLOTS)
        for (step in steps) {
            val slot = WidgetSlot(
                stepId = step.id,
                stepTitle = step.title,
                campaignTitle = step.campaignTitle,
                slots = step.slots,
                completed = step.completed,
                valueCents = step.slots * slotValue,
            )
            // One entry per place it occupies, so the card is as full as
            // the week is. Repeats are drawn as one taller row.
            repeat(step.slots) { places += slot }
        }
        while (places.size < Week.SLOTS) places += null
        places.take(Week.SLOTS)
    }
}

/** First emission only, for the frame drawn before the flow is collected. */
suspend fun loadWeekSlots(context: Context, today: LocalDate): List<WidgetSlot?> =
    weekSlotsFlow(context, today).first()

/**
 * Manifest-registered entry point — the system talks to this receiver;
 * Glance renders [CampaignWidget].
 */
class CampaignWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CampaignWidget()
}
