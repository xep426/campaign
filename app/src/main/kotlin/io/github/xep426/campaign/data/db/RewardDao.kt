package io.github.xep426.campaign.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RewardDao {

    /** Still wanted, cheapest first — the next thing within reach leads. */
    @Query("SELECT * FROM rewards WHERE redeemedOn IS NULL ORDER BY priceCents ASC, id ASC")
    fun observeOpen(): Flow<List<RewardEntity>>

    /**
     * Already bought, most recent first.
     *
     * This is the app's real history. It used to list what you ticked off;
     * a list of things you earned says the same thing from the side that
     * feels like something.
     */
    @Query("SELECT * FROM rewards WHERE redeemedOn IS NOT NULL ORDER BY redeemedOn DESC, id DESC")
    fun observeRedeemed(): Flow<List<RewardEntity>>

    /**
     * Everything ever earned, in cents.
     *
     * Reads the frozen per-step amount rather than recomputing from the
     * current budget — see StepEntity.earnedCents.
     */
    @Query("SELECT COALESCE(SUM(earnedCents), 0) FROM daily_tasks WHERE completed = 1")
    fun observeEarnedCents(): Flow<Int>

    @Query("SELECT COALESCE(SUM(priceCents), 0) FROM rewards WHERE redeemedOn IS NOT NULL")
    fun observeSpentCents(): Flow<Int>

    @Query("SELECT * FROM rewards WHERE id = :id")
    suspend fun byId(id: Long): RewardEntity?

    /** One-shot reads, for the affordability check inside a transaction. */
    @Query("SELECT COALESCE(SUM(earnedCents), 0) FROM daily_tasks WHERE completed = 1")
    suspend fun earnedCentsOnce(): Int

    @Query("SELECT COALESCE(SUM(priceCents), 0) FROM rewards WHERE redeemedOn IS NOT NULL")
    suspend fun spentCentsOnce(): Int

    @Insert
    suspend fun insert(reward: RewardEntity): Long

    @Query("UPDATE rewards SET redeemedOn = :on WHERE id = :id")
    suspend fun redeem(id: Long, on: String)

    /** Undo, for the mis-tap. Puts it back on the wanted list. */
    @Query("UPDATE rewards SET redeemedOn = NULL WHERE id = :id")
    suspend fun unredeem(id: Long)

    @Query("DELETE FROM rewards WHERE id = :id")
    suspend fun delete(id: Long)
}
