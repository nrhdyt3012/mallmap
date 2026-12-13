package com.example.mallmap

import com.example.mallmap.data.googleCalendarUrl
import kotlin.test.Test
import kotlin.test.assertTrue

class GoogleCalendarTest {
    @Test
    fun acaraSatuHari() {
        val url = googleCalendarUrl("Konser & Bazar", "", "Atrium", "2026-12-20 15:00", "2026-12-20 18:00")
        assertTrue("text=Konser%20%26%20Bazar" in url)
        assertTrue("dates=20261220T150000/20261220T180000" in url)
    }

    @Test
    fun sepanjangHariDanBerulang() {
        val allDay = googleCalendarUrl("A", "", "", "2026-12-30 00:00", "2026-12-31 23:59")
        assertTrue("dates=20261230/20270101" in allDay)
        val daily = googleCalendarUrl("A", "", "", "2026-12-15 10:00", "2026-12-17 21:00")
        assertTrue("dates=20261215T100000/20261215T210000" in daily)
        assertTrue("COUNT%3D3" in daily)
    }
}
