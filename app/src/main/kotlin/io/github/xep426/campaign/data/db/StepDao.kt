package io.github.xep426.campaign.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Steps, read by campaign rather than by day.
 *
 * Every query that took a date is gone. What is left reads the whole table
 * in two flows — open and done — which the repository groups by campaign.
 * Two queries for the entire app rather than one per card is the same
 * trade the old code made, and it still holds: a step finished anywhere
 * updates every surface at once, and a personal database has hundreds of
 * rows, not millions.
 */
@Dao
interface StepDao {

    /**
     * Everything still to do, in the order campaigns present it.
     *
     * (position, id) rather than position alone: existing rows were all
     * backfilled to position 0 by MIGRATION_3_4, so id is what gives them
     * a stable creation order underneath.
     */
    @Query(
        """
        SELECT t.*, c.title AS campaignTitle
        FROM daily_tasks t
        LEFT JOIN campaigns c ON c.id = t.campaignId
        WHERE t.completed = 0
        ORDER BY t.position ASC, t.id ASC
        """
    )
    fun observeOpen(): Flow<List<StepWithCampaign>>

    /** Everything done, most recently finished first. */
    @Query(
        """
        SELECT t.*, c.title AS campaignTitle
        FROM daily_tasks t
        LEFT JOIN campaigns c ON c.id = t.campaignId
        WHERE t.completed = 1
        ORDER BY t.completedOn DESC, t.id DESC
        """
    )
    fun observeDone(): Flow<List<StepWithCampaign>>

    /**
     * Finished steps whose campaign is gone — the orphans of a deletion.
     *
     * History still shows them, because what was done was still done; the
     * ON DELETE SET NULL on the foreign key is what leaves them here
     * rather than taking them with the campaign.
     */
    @Query(
        """
        SELECT t.*, NULL AS campaignTitle
        FROM daily_tasks t
        WHERE t.campaignId IS NULL AND t.completed = 1
        ORDER BY t.completedOn DESC, t.id DESC
        LIMIT :limitRows
        """
    )
    fun observeCompletedOrphans(limitRows: Int): Flow<List<StepWithCampaign>>

    @Query("SELECT * FROM daily_tasks WHERE id = :id")
    suspend fun byId(id: Long): StepEntity?

    /** Where a newly added step goes: after everything already there. */
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM daily_tasks WHERE campaignId = :campaignId")
    suspend fun nextPosition(campaignId: Long): Int

    @Query("SELECT * FROM daily_tasks WHERE campaignId = :campaignId AND completed = 0 ORDER BY position ASC, id ASC")
    suspend fun openFor(campaignId: Long): List<StepEntity>

    @Insert
    suspend fun insert(step: StepEntity): Long

    @Query("UPDATE daily_tasks SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    /**
     * Completion and its date move together, always.
     *
     * Two columns that can disagree is how a step ends up marked done with
     * no date — invisible to the staleness count, which is the one number
     * the app now leans on. Passing null when un-completing is the same
     * rule read backwards.
     */
    @Query("UPDATE daily_tasks SET completed = :completed, completedOn = :completedOn WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedOn: String?)

    @Query("UPDATE daily_tasks SET campaignId = :campaignId WHERE id = :id")
    suspend fun setCampaign(id: Long, campaignId: Long?)

    @Query("UPDATE daily_tasks SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun delete(id: Long)

    // ===== The week =====

    /**
     * What is slotted into a given week, finished or not.
     *
     * Completed items stay in the week deliberately: a slot is spent when
     * it is used, not freed when it is finished. Otherwise a good Monday
     * would buy you three more slots and the weekly budget would mean
     * nothing.
     */
    @Query(
        """
        SELECT t.*, c.title AS campaignTitle
        FROM daily_tasks t
        LEFT JOIN campaigns c ON c.id = t.campaignId
        WHERE t.weekStart = :weekStart
        ORDER BY t.level DESC, t.id ASC
        """
    )
    fun observeWeek(weekStart: String): Flow<List<StepWithCampaign>>

    /** Unfinished leftovers from any week before this one. */
    @Query(
        "SELECT * FROM daily_tasks " +
            "WHERE completed = 0 AND weekStart IS NOT NULL AND weekStart < :weekStart"
    )
    suspend fun strandedBefore(weekStart: String): List<StepEntity>

    /** In the pool: never slotted, or returned there after a missed week. */
    @Query(
        """
        SELECT t.*, c.title AS campaignTitle
        FROM daily_tasks t
        LEFT JOIN campaigns c ON c.id = t.campaignId
        WHERE t.completed = 0 AND t.weekStart IS NULL
        ORDER BY t.misses DESC, t.id ASC
        """
    )
    fun observePool(): Flow<List<StepWithCampaign>>

    @Query("UPDATE daily_tasks SET weekStart = :weekStart, level = :level WHERE id = :id")
    suspend fun setWeek(id: Long, weekStart: String?, level: Int)

    @Query("UPDATE daily_tasks SET misses = misses + 1 WHERE id = :id")
    suspend fun countMiss(id: Long)

    @Query("UPDATE daily_tasks SET completed = 1, completedOn = :on, earnedCents = :cents WHERE id = :id")
    suspend fun finish(id: Long, on: String, cents: Int)

    /** Slots already spoken for this week, finished or not. */
    @Query("SELECT COALESCE(SUM(level + 1), 0) FROM daily_tasks WHERE weekStart = :weekStart")
    suspend fun usedSlots(weekStart: String): Int

    @Query("UPDATE daily_tasks SET earnedCents = 0 WHERE id = :id")
    suspend fun clearEarned(id: Long)
}
