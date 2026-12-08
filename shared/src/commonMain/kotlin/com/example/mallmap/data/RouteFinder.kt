package com.example.mallmap.data

import kotlin.math.ceil
import kotlin.math.max

data class RouteResult(
    val path: List<MapNode>,
    val distanceM: Double,
    val minutes: Int,
    val passed: List<Venue>,
    val steps: List<String>,
)

/** Dijkstra di atas graf node/edge, lalu diubah menjadi petunjuk berbasis patokan venue. */
object RouteFinder {
    private const val WALK_M_PER_MIN = 72.0 // ~1,2 m/detik

    fun find(kiosk: Kiosk, target: Venue): RouteResult? {
        val siteId = Repo.siteOfFloor(kiosk.floorId).id
        val floorIds = Repo.floorsOf(siteId).map { it.id }.toSet()
        val nodes = Repo.nodes.filter { it.floorId in floorIds }.associateBy { it.id }

        val adj = HashMap<Int, MutableList<Pair<Int, Double>>>()
        for (e in Repo.edges) {
            if (e.fromNodeId in nodes && e.toNodeId in nodes) {
                adj.getOrPut(e.fromNodeId) { mutableListOf() }.add(e.toNodeId to e.distanceM)
                adj.getOrPut(e.toNodeId) { mutableListOf() }.add(e.fromNodeId to e.distanceM)
            }
        }

        val dist = HashMap<Int, Double>()
        val prev = HashMap<Int, Int>()
        val done = HashSet<Int>()
        dist[kiosk.nodeId] = 0.0
        while (true) {
            // Graf kecil (puluhan node): pilih node belum selesai dengan jarak terkecil
            val u = dist.filterKeys { it !in done }.minByOrNull { it.value }?.key ?: break
            if (u == target.nodeId) break
            done.add(u)
            val d = dist.getValue(u)
            for ((v, w) in adj[u].orEmpty()) {
                val nd = d + w
                if (nd < (dist[v] ?: Double.MAX_VALUE)) {
                    dist[v] = nd
                    prev[v] = u
                }
            }
        }
        val total = dist[target.nodeId] ?: return null

        val ids = ArrayList<Int>()
        var cur: Int? = target.nodeId
        while (cur != null) { ids.add(cur); cur = prev[cur] }
        ids.reverse()
        val path = ids.mapNotNull { nodes[it] }

        // Susun langkah per lantai
        val steps = mutableListOf<String>()
        val passedAll = mutableListOf<Venue>()
        var i = 0
        while (i < path.size) {
            var j = i
            while (j + 1 < path.size && path[j + 1].floorId == path[i].floorId) j++
            val seg = path.subList(i, j + 1)
            val isLast = j == path.lastIndex
            val between = seg.filterIndexed { idx, _ -> idx != 0 && !(isLast && idx == seg.lastIndex) }
            val venues = between.flatMap { n -> Repo.venues.filter { it.nodeId == n.id && it.id != target.id } }
            passedAll += venues
            val floorName = Repo.floor(seg.first().floorId).name
            steps += if (venues.isEmpty()) "Ikuti lorong di $floorName"
            else "Lurus melewati ${shortList(venues)} di $floorName"
            if (!isLast) {
                val change = path[j]
                steps += "Naik ${changeWord(change.type)} ke ${Repo.floor(path[j + 1].floorId).name}"
            }
            i = j + 1
        }
        steps += "${target.name} ada di sisi ${sideText(path, target)}"

        return RouteResult(path, total, max(1, ceil(total / WALK_M_PER_MIN).toInt()), passedAll, steps)
    }

    /** Maksimal 4 nama; bila lebih, utamakan venue patokan (landmark). */
    private fun shortList(v: List<Venue>): String {
        val chosen = if (v.size <= 4) v else v.filter { it.isLandmark }.ifEmpty { v }.take(4)
        return chosen.joinToString(", ") { it.name }
    }

    private fun changeWord(type: String) = when (type) {
        "lift" -> "lift"
        "stairs" -> "tangga"
        else -> "eskalator"
    }

    /** Kiri/kanan dihitung dari arah berjalan terakhir (ke timur: "left" tetap kiri; ke barat: terbalik). */
    private fun sideText(path: List<MapNode>, target: Venue): String {
        if (target.side == "both") return "kiri dan kanan"
        val last = path.last()
        val before = path.getOrNull(path.size - 2)
        val dirX = if (before != null && before.floorId == last.floorId) last.x - before.x else 0f
        val left = if (dirX < 0) target.side == "right" else target.side == "left"
        return if (left) "kiri" else "kanan"
    }
}
