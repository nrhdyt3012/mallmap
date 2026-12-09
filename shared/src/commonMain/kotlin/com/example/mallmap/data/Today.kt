package com.example.mallmap.data

import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** Tanggal hari ini menurut zona waktu perangkat (kotlinx-datetime dipakai hanya untuk ini). */
fun today(): CalDate {
    val d = Clock.System.todayIn(TimeZone.currentSystemDefault())
    return CalDate(d.year, d.month.ordinal + 1, d.day)
}