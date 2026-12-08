package com.example.mallmap

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.mallmap.ui.AdminDashboardScreen
import com.example.mallmap.ui.AdminEventsScreen
import com.example.mallmap.ui.AdminLoginScreen
import com.example.mallmap.ui.AdminVenuesScreen
import com.example.mallmap.ui.AdminVideotronScreen
import com.example.mallmap.ui.EventsScreen
import com.example.mallmap.ui.MapScreen
import com.example.mallmap.ui.RouteScreen
import com.example.mallmap.ui.SearchScreen
import com.example.mallmap.ui.SiteListScreen
import com.example.mallmap.ui.VenueDetailScreen

/** Daftar layar. Navigasi memakai tumpukan sederhana (tanpa library) agar jalan sama di Android, iOS, dan web. */
sealed class Screen {
    data object Sites : Screen()
    data class MapScr(val siteId: Int) : Screen()
    data class SearchScr(val siteId: Int) : Screen()
    data class EventsScr(val siteId: Int) : Screen()
    data class VenueScr(val venueId: Int) : Screen()
    data class RouteScr(val venueId: Int) : Screen()
    data object AdminLogin : Screen()
    data object Admin : Screen()
    data object AdminVenues : Screen()
    data object AdminEvents : Screen()
    data object AdminVideotron : Screen()
}

/** Titik masuk bersama untuk semua platform. Android, iOS, dan web cukup memanggil App(). */
@Composable
fun App() {
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            val stack = remember { mutableStateListOf<Screen>(Screen.Sites) }
            var loggedIn by remember { mutableStateOf(false) }
            fun push(s: Screen) { stack.add(s) }
            fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

            when (val s = stack.last()) {
                Screen.Sites -> SiteListScreen(
                    onSite = { push(Screen.MapScr(it.id)) },
                    onAdmin = { push(if (loggedIn) Screen.Admin else Screen.AdminLogin) },
                )
                is Screen.MapScr -> MapScreen(
                    siteId = s.siteId, onBack = ::back,
                    onVenue = { push(Screen.VenueScr(it)) },
                    onSearch = { push(Screen.SearchScr(s.siteId)) },
                    onEvents = { push(Screen.EventsScr(s.siteId)) },
                )
                is Screen.SearchScr -> SearchScreen(s.siteId, ::back) { push(Screen.VenueScr(it)) }
                is Screen.EventsScr -> EventsScreen(s.siteId, ::back)
                is Screen.VenueScr -> VenueDetailScreen(s.venueId, onBack = ::back, onRoute = { push(Screen.RouteScr(s.venueId)) })
                is Screen.RouteScr -> RouteScreen(s.venueId, ::back)
                Screen.AdminLogin -> AdminLoginScreen(onBack = ::back) {
                    loggedIn = true
                    stack.removeAt(stack.lastIndex)
                    push(Screen.Admin)
                }
                Screen.Admin -> AdminDashboardScreen(
                    onBack = ::back,
                    onVenues = { push(Screen.AdminVenues) },
                    onEvents = { push(Screen.AdminEvents) },
                    onVideotron = { push(Screen.AdminVideotron) },
                    onLogout = { loggedIn = false; stack.clear(); push(Screen.Sites) },
                )
                Screen.AdminVenues -> AdminVenuesScreen(::back)
                Screen.AdminEvents -> AdminEventsScreen(::back)
                Screen.AdminVideotron -> AdminVideotronScreen(::back)
            }
        }
    }
}
