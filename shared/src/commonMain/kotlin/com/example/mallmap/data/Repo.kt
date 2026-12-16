package com.example.mallmap.data

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import io.ktor.http.HttpMethod
import kotlinx.coroutines.*

object Repo {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    /** Akun yang sedang masuk, atau null untuk pengunjung tanpa akun. */
    var user by mutableStateOf<User?>(null)
    val canManage: Boolean get() = user?.role == "admin" || user?.role == "superadmin"
    val users = mutableStateListOf<User>()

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

    // ---- Akun ----
    /** [onDone] menerima null bila berhasil, atau pesan kesalahan. */
    fun login(email: String, password: String, onDone: (String?) -> Unit) = auth(onDone) { Api.login(email, password) }

    private fun auth(onDone: (String?) -> Unit, request: suspend () -> LoginResp) {
        scope.launch {
            loading = true; error = null
            val message = try {
                val r = request()
                user = User(r.id, r.name, r.email, r.gender, r.role)
                null
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { e.message ?: "Gagal terhubung ke server" }
            loading = false
            onDone(message)
        }
    }

    fun logout() {
        val old = Api.forgetToken()
        user = null
        users.clear()
        if (old != null) scope.launch {
            // gagal mencabut token di server tidak menghalangi logout di aplikasi
            try { Api.revoke(old) } catch (e: CancellationException) { throw e } catch (_: Exception) {}
        }
    }

    fun loadUsers() = launchApi { users.setAll(Api.get<List<User>>("/admin/users")) }
    fun saveUser(u: UserReq) = launchApi {
        if (u.id == 0) Api.push(HttpMethod.Post, "/admin/users", u)
        else Api.push(HttpMethod.Put, "/admin/users/${u.id}", u)
        users.setAll(Api.get<List<User>>("/admin/users"))
        if (u.id == user?.id) user = user?.copy(name = u.name, email = u.email, gender = u.gender)
    }
    fun deleteUser(id: Int) = launchApi {
        Api.delete("/admin/users/$id")
        users.setAll(Api.get<List<User>>("/admin/users"))
    }

    // ---- Query (disalin dari Repo.kt lama, tanpa perubahan) ----
    fun floorsOf(siteId: Int) = floors.filter { it.siteId == siteId }.sortedBy { floorOrder(it) }
    fun floor(id: Int) = floors.first { it.id == id }
    fun siteOfFloor(floorId: Int) = sites.first { it.id == floor(floorId).siteId }
    fun videotronsOf(siteId: Int) = videotrons.filter { it.siteId == siteId }
    fun floorOfVideotron(v: Videotron): Floor? = floors.firstOrNull { it.id == v.floorId }
    fun siteOfVideotron(v: Videotron): Site? = sites.firstOrNull { it.id == v.siteId }
    fun venue(id: Int) = venues.firstOrNull { it.id == id }
    fun category(id: Int) = categories.firstOrNull { it.id == id }
    fun venuesOfSite(siteId: Int): List<Venue> {
        val ids = floorsOf(siteId).map { it.id }
        return venues.filter { it.floorId in ids }
    }
    fun eventsOfVenue(venueId: Int) = events.filter { venueId in it.allVenueIds }.sortedBy { it.startAt }
    fun eventsOfSite(siteId: Int): List<Event> {
        return events.filter { e -> siteId in e.allSiteIds }.sortedBy { it.startAt }
    }

    /** Blok tayang suatu videotron, urut dari jam mulai paling awal. */
    fun blocksOf(videotronId: Int): List<ScheduleBlock> =
        schedules.filter { it.videotronId == videotronId }
            .groupBy { Triple(it.startAt, it.endAt, it.days) }
            .map { (k, v) -> ScheduleBlock(videotronId, k.first, k.second, v.sortedBy { it.playOrder }, k.third) }
            .sortedBy { it.start }

    /** True bila jam dan harinya beririsan dengan blok lain di videotron yang sama. */
    fun blockOverlaps(videotronId: Int, start: String, end: String, days: String, ignore: ScheduleBlock? = null): Boolean {
        val mine = weeklyRanges(start, end, days)
        return blocksOf(videotronId).any { b ->
            val same = ignore != null && b.start == ignore.start && b.end == ignore.end && b.days == ignore.days
            !same && rangesOverlap(mine, weeklyRanges(b.start, b.end, b.days))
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

    fun saveBlock(videotronId: Int, old: ScheduleBlock?, start: String, end: String, days: String, items: List<BlockItem>) = mutate {
        val oldIds = old?.schedules?.map { it.id } ?: emptyList()
        Api.push(HttpMethod.Post, "/admin/ad-schedules/block", BlockReq(videotronId, start, end, days, items, oldIds))
    }
    fun copySchedule(from: Int, to: Int) = mutate {
        Api.push(HttpMethod.Post, "/admin/ad-schedules/copy", CopyReq(from, to))
    }
    fun deleteBlock(block: ScheduleBlock) = mutate {
        Api.push(HttpMethod.Post, "/admin/ad-schedules/block/delete", IdsReq(block.schedules.map { it.id }))
    }

    fun saveSite(s: Site) = mutate {
        if (s.id == 0 || sites.none { it.id == s.id }) Api.push(HttpMethod.Post, "/admin/sites", s)
        else Api.push(HttpMethod.Put, "/admin/sites/${s.id}", s)
    }
    fun deleteSite(id: Int) = mutate { Api.delete("/admin/sites/$id") }

    /** [onCreated] dipanggil dengan id lantai baru setelah data dari server termuat. */
    fun addFloor(siteId: Int, name: String, planUrl: String, onCreated: (Int) -> Unit = {}) = launchApi {
        val level = floorLevelOf(name) ?: ((floorsOf(siteId).maxOfOrNull { floorOrder(it) } ?: 0) + 1)
        val created = Api.create<Floor, Floor>("/admin/floors", Floor(0, siteId, level, name, planUrl))
        fetch()
        onCreated(created.id)
    }
    fun saveFloor(f: Floor) = mutate {
        Api.push(HttpMethod.Put, "/admin/floors/${f.id}", f.copy(level = floorOrder(f)))
    }
    fun deleteFloor(id: Int) = mutate { Api.delete("/admin/floors/$id") }

    fun saveVideotron(v: Videotron, onSaved: (Int) -> Unit = {}) = launchApi {
        val id = if (v.id == 0) Api.create<Videotron, Videotron>("/admin/videotrons", v).id
        else v.id.also { Api.push(HttpMethod.Put, "/admin/videotrons/$it", v) }
        fetch()
        onSaved(id)
    }
    fun deleteVideotron(id: Int) = mutate { Api.delete("/admin/videotrons/$id") }

    /** [onDone] menerima null bila tersimpan, atau pesan penolakan dari server. */
    fun saveAd(a: AdContent, onDone: (String?) -> Unit) {
        scope.launch {
            loading = true; error = null
            val message = try {
                if (a.id == 0 || adContents.none { it.id == a.id }) Api.push(HttpMethod.Post, "/admin/ad-contents", a)
                else Api.push(HttpMethod.Put, "/admin/ad-contents/${a.id}", a)
                fetch()
                null
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { e.message ?: "Gagal terhubung ke server" }
            loading = false
            onDone(message)
        }
    }
    fun deleteAd(id: Int) = mutate { Api.delete("/admin/ad-contents/$id") }
}