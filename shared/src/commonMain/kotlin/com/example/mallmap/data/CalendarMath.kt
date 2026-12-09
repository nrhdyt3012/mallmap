package com.example.mallmap.data

/** Hitungan kalender sederhana (tanpa library) untuk layar Event. Tanggal disimpan sebagai teks "yyyy-MM-dd HH:mm". */
val MONTH_NAMES = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
val MONTH_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
val DAY_NAMES = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

fun isLeapYear(y: Int) = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0

fun daysInMonth(y: Int, m: Int): Int = when (m) {
    2 -> if (isLeapYear(y)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

data class CalDate(val year: Int, val month: Int, val day: Int) : Comparable<CalDate> {
    override fun compareTo(other: CalDate): Int = when {
        year != other.year -> year.compareTo(other.year)
        month != other.month -> month.compareTo(other.month)
        else -> day.compareTo(other.day)
    }

    /** Jumlah hari sejak 1970-01-01 (algoritma days-from-civil). */
    fun toEpochDay(): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + (if (month > 2) -3 else 9)).toLong()
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun plusDays(n: Int): CalDate = fromEpochDay(toEpochDay() + n)

    /** 1 = Senin ... 7 = Minggu. */
    val dayOfWeek: Int get() = (((toEpochDay() + 3) % 7 + 7) % 7).toInt() + 1

    /** Contoh: "Rabu, 9 Desember 2026". */
    fun label(): String = "${DAY_NAMES[dayOfWeek - 1]}, $day ${MONTH_NAMES[month - 1]} $year"

    /** Contoh: "9 Des". */
    fun shortLabel(): String = "$day ${MONTH_SHORT[month - 1]}"

    companion object {
        fun fromEpochDay(epochDay: Long): CalDate {
            val z = epochDay + 719468
            val era = (if (z >= 0) z else z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = if (mp < 10) mp + 3 else mp - 9
            return CalDate((if (m <= 2) y + 1 else y).toInt(), m.toInt(), d.toInt())
        }
    }
}

/** Mengambil tanggal dari teks "yyyy-MM-dd..." atau null bila formatnya salah. */
fun parseDateOrNull(s: String): CalDate? {
    val p = s.trim().take(10).split("-")
    if (p.size != 3) return null
    val y = p[0].toIntOrNull()
    val m = p[1].toIntOrNull()
    val d = p[2].toIntOrNull()
    if (y == null || m == null || d == null || m !in 1..12 || d !in 1..daysInMonth(y, m)) return null
    return CalDate(y, m, d)
}

/** "2026-12-20 15:00" -> "15.00". */
fun timeLabel(s: String): String = s.substringAfter(' ', "").take(5).replace(':', '.')

fun Event.startDate(): CalDate? = parseDateOrNull(startAt)
fun Event.endDate(): CalDate? = parseDateOrNull(endAt)

/** Event tampil di tanggal [d] bila d berada di antara tanggal mulai dan tanggal selesai (inklusif). */
fun Event.occursOn(d: CalDate): Boolean {
    val s = startDate() ?: return false
    val e = endDate() ?: s
    return d >= s && d <= e
}
