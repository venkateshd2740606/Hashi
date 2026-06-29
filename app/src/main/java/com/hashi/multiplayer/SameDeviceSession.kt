package com.hashi.multiplayer

import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.MultiplayerMode
import com.hashi.domain.model.MultiplayerSession
import com.hashi.domain.model.HashiGame
import com.hashi.engine.HashiEngine
import com.hashi.engine.HashiGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SameDeviceSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerOneGame: HashiGame? = null
    private var playerTwoGame: HashiGame? = null
    private var activePlayer = 1
    private var playerOneName = "Player 1"
    private var playerTwoName = "Player 2"

    fun start(playerOne: String, playerTwo: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerOneName = playerOne
        playerTwoName = playerTwo
        val level = HashiGenerator.generate(seed, 1, difficulty)
        val game = HashiEngine.createInitialGame(level)
        playerOneGame = game
        playerTwoGame = game
        activePlayer = 1
        publishSession(difficulty, seed, isActive = true)
    }

    fun getActiveGame(): HashiGame? = if (activePlayer == 1) playerOneGame else playerTwoGame

    fun applyNodeTap(nodeId: Int): HashiGame? =
        applyInteraction { HashiEngine.onNodeTap(it, nodeId) }

    fun applyBridgeTap(n1: Int, n2: Int): HashiGame? =
        applyInteraction { HashiEngine.onBridgeTap(it, n1, n2) }

    private fun applyInteraction(updater: (HashiGame) -> HashiGame): HashiGame? {
        val game = getActiveGame() ?: return null
        val previousMoves = game.moves
        val updated = updater(game)
        if (updated == game) return updated

        if (updated.isCompleted) {
            val session = _session.value ?: return updated
            val roundWinnerIsPlayerOne = activePlayer == 1
            val newLocalScore = session.localScore + if (roundWinnerIsPlayerOne) 1 else 0
            val newRemoteScore = session.remoteScore + if (roundWinnerIsPlayerOne) 0 else 1
            val newLevel = HashiGenerator.generate(
                session.seed + newLocalScore + newRemoteScore,
                newLocalScore + newRemoteScore + 1,
                session.difficulty
            )
            val newGame = HashiEngine.createInitialGame(newLevel)
            playerOneGame = newGame
            playerTwoGame = newGame
            activePlayer = if (roundWinnerIsPlayerOne) 2 else 1
            _session.value = session.copy(
                localScore = newLocalScore,
                remoteScore = newRemoteScore,
                activePlayerName = if (activePlayer == 1) playerOneName else playerTwoName
            )
            return updated
        }

        playerOneGame = updated
        playerTwoGame = updated
        if (updated.moves > previousMoves) {
            activePlayer = if (activePlayer == 1) 2 else 1
            publishSession(
                difficulty = _session.value?.difficulty ?: Difficulty.MEDIUM,
                seed = _session.value?.seed ?: System.currentTimeMillis(),
                isActive = true
            )
        }
        return updated
    }

    fun end() {
        _session.value = null
        playerOneGame = null
        playerTwoGame = null
        activePlayer = 1
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerOneName,
            remotePlayerName = playerTwoName,
            activePlayerName = if (activePlayer == 1) playerOneName else playerTwoName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }
}
