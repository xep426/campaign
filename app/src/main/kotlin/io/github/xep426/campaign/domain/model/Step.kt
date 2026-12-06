package io.github.xep426.campaign.domain.model

import java.time.LocalDate

/**
 * One step of a campaign. It lives until it is done.
 *
 * This was `DailyTask`, and the rename is the whole change in one word.
 * A task belonged to a day: it had a date and one of that day's three
 * slots, and at 22:00 the day turned and took it with it. A step belongs
 * to a campaign and to nothing else — it waits as long as it has to.
 *
 * Which is the point. The daily model threw away unfinished work every
 * night, and for the things this app turned out to serve — a hobby, a side
 * project, the thing that has been half-done since spring — being thrown
 * away nightly is not pressure, it is just absence. Those lose to everyday
 * life because they are never the most urgent thing, not because a
 * particular Tuesday went badly.
 *
 * [position] orders steps within their campaign, so a campaign can read as
 * a chain: do this, then this. [addedOn] and [completedOn] are what is
 * left of the old `date` column, split into the two facts it was
 * conflating.
 */
data class Step(
    val id: Long = 0,
    val title: String,
    val campaignId: Long? = null,
    /** Joined convenience, not stored — the widget shows which campaign. */
    val campaignTitle: String? = null,
    val position: Int = 0,
    val completed: Boolean = false,
    val addedOn: LocalDate,
    /**
     * Null while open.
     *
     * The one date the app still cares about on a finished step: it dates
     * the entry in the ledger.
     */
    val completedOn: LocalDate? = null,
    /** The Monday of the week it is slotted into, null while in the pool. */
    val weekStart: LocalDate? = null,
    /** Rung on the escalation ladder: 0, 1 or 2. See [Week.MAX_LEVEL]. */
    val level: Int = 0,
    /** Weeks slotted and not finished — avoidance, counted not guessed. */
    val misses: Int = 0,
    /** What it paid, frozen at completion so a budget change cannot move it. */
    val earnedCents: Int = 0,
) {
    /**
     * How much of the week this takes, and therefore what it pays.
     *
     * One rule, not two: a slot is worth a third of the weekly budget, and
     * something that has been dodged takes more slots. The multiplier
     * people expect is not a separate mechanism — it falls out of this.
     */
    val slots: Int get() = level + 1

    val isSlotted: Boolean get() = weekStart != null
}
