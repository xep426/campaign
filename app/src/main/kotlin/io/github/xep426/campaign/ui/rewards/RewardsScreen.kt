package io.github.xep426.campaign.ui.rewards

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.xep426.campaign.R
import io.github.xep426.campaign.domain.model.Reward
import io.github.xep426.campaign.ui.components.Eyebrow
import io.github.xep426.campaign.ui.components.GhostAction
import io.github.xep426.campaign.ui.components.Hairline
import io.github.xep426.campaign.ui.components.NewRewardDialog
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
 * What the work is for.
 *
 * This screen is the reason the rest of the app is allowed to ask
 * anything. Every other version only ever took: it asked for three
 * things, counted what you missed, and paid in ticks. Here the ledger runs
 * the other way — finished undertakings become money, and the money buys
 * things you already wanted and kept not buying.
 *
 * THE PRICES ARE NOT YOURS. A shop sets them, which is what stops this
 * being a game you can win by changing the rules when you want something
 * badly enough.
 */
@Composable
fun RewardsScreen(
    state: RewardsUiState,
    onAdd: (String, Int) -> Unit,
    onRedeem: (Reward) -> Unit,
    onUnredeem: (Reward) -> Unit,
    onDelete: (Reward) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = SpaceLg,
            bottom = SpaceXl,
        ),
    ) {
        item {
            Column {
                Eyebrow(stringResource(R.string.rewards_balance), AppColors.muted)
                Spacer(Modifier.height(SpaceSm))
                Text(
                    text = euros(state.ledger.balanceCents),
                    style = MaterialTheme.typography.displaySmall,
                    color = AppColors.paper,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    // Earned and spent, because a balance alone says
                    // nothing about whether it is going up.
                    text = stringResource(
                        R.string.rewards_ledger,
                        euros(state.ledger.earnedCents),
                        euros(state.ledger.spentCents),
                    ).uppercase(Locale.getDefault()),
                    style = MonoMeta,
                    color = AppColors.muted,
                )
                Spacer(Modifier.height(SpaceXl))
            }
        }

        item {
            Eyebrow(stringResource(R.string.rewards_wanted), AppColors.ember)
            Spacer(Modifier.height(SpaceSm))
        }

        if (state.wanted.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.rewards_wanted_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.muted,
                )
                Spacer(Modifier.height(SpaceMd))
            }
        }

        items(state.wanted, key = { it.id }) { reward ->
            WantedRow(
                reward = reward,
                affordable = state.ledger.canAfford(reward),
                missingCents = reward.priceCents - state.ledger.balanceCents,
                onRedeem = { onRedeem(reward) },
                onDelete = { onDelete(reward) },
            )
            Hairline()
        }

        item {
            Spacer(Modifier.height(SpaceMd))
            GhostAction(
                text = stringResource(R.string.rewards_new),
                onClick = { adding = true },
                tint = AppColors.ember,
            )
        }

        if (state.redeemed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(SpaceXl))
                Eyebrow(stringResource(R.string.rewards_got), AppColors.sage)
                Spacer(Modifier.height(SpaceSm))
            }
            items(state.redeemed, key = { "done-${it.id}" }) { reward ->
                RedeemedRow(reward = reward, onUnredeem = { onUnredeem(reward) })
                Hairline()
            }
        }
    }

    if (adding) {
        NewRewardDialog(
            onConfirm = { title, cents -> adding = false; onAdd(title, cents) },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun WantedRow(
    reward: Reward,
    affordable: Boolean,
    missingCents: Int,
    onRedeem: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = SpaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = reward.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (affordable) AppColors.paper else AppColors.paperDim,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                // How far away it is, not how much it costs — the price is
                // on the right, and the useful number here is the gap.
                text = if (affordable) {
                    stringResource(R.string.rewards_within_reach)
                } else {
                    stringResource(R.string.rewards_missing, euros(missingCents))
                }.uppercase(Locale.getDefault()),
                style = MonoMeta,
                color = if (affordable) AppColors.sage else AppColors.muted,
            )
        }
        Spacer(Modifier.width(SpaceSm))
        Text(
            text = euros(reward.priceCents),
            style = MaterialTheme.typography.titleMedium,
            color = if (affordable) AppColors.ember else AppColors.muted,
        )
        if (affordable) {
            Spacer(Modifier.width(SpaceSm))
            Text(
                text = stringResource(R.string.rewards_redeem),
                style = MonoMeta,
                color = AppColors.ink,
                modifier = Modifier
                    .background(AppColors.ember, RoundedCornerShape(8.dp))
                    .clickable(onClick = onRedeem)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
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
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.rewards_delete)) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun RedeemedRow(reward: Reward, onUnredeem: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = SpaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = reward.title,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.paperDim,
            )
            reward.redeemedOn?.let {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = it.toString().uppercase(Locale.getDefault()),
                    style = MonoMeta,
                    color = AppColors.muted,
                )
            }
        }
        Text(
            text = euros(reward.priceCents),
            style = MonoMeta,
            color = AppColors.sage,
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
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.rewards_unredeem)) },
                    onClick = { menuOpen = false; onUnredeem() },
                )
            }
        }
    }
}
