package com.example.mallmap.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.*

/** Tombol di kartu event: membuka Google Calendar pengunjung dengan data event sudah terisi. */
@Composable
internal fun AddToCalendarButton(e: Event) {
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = {
            val venues = e.allVenueIds.mapNotNull { Repo.venue(it)?.name }
            val sites = Repo.sites.filter { it.id in e.allSiteIds }
            val location = (venues + sites.flatMap { listOf(it.name, it.address) })
                .filter { it.isNotBlank() }.joinToString(", ")
            uriHandler.openUri(googleCalendarUrl(e.title, e.description, location, e.startAt, e.endAt))
        },
        contentPadding = PaddingValues(0.dp),
    ) {
        GlyphIcon(Glyph.Calendar, MapsColors.Blue, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Tambah ke Google Calendar", color = MapsColors.Blue, style = MaterialTheme.typography.labelLarge)
    }
}
