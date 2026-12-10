package com.example.mallmap.data

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import io.ktor.http.HttpMethod
import kotlinx.coroutines.*

object Repo {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var isAdmin by mutableStateOf(false)

    val sites = mutableStateListOf<Site>()
    val floors = mutableStateListOf<Floor>()
    val categories = mutableStateListOf<Category>()
    val videotrons = mutableStateListOf<Videotron>()
    val adContents = mutableStateListOf<AdContent>()
    val venues = mutableStateListOf<Venue>()
    val events = mutableStateListOf<Event>()
    val schedules = mutableStateListOf<AdSchedule>()

    // ---- Muat data dari server ----
    private fun <T> SnapshotStateList<T>.setAll(items: List<T>) { clear(); addAll(items) }

    private suspend fun fetch() {
        val d = Api.get<Snapshot>("/data")
        sites.setAll(d.sites); floors.setAll(d.floors); categories.setAll(d.categories)
        venues.setAll(d.venues); events.setAll(d.events); videotrons.setAll(d.videotrons)
        adContents.setAll(d.adContents); schedules.setAll(d.adSchedules)
    }

    private fun launchApi(block: suspend () -> Unit) {
        scope.launch {
            loading = true; error = null
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Gagal terhubung ke server" }
            finally { loading = false }
        }
    }

    private fun mutate(block: suspend () -> Unit) = launchApi { block(); fetch() }

    /** Panggil sekali saat aplikasi mulai, dan untuk tombol "Coba lagi". */
    fun load() = launchApi { fetch() }

    // ---- Login admin ----
    fun login(email: String, password: String, onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            loading = true; error = null
            val ok = try { Api.login(email, password); true }
            catch (e: Exception) { error = e.message ?: "Login gagal"; false }
            isAdmin = ok; loading = false
            onDone(ok)
        }
    }
    fun logout() { Api.logout(); isAdmin = false }

    // ---- Query (disalin dari Repo.kt lama, tanpa perubahan) ----
    fun floorsOf(siteId: Int) = floors.filter { it.siteId == siteId }
    fun floor(id: Int) = floors.first { it.id == id }
    fun siteOfFloor(floorId: Int) = sites.first { it.id == floor(floorId).siteId }
    fun venue(id: Int) = venues.firstOrNull { it.id == id }
    fun category(id: Int) = categories.firstOrNull { it.id == id }
    fun venuesOfSite(siteId: Int): List<Venue> {
        val ids = floorsOf(siteId).map { it.id }
        return venues.filter { it.floorId in ids }
    }
    fun eventsOfVenue(venueId: Int) = events.filter { it.venueId == venueId }.sortedBy { it.startAt }
    fun eventsOfSite(siteId: Int): List<Event> {
        val ids = venuesOfSite(siteId).map { it.id }
        return events.filter { it.venueId in ids }.sortedBy { it.startAt }
    }

    /** Blok tayang suatu videotron, urut dari jam mulai paling awal. */
    fun blocksOf(videotronId: Int): List<ScheduleBlock> =
        schedules.filter { it.videotronId == videotronId }
            .groupBy { it.startAt to it.endAt }
            .map { (k, v) -> ScheduleBlock(videotronId, k.first, k.second, v.sortedBy { it.playOrder }) }
            .sortedBy { it.start }

    /** True bila rentang jam beririsan dengan blok lain di videotron yang sama. */
    fun blockOverlaps(videotronId: Int, start: String, end: String, ignore: ScheduleBlock? = null): Boolean {
        val mine = dayRanges(start, end)
        return blocksOf(videotronId).any { b ->
            val same = ignore != null && b.start == ignore.start && b.end == ignore.end
            !same && rangesOverlap(mine, dayRanges(b.start, b.end))
        }
    }

    // ---- CRUD: memanggil API ----
    fun saveVenue(v: Venue) = mutate {
        if (v.id == 0) Api.push(HttpMethod.Post, "/admin/venues", v)
        else Api.push(HttpMethod.Put, "/admin/venues/${v.id}", v)
    }
    fun deleteVenue(id: Int) = mutate { Api.delete("/admin/venues/$id") }

    fun saveEvent(e: Event) = mutate {
        if (e.id == 0) Api.push(HttpMethod.Post, "/admin/events", e)
        else Api.push(HttpMethod.Put, "/admin/events/${e.id}", e)
    }
    fun deleteEvent(id: Int) = mutate { Api.delete("/admin/events/$id") }

    fun saveBlock(videotronId: Int, old: ScheduleBlock?, start: String, end: String, adIds: List<Int>) = mutate {
        val oldIds = old?.schedules?.map { it.id } ?: emptyList()
        Api.push(HttpMethod.Post, "/admin/ad-schedules/block", BlockReq(videotronId, start, end, adIds, oldIds))
    }
    fun deleteBlock(block: ScheduleBlock) = mutate {
        Api.push(HttpMethod.Post, "/admin/ad-schedules/block/delete", IdsReq(block.schedules.map { it.id }))
    }

    fun saveSite(s: Site) = mutate {
        if (s.id == 0 || sites.none { it.id == s.id }) Api.push(HttpMethod.Post, "/admin/sites", s)
        else Api.push(HttpMethod.Put, "/admin/sites/${s.id}", s)
    }
    fun deleteSite(id: Int) = mutate { Api.delete("/admin/sites/$id") }

    fun addFloor(siteId: Int) = mutate {
        val level = (floorsOf(siteId).maxOfOrNull { it.level } ?: 0) + 1
        Api.push(HttpMethod.Post, "/admin/floors", Floor(0, siteId, level, "Lantai $level"))
    }
    fun saveFloor(f: Floor) = mutate { Api.push(HttpMethod.Put, "/admin/floors/${f.id}", f) }
    fun deleteFloor(id: Int) = mutate { Api.delete("/admin/floors/$id") }

    fun addVideotron(floorId: Int) = mutate {
        val n = (videotrons.maxOfOrNull { it.id } ?: 0) + 1
        Api.push(HttpMethod.Post, "/admin/videotrons", Videotron(0, floorId, "Videotron $n", floor(floorId).name, 950f, 230f))
    }
    fun deleteVideotron(id: Int) = mutate { Api.delete("/admin/videotrons/$id") }

    fun saveAd(a: AdContent) = mutate {
        if (a.id == 0 || adContents.none { it.id == a.id }) Api.push(HttpMethod.Post, "/admin/ad-contents", a)
        else Api.push(HttpMethod.Put, "/admin/ad-contents/${a.id}", a)
    }
    fun deleteAd(id: Int) = mutate { Api.delete("/admin/ad-contents/$id") }
}