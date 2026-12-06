package io.github.xep426.campaign.ui.questlog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.xep426.campaign.R
import io.github.xep426.campaign.domain.model.Step
import io.github.xep426.campaign.domain.model.Week
import io.github.xep426.campaign.ui.components.CompletionMark
import io.github.xep426.campaign.ui.components.Eyebrow
import io.github.xep426.campaign.ui.components.GhostAction
import io.github.xep426.campaign.ui.components.euros
import io.github.xep426.campaign.ui.theme.AppColors
import io.github.xep426.campaign.ui.theme.MonoMeta
import io.github.xep426.campaign.ui.theme.ScreenPadding
import io.github.xep426.campaign.ui.theme.SpaceLg
import io.github.xep426.campaign.ui.theme.SpaceMd
import io.github.xep426.campaign.ui.theme.SpaceSm
import io.github.xep426.campaign.ui.theme.SpaceXl
import java.util.Locale

/**
 * The week: three slots, and what finishing them is worth.
 *
 * THE ESCALATION IS THE WHOLE DESIGN and it is drawn rather than
 * announced. An undertaking left undone comes back taking two slots, then
 * three — so by its third week there is physically no room beside it. The
 * app never says "you have been avoiding this"; the week simply has
 * nothing else in it, which is the same sentence without the tone.
 *
 * Because the slots it takes are also what it pays, the dreaded thing is
 * worth the most. That is the point: the app pays for overcoming, not for
 * size.
 */
@Composable
fun QuestlogScreen(
    state: WeekUiState,
    onFinish: (Step) -> Unit,
    onUnfinish: (Step) -> Unit,
    onUnslot: (Step) -> Unit,
    onStrike: (Step) -> Unit,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = SpaceLg,
            bottom = SpaceXl,
        ),
        verticalArrangement = Arrangement.spacedBy(SpaceSm),
    ) {
        item {
            Column {
                Eyebrow(
                    stringResource(
                        R.string.week_earned,
                        euros(state.earnedCents),
                        euros(Week.SLOTS * state.slotValueCents),
                    ),
                    if (state.isSpent) AppColors.sage else AppColors.muted,
                )
                Spacer(Modifier.height(SpaceSm))
                Text(
                    text = stringResource(R.string.week_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.paper,
                )
                Spacer(Modifier.height(SpaceLg))
            }
        }

        items(state.slotted, key = { it.id }) { step ->
            SlotCard(
                step = step,
                valueCents = state.valueOf(step),
                onFinish = { onFinish(step) },
                onUnfinish = { onUnfinish(step) },
                onUnslot = { onUnslot(step) },
                onStrike = { onStrike(step) },
            )
        }

        // Free places are drawn, not omitted. An empty one says the limit
        // exists and that you have not spent it; leaving it out would make
        // a full week and a bare week look like the same screen with
        // different amounts of content.
        items(state.freeSlots) {
            EmptySlot(
                valueCents = state.slotValueCents,
                hasPool = state.pool.isNotEmpty(),
                onClick = onPick,
            )
        }
    }
}

@Composable
private fun SlotCard(
    step: Step,
    valueCents: Int,
    onFinish: () -> Unit,
    onUnfinish: () -> Unit,
    onUnslot: () -> Unit,
    onStrike: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surfaceCard, RoundedCornerShape(16.dp))
            .border(
                1.dp,
                // A climber wears an ember edge. It is the only difference
                // between one slot and three that you can see without
                // reading, and the one worth seeing.
                if (step.level > 0) AppColors.ember.copy(alpha = 0.45f) else AppColors.line,
                RoundedCornerShape(16.dp),
            )
            // Height follows the slots it occupies, so a thing that eats
            // the week looks like it eats the week.
            .padding(vertical = SpaceMd + (SpaceLg * (step.slots - 1)), horizontal = SpaceMd),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clickable { if (step.completed) onUnfinish() else onFinish() }
                    .padding(end = 13.dp, top = 4.dp, bottom = 4.dp)
            ) {
                CompletionMark(completed = step.completed)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (step.completed) AppColors.muted else AppColors.paper,
                )
                step.campaignTitle?.let {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = it.uppercase(Locale.getDefault()),
                        style = MonoMeta,
                        color = AppColors.muted,
                    )
                }
            }
            Spacer(Modifier.width(SpaceSm))
            Text(
                text = euros(valueCents),
                style = MaterialTheme.typography.titleMedium,
                color = if (step.completed) AppColors.sage else AppColors.ember,
            )
            Box {
                Text(
                    text = "⋯",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.muted,
                    modifier = Modifier
                        .clickable { menuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!step.completed) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.week_unslot)) },
                            onClick = { menuOpen = false; onUnslot() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.week_strike)) },
                        onClick = { menuOpen = false; onStrike() },
                    )
                }
            }
        }

        if (step.level > 0) {
            Spacer(Modifier.height(SpaceSm))
            Text(
                text = pluralStringResource(
                    R.plurals.week_carried,
                    step.level,
                    step.level,
                    step.slots,
                ).uppercase(Locale.getDefault()),
                style = MonoMeta,
                color = AppColors.ember,
            )
        }
    }
}

@Composable
private fun EmptySlot(valueCents: Int, hasPool: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppColors.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(SpaceMd),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostAction(
                text = stringResource(
                    if (hasPool) R.string.week_pick else R.string.week_pick_first
                ),
                onClick = onClick,
                tint = AppColors.ember,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = euros(valueCents),
                style = MonoMeta,
                color = AppColors.muted,
            )
        }
    }
}
