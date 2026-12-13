package com.example.mallmap

import com.example.mallmap.data.AdSchedule
import com.example.mallmap.data.ScheduleBlock
import com.example.mallmap.data.contractStatus
import com.example.mallmap.data.estimatedDailySpots
import com.example.mallmap.data.rangesOverlap
import com.example.mallmap.data.weeklyRanges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdContractTest {
    private fun block(start: String, end: String, vararg adIds: Int) = ScheduleBlock(
        1, start, end, adIds.mapIndexed { i, ad -> AdSchedule(i + 1, 1, ad, start, end, i + 1) },
    )

    private val durations = mapOf(1 to 15, 2 to 25)

    @Test
    fun perkiraanSpot() {
        val blocks = listOf(block("08:00", "12:00", 1, 2))
        assertEquals(360, estimatedDailySpots(1, blocks, "", "") { durations.getValue(it) })
        // layar baru buka jam 10: tinggal separuh
        assertEquals(180, estimatedDailySpots(1, blocks, "10:00", "22:00") { durations.getValue(it) })
    }

    @Test
    fun hariBerbedaTidakBentrok() {
        assertFalse(rangesOverlap(weeklyRanges("08:00", "12:00", "12345"), weeklyRanges("08:00", "12:00", "67")))
        assertTrue(rangesOverlap(weeklyRanges("22:00", "02:00", "7"), weeklyRanges("01:00", "03:00", "1")))
    }

    @Test
    fun statusKontrak() {
        assertEquals("Berakhir", contractStatus("2026-11-01", "2026-11-30", "2026-12-13"))
        assertEquals("Belum mulai", contractStatus("2027-01-01", "", "2026-12-13"))
        assertNull(contractStatus("", "", "2026-12-13"))
    }
}
