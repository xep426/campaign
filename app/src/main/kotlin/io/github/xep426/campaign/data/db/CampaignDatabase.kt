package io.github.xep426.campaign.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        StepEntity::class,
        RewardEntity::class,
        CampaignEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class CampaignDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao

    abstract fun rewardDao(): RewardDao
    abstract fun campaignDao(): CampaignDao
}
