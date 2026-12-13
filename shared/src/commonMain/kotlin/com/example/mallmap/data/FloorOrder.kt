package com.example.mallmap.data

/*
 * Urutan lantai ditentukan dari namanya: B2, B1, LG, G, UG, 1, 2, ...
 * Angka urutan disimpan di Floor.level: B2 = -4, B1 = -3, LG = -2, G = -1, UG = 0, lantai n = n
 * (jadi data lama "Lantai 1", "Lantai 2" tetap cocok).
 */

/** Angka urutan dari nama lantai, atau null bila namanya tidak dikenali (mis. "Rooftop"). */
fun floorLevelOf(name: String): Int? {
    val key = name.lowercase().filter { it.isLetterOrDigit() }
        .removePrefix("lantai").removePrefix("floor").removePrefix("lt")
    return when (key) {
        "lg", "lowerground" -> -2
        "g", "gf", "ground", "groundfloor", "dasar" -> -1
        "ug", "upperground" -> 0
        "b", "basement" -> -3
        else -> {
            val basement = Regex("(?:b|basement)(\\d{1,2})").matchEntire(key)?.groupValues?.get(1)?.toInt()
            if (basement != null) -(basement + 2) else Regex("l?(\\d{1,3})").matchEntire(key)?.groupValues?.get(1)?.toInt()
        }
    }
}

fun floorOrder(f: Floor): Int = floorLevelOf(f.name) ?: f.level

/** Label pendek untuk lencana lantai: B1, LG, G, UG, 1, ... */
fun floorCode(f: Floor): String {
    val n = floorLevelOf(f.name) ?: return f.name.take(2).uppercase()
    return when {
        n <= -3 -> "B${-n - 2}"
        n == -2 -> "LG"
        n == -1 -> "G"
        n == 0 -> "UG"
        else -> "$n"
    }
}
