package com.example.mallmap.data

import androidx.compose.runtime.mutableStateListOf

/**
 * Repository sementara (in-memory) yang isinya sama dengan database/seed.sql.
 * Nanti ganti isi fungsi-fungsi di sini dengan panggilan REST API (Retrofit) ke backend Laravel;
 * layar-layar UI tidak perlu diubah.
 */
object Repo {
    const val DEMO_ADMIN_EMAIL = "admin@mallmap.test"
    const val DEMO_ADMIN_PASSWORD = "admin123"

    val sites = mutableStateListOf(
        Site(1, "Royal Plaza", "mall", "Jl. Jend. A. Yani, Surabaya", -7.3125, 112.7340),
        Site(2, "Tunjungan Plaza (demo)", "mall", "Jl. Basuki Rahmat, Surabaya", -7.2624, 112.7380),
    )
    val floors = mutableStateListOf(
        Floor(1, 1, 1, "Lantai 1", 1000, 600, 0.1),
        Floor(2, 1, 2, "Lantai 2", 1000, 600, 0.1),
        Floor(3, 2, 1, "Lantai 1", 1000, 600, 0.1),
    )
    val categories = listOf(
        Category(1, "Makanan & Minuman"), Category(2, "Retail"),
        Category(3, "Hiburan"), Category(4, "Buku & Alat Tulis"),
    )
    val nodes = mutableStateListOf(
        MapNode(1, 1, 100f, 300f, "corridor"), MapNode(2, 1, 250f, 300f, "corridor"),
        MapNode(3, 1, 400f, 300f, "corridor"), MapNode(4, 1, 500f, 300f, "corridor"),
        MapNode(5, 1, 600f, 300f, "corridor"), MapNode(6, 1, 700f, 300f, "corridor"),
        MapNode(7, 1, 800f, 300f, "escalator"), MapNode(8, 1, 900f, 300f, "corridor"),
        MapNode(9, 2, 300f, 300f, "corridor"), MapNode(10, 2, 500f, 300f, "corridor"),
        MapNode(11, 2, 800f, 300f, "escalator"), MapNode(12, 2, 900f, 300f, "corridor"),
        MapNode(13, 3, 200f, 300f, "corridor"), MapNode(14, 3, 500f, 300f, "corridor"),
        MapNode(15, 3, 800f, 300f, "corridor"),
    )
    val edges = mutableStateListOf(
        MapEdge(1, 1, 2, 15.0), MapEdge(2, 2, 3, 15.0), MapEdge(3, 3, 4, 10.0),
        MapEdge(4, 4, 5, 10.0), MapEdge(5, 5, 6, 10.0), MapEdge(6, 6, 7, 10.0),
        MapEdge(7, 7, 8, 10.0), MapEdge(8, 7, 11, 12.0), MapEdge(9, 9, 10, 20.0),
        MapEdge(10, 10, 11, 30.0), MapEdge(11, 11, 12, 10.0),
        MapEdge(12, 13, 14, 30.0), MapEdge(13, 14, 15, 30.0),
    )
    val kiosks = mutableStateListOf(
        Kiosk(1, 1, 4, "Kiosk Lantai 1 Tengah", 500f, 300f),
        Kiosk(2, 3, 14, "Kiosk Tunjungan", 500f, 300f),
    )
    val videotrons = mutableStateListOf(Videotron(1, 1, "Videotron Lantai 1 Timur", "Dekat pintu timur lantai 1", 950f, 230f))
    val adContents = mutableStateListOf(
        AdContent(1, "Promo Akhir Tahun", "Gramedia", 10, "https://www.w3schools.com/html/mov_bbb.mp4"),
        AdContent(2, "Menu Burger Baru", "McDonald's", 15, "https://media.w3.org/2010/05/sintel/trailer.mp4"),
        AdContent(3, "Diskon Perkakas", "Mr DIY", 10, "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"),
    )

    // Data yang bisa diubah admin
    val venues = mutableStateListOf(
        Venue(1, 1, 2, 5, "Mr DIY", "Perlengkapan rumah dan perkakas.", 600f, 250f, "left", true),
        Venue(2, 1, 1, 6, "KFC", "Ayam goreng dan makanan cepat saji.", 700f, 350f, "right", true),
        Venue(3, 1, 1, 7, "McDonald's", "Burger dan makanan cepat saji.", 800f, 250f, "left", true),
        Venue(4, 1, 4, 8, "Gramedia", "Buku, alat tulis, dan perlengkapan sekolah.", 900f, 350f, "right", true),
        Venue(5, 1, 2, 1, "Hypermart", "Supermarket dan kebutuhan harian.", 100f, 250f, "left", true),
        Venue(6, 1, 2, 2, "Watsons", "Kesehatan dan kecantikan.", 250f, 250f, "left", false),
        Venue(7, 1, 1, 3, "Starbucks", "Kopi dan minuman.", 400f, 350f, "right", true),
        Venue(8, 1, 3, 4, "Atrium Lantai 1", "Area panggung untuk acara dan pameran.", 500f, 180f, "both", false),
        Venue(9, 2, 3, 12, "XXI Cinema", "Bioskop.", 900f, 350f, "right", true),
        Venue(10, 2, 3, 10, "Timezone", "Arena permainan keluarga.", 500f, 250f, "left", false),
        Venue(11, 2, 1, 9, "Food Court", "Berbagai pilihan makanan.", 300f, 350f, "right", false),
        Venue(12, 3, 1, 13, "Toko Roti Sederhana", "Roti dan kue.", 200f, 350f, "right", false),
        Venue(13, 3, 1, 15, "Cafe Tunjungan", "Kafe santai.", 800f, 250f, "left", false),
    )
    val events = mutableStateListOf(
        Event(1, 8, "Konser JKT48", "Penampilan spesial akhir tahun.", dt(2026, 12, 20, 15, 0), dt(2026, 12, 20, 18, 0)),
        Event(2, 4, "Diskon Akhir Tahun Gramedia", "Diskon hingga 30% untuk buku pilihan.", dt(2026, 12, 15, 10, 0), dt(2026, 12, 31, 21, 0)),
        Event(3, 8, "Band Tipe-X Live", "Penampilan band live.", dt(2026, 12, 12, 19, 0), dt(2026, 12, 12, 21, 0)),
        Event(4, 9, "Nonton Bareng Premiere", "Pemutaran perdana film terbaru.", dt(2026, 12, 18, 19, 0), dt(2026, 12, 18, 22, 0)),
    )
    // Jadwal tayang harian per videotron. Satu blok (jam mulai-selesai) berisi playlist yang diputar berulang.
    // Blok pada satu videotron tidak boleh beririsan; blok boleh melewati tengah malam (mis. 18:00-06:00).
    val schedules = mutableStateListOf(
        AdSchedule(1, 1, 1, "06:00", "12:00", 1),
        AdSchedule(2, 1, 2, "06:00", "12:00", 2),
        AdSchedule(3, 1, 2, "12:00", "18:00", 1),
        AdSchedule(4, 1, 3, "12:00", "18:00", 2),
        AdSchedule(5, 1, 3, "18:00", "06:00", 1),
        AdSchedule(6, 1, 1, "18:00", "06:00", 2),
    )

    private fun p2(n: Int) = n.toString().padStart(2, '0')
    private fun dt(y: Int, m: Int, d: Int, h: Int, min: Int) = "$y-${p2(m)}-${p2(d)} ${p2(h)}:${p2(min)}"

    // ---- Query ----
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
    fun nodesOfFloor(floorId: Int) = nodes.filter { it.floorId == floorId }
    fun edgesOfFloor(floorId: Int): List<MapEdge> {
        val ids = nodesOfFloor(floorId).map { it.id }.toSet()
        return edges.filter { it.fromNodeId in ids && it.toNodeId in ids }
    }
    fun kioskOf(siteId: Int): Kiosk? {
        val ids = floorsOf(siteId).map { it.id }
        return kiosks.firstOrNull { it.floorId in ids }
    }

    // ---- CRUD (id = 0 berarti data baru) ----
    fun saveVenue(v: Venue) {
        if (v.id == 0) { venues.add(v.copy(id = (venues.maxOfOrNull { it.id } ?: 0) + 1)); return }
        val i = venues.indexOfFirst { it.id == v.id }
        if (i >= 0) venues[i] = v
    }
    fun deleteVenue(id: Int) {
        venues.removeAll { it.id == id }
        events.removeAll { it.venueId == id }
    }
    fun saveEvent(e: Event) {
        if (e.id == 0) { events.add(e.copy(id = (events.maxOfOrNull { it.id } ?: 0) + 1)); return }
        val i = events.indexOfFirst { it.id == e.id }
        if (i >= 0) events[i] = e
    }
    fun deleteEvent(id: Int) { events.removeAll { it.id == id } }

    // ---- Jadwal tayang videotron (blok waktu) ----
    /** Blok tayang suatu videotron, urut dari jam mulai paling awal. */
    fun blocksOf(videotronId: Int): List<ScheduleBlock> =
        schedules.filter { it.videotronId == videotronId }
            .groupBy { it.startAt to it.endAt }
            .map { (k, v) -> ScheduleBlock(videotronId, k.first, k.second, v.sortedBy { it.playOrder }) }
            .sortedBy { it.start }

    /** True bila rentang jam beririsan dengan blok lain di videotron yang sama (blok yang sedang diubah diabaikan). */
    fun blockOverlaps(videotronId: Int, start: String, end: String, ignore: ScheduleBlock? = null): Boolean {
        val mine = dayRanges(start, end)
        return blocksOf(videotronId).any { b ->
            val same = ignore != null && b.start == ignore.start && b.end == ignore.end
            !same && rangesOverlap(mine, dayRanges(b.start, b.end))
        }
    }

    /** Simpan satu blok: menggantikan blok lama (bila ada) dengan playlist baru sesuai urutan [adIds]. */
    fun saveBlock(videotronId: Int, old: ScheduleBlock?, start: String, end: String, adIds: List<Int>) {
        if (old != null) schedules.removeAll { s -> s.id in old.schedules.map { it.id } }
        adIds.forEachIndexed { i, adId ->
            schedules.add(AdSchedule(next(schedules.map { it.id }), videotronId, adId, start, end, i + 1))
        }
    }
    fun deleteBlock(block: ScheduleBlock) {
        val ids = block.schedules.map { it.id }
        schedules.removeAll { it.id in ids }
    }

    // ---- Tempat, lantai, konten ----
    private fun next(ids: List<Int>) = (ids.maxOrNull() ?: 0) + 1
    fun saveSite(s: Site) {
        val i = sites.indexOfFirst { it.id == s.id }
        if (i >= 0) sites[i] = s else sites.add(s.copy(id = next(sites.map { it.id })))
    }
    fun deleteSite(id: Int) {
        floorsOf(id).forEach { deleteFloor(it.id) }
        sites.removeAll { it.id == id }
    }
    /** Lantai baru langsung punya lorong lurus (3 node) supaya venue bisa ditambahkan. */
    fun addFloor(siteId: Int) {
        val level = (floorsOf(siteId).maxOfOrNull { it.level } ?: 0) + 1
        val id = next(floors.map { it.id })
        val n = next(nodes.map { it.id })
        val e = next(edges.map { it.id })
        floors.add(Floor(id, siteId, level, "Lantai $level", 1000, 600, 0.1))
        listOf(200f, 500f, 800f).forEachIndexed { i, x -> nodes.add(MapNode(n + i, id, x, 300f, "corridor")) }
        edges.add(MapEdge(e, n, n + 1, 30.0))
        edges.add(MapEdge(e + 1, n + 1, n + 2, 30.0))
        if (kioskOf(siteId) == null) kiosks.add(Kiosk(next(kiosks.map { it.id }), id, n + 1, "Pintu utama", 500f, 300f))
    }
    fun deleteFloor(id: Int) {
        venues.filter { it.floorId == id }.forEach { deleteVenue(it.id) }
        val gone = nodesOfFloor(id).map { it.id }
        edges.removeAll { it.fromNodeId in gone || it.toNodeId in gone }
        nodes.removeAll { it.floorId == id }
        kiosks.removeAll { it.floorId == id }
        val boards = videotrons.filter { it.floorId == id }.map { it.id }
        schedules.removeAll { it.videotronId in boards }
        videotrons.removeAll { it.floorId == id }
        floors.removeAll { it.id == id }
    }
    fun addVideotron(floorId: Int) {
        val id = next(videotrons.map { it.id })
        videotrons.add(Videotron(id, floorId, "Videotron $id", floor(floorId).name, 950f, 230f))
    }
    fun deleteVideotron(id: Int) {
        schedules.removeAll { it.videotronId == id }
        videotrons.removeAll { it.id == id }
    }
    fun saveAd(a: AdContent) {
        val i = adContents.indexOfFirst { it.id == a.id }
        if (i >= 0) adContents[i] = a else adContents.add(a.copy(id = next(adContents.map { it.id })))
    }
    fun deleteAd(id: Int) {
        schedules.removeAll { it.adContentId == id }
        adContents.removeAll { it.id == id }
    }
}
