package com.example.mallmap.data

// Waktu disimpan sebagai teks "yyyy-MM-dd HH:mm": urutan teks = urutan waktu (tanpa library tanggal).
data class Site(val id: Int, val name: String, val type: String, val address: String, val lat: Double, val lng: Double)
data class Floor(val id: Int, val siteId: Int, val level: Int, val name: String, val widthPx: Int, val heightPx: Int, val metersPerPixel: Double)
data class Category(val id: Int, val name: String)
data class MapNode(val id: Int, val floorId: Int, val x: Float, val y: Float, val type: String)
data class MapEdge(val id: Int, val fromNodeId: Int, val toNodeId: Int, val distanceM: Double)

/** side: "left" | "right" | "both" (relatif terhadap arah berjalan ke timur / sumbu x positif) */
data class Venue(
    val id: Int, val floorId: Int, val categoryId: Int, val nodeId: Int,
    val name: String, val description: String,
    val x: Float, val y: Float, val side: String, val isLandmark: Boolean,
)

data class Event(
    val id: Int, val venueId: Int, val title: String, val description: String,
    val startAt: String, val endAt: String,
)

data class Kiosk(val id: Int, val floorId: Int, val nodeId: Int, val name: String, val x: Float, val y: Float)
data class Videotron(val id: Int, val floorId: Int, val name: String, val locationDesc: String, val x: Float, val y: Float)
data class AdContent(val id: Int, val title: String, val advertiser: String, val durationSec: Int, val videoUrl: String = "", val isImage: Boolean = false)
data class AdSchedule(
    val id: Int, val videotronId: Int, val adContentId: Int,
    val startAt: String, val endAt: String, val playOrder: Int,
)
