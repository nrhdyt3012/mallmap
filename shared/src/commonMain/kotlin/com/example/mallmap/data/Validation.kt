package com.example.mallmap.data

/** Aturan validasi form admin. Murni Kotlin (tanpa Compose) supaya mudah diuji. */
const val MIN_PASSWORD_LENGTH = 8

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

/** Mengembalikan pesan kesalahan, atau null bila email valid. */
fun validateEmail(input: String): String? {
    val s = input.trim()
    return when {
        s.isEmpty() -> "Email wajib diisi"
        '@' !in s -> "Email harus mengandung tanda @"
        !EMAIL_REGEX.matches(s) -> "Format email tidak valid (contoh: nama@gmail.com)"
        else -> null
    }
}

/** Mengembalikan pesan kesalahan, atau null bila kata sandi valid. */
fun validatePassword(input: String): String? = when {
    input.isEmpty() -> "Kata sandi wajib diisi"
    input.length < MIN_PASSWORD_LENGTH -> "Kata sandi minimal $MIN_PASSWORD_LENGTH karakter (kurang ${MIN_PASSWORD_LENGTH - input.length} lagi)"
    else -> null
}

fun validateLatitude(input: String): Double? = input.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
fun validateLongitude(input: String): Double? = input.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
