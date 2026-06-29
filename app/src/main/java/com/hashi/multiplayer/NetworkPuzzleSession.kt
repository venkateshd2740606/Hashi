package com.hashi.multiplayer

import com.hashi.domain.model.HashiGame
import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.MultiplayerMode
import com.hashi.domain.model.MultiplayerSession
import com.hashi.domain.model.P2PRole
import com.hashi.engine.HashiEngine
import com.hashi.engine.HashiGenerator
import com.hashi.network.P2PMessage
import com.hashi.network.P2PSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkPuzzleSession @Inject constructor(
    private val p2pSessionManager: P2PSessionManager
) {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var sharedGame: HashiGame? = null
    private var localName = "Player 1"
    private var remoteName = "Player 2"
    private var isMyTurn = false

    val isLocalTurn: Boolean get() = isMyTurn

    suspend fun startAsHost(localPlayer: String, remotePlayer: String, difficulty: Difficulty) {
        localName = localPlayer
        remoteName = remotePlayer
        val seed = System.currentTimeMillis()
        val level = HashiGenerator.generate(seed, 1, difficulty)
        val game = HashiEngine.createInitialGame(level)
        sharedGame = game
        isMyTurn = true
        publishSession(difficulty, seed, isActive = true)
        p2pSessionManager.send(
            P2PMessage.gameStart(
                levelSeed = seed,
                levelNumber = 1,
                hostName = localName,
                difficulty = difficulty.name
            )
        )
    }

    fun getGame(): HashiGame? = sharedGame

    suspend fun applyLocalBridge(n1: Int, n2: Int): HashiGame? =
        applyLocalMove("bridge:$n1:$n2")

    suspend fun applyLocalNodeTap(nodeId: Int): HashiGame? =
        applyLocalMove("node:$nodeId")

    private suspend fun applyLocalMove(payload: String): HashiGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val updated = applyMovePayload(game, payload) ?: return null
        if (updated == game) return updated
        sharedGame = updated
        if (updated.moves > game.moves) {
            isMyTurn = false
            publishSession(
                difficulty = updated.level.difficulty,
                seed = updated.level.seed,
                isActive = true
            )
        }
        p2pSessionManager.send(P2PMessage.move(payload))
        return updated
    }

    suspend fun onRemoteMessage(message: P2PMessage): HashiGame? {
        return when (message.type) {
            P2PMessage.TYPE_GAME_START -> {
                val seed = message.levelSeed ?: return null
                val levelNumber = message.levelNumber ?: 1
                val difficulty = message.difficulty?.let {
                    runCatching { Difficulty.valueOf(it) }.getOrNull()
                } ?: Difficulty.MEDIUM
                val level = HashiGenerator.generate(seed, levelNumber, difficulty)
                val game = HashiEngine.createInitialGame(level)
                sharedGame = game
                isMyTurn = false
                remoteName = message.playerName ?: remoteName
                publishSession(difficulty, seed, isActive = true)
                game
            }
            P2PMessage.TYPE_MOVE -> {
                if (isMyTurn) return sharedGame
                val payload = message.movePayload ?: return null
                val game = sharedGame ?: return null
                val previousMoves = game.moves
                val updated = applyMovePayload(game, payload) ?: return null
                sharedGame = updated
                if (updated.moves > previousMoves) {
                    isMyTurn = true
                    publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
                }
                updated
            }
            P2PMessage.TYPE_RESIGN -> {
                isMyTurn = false
                sharedGame
            }
            else -> sharedGame
        }
    }

    suspend fun resign() {
        p2pSessionManager.send(P2PMessage.resign())
    }

    fun onRoundWon(localWon: Boolean) {
        val session = _session.value ?: return
        val newLocal = session.localScore + if (localWon) 1 else 0
        val newRemote = session.remoteScore + if (localWon) 0 else 1
        val newLevel = HashiGenerator.generate(
            session.seed + newLocal + newRemote,
            newLocal + newRemote + 1,
            session.difficulty
        )
        val newGame = HashiEngine.createInitialGame(newLevel)
        sharedGame = newGame
        isMyTurn = if (localWon) {
            p2pSessionManager.role.value != P2PRole.HOST
        } else {
            p2pSessionManager.role.value == P2PRole.HOST
        }
        _session.value = session.copy(
            localScore = newLocal,
            remoteScore = newRemote,
            activePlayerName = if (isMyTurn) localName else remoteName
        )
    }

    fun end() {
        _session.value = null
        sharedGame = null
        isMyTurn = false
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.LOCAL_P2P,
            localPlayerName = localName,
            remotePlayerName = remoteName,
            activePlayerName = if (isMyTurn) localName else remoteName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }

    private fun applyMovePayload(game: HashiGame, payload: String): HashiGame? {
        return when {
            payload.startsWith("bridge:") -> {
                val parts = payload.removePrefix("bridge:").split(":")
                if (parts.size != 2) return null
                val n1 = parts[0].toIntOrNull() ?: return null
                val n2 = parts[1].toIntOrNull() ?: return null
                HashiEngine.onBridgeTap(game, n1, n2)
            }
            payload.startsWith("node:") -> {
                val nodeId = payload.removePrefix("node:").toIntOrNull() ?: return null
                HashiEngine.onNodeTap(game, nodeId)
            }
            else -> null
        }
    }
}
