package com.hashi.domain.repository

import com.hashi.domain.model.Achievement
import com.hashi.domain.model.ChallengeRecord
import com.hashi.domain.model.ChallengeType
import com.hashi.domain.model.HashiGame
import com.hashi.domain.model.HashiLevel
import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.EconomyState
import com.hashi.domain.model.PuzzleProfile
import com.hashi.domain.model.UserStats
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    suspend fun createNewGame(difficulty: Difficulty, levelNumber: Int): HashiGame
    suspend fun createGameFromSeed(seed: Long, levelNumber: Int, difficulty: Difficulty): HashiGame
    suspend fun createTutorialGame(tutorialIndex: Int): HashiGame?
    suspend fun createEndlessGame(wave: Int): HashiGame
    suspend fun saveGame(game: HashiGame): Long
    suspend fun getGame(gameId: Long): HashiGame?
    suspend fun getInProgressGame(): HashiGame?
    fun observeInProgressGame(): Flow<HashiGame?>
    suspend fun completeGame(game: HashiGame): HashiGame
    suspend fun abandonGame(gameId: Long)
    suspend fun getLevel(seed: Long, levelNumber: Int, difficulty: Difficulty): HashiLevel
}

interface ChallengeRepository {
    suspend fun getChallenge(type: ChallengeType, key: String): ChallengeRecord?
    suspend fun createChallenge(type: ChallengeType, key: String, difficulty: Difficulty): ChallengeRecord
    suspend fun resolveActiveChallenge(type: ChallengeType): ChallengeRecord
    fun observeActiveChallenge(type: ChallengeType): Flow<ChallengeRecord?>
    suspend fun completeChallenge(record: ChallengeRecord, timeSeconds: Long, moves: Int): ChallengeRecord
    fun observeChallengeHistory(type: ChallengeType): Flow<List<ChallengeRecord>>
    suspend fun getCurrentStreak(type: ChallengeType): Int
    suspend fun getChallengeGame(record: ChallengeRecord): HashiGame
}

interface ProgressionRepository {
    fun observeStats(): Flow<UserStats>
    suspend fun getStats(): UserStats
    suspend fun updateStatsAfterGame(game: HashiGame)
    suspend fun grantChallengeRewards(rewardCoins: Int, rewardXp: Int)
    fun observePuzzleProfile(): Flow<PuzzleProfile>
    suspend fun getPuzzleProfile(): PuzzleProfile
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun checkAndUnlockAchievements(
        game: HashiGame,
        sameDevicePlayed: Boolean = false
    ): List<Achievement>
    fun observeEconomy(): Flow<EconomyState>
    suspend fun getEconomy(): EconomyState
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun earnCoins(amount: Int)
    suspend fun unlockTheme(themeId: String): Boolean
}

interface PreferencesRepository {
    fun getUserPreferences(): Flow<com.hashi.domain.model.UserPreferences>
    suspend fun updatePreferences(transform: (com.hashi.domain.model.UserPreferences) -> com.hashi.domain.model.UserPreferences)
    suspend fun getCampaignLevel(difficulty: Difficulty): Int
    suspend fun advanceCampaignLevel(difficulty: Difficulty): Int
}
