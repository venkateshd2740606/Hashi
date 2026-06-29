package com.hashi.engine

import com.hashi.domain.model.GameStatus
import com.hashi.domain.model.HashiGame
import com.hashi.domain.model.HashiLevel
import com.hashi.domain.model.HashiNode

object HashiEngine {

    fun createInitialGame(level: HashiLevel): HashiGame = HashiGame(level = level)

    fun edgeKey(n1: Int, n2: Int): String {
        val a = minOf(n1, n2)
        val b = maxOf(n1, n2)
        return "$a:$b"
    }

    fun parseEdgeKey(key: String): Pair<Int, Int>? {
        val parts = key.split(":")
        if (parts.size != 2) return null
        val a = parts[0].toIntOrNull() ?: return null
        val b = parts[1].toIntOrNull() ?: return null
        return a to b
    }

    fun nodeById(level: HashiLevel, id: Int): HashiNode? =
        level.nodes.firstOrNull { it.id == id }

    fun onNodeTap(game: HashiGame, nodeId: Int): HashiGame {
        if (nodeById(game.level, nodeId) == null) return game
        val selected = game.selectedNodeId
        if (selected == null) {
            return game.copy(selectedNodeId = nodeId, lastPlayedAt = System.currentTimeMillis())
        }
        if (selected == nodeId) {
            return game.copy(selectedNodeId = null, lastPlayedAt = System.currentTimeMillis())
        }
        if (!areAligned(game.level, selected, nodeId) || !hasClearPath(game.level, selected, nodeId)) {
            return game.copy(selectedNodeId = nodeId, lastPlayedAt = System.currentTimeMillis())
        }
        return cycleBridge(game, selected, nodeId).copy(
            selectedNodeId = null,
            lastPlayedAt = System.currentTimeMillis()
        )
    }

    fun onBridgeTap(game: HashiGame, n1: Int, n2: Int): HashiGame {
        if (n1 == n2) return game
        if (!areAligned(game.level, n1, n2) || !hasClearPath(game.level, n1, n2)) return game
        return cycleBridge(game, n1, n2).copy(
            selectedNodeId = null,
            lastPlayedAt = System.currentTimeMillis()
        )
    }

    fun cycleBridge(game: HashiGame, n1: Int, n2: Int): HashiGame {
        val key = edgeKey(n1, n2)
        val current = game.bridges[key] ?: 0
        for (step in 1..3) {
            val next = (current + step) % 3
            if (!isBridgePlacementValid(game, n1, n2, next)) continue
            val newBridges = game.bridges.toMutableMap()
            if (next == 0) newBridges.remove(key) else newBridges[key] = next
            val updated = game.copy(bridges = newBridges)
            val changed = next != current
            val won = isWon(updated)
            return updated.copy(
                moves = if (changed) game.moves + 1 else game.moves,
                status = if (won) GameStatus.COMPLETED else game.status,
                completedAt = if (won) System.currentTimeMillis() else game.completedAt
            )
        }
        return game
    }

    fun nodeDegree(bridges: Map<String, Int>, nodeId: Int): Int =
        bridges.entries.sumOf { (key, count) ->
            val ends = parseEdgeKey(key) ?: return@sumOf 0
            when (nodeId) {
                ends.first, ends.second -> count
                else -> 0
            }
        }

    fun areAligned(level: HashiLevel, n1: Int, n2: Int): Boolean {
        val a = nodeById(level, n1) ?: return false
        val b = nodeById(level, n2) ?: return false
        return a.row == b.row || a.col == b.col
    }

    fun hasClearPath(level: HashiLevel, n1: Int, n2: Int): Boolean {
        val a = nodeById(level, n1) ?: return false
        val b = nodeById(level, n2) ?: return false
        if (a.row == b.row) {
            val row = a.row
            val cMin = minOf(a.col, b.col)
            val cMax = maxOf(a.col, b.col)
            if (cMax - cMin < 2) return false
            return level.nodes.none { node ->
                node.id != n1 && node.id != n2 &&
                    node.row == row && node.col in (cMin + 1) until cMax
            }
        }
        if (a.col == b.col) {
            val col = a.col
            val rMin = minOf(a.row, b.row)
            val rMax = maxOf(a.row, b.row)
            if (rMax - rMin < 2) return false
            return level.nodes.none { node ->
                node.id != n1 && node.id != n2 &&
                    node.col == col && node.row in (rMin + 1) until rMax
            }
        }
        return false
    }

    fun bridgeInteriorCells(level: HashiLevel, n1: Int, n2: Int): List<Pair<Int, Int>> {
        val a = nodeById(level, n1) ?: return emptyList()
        val b = nodeById(level, n2) ?: return emptyList()
        return if (a.row == b.row) {
            val row = a.row
            val cMin = minOf(a.col, b.col)
            val cMax = maxOf(a.col, b.col)
            (cMin + 1 until cMax).map { row to it }
        } else {
            val col = a.col
            val rMin = minOf(a.row, b.row)
            val rMax = maxOf(a.row, b.row)
            (rMin + 1 until rMax).map { it to col }
        }
    }

    fun bridgesCross(
        level: HashiLevel,
        n1: Int,
        n2: Int,
        n3: Int,
        n4: Int
    ): Boolean {
        val a = nodeById(level, n1) ?: return false
        val b = nodeById(level, n2) ?: return false
        val c = nodeById(level, n3) ?: return false
        val d = nodeById(level, n4) ?: return false
        val firstHorizontal = a.row == b.row
        val secondHorizontal = c.row == d.row
        if (firstHorizontal == secondHorizontal) return false
        val (h1, h2, v1, v2) = if (firstHorizontal) {
            listOf(a, b, c, d)
        } else {
            listOf(c, d, a, b)
        }
        val row = h1.row
        val col = v1.col
        val hMin = minOf(h1.col, h2.col)
        val hMax = maxOf(h1.col, h2.col)
        val vMin = minOf(v1.row, v2.row)
        val vMax = maxOf(v1.row, v2.row)
        if (col <= hMin || col >= hMax) return false
        if (row <= vMin || row >= vMax) return false
        return true
    }

    fun isBridgePlacementValid(game: HashiGame, n1: Int, n2: Int, count: Int): Boolean {
        if (count !in 0..2) return false
        if (count == 0) return true
        if (!areAligned(game.level, n1, n2) || !hasClearPath(game.level, n1, n2)) return false

        val key = edgeKey(n1, n2)
        val trial = game.bridges.toMutableMap()
        if (count == 0) trial.remove(key) else trial[key] = count

        for (node in game.level.nodes) {
            if (nodeDegree(trial, node.id) > node.required) return false
        }

        for ((otherKey, otherCount) in game.bridges) {
            if (otherCount <= 0 || otherKey == key) continue
            val ends = parseEdgeKey(otherKey) ?: continue
            if (bridgesCross(game.level, n1, n2, ends.first, ends.second)) {
                val trialCount = trial[otherKey] ?: 0
                if (trialCount > 0) return false
            }
        }
        for ((otherKey, otherCount) in trial) {
            if (otherCount <= 0 || otherKey == key) continue
            val ends = parseEdgeKey(otherKey) ?: continue
            if (bridgesCross(game.level, n1, n2, ends.first, ends.second)) return false
        }
        return true
    }

    fun isConnected(bridges: Map<String, Int>, level: HashiLevel): Boolean {
        if (level.nodes.isEmpty()) return true
        val active = bridges.filterValues { it > 0 }
        if (active.isEmpty()) return level.nodes.size == 1

        val adjacency = mutableMapOf<Int, MutableSet<Int>>()
        level.nodes.forEach { adjacency[it.id] = mutableSetOf() }
        active.forEach { (key, _) ->
            val ends = parseEdgeKey(key) ?: return@forEach
            adjacency.getOrPut(ends.first) { mutableSetOf() }.add(ends.second)
            adjacency.getOrPut(ends.second) { mutableSetOf() }.add(ends.first)
        }

        val start = level.nodes.first().id
        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(start)
        visited.add(start)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            adjacency[current].orEmpty().forEach { next ->
                if (visited.add(next)) queue.add(next)
            }
        }
        return visited.size == level.nodes.size
    }

    fun isWon(game: HashiGame): Boolean = isWon(game.bridges, game.level)

    fun isWon(bridges: Map<String, Int>, level: HashiLevel): Boolean {
        if (level.nodes.isEmpty()) return false
        for (node in level.nodes) {
            if (nodeDegree(bridges, node.id) != node.required) return false
        }
        for ((key, count) in bridges) {
            if (count <= 0) continue
            val ends = parseEdgeKey(key) ?: return false
            if (!hasClearPath(level, ends.first, ends.second)) return false
            if (count > 2) return false
        }
        if (!isConnected(bridges, level)) return false

        val keys = bridges.filterValues { it > 0 }.keys.toList()
        for (i in keys.indices) {
            for (j in i + 1 until keys.size) {
                val a = parseEdgeKey(keys[i]) ?: continue
                val b = parseEdgeKey(keys[j]) ?: continue
                if (bridgesCross(level, a.first, a.second, b.first, b.second)) return false
            }
        }
        return true
    }

    fun getHintMove(game: HashiGame): Pair<Int, Int>? {
        if (isWon(game)) return null
        for ((key, target) in game.level.solutionBridges) {
            val current = game.bridges[key] ?: 0
            if (current < target) {
                val ends = parseEdgeKey(key) ?: continue
                return ends.first to ends.second
            }
        }
        return null
    }

    fun applyHint(game: HashiGame): HashiGame {
        val hint = getHintMove(game) ?: return game
        val key = edgeKey(hint.first, hint.second)
        val current = game.bridges[key] ?: 0
        val target = game.level.solutionBridges[key] ?: (current + 1)
        val next = (current + 1).coerceAtMost(target)
        if (!isBridgePlacementValid(game, hint.first, hint.second, next)) return game
        val newBridges = game.bridges.toMutableMap()
        newBridges[key] = next
        val updated = game.copy(
            bridges = newBridges,
            hintsUsed = game.hintsUsed + 1,
            moves = game.moves + 1,
            lastPlayedAt = System.currentTimeMillis()
        )
        val won = isWon(updated)
        return updated.copy(
            status = if (won) GameStatus.COMPLETED else updated.status,
            completedAt = if (won) System.currentTimeMillis() else updated.completedAt
        )
    }

    fun validateLevel(level: HashiLevel): Boolean {
        if (level.gridRows < 3 || level.gridCols < 3 || level.nodes.isEmpty()) return false
        if (level.nodes.any { it.required !in 1..8 }) return false
        if (level.nodes.sumOf { it.required } % 2 != 0) return false
        if (level.nodes.distinctBy { it.row to it.col }.size != level.nodes.size) return false

        for ((key, count) in level.solutionBridges) {
            if (count !in 1..2) return false
            val ends = parseEdgeKey(key) ?: return false
            if (!hasClearPath(level, ends.first, ends.second)) return false
        }
        for (node in level.nodes) {
            if (nodeDegree(level.solutionBridges, node.id) != node.required) return false
        }
        if (!isConnected(level.solutionBridges, level)) return false

        val solutionKeys = level.solutionBridges.filterValues { it > 0 }.keys.toList()
        for (i in solutionKeys.indices) {
            for (j in i + 1 until solutionKeys.size) {
                val a = parseEdgeKey(solutionKeys[i]) ?: continue
                val b = parseEdgeKey(solutionKeys[j]) ?: continue
                if (bridgesCross(level, a.first, a.second, b.first, b.second)) return false
            }
        }

        val solved = createInitialGame(level).copy(bridges = level.solutionBridges)
        return isWon(solved)
    }

    fun optimalMoveCount(game: HashiGame): Int =
        game.level.solutionBridges.values.sum().coerceAtLeast(1)
}
