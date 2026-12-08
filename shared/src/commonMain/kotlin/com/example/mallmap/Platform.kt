package com.example.mallmap

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
