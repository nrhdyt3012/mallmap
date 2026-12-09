package com.example.mallmap

import com.example.mallmap.data.MediaKind
import com.example.mallmap.data.mediaKindOf
import com.example.mallmap.data.youtubeId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaKindTest {
    @Test fun youtubeLinks() {
        val id = "dQw4w9WgXcQ"
        assertEquals(id, youtubeId("https://www.youtube.com/watch?v=$id"))
        assertEquals(id, youtubeId("https://www.youtube.com/watch?feature=share&v=$id&t=10s"))
        assertEquals(id, youtubeId("https://youtu.be/$id?si=abc"))
        assertEquals(id, youtubeId("https://m.youtube.com/shorts/$id"))
        assertEquals(id, youtubeId("https://www.youtube.com/embed/$id"))
        assertEquals(id, youtubeId("https://www.youtube.com/live/$id"))
        assertNull(youtubeId("https://example.com/video.mp4"))
        assertNull(youtubeId("https://www.youtube.com/@channel"))
    }

    @Test fun kindFromUrl() {
        assertEquals(MediaKind.YOUTUBE, mediaKindOf("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(MediaKind.AUDIO, mediaKindOf("https://cdn.example.com/lagu.MP3?x=1"))
        assertEquals(MediaKind.IMAGE, mediaKindOf("https://cdn.example.com/poster.png"))
        assertEquals(MediaKind.VIDEO, mediaKindOf("https://cdn.example.com/iklan.mp4"))
        assertEquals(MediaKind.VIDEO, mediaKindOf("https://cdn.example.com/stream"))
        assertEquals(MediaKind.IMAGE, mediaKindOf("https://picsum.photos/800", forceImage = true))
    }
}
