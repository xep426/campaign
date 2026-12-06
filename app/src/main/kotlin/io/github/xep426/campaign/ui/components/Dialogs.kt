package io.github.xep426.campaign.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.xep426.campaign.R
import io.github.xep426.campaign.domain.model.Step
import io.github.xep426.campaign.ui.theme.AppColors
import io.github.xep426.campaign.ui.theme.MonoLabel
import io.github.xep426.campaign.ui.theme.MonoMeta
import io.github.xep426.campaign.ui.theme.SpaceLg
import io.github.xep426.campaign.ui.theme.SpaceMd
import io.github.xep426.campaign.ui.theme.SpaceSm
import java.time.LocalTime
import java.util.Locale

/** The shared dialog shell: one surface, one hairline, generous padding. */
@Composable
private fun DialogCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surfaceCard, RoundedCornerShape(18.dp))
            .border(1.dp, AppColors.line, RoundedCornerShape(18.dp))
            .padding(SpaceLg),
        verticalArrangement = Arrangement.spacedBy(SpaceMd),
    ) { content() }
}

/** One line of text, asked for plainly. Renaming a campaign, mostly. */
@Composable
fun TextInputDialog(
    label: String,
    initial: String,
    placeholder: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }

    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Eyebrow(label, AppColors.ember)
            SlotTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = placeholder,
                imeAction = ImeAction.Done,
                onImeAction = { onConfirm(text) },
            )
            Hairline()
            Spacer(Modifier.height(SpaceSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpaceSm),
            ) {
                QuietButton(stringResource(R.string.dialog_cancel), onDismiss, Modifier.weight(1f))
                QuietButton(
                    text = confirmText,
                    onClick = { onConfirm(text) },
                    modifier = Modifier.weight(1f),
                    tint = AppColors.ember,
                )
            }
        }
    }
}

/**
 * A destructive act, stated plainly.
 *
 * The body says what SURVIVES, not only what goes — the fear that stops
 * someone deleting a mis-made campaign is that it will take their days
 * with it, and that fear is the thing worth answering here rather than in
 * a help page nobody opens.
 */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.paper,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.muted,
            )
            Spacer(Modifier.height(SpaceSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpaceSm),
            ) {
                QuietButton(stringResource(R.string.dialog_cancel), onDismiss, Modifier.weight(1f))
                QuietButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    tint = AppColors.ember,
                )
            }
        }
    }
}

/**
 * When the evening asks.
 *
 * Hand-built rather than Material's TimePicker, which is a clock face —
 * good for "when is my flight", oversized for a setting the user touches
 * once. Minutes step in fives because nobody's evening ritual needs 21:47,
 * and a coarse step makes the control usable with a thumb.
 */
@Composable
fun TimeDialog(
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    var hour by remember { mutableStateOf(initial.hour) }
    var minute by remember { mutableStateOf(initial.minute - initial.minute % MINUTE_STEP) }

    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Eyebrow(stringResource(R.string.dialog_time_title), AppColors.ember)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberStepper(
                    value = hour,
                    onChange = { hour = (it + 24) % 24 },
                    format = { "%02d".format(it) },
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayMedium,
                    color = AppColors.muted,
                    modifier = Modifier.padding(horizontal = SpaceSm),
                )
                NumberStepper(
                    value = minute,
                    onChange = { minute = (it + 60) % 60 },
                    step = MINUTE_STEP,
                    format = { "%02d".format(it) },
                )
            }

            Spacer(Modifier.height(SpaceSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpaceSm),
            ) {
                QuietButton(stringResource(R.string.dialog_cancel), onDismiss, Modifier.weight(1f))
                QuietButton(
                    text = stringResource(R.string.dialog_set),
                    onClick = { onConfirm(LocalTime.of(hour, minute)) },
                    modifier = Modifier.weight(1f),
                    tint = AppColors.ember,
                )
            }
        }
    }
}

@Composable
private fun NumberStepper(
    value: Int,
    onChange: (Int) -> Unit,
    format: (Int) -> String,
    step: Int = 1,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepperArrow("▲") { onChange(value + step) }
        Text(
            text = format(value),
            style = MaterialTheme.typography.displayMedium,
            color = AppColors.paper,
            modifier = Modifier.padding(vertical = SpaceXsLocal),
        )
        StepperArrow("▼") { onChange(value - step) }
    }
}

@Composable
private fun StepperArrow(glyph: String, onClick: () -> Unit) {
    Text(
        text = glyph,
        style = MonoLabel,
        color = AppColors.muted,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .width(24.dp),
    )
}

private val SpaceXsLocal = 4.dp
private const val MINUTE_STEP = 5

/**
 * The settings sheet: appearance, and what a week is worth.
 *
 * A dialog rather than a fourth tab. Settings are not a place you go, they
 * are a thing you adjust and leave — and the app has exactly three places
 * worth navigating to. If this ever grows past a screenful, that is the
 * signal it should become a screen, not the signal to shrink the type.
 */
@Composable
fun SettingsDialog(
    dark: Boolean,
    weeklyBudget: Int,
    perSlot: Double,
    onSetDark: (Boolean) -> Unit,
    onSetBudget: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.paper,
            )

            Text(
                text = stringResource(R.string.settings_theme).uppercase(Locale.getDefault()),
                style = MonoMeta,
                color = AppColors.muted,
            )
            SegmentedSwitch(
                labels = listOf(
                    stringResource(R.string.settings_theme_dusk),
                    stringResource(R.string.settings_theme_daylight),
                ),
                selected = if (dark) 0 else 1,
                onSelect = { onSetDark(it == 0) },
            )

            Text(
                text = stringResource(R.string.settings_budget).uppercase(Locale.getDefault()),
                style = MonoMeta,
                color = AppColors.muted,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Steps of five, not a keyboard. The number is a judgement
                // call about money, not a measurement — nobody needs 47.
                Stepper(label = "−", onClick = { onSetBudget(weeklyBudget - 5) })
                Text(
                    text = "$weeklyBudget €",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppColors.paper,
                )
                Stepper(label = "+", onClick = { onSetBudget(weeklyBudget + 5) })
            }
            Text(
                // The derived number, shown because it is the one you feel.
                // "50 a week" is abstract; "about 17 for this one thing" is
                // what you weigh when you decide whether to bother.
                text = stringResource(
                    R.string.settings_budget_per_slot,
                    String.format(Locale.getDefault(), "%.2f", perSlot),
                ),
                style = MonoMeta,
                color = AppColors.muted,
            )

            PrimaryButton(
                text = stringResource(R.string.settings_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Stepper(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.headlineSmall,
        color = AppColors.ember,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 8.dp),
    )
}

/**
 * Choosing what goes into a free slot.
 *
 * The pool and the "write a new one" field in the same sheet, because the
 * honest answer to "what should I do this week" is sometimes a thing you
 * already wrote down and sometimes one you have not. Making those two
 * different journeys would push people toward whichever is fewer taps,
 * which is not a basis for deciding what to do with a week.
 *
 * Sorted most-avoided first by the query behind it: the thing you have
 * been dodging is the thing worth being offered first.
 */
@Composable
fun SlotPickerDialog(
    pool: List<Step>,
    onPick: (Step) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Text(
                text = stringResource(R.string.week_pick_title),
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.paper,
            )

            if (pool.isEmpty()) {
                Text(
                    text = stringResource(R.string.week_pool_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.muted,
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(pool, key = { it.id }) { step ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(step) }
                                .padding(vertical = 11.dp),
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.paper,
                            )
                            val meta = listOfNotNull(
                                step.campaignTitle,
                                // Shown because it changes what the thing
                                // costs the week: something carried takes
                                // the room it took before.
                                if (step.level > 0) {
                                    stringResource(R.string.week_takes_slots, step.slots)
                                } else {
                                    null
                                },
                            )
                            if (meta.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = meta.joinToString(" · ").uppercase(Locale.getDefault()),
                                    style = MonoMeta,
                                    color = if (step.level > 0) AppColors.ember else AppColors.muted,
                                )
                            }
                        }
                    }
                }
            }

            InlineEntry(
                placeholder = stringResource(R.string.week_new_placeholder),
                onCommit = { onDismiss(); onCreate(it) },
                onCancel = { },
            )
        }
    }
}

/**
 * Adding something you want: a name and what the shop charges.
 *
 * A free text field for the price rather than a stepper, unlike the
 * weekly budget. The budget is a judgement you round to fives; a price is
 * a fact you copy off a page, and 249 is not reachable in increments.
 *
 * Digits only, parsed as whole euros. Cents on a wish list are false
 * precision — nobody saves up for 249,99 differently than for 250.
 */
@Composable
fun NewRewardDialog(
    onConfirm: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    val euros = price.filter { it.isDigit() }.take(5).toIntOrNull() ?: 0

    Dialog(onDismissRequest = onDismiss) {
        DialogCard {
            Text(
                text = stringResource(R.string.rewards_new_title),
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.paper,
            )

            SlotTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = stringResource(R.string.rewards_name_placeholder),
            )
            FieldUnderline(focused = false)

            SlotTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() }.take(5) },
                placeholder = stringResource(R.string.rewards_price_placeholder),
                imeAction = ImeAction.Done,
                onImeAction = { if (title.isNotBlank() && euros > 0) onConfirm(title, euros * 100) },
            )
            FieldUnderline(focused = false)

            PrimaryButton(
                text = stringResource(R.string.rewards_add),
                onClick = { if (title.isNotBlank() && euros > 0) onConfirm(title, euros * 100) },
                enabled = title.isNotBlank() && euros > 0,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
