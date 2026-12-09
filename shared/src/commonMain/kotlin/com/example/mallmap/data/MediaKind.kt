package com.example.mallmap.data

/** Jenis konten videotron, ditentukan dari link yang ditempel admin. */
enum class MediaKind(val label: String) {
    VIDEO("Video"), IMAGE("Foto"), AUDIO("Audio"), YOUTUBE("YouTube"),
}

private val YOUTUBE_REGEX =
    Regex("""(?:youtube(?:-nocookie)?\.com/(?:watch\?(?:[^#]*&)?v=|embed/|shorts/|live/|v/)|youtu\.be/)([A-Za-z0-9_-]{11})""")

private val AUDIO_EXT = listOf(".mp3", ".m4a", ".wav", ".ogg", ".oga", ".aac", ".flac")
private val IMAGE_EXT = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".svg")

/** ID video YouTube (11 karakter) dari link watch / youtu.be / shorts / embed / live, atau null. */
fun youtubeId(url: String): String? = YOUTUBE_REGEX.find(url.trim())?.groupValues?.get(1)

fun mediaKindOf(url: String, forceImage: Boolean = false): MediaKind {
    if (forceImage) return MediaKind.IMAGE
    if (youtubeId(url) != null) return MediaKind.YOUTUBE
    val path = url.trim().substringBefore('#').substringBefore('?').lowercase()
    return when {
        AUDIO_EXT.any { path.endsWith(it) } -> MediaKind.AUDIO
        IMAGE_EXT.any { path.endsWith(it) } -> MediaKind.IMAGE
        else -> MediaKind.VIDEO
    }
}

/** Batas bawaan konten baru (video/audio/YouTube). Konten diputar sampai selesai, paling lama sebatas ini. */
const val DEFAULT_MAX_PLAY_SECONDS = 120
/** Batas tertinggi yang boleh diisi admin per konten. */
const val MAX_PLAY_SECONDS = 600
/** Konten yang sedang tayang saat jam blok berakhir boleh selesai paling lama sekian detik setelahnya. */
const val BLOCK_GRACE_SECONDS = 30

/** Foto: durasi tampil. Selain foto: batas maksimal, karena konten diputar sampai selesai. */
fun AdContent.durationLabel(): String =
    if (mediaKindOf(videoUrl, isImage) == MediaKind.IMAGE) "$durationSec dtk" else "maks. $durationSec dtk"
