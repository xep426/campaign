package io.github.xep426.campaign.domain.repository

import io.github.xep426.campaign.domain.model.Ledger
import io.github.xep426.campaign.domain.model.Reward
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** The things you are working towards, and the ones you already got. */
interface RewardRepository {

    fun wanted(): Flow<List<Reward>>

    fun redeemed(): Flow<List<Reward>>

    fun ledger(): Flow<Ledger>

    suspend fun add(title: String, priceCents: Int, on: LocalDate)

    /**
     * Buys it, if the balance covers it.
     *
     * Returns false when it does not. The app refuses rather than going
     * negative: a balance that can run into debt is a balance nobody
     * believes, and the whole point of the ledger is that it is honest
     * enough to spend against without guilt.
     */
    suspend fun redeem(id: Long, on: LocalDate): Boolean

    /** Undo, for the mis-tap. Puts it back on the wanted list. */
    suspend fun unredeem(id: Long)

    suspend fun delete(id: Long)
}
