package com.example.mallmap

import com.example.mallmap.data.floorLevelOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FloorOrderTest {
    @Test
    fun urutanDariBasementKeAtas() {
        val names = listOf("2", "UG", "Lantai 1", "B1", "G", "LG", "Basement 2")
        assertEquals(
            listOf("Basement 2", "B1", "LG", "G", "UG", "Lantai 1", "2"),
            names.sortedBy { floorLevelOf(it) },
        )
    }

    @Test
    fun namaTidakDikenal() {
        assertNull(floorLevelOf("Rooftop"))
    }
}
