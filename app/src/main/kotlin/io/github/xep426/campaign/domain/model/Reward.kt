package io.github.xep426.campaign.domain.model

import java.time.LocalDate

/**
 * Something you want, at the price the shop charges.
 *
 * The price is the one number in this app you do not get to invent, and
 * that is what gives the ledger its weight. An earlier sketch used
 * self-assigned points; with points you are both the central bank and the
 * shopper, and the price of the thing you want drops exactly when you want
 * it most.
 */
data class Reward(
    val id: Long = 0,
    val title: String,
    val priceCents: Int,
    val createdAt: LocalDate,
    /** Set once bought. Until then this is simply something you want. */
    val redeemedOn: LocalDate? = null,
) {
    val isRedeemed: Boolean get() = redeemedOn != null
}

/**
 * The ledger: earned, spent, and what is left.
 *
 * Earned reads each step's frozen amount rather than recomputing from the
 * current weekly budget, so raising the budget never retroactively enriches
 * a month you already lived.
 */
data class Ledger(
    val earnedCents: Int = 0,
    val spentCents: Int = 0,
) {
    val balanceCents: Int get() = earnedCents - spentCents

    fun canAfford(reward: Reward): Boolean = balanceCents >= reward.priceCents
}
