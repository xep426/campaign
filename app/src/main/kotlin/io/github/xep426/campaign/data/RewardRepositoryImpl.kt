package io.github.xep426.campaign.data

import androidx.room.withTransaction
import io.github.xep426.campaign.data.db.CampaignDatabase
import io.github.xep426.campaign.data.db.RewardDao
import io.github.xep426.campaign.data.db.RewardEntity
import io.github.xep426.campaign.domain.model.Ledger
import io.github.xep426.campaign.domain.model.Reward
import io.github.xep426.campaign.domain.repository.RewardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RewardRepositoryImpl @Inject constructor(
    private val db: CampaignDatabase,
    private val dao: RewardDao,
) : RewardRepository {

    override fun wanted(): Flow<List<Reward>> =
        dao.observeOpen().map { rows -> rows.map { it.toDomain() } }

    override fun redeemed(): Flow<List<Reward>> =
        dao.observeRedeemed().map { rows -> rows.map { it.toDomain() } }

    override fun ledger(): Flow<Ledger> =
        combine(dao.observeEarnedCents(), dao.observeSpentCents()) { earned, spent ->
            Ledger(earnedCents = earned, spentCents = spent)
        }

    override suspend fun add(title: String, priceCents: Int, on: LocalDate) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || priceCents <= 0) return
        dao.insert(
            RewardEntity(
                title = trimmed,
                priceCents = priceCents,
                createdAt = on.toString(),
            )
        )
    }

    override suspend fun redeem(id: Long, on: LocalDate): Boolean = db.withTransaction {
        val earned = dao.earnedCentsOnce()
        val spent = dao.spentCentsOnce()
        val reward = dao.byId(id) ?: return@withTransaction false
        if (reward.redeemedOn != null) return@withTransaction false
        // Checked inside the transaction, against values read inside it:
        // the balance is a sum over two tables and a stale read is how a
        // ledger ends up owing itself money.
        if (earned - spent < reward.priceCents) return@withTransaction false
        dao.redeem(id, on.toString())
        true
    }

    override suspend fun unredeem(id: Long) = dao.unredeem(id)

    override suspend fun delete(id: Long) = dao.delete(id)
}

private fun RewardEntity.toDomain() = Reward(
    id = id,
    title = title,
    priceCents = priceCents,
    createdAt = LocalDate.parse(createdAt),
    redeemedOn = redeemedOn?.let(LocalDate::parse),
)
