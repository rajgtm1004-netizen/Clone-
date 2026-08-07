package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {
    val playerProfile: Flow<PlayerProfile?> = gameDao.getPlayerProfile()

    fun getHighScores(mode: String): Flow<List<HighScore>> = gameDao.getHighScores(mode)

    suspend fun updateProfile(profile: PlayerProfile) {
        gameDao.insertPlayerProfile(profile)
    }

    suspend fun saveHighScore(highScore: HighScore) {
        gameDao.insertHighScore(highScore)
    }
}
