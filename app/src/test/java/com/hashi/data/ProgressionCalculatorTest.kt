package com.hashi.data

import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.GameStatus
import com.hashi.engine.HashiEngine
import com.hashi.engine.HashiGenerator
import com.hashi.util.ProgressionCalculator
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionCalculatorTest {

    @Test
    fun xpForCompletedGame_isPositive() {
        val level = HashiGenerator.generate(1L, 1, Difficulty.EASY)
        val game = HashiEngine.createInitialGame(level).copy(status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(game) > 0)
    }

    @Test
    fun xpForGame_withHints_isLowerThanWithoutHints() {
        val level = HashiGenerator.generate(1L, 1, Difficulty.EASY)
        val withHints = HashiEngine.createInitialGame(level).copy(hintsUsed = 2, status = GameStatus.COMPLETED)
        val noHints = HashiEngine.createInitialGame(level).copy(hintsUsed = 0, status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(noHints) >= ProgressionCalculator.xpForGame(withHints))
    }
}
