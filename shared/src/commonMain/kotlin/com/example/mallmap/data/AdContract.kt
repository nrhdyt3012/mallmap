package com.example.mallmap.data

/* Hari tayang dan masa kontrak. Hari ditulis "1234567": 1 = Senin ... 7 = Minggu. */

const val ALL_DAYS = "1234567"
val DAY_SHORT = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

fun daysLabel(days: String): String = when (days) {
    ALL_DAYS -> "Setiap hari"
    "12345" -> "Senin\u2013Jumat"
    "67" -> "Sabtu\u2013Minggu"
    else -> days.mapNotNull { DAY_SHORT.getOrNull(it - '1') }.joinToString(", ")
}

fun isoDate(d: CalDate): String =
    "${d.year}-${d.month.toString().padStart(2, '0')}-${d.day.toString().padStart(2, '0')}"

fun parseIsoDate(s: String): CalDate? {
    val p = s.split('-').mapNotNull { it.toIntOrNull() }
    return if (p.size == 3) CalDate(p[0], p[1], p[2]) else null
}

/** "1 Des 2026 – 31 Des 2026", atau "Tanpa batas tanggal". */
fun contractLabel(startDate: String, endDate: String): String {
    val s = parseIsoDate(startDate)
    val e = parseIsoDate(endDate)
    fun text(d: CalDate) = "${d.shortLabel()} ${d.year}"
    return when {
        s != null && e != null -> "${text(s)} \u2013 ${text(e)}"
        s != null -> "Mulai ${text(s)}"
        e != null -> "Sampai ${text(e)}"
        else -> "Tanpa batas tanggal"
    }
}

/** "Berakhir", "Belum mulai", atau null bila kontrak sedang berjalan. */
fun contractStatus(startDate: String, endDate: String, todayIso: String): String? = when {
    endDate.isNotBlank() && endDate < todayIso -> "Berakhir"
    startDate.isNotBlank() && startDate > todayIso -> "Belum mulai"
    else -> null
}

/** Rentang menit dalam satu minggu; blok yang melewati tengah malam ikut hari mulainya. */
fun weeklyRanges(start: String, end: String, days: String): List<IntRange> {
    val from = minutesOf(start)
    val to = endMinutesOf(end)
    val length = if (to > from) to - from else 1440 - from + to
    val week = 7 * 1440
    return days.flatMap { day ->
        val a = (day - '1') * 1440 + from
        val b = a + length
        if (b > week) listOf(a until week, 0 until b - week) else listOf(a until b)
    }
}
