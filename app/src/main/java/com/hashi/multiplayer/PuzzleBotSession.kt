package com.hashi.multiplayer

import com.hashi.domain.model.HashiGame
import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.MultiplayerMode
import com.hashi.domain.model.MultiplayerSession
import com.hashi.engine.HashiEngine
import com.hashi.engine.HashiGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PuzzleBotSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerGame: HashiGame? = null
    private var botGame: HashiGame? = null
    private var playerName = "You"
    private val botName = "AI Bot"

    fun start(player: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerName = player
        val level = HashiGenerator.generate(seed, 1, difficulty)
        val game = HashiEngine.createInitialGame(level)
        playerGame = game
        botGame = game
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerName,
            remotePlayerName = botName,
            activePlayerName = playerName,
            isActive = true,
            seed = seed,
            difficulty = difficulty
        )
    }

    fun getPlayerGame(): HashiGame? = playerGame

    fun applyPlayerNodeTap(nodeId: Int): HashiGame? =
        applyPlayerMove { HashiEngine.onNodeTap(it, nodeId) }

    fun applyPlayerBridgeTap(n1: Int, n2: Int): HashiGame? =
        applyPlayerMove { HashiEngine.onBridgeTap(it, n1, n2) }

    private fun applyPlayerMove(updater: (HashiGame) -> HashiGame): HashiGame? {
        val game = playerGame ?: return null
        val updated = updater(game)
        playerGame = updated
        botGame = updated
        return updated
    }

    fun applyBotMove(): HashiGame? {
        val game = botGame ?: return null
        val updated = HashiEngine.applyHint(game)
        if (updated == game) return game
        playerGame = updated
        botGame = updated
        val session = _session.value
        if (session != null) {
            _session.value = session.copy(
                remoteScore = session.remoteScore + if (updated.isCompleted) 1 else 0,
                activePlayerName = playerName
            )
        }
        return updated
    }

    fun onPlayerWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            localScore = session.localScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    fun onBotWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            remoteScore = session.remoteScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    private fun startNewRound(session: MultiplayerSession) {
        val newSeed = session.seed + session.localScore + session.remoteScore
        val level = HashiGenerator.generate(newSeed, session.localScore + session.remoteScore + 1, session.difficulty)
        val game = HashiEngine.createInitialGame(level)
        playerGame = game
        botGame = game
    }

    fun isBotThinking(): Boolean = false

    fun end() {
        _session.value = null
        playerGame = null
        botGame = null
    }
}
