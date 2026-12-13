package com.example.mallmap.data

/**
 * Jadwal tayang videotron dibuat seperti panduan acara TV: satu "blok tayang" = rentang jam harian
 * (mis. 06:00-12:00) berisi playlist konten yang diputar berulang selama blok itu aktif.
 * Blok pada satu videotron tidak boleh beririsan. Blok boleh melewati tengah malam (18:00-06:00).
 */
data class ScheduleBlock(
    val videotronId: Int, val start: String, val end: String, val schedules: List<AdSchedule>,
    val days: String = "1234567",
)

/** "HH:mm" -> menit sejak 00:00. */
fun minutesOf(hhmm: String): Int = hhmm.substring(0, 2).toInt() * 60 + hhmm.substring(3, 5).toInt()

/** Jam selesai dalam menit; "23:59" berarti sampai akhir hari. */
fun endMinutesOf(hhmm: String): Int = if (hhmm == "23:59") 1440 else minutesOf(hhmm)

/** Rentang menit pada satu hari. Blok yang melewati tengah malam dipecah jadi dua rentang. */
fun dayRanges(start: String, end: String): List<IntRange> {
    val s = minutesOf(start)
    val e = endMinutesOf(end)
    return if (s < e) listOf(s until e) else listOf(s until 1440, 0 until e)
}

fun rangesOverlap(a: List<IntRange>, b: List<IntRange>) =
    a.any { x -> b.any { y -> x.first <= y.last && y.first <= x.last } }

/** Durasi satu putaran playlist (detik) = jumlah durasi semua konten di blok. */
fun loopSeconds(durations: List<Int>) = durations.sum()
