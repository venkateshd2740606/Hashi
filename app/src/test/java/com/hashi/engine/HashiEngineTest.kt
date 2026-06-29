package com.hashi.engine

import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.GameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HashiEngineTest {

    @Test
    fun tutorialLevel_isValidAndSolvable() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        assertTrue(HashiEngine.validateLevel(level))
    }

    @Test
    fun bridgeTap_placesBridgeAndIncrementsMoves() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = HashiEngine.createInitialGame(level)
        game = HashiEngine.onBridgeTap(game, 0, 1)
        assertEquals(1, game.moves)
        assertEquals(1, game.bridges[HashiEngine.edgeKey(0, 1)])
    }

    @Test
    fun solveTutorial_completesGame() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = HashiEngine.createInitialGame(level)
        game = HashiEngine.onBridgeTap(game, 0, 1)
        assertTrue(HashiEngine.isWon(game))
        assertEquals(GameStatus.COMPLETED, game.status)
    }

    @Test
    fun generatedLevel_isValid() {
        val level = HashiGenerator.generate(12345L, 1, Difficulty.EASY)
        assertTrue(HashiEngine.validateLevel(level))
    }

    @Test
    fun nodeTap_selectsThenConnects() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = HashiEngine.createInitialGame(level)
        game = HashiEngine.onNodeTap(game, 0)
        assertEquals(0, game.selectedNodeId)
        game = HashiEngine.onNodeTap(game, 1)
        assertEquals(1, game.moves)
        assertEquals(null, game.selectedNodeId)
    }

    @Test
    fun generator_sameSeed_producesSameLevel() {
        val a = HashiGenerator.generate(999L, 5, Difficulty.MEDIUM)
        val b = HashiGenerator.generate(999L, 5, Difficulty.MEDIUM)
        assertEquals(a.nodes, b.nodes)
        assertEquals(a.solutionBridges, b.solutionBridges)
    }

    @Test
    fun applyHint_addsOneBridge() {
        val level = HashiGenerator.generate(777L, 1, Difficulty.EASY)
        val game = HashiEngine.createInitialGame(level)
        val updated = HashiEngine.applyHint(game)
        assertEquals(1, updated.hintsUsed)
        assertFalse(updated.bridges.isEmpty())
        assertNotNull(HashiEngine.getHintMove(game))
    }

    @Test
    fun doubleBridge_cyclesUpToTwo() {
        val level = TutorialLevels.getTutorialLevel(3)!!
        var game = HashiEngine.createInitialGame(level)
        game = HashiEngine.onBridgeTap(game, 0, 1)
        assertEquals(1, game.bridges[HashiEngine.edgeKey(0, 1)])
        game = HashiEngine.onBridgeTap(game, 0, 1)
        assertEquals(2, game.bridges[HashiEngine.edgeKey(0, 1)])
    }
}
