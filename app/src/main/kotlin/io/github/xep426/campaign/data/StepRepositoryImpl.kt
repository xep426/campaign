package io.github.xep426.campaign.data

import androidx.room.withTransaction
import io.github.xep426.campaign.data.db.CampaignDatabase
import io.github.xep426.campaign.data.db.StepDao
import io.github.xep426.campaign.data.db.StepEntity
import io.github.xep426.campaign.domain.model.Step
import io.github.xep426.campaign.domain.model.Week
import io.github.xep426.campaign.domain.repository.StepRepository
import io.github.xep426.campaign.domain.repository.WidgetRefresher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StepRepositoryImpl @Inject constructor(
    private val db: CampaignDatabase,
    private val dao: StepDao,
    private val widget: WidgetRefresher,
) : StepRepository {

    override fun week(weekStart: LocalDate): Flow<List<Step>> =
        dao.observeWeek(weekStart.toString()).map { rows -> rows.map { it.toDomain() } }

    override fun pool(): Flow<List<Step>> =
        dao.observePool().map { rows -> rows.map { it.toDomain() } }

    override fun completedOrphans(limit: Int): Flow<List<Step>> =
        dao.observeCompletedOrphans(limit).map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(title: String, campaignId: Long?) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.insert(
            StepEntity(
                title = trimmed,
                // The dead `date` column still has to hold something, and
                // the day it was written is the only honest value for it.
                date = LocalDate.now().toString(),
                campaignId = campaignId,
                position = campaignId?.let { dao.nextPosition(it) } ?: 0,
            )
        )
    }

    override suspend fun rename(id: Long, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.updateTitle(id, trimmed)
        widget.refresh()
    }

    override suspend fun delete(id: Long) {
        dao.delete(id)
        widget.refresh()
    }

    override suspend fun slot(id: Long, weekStart: LocalDate): Boolean {
        val placed = db.withTransaction {
            val step = dao.byId(id) ?: return@withTransaction false
            if (step.weekStart != null || step.completed) return@withTransaction false

            // Its rung comes with it: something that has already climbed
            // takes the same room it took before, even after a week in the
            // pool. Otherwise a miss could be laundered by unslotting.
            val wants = step.level + 1
            if (dao.usedSlots(weekStart.toString()) + wants > Week.SLOTS) {
                return@withTransaction false
            }
            dao.setWeek(id, weekStart.toString(), step.level)
            true
        }
        if (placed) widget.refresh()
        return placed
    }

    override suspend fun unslot(id: Long) {
        val step = dao.byId(id) ?: return
        dao.setWeek(id, null, step.level)
        widget.refresh()
    }

    override suspend fun finish(id: Long, on: LocalDate, weeklyBudgetEuros: Int) {
        val step = dao.byId(id) ?: return
        if (step.weekStart == null || step.completed) return
        val cents = (step.level + 1) * Week.slotValueCents(weeklyBudgetEuros)
        dao.finish(id, on.toString(), cents)
        widget.refresh()
    }

    override suspend fun unfinish(id: Long) {
        // Clearing the credit with the tick, in one statement, because a
        // step marked open while still carrying its earnings is money the
        // ledger counts twice the next time it is finished.
        dao.setCompleted(id, completed = false, completedOn = null)
        dao.clearEarned(id)
        widget.refresh()
    }

    override suspend fun rollOver(today: LocalDate) {
        val week = Week.startOf(today).toString()
        val stranded = dao.strandedBefore(week)
        if (stranded.isEmpty()) return

        db.withTransaction {
            // Whoever is already on the ladder stays on it — a rung is not
            // something you lose by having a second bad week. Otherwise the
            // most-avoided climbs, counted rather than chosen: given the
            // choice you would carry the pleasant one and let the dreaded
            // one slip quietly back into the pool, which is the exact
            // behaviour the ladder exists to catch.
            val climber = stranded.firstOrNull { it.level > 0 }
                ?: stranded.maxWithOrNull(compareBy({ it.misses }, { -it.id }))
                ?: return@withTransaction

            for (step in stranded) {
                dao.countMiss(step.id)
                if (step.id == climber.id) {
                    dao.setWeek(step.id, week, minOf(step.level + 1, Week.MAX_LEVEL))
                } else {
                    // Home without penalty. A week that did not happen is
                    // not a debt; only the climber carries anything over.
                    dao.setWeek(step.id, null, 0)
                }
            }
        }
        widget.refresh()
    }

    override suspend fun move(campaignId: Long, from: Int, to: Int) {
        val open = dao.openFor(campaignId)
        if (from !in open.indices || to !in open.indices || from == to) return

        // Rewrite every position rather than swapping two: the list is a
        // handful of rows, and a full pass cannot leave a gap or a
        // duplicate behind the way a partial one can.
        val reordered = open.toMutableList().apply { add(to, removeAt(from)) }
        reordered.forEachIndexed { index, step ->
            if (step.position != index) dao.setPosition(step.id, index)
        }
    }
}
