package com.hashi.engine

import com.hashi.domain.model.Difficulty
import com.hashi.domain.model.GenerationProfile
import com.hashi.domain.model.HashiLevel
import com.hashi.domain.model.HashiNode
import kotlin.random.Random

object HashiGenerator {

    fun generate(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        generationProfile: GenerationProfile = GenerationProfile()
    ): HashiLevel {
        var attemptSeed = seed
        repeat(64) {
            val level = buildLevel(attemptSeed, levelNumber, difficulty, generationProfile)
            if (HashiEngine.validateLevel(level)) return level
            attemptSeed++
        }
        return TutorialLevels.getTutorialLevel(1)!!.copy(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            isTutorial = false,
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    fun generateForChallenge(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty
    ): HashiLevel = generate(seed, levelNumber, difficulty)

    fun seedFromLevelNumber(levelNumber: Int, difficulty: Difficulty): Long {
        val difficultyOffset = difficulty.ordinal * 100_000L
        return levelNumber.toLong() * 9973L + difficultyOffset + 42L
    }

    fun formatShareText(seed: Long, levelNumber: Int, difficulty: Difficulty): String =
        "Hashi Bridges Level\nSeed: $seed\nLevel: $levelNumber\nDifficulty: ${difficulty.name}"

    private fun buildLevel(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        profile: GenerationProfile
    ): HashiLevel {
        val random = Random(seed)
        val nodeCount = nodeCountFor(difficulty, profile.colorCountModifier)
        val (gridRows, gridCols) = gridSizeFor(difficulty, profile.gridSizeModifier)
        val (nodes, solution) = placeNodesAndSolution(random, gridRows, gridCols, nodeCount)
        return HashiLevel(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            gridRows = gridRows,
            gridCols = gridCols,
            nodes = nodes,
            solutionBridges = solution,
            nodeCount = nodes.size,
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    private fun placeNodesAndSolution(
        random: Random,
        gridRows: Int,
        gridCols: Int,
        nodeCount: Int
    ): Pair<List<HashiNode>, Map<String, Int>> {
        val cells = (0 until gridRows * gridCols).shuffled(random).take(nodeCount)
        val nodes = cells.mapIndexed { index, cell ->
            HashiNode(
                id = index,
                row = cell / gridCols,
                col = cell % gridCols,
                required = 0
            )
        }

        val validEdges = mutableListOf<Pair<Int, Int>>()
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val a = nodes[i].id
                val b = nodes[j].id
                if (HashiEngine.hasClearPath(
                        levelOf(nodes, gridRows, gridCols),
                        a,
                        b
                    ) && HashiEngine.areAligned(levelOf(nodes, gridRows, gridCols), a, b)
                ) {
                    validEdges += a to b
                }
            }
        }

        if (validEdges.isEmpty()) return fallbackNodes(gridRows, gridCols)

        val parent = IntArray(nodes.size) { it }
        fun find(x: Int): Int {
            if (parent[x] != x) parent[x] = find(parent[x])
            return parent[x]
        }
        fun union(a: Int, b: Int): Boolean {
            val ra = find(a)
            val rb = find(b)
            if (ra == rb) return false
            parent[rb] = ra
            return true
        }

        val solution = mutableMapOf<String, Int>()
        validEdges.shuffled(random).forEach { (a, b) ->
            if (union(a, b)) solution[HashiEngine.edgeKey(a, b)] = 1
        }

        if (solution.size < nodes.size - 1) return fallbackNodes(gridRows, gridCols)

        repeat(random.nextInt(1, 4)) {
            val edge = validEdges.random(random)
            val key = HashiEngine.edgeKey(edge.first, edge.second)
            val current = solution[key] ?: 0
            if (current < 2) solution[key] = current + 1
        }

        val requiredNodes = nodes.map { node ->
            node.copy(required = HashiEngine.nodeDegree(solution, node.id).coerceIn(1, 8))
        }
        return requiredNodes to solution
    }

    private fun levelOf(nodes: List<HashiNode>, gridRows: Int, gridCols: Int): HashiLevel =
        HashiLevel(
            seed = 0,
            levelNumber = 1,
            difficulty = Difficulty.EASY,
            gridRows = gridRows,
            gridCols = gridCols,
            nodes = nodes,
            solutionBridges = emptyMap()
        )

    private fun fallbackNodes(gridRows: Int, gridCols: Int): Pair<List<HashiNode>, Map<String, Int>> {
        val nodes = listOf(
            HashiNode(0, 1, 0, 2),
            HashiNode(1, 1, gridCols - 1, 2)
        )
        val solution = mapOf(HashiEngine.edgeKey(0, 1) to 2)
        return nodes to solution
    }

    private fun nodeCountFor(difficulty: Difficulty, modifier: Int): Int {
        val base = when (difficulty) {
            Difficulty.BEGINNER -> 4
            Difficulty.EASY -> 5
            Difficulty.MEDIUM -> 6
            Difficulty.HARD -> 7
            Difficulty.EXPERT -> 8
            Difficulty.MASTER -> 9
            Difficulty.ENDLESS -> 6
        }
        return (base + modifier).coerceIn(4, 10)
    }

    private fun gridSizeFor(difficulty: Difficulty, modifier: Int): Pair<Int, Int> {
        val base = when (difficulty) {
            Difficulty.BEGINNER, Difficulty.EASY -> 5
            Difficulty.MEDIUM, Difficulty.HARD -> 6
            else -> 7
        }
        val size = (base + modifier).coerceIn(5, 8)
        return size to size
    }
}
