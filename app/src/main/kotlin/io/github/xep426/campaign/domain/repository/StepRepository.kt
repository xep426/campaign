package io.github.xep426.campaign.domain.repository

import io.github.xep426.campaign.domain.model.Step
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Undertakings: the pool they wait in, and the week they are worth money in.
 */
interface StepRepository {

    /** Everything slotted into the week beginning [weekStart]. */
    fun week(weekStart: LocalDate): Flow<List<Step>>

    /** Unfinished and unslotted, most-avoided first. */
    fun pool(): Flow<List<Step>>

    /** Finished undertakings whose campaign was deleted. */
    fun completedOrphans(limit: Int): Flow<List<Step>>

    /** Adds to the pool. A campaign is optional; a blank title is ignored. */
    suspend fun add(title: String, campaignId: Long?)

    suspend fun rename(id: Long, title: String)

    suspend fun delete(id: Long)

    /**
     * Puts an undertaking into the week, if there is room.
     *
     * Returns false when the three slots are spoken for. The caller says
     * so rather than the repository quietly evicting something — the limit
     * is the product, and a week that silently grew a fourth place would
     * dissolve it.
     */
    suspend fun slot(id: Long, weekStart: LocalDate): Boolean

    /** Back to the pool, keeping its ladder rung and its misses. */
    suspend fun unslot(id: Long)

    /**
     * Finishes a slotted undertaking and credits what its slots were worth.
     *
     * ONLY WHAT IS IN THE WEEK CAN BE FINISHED. Allowing it from the pool
     * would let the week be bypassed entirely, and with it the weekly
     * budget — the only thing stopping the ledger from printing money.
     */
    suspend fun finish(id: Long, on: LocalDate, weeklyBudgetEuros: Int)

    /** Undo, while the week is still running. Takes the credit back too. */
    suspend fun unfinish(id: Long)

    /**
     * Advances the week: one leftover climbs the ladder, the rest go home.
     *
     * Idempotent, and cheap when there is nothing to do — it runs on every
     * launch, because nothing else is awake to notice that a Monday passed.
     */
    suspend fun rollOver(today: LocalDate)

    suspend fun move(campaignId: Long, from: Int, to: Int)
}
