package com.example.mallmap

import com.example.mallmap.data.CalDate
import com.example.mallmap.data.Event
import com.example.mallmap.data.daysInMonth
import com.example.mallmap.data.occursOn
import com.example.mallmap.data.parseDateOrNull
import com.example.mallmap.data.timeLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarMathTest {
    @Test fun weekdayAndLabel() {
        val d = CalDate(2026, 12, 9)
        assertEquals(3, d.dayOfWeek) // Rabu
        assertEquals("Rabu, 9 Desember 2026", d.label())
        assertEquals("9 Des", d.shortLabel())
        assertEquals(4, CalDate(1970, 1, 1).dayOfWeek) // Kamis
    }

    @Test fun plusDaysAcrossBoundaries() {
        assertEquals(CalDate(2027, 1, 1), CalDate(2026, 12, 31).plusDays(1))
        assertEquals(CalDate(2026, 11, 30), CalDate(2026, 12, 1).plusDays(-1))
        assertEquals(CalDate(2028, 2, 29), CalDate(2028, 2, 28).plusDays(1))
        assertEquals(CalDate(2027, 3, 1), CalDate(2027, 2, 28).plusDays(1))
        assertEquals(CalDate(2026, 12, 9), CalDate(2026, 12, 9).plusDays(400).plusDays(-400))
    }

    @Test fun monthLengths() {
        assertEquals(29, daysInMonth(2028, 2))
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(28, daysInMonth(2100, 2))
        assertEquals(30, daysInMonth(2026, 11))
        assertEquals(31, daysInMonth(2026, 12))
    }

    @Test fun parsing() {
        assertEquals(CalDate(2026, 12, 20), parseDateOrNull("2026-12-20 15:00"))
        assertNull(parseDateOrNull("2026-13-01"))
        assertNull(parseDateOrNull("2026-02-30"))
        assertNull(parseDateOrNull("bukan tanggal"))
        assertEquals("15.00", timeLabel("2026-12-20 15:00"))
    }

    @Test fun eventsSpanDays() {
        val sale = Event(1, 1, "Diskon", "", "2026-12-15 10:00", "2026-12-31 21:00")
        assertFalse(sale.occursOn(CalDate(2026, 12, 14)))
        assertTrue(sale.occursOn(CalDate(2026, 12, 15)))
        assertTrue(sale.occursOn(CalDate(2026, 12, 25)))
        assertTrue(sale.occursOn(CalDate(2026, 12, 31)))
        assertFalse(sale.occursOn(CalDate(2027, 1, 1)))
    }
}
