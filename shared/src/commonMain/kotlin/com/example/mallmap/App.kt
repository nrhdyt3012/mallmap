package com.example.mallmap

import kotlin.math.roundToInt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import com.example.mallmap.ui.LocalDrawerShift
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.mallmap.ui.AdminDashboardScreen
import com.example.mallmap.ui.AdminEventsScreen
import com.example.mallmap.ui.AccountFooter
import com.example.mallmap.ui.AdminLoginScreen
import com.example.mallmap.ui.AdminUsersScreen
import com.example.mallmap.ui.AdminSiteFormScreen
import com.example.mallmap.ui.AdminSitesScreen
import com.example.mallmap.ui.AdminVenuesScreen
import com.example.mallmap.ui.MapsColors
import com.example.mallmap.ui.MapsTheme
import com.example.mallmap.ui.AdminVideotronScreen
import com.example.mallmap.ui.EventsScreen
import com.example.mallmap.ui.MapScreen
import com.example.mallmap.ui.AdminVenueFormScreen
import com.example.mallmap.ui.SearchScreen
import com.example.mallmap.ui.HomeMapScreen
import com.example.mallmap.ui.AllEventsScreen
import com.example.mallmap.ui.VideotronScreen
import com.example.mallmap.ui.LocalMenu
import com.example.mallmap.ui.LocalDrawerOpen
import com.example.mallmap.ui.LocalCloseDrawer
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.mallmap.ui.VenueDetailScreen
import com.example.mallmap.data.Repo

/** Daftar layar. Navigasi memakai tumpukan sederhana (tanpa library) agar jalan sama di Android, iOS, dan web. */
sealed class Screen {
    data object Home : Screen()
    data class MapScr(val siteId: Int, val venueId: Int = 0) : Screen() // venueId > 0: sorot venue di denah
    data class SearchScr(val siteId: Int) : Screen()
    data class EventsScr(val siteId: Int) : Screen()
    data class VenueScr(val venueId: Int) : Screen()
    data object AllEvents : Screen()
    data object Videotrons : Screen()
    data class VideotronOf(val videotronId: Int) : Screen() // buka langsung satu videotron
    data object AdminLogin : Screen()
    data object Admin : Screen()
    data object AdminUsers : Screen()
    data object AdminSites : Screen()
    data class AdminSiteForm(val siteId: Int) : Screen() // siteId 0 = tempat baru
    data object AdminVenues : Screen()
    data class AdminVenueForm(val venueId: Int, val siteId: Int) : Screen() // venueId 0 = venue baru
    data object AdminEvents : Screen()
    data object AdminVideotron : Screen()
}

/** Titik masuk bersama untuk semua platform. Android, iOS, dan web cukup memanggil App(). */
@Composable
fun App() {
    MapsTheme {
        Surface(Modifier.fillMaxSize()) {
            val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
            fun push(s: Screen) { stack.add(s) }
            fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

            val drawer = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            var drawerWidth by remember { mutableIntStateOf(0) }
            val drawerShift: () -> Int = remember {
                {
                    val offset = drawer.currentOffset // -lebar saat tertutup, 0 saat terbuka penuh
                    if (offset.isNaN()) 0 else (drawerWidth + offset).roundToInt().coerceIn(0, drawerWidth)
                }
            }
            LaunchedEffect(Unit) { Repo.load() } // ambil data dari server saat aplikasi mulai
            fun open(screen: Screen) {
                stack.clear(); stack.add(screen)
                scope.launch { drawer.close() }
            }
            val menu = listOf("Peta" to Screen.Home, "Event" to Screen.AllEvents, "Videotron" to Screen.Videotrons) +
                    if (Repo.canManage) listOf("Kelola" to Screen.Admin) else emptyList()
            val openMenu: (() -> Unit)? = if (stack.size == 1 && stack.last() != Screen.AdminLogin) {
                { scope.launch { drawer.open() } }
            } else null

            ModalNavigationDrawer(
                drawerState = drawer,
                gesturesEnabled = drawer.isOpen,
                scrimColor = Color.Transparent, // tanpa lapisan gelap: halaman di belakang drawer tetap putih/terang
                drawerContent = {
                    ModalDrawerSheet(Modifier.onSizeChanged { drawerWidth = it.width }) {
                        Box(
                            Modifier.fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark)))
                                .padding(20.dp),
                        ) {
                            Column {
                                Text("Interactive Mapping", color = Color.White, style = MaterialTheme.typography.titleLarge)
                                Text("Peta, event, dan videotron", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        menu.forEach { (label, screen) ->
                            NavigationDrawerItem(label = { Text(label) }, selected = stack.first() == screen, onClick = { open(screen) })
                        }
                        Spacer(Modifier.weight(1f))
                        AccountFooter(
                            onLogin = { push(Screen.AdminLogin); scope.launch { drawer.close() } },
                            onLogout = { Repo.logout(); open(Screen.Home) },
                        )
                    }
                },
            ) {
                // Peta/video adalah elemen native yang bisa menutupi drawer, jadi hanya area itu yang diganti kotak abu-abu saat drawer terbuka.
                CompositionLocalProvider(
                    LocalMenu provides openMenu,
                    LocalDrawerOpen provides (drawer.currentValue != DrawerValue.Closed || drawer.targetValue != DrawerValue.Closed),
                    LocalDrawerShift provides drawerShift,
                    LocalCloseDrawer provides { scope.launch { drawer.close() } },
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (val s = stack.last()) {
                                Screen.Home -> HomeMapScreen(
                                    onFloorPlan = { push(Screen.MapScr(it)) },
                                    onVenue = { push(Screen.VenueScr(it)) },
                                    onVideotron = { push(Screen.VideotronOf(it)) },
                                )
                                Screen.AllEvents -> AllEventsScreen { push(Screen.VenueScr(it)) }
                                Screen.Videotrons -> VideotronScreen(::back)
                                is Screen.VideotronOf -> VideotronScreen(::back, s.videotronId)
                                is Screen.MapScr -> MapScreen(
                                    siteId = s.siteId, highlightVenueId = s.venueId, onBack = ::back,
                                    onVenue = { push(Screen.VenueScr(it)) },
                                    onSearch = { push(Screen.SearchScr(s.siteId)) },
                                    onEvents = { push(Screen.EventsScr(s.siteId)) },
                                )
                                is Screen.SearchScr -> SearchScreen(s.siteId, ::back) { push(Screen.VenueScr(it)) }
                                is Screen.EventsScr -> EventsScreen(s.siteId, ::back) { push(Screen.VenueScr(it)) }
                                is Screen.VenueScr -> VenueDetailScreen(
                                    s.venueId, onBack = ::back,
                                    onMap = { Repo.venue(s.venueId)?.let { v -> push(Screen.MapScr(Repo.siteOfFloor(v.floorId).id, v.id)) } },
                                )
                                Screen.AdminLogin -> AdminLoginScreen(onBack = ::back) {
                                    stack.removeAt(stack.lastIndex)
                                    if (Repo.canManage) push(Screen.Admin)
                                }
                                Screen.Admin -> AdminDashboardScreen(
                                    onBack = ::back,
                                    onSites = { push(Screen.AdminSites) },
                                    onVenues = { push(Screen.AdminVenues) },
                                    onEvents = { push(Screen.AdminEvents) },
                                    onVideotron = { push(Screen.AdminVideotron) },
                                    onUsers = { push(Screen.AdminUsers) },
                                )
                                Screen.AdminSites -> AdminSitesScreen(::back) { push(Screen.AdminSiteForm(it)) }
                                is Screen.AdminSiteForm -> AdminSiteFormScreen(s.siteId, onBack = ::back, onDone = ::back)
                                Screen.AdminVenues -> AdminVenuesScreen(::back) { vid, sid -> push(Screen.AdminVenueForm(vid, sid)) }
                                is Screen.AdminVenueForm -> AdminVenueFormScreen(s.venueId, s.siteId, onBack = ::back, onDone = ::back)
                                Screen.AdminEvents -> AdminEventsScreen(::back)
                                Screen.AdminVideotron -> AdminVideotronScreen(::back)
                                Screen.AdminUsers -> AdminUsersScreen(::back)
                            }
                        }
                        // Status muat data, supaya gagal koneksi tidak terlihat seperti data kosong.
                        if (stack.last() != Screen.AdminLogin && (Repo.loading || Repo.error != null)) {
                            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp)) {
                                if (Repo.loading) Text("Memuat data dari server...")
                                Repo.error?.let {
                                    Text(it, color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = { Repo.load() }) { Text("Coba lagi") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}