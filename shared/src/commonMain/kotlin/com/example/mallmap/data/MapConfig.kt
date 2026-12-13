package com.example.mallmap.data

/**
 * Key gratis CARTO (https://carto.com/basemaps/apikey/) untuk tampilan peta "Voyager" yang lebih bersih.
 * Gratis untuk pemakaian non-komersial. Dibiarkan kosong = tetap memakai OpenStreetMap standar.
 */
const val CARTO_API_KEY = ""

/** Baris JavaScript Leaflet yang menambahkan lapisan peta ke `map`. */
fun tileLayerJs(): String =
    if (CARTO_API_KEY.isBlank()) {
        "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);"
    } else {
        "L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png?key=$CARTO_API_KEY'," +
            "{subdomains:'abcd',maxZoom:20,attribution:'&copy; OpenStreetMap &copy; CARTO'}).addTo(map);"
    }
