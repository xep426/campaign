package io.github.xep426.campaign.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * The unit the app now runs on.
 *
 * The day used to be, and it was wrong for work that takes months — a
 * list that empties nightly throws away everything unfinished. A week is
 * long enough that an ordinary busy Tuesday does not cost you anything,
 * and short enough to still be a rhythm.
 *
 * Identified by its Monday rather than by an ISO week number, because
 * week numbers wrap at the year boundary and every comparison then needs
 * two fields. A Monday sorts, compares and subtracts like any other date.
 */
object Week {

    /** How many undertakings a week can hold. */
    const val SLOTS = 3

    /**
     * The highest rung of the escalation ladder.
     *
     * Two, because a thing at level 2 occupies all three slots — there is
     * nothing above "the whole week". At that point the screen is a single
     * question, and the only answers are finishing it or striking it out.
     */
    const val MAX_LEVEL = 2

    /**
     * `previousOrSame`, not `with(MONDAY)`: the latter moves to the Monday
     * of the ISO week, which on a Sunday jumps BACKWARD six days under
     * some locales' week rules. This one is unambiguous everywhere.
     */
    fun startOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** What one slot pays, in cents, for a given weekly budget in euros. */
    fun slotValueCents(weeklyBudgetEuros: Int): Int = weeklyBudgetEuros * 100 / SLOTS
}
