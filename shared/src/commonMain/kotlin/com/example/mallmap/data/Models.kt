package com.example.mallmap.data

import kotlinx.serialization.Serializable

@Serializable data class Site(val id: Int, val name: String, val type:
String, val address: String, val lat: Double, val lng: Double)
@Serializable data class Floor(val id: Int, val siteId: Int, val level: Int,
                               val name: String, val planUrl: String = "")
@Serializable data class Category(val id: Int, val name: String)
@Serializable data class Venue(
    val id: Int, val floorId: Int, val categoryId: Int,
    val name: String, val description: String,
    val x: Float = -1f, val y: Float = -1f,
) {
    val hasPin: Boolean get() = x in 0f..1f && y in 0f..1f
}
@Serializable data class Event(
    val id: Int, val venueId: Int, val title: String, val description:
    String,
    val startAt: String, val endAt: String,
    /** Semua venue tempat event berlangsung. Kosong = hanya [venueId] (data lama). */
    val venueIds: List<Int> = emptyList(),
    /** Tempat/situs (mal, kampus, bandara, ...). Event boleh tanpa venue, cukup menempel ke tempat. */
    val siteIds: List<Int> = emptyList(),
)
@Serializable data class Videotron(val id: Int, val floorId: Int, val name:
String, val locationDesc: String, val x: Float, val y: Float)
@Serializable data class AdContent(val id: Int, val title: String, val
advertiser: String, val durationSec: Int, val videoUrl: String = "", val
                                   isImage: Boolean = false)
@Serializable data class AdSchedule(
    val id: Int, val videotronId: Int, val adContentId: Int,
    val startAt: String, val endAt: String, val playOrder: Int,
)
// ---- Khusus komunikasi dengan API ----
@Serializable data class Snapshot( // jawaban GET /api/data
    val sites: List<Site> = emptyList(), val floors: List<Floor> =
        emptyList(),
    val categories: List<Category> = emptyList(), val venues: List<Venue> =
        emptyList(),
    val events: List<Event> = emptyList(), val videotrons: List<Videotron> =
        emptyList(),
    val adContents: List<AdContent> = emptyList(), val adSchedules:
    List<AdSchedule> = emptyList(),
)
@Serializable data class LoginReq(val email: String, val password: String)
@Serializable data class LoginResp(val token: String, val name: String = "")
@Serializable data class BlockReq(val videotronId: Int, val startAt: String,
                                  val endAt: String, val adIds: List<Int>, val oldIds: List<Int>)
@Serializable data class IdsReq(val ids: List<Int>)
@Serializable data class ApiError(val message: String = "")
