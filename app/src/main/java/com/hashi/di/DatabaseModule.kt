package com.hashi.di

import android.content.Context
import androidx.room.Room
import com.hashi.data.local.database.HashiDatabase
import com.hashi.data.local.database.dao.AchievementDao
import com.hashi.data.local.database.dao.ChallengeDao
import com.hashi.data.local.database.dao.EconomyDao
import com.hashi.data.local.database.dao.GameDao
import com.hashi.data.local.database.dao.ProfileDao
import com.hashi.data.local.database.dao.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HashiDatabase =
        Room.databaseBuilder(context, HashiDatabase::class.java, "hashi.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideGameDao(db: HashiDatabase): GameDao = db.gameDao()
    @Provides fun provideStatsDao(db: HashiDatabase): StatsDao = db.statsDao()
    @Provides fun provideAchievementDao(db: HashiDatabase): AchievementDao = db.achievementDao()
    @Provides fun provideChallengeDao(db: HashiDatabase): ChallengeDao = db.challengeDao()
    @Provides fun provideEconomyDao(db: HashiDatabase): EconomyDao = db.economyDao()
    @Provides fun provideProfileDao(db: HashiDatabase): ProfileDao = db.profileDao()
}
