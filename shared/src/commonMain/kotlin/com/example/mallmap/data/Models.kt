package com.example.mallmap.data

// Waktu disimpan sebagai teks "yyyy-MM-dd HH:mm": urutan teks = urutan waktu (tanpa library tanggal).
data class Site(val id: Int, val name: String, val type: String, val address: String, val lat: Double, val lng: Double)

/** Denah lantai berupa gambar statis (planUrl, link https ke png/jpg/svg). Kosong = denah belum diunggah. */
data class Floor(val id: Int, val siteId: Int, val level: Int, val name: String, val planUrl: String = "")
data class Category(val id: Int, val name: String)

/**
 * Posisi pin di denah memakai pecahan 0..1 terhadap lebar/tinggi gambar (bukan piksel),
 * jadi tetap benar walau gambar denah diganti ukurannya. x = y = -1 berarti belum diberi pin.
 */
data class Venue(
    val id: Int, val floorId: Int, val categoryId: Int,
    val name: String, val description: String,
    val x: Float = -1f, val y: Float = -1f,
) {
    val hasPin: Boolean get() = x in 0f..1f && y in 0f..1f
}

data class Event(
    val id: Int, val venueId: Int, val title: String, val description: String,
    val startAt: String, val endAt: String,
)

data class Videotron(val id: Int, val floorId: Int, val name: String, val locationDesc: String, val x: Float, val y: Float)

/** videoUrl boleh link mp4, mp3, foto, atau YouTube. isImage = true memaksa dianggap foto. */
data class AdContent(val id: Int, val title: String, val advertiser: String, val durationSec: Int, val videoUrl: String = "", val isImage: Boolean = false)
data class AdSchedule(
    val id: Int, val videotronId: Int, val adContentId: Int,
    val startAt: String, val endAt: String, val playOrder: Int,
)
