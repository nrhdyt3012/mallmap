package com.example.mallmap.data

/*
 * Tautan "tambah acara" Google Calendar. Tidak perlu API key atau login di aplikasi ini:
 * Google membuka form yang sudah terisi, lalu pengunjung sendiri yang menekan Simpan.
 * Jam ditulis tanpa zona waktu, jadi mengikuti zona waktu kalender pengunjung.
 */

private fun encodeUrl(s: String): String = buildString {
    for (byte in s.encodeToByteArray()) {
        val n = byte.toInt() and 0xff
        val c = n.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "-_.~") append(c)
        else append('%').append(n.toString(16).uppercase().padStart(2, '0'))
    }
}

private fun calDate(text: String): CalDate =
    CalDate(text.substring(0, 4).toInt(), text.substring(5, 7).toInt(), text.substring(8, 10).toInt())

private fun CalDate.compact() =
    "$year${month.toString().padStart(2, '0')}${day.toString().padStart(2, '0')}"

/** [startAt] dan [endAt] berformat "yyyy-MM-dd HH:mm". 00:00–23:59 dianggap acara sepanjang hari. */
fun googleCalendarUrl(title: String, details: String, location: String, startAt: String, endAt: String): String {
    val start = calDate(startAt)
    val end = calDate(endAt)
    val from = startAt.substring(11, 16)
    val to = endAt.substring(11, 16)
    fun stamp(d: CalDate, time: String) = "${d.compact()}T${time.replace(":", "")}00"

    var repeat = ""
    val dates = when {
        // tanggal selesai pada acara sehari penuh bersifat eksklusif
        from == "00:00" && to == "23:59" -> "${start.compact()}/${end.plusDays(1).compact()}"
        // beberapa hari dengan jam: diulang tiap hari pada jam yang sama
        start != end && to > from -> {
            val count = end.toEpochDay() - start.toEpochDay() + 1
            repeat = "&recur=" + encodeUrl("RRULE:FREQ=DAILY;COUNT=$count")
            "${stamp(start, from)}/${stamp(start, to)}"
        }
        else -> "${stamp(start, from)}/${stamp(end, to)}"
    }

    return "https://calendar.google.com/calendar/render?action=TEMPLATE" +
        "&text=${encodeUrl(title)}&dates=$dates&details=${encodeUrl(details)}&location=${encodeUrl(location)}$repeat"
}
