package com.example.mallmap.data

/**
 * Jam bersifat opsional. Event tanpa jam disimpan sebagai 00:00 (mulai) dan 23:59 (selesai),
 * sehingga format "yyyy-MM-dd HH:mm" ke server tidak berubah.
 */
const val DAY_START = "00:00"
const val DAY_END = "23:59"

/**
 * Venue/tenant yang berpartisipasi di event ini. Boleh kosong (event tingkat tempat).
 * Data lama (tanpa venueIds) jatuh ke venueId tunggal; venueId 0 berarti tidak ada venue.
 */
val Event.allVenueIds: List<Int> get() = venueIds.ifEmpty { listOf(venueId) }.filter { it != 0 }.distinct()

/** Semua tempat/situs event ini: yang dipilih langsung ditambah tempat dari venue-venue-nya (data lama). */
val Event.allSiteIds: List<Int>
    get() = (
            siteIds + allVenueIds.mapNotNull { id ->
                Repo.venue(id)?.let { v -> Repo.floors.firstOrNull { it.id == v.floorId }?.siteId }
            }
            ).distinct()

private fun clockOf(s: String): String? = s.substringAfter(' ', "").take(5).takeIf { it.length == 5 }

/** Jam mulai, atau null bila event tidak menentukan jam mulai. */
fun Event.startTime(): String? = clockOf(startAt)?.takeIf { it != DAY_START }

/** Jam selesai, atau null bila event tidak menentukan jam selesai. */
fun Event.endTime(): String? = clockOf(endAt)?.takeIf { it != DAY_END }

/** Jumlah hari event (minimal 1, tanggal mulai dan selesai dihitung). */
fun Event.dayCount(): Int {
    val s = startDate() ?: return 1
    val e = endDate() ?: return 1
    return (e.toEpochDay() - s.toEpochDay() + 1).toInt().coerceAtLeast(1)
}

/** "10.00 – 15.00", "Mulai 10.00", "Sampai 21.00", atau "Sepanjang hari". */
fun Event.timeLabelOrAllDay(): String {
    val s = startTime()?.replace(':', '.')
    val e = endTime()?.replace(':', '.')
    return when {
        s != null && e != null -> "$s \u2013 $e"
        s != null -> "Mulai $s"
        e != null -> "Sampai $e"
        else -> "Sepanjang hari"
    }
}

private fun two(n: Int) = n.toString().padStart(2, '0')

/** "2026-12-20". */
fun CalDate.iso(): String = "${year.toString().padStart(4, '0')}-${two(month)}-${two(day)}"

/** Contoh: "17 Des 2026", "17 Des – 20 Des 2026", "30 Des 2026 – 2 Jan 2027". */
fun rangeLabel(s: CalDate, e: CalDate): String = when {
    s == e -> "${s.shortLabel()} ${s.year}"
    s.year == e.year -> "${s.shortLabel()} \u2013 ${e.shortLabel()} ${e.year}"
    else -> "${s.shortLabel()} ${s.year} \u2013 ${e.shortLabel()} ${e.year}"
}

/** Format jam "HH:mm" dari angka. */
fun clock(hour: Int, minute: Int): String = "${two(hour)}:${two(minute)}"