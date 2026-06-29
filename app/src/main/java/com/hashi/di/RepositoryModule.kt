package com.hashi.di

import com.hashi.data.repository.ChallengeRepositoryImpl
import com.hashi.data.repository.GameRepositoryImpl
import com.hashi.data.repository.PreferencesRepositoryImpl
import com.hashi.data.repository.ProgressionRepositoryImpl
import com.hashi.domain.repository.ChallengeRepository
import com.hashi.domain.repository.GameRepository
import com.hashi.domain.repository.PreferencesRepository
import com.hashi.domain.repository.ProgressionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository
    @Binds @Singleton abstract fun bindChallengeRepository(impl: ChallengeRepositoryImpl): ChallengeRepository
    @Binds @Singleton abstract fun bindProgressionRepository(impl: ProgressionRepositoryImpl): ProgressionRepository
    @Binds @Singleton abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
