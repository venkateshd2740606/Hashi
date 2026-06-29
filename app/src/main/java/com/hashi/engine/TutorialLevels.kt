package com.hashi.engine

import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.HashiLevel
import com.hashi.domain.model.HashiNode

object TutorialLevels {

    val all: List<HashiLevel> = listOf(
        level1Basics(),
        level2BridgeCount(),
        level3Crossing(),
        level4DoubleBridges(),
        level5Challenge()
    )

    fun getTutorialLevel(index: Int): HashiLevel? = all.getOrNull(index)

    private fun level1Basics(): HashiLevel {
        val nodes = listOf(
            HashiNode(0, 1, 0, 1),
            HashiNode(1, 1, 4, 1)
        )
        val solution = mapOf(HashiEngine.edgeKey(0, 1) to 1)
        return HashiLevel(
            seed = 1,
            levelNumber = 1,
            difficulty = Difficulty.BEGINNER,
            isTutorial = true,
            gridRows = 3,
            gridCols = 5,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size
        )
    }

    private fun level2BridgeCount(): HashiLevel {
        val nodes = listOf(
            HashiNode(0, 0, 2, 2),
            HashiNode(1, 2, 2, 2),
            HashiNode(2, 4, 2, 2)
        )
        val solution = mapOf(
            HashiEngine.edgeKey(0, 1) to 1,
            HashiEngine.edgeKey(1, 2) to 1
        )
        return HashiLevel(
            seed = 2,
            levelNumber = 2,
            difficulty = Difficulty.BEGINNER,
            isTutorial = true,
            gridRows = 5,
            gridCols = 5,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size
        )
    }

    private fun level3Crossing(): HashiLevel {
        val nodes = listOf(
            HashiNode(0, 1, 0, 2),
            HashiNode(1, 1, 4, 2),
            HashiNode(2, 0, 2, 1),
            HashiNode(3, 2, 2, 1)
        )
        val solution = mapOf(
            HashiEngine.edgeKey(0, 1) to 1,
            HashiEngine.edgeKey(2, 3) to 1
        )
        return HashiLevel(
            seed = 3,
            levelNumber = 3,
            difficulty = Difficulty.EASY,
            isTutorial = true,
            gridRows = 3,
            gridCols = 5,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size
        )
    }

    private fun level4DoubleBridges(): HashiLevel {
        val nodes = listOf(
            HashiNode(0, 1, 0, 3),
            HashiNode(1, 1, 4, 3),
            HashiNode(2, 0, 2, 2),
            HashiNode(3, 2, 2, 2)
        )
        val solution = mapOf(
            HashiEngine.edgeKey(0, 1) to 2,
            HashiEngine.edgeKey(2, 3) to 1
        )
        return HashiLevel(
            seed = 4,
            levelNumber = 4,
            difficulty = Difficulty.EASY,
            isTutorial = true,
            gridRows = 3,
            gridCols = 5,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size
        )
    }

    private fun level5Challenge(): HashiLevel {
        val nodes = listOf(
            HashiNode(0, 0, 0, 2),
            HashiNode(1, 0, 4, 2),
            HashiNode(2, 2, 0, 3),
            HashiNode(3, 2, 2, 4),
            HashiNode(4, 2, 4, 3),
            HashiNode(5, 4, 2, 2)
        )
        val solution = mapOf(
            HashiEngine.edgeKey(0, 2) to 1,
            HashiEngine.edgeKey(0, 1) to 1,
            HashiEngine.edgeKey(1, 4) to 1,
            HashiEngine.edgeKey(2, 3) to 2,
            HashiEngine.edgeKey(3, 4) to 2,
            HashiEngine.edgeKey(3, 5) to 1,
            HashiEngine.edgeKey(4, 5) to 1
        )
        return HashiLevel(
            seed = 5,
            levelNumber = 5,
            difficulty = Difficulty.MEDIUM,
            isTutorial = true,
            gridRows = 5,
            gridCols = 5,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size
        )
    }
}
