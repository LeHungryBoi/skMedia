package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaTypesTest {
    @Test
    fun `classifies images case-insensitively`() {
        for (name in listOf("a.jpg", "b.JPEG", "c.png", "d.GIF", "e.webp", "f.heic", "g.avif")) {
            assertEquals(name, MediaKind.IMAGE, MediaTypes.kindOf(name))
        }
    }

    @Test
    fun `classifies videos case-insensitively`() {
        for (name in listOf("a.mp4", "b.MKV", "c.webm", "d.mov", "e.m4v", "f.ts")) {
            assertEquals(name, MediaKind.VIDEO, MediaTypes.kindOf(name))
        }
    }

    @Test
    fun `ignores non media files`() {
        for (name in listOf("a.txt", "b.apk", "c.description", "d.json", "jpg", ".jpg", "e.")) {
            assertNull(name, MediaTypes.kindOf(name))
        }
    }

    @Test
    fun `splits extension and stem`() {
        assertEquals("jpg", MediaTypes.extensionOf("photo.final.jpg"))
        assertEquals("photo.final", MediaTypes.stemOf("photo.final.jpg"))
        assertEquals("", MediaTypes.extensionOf("noext"))
        assertEquals("noext", MediaTypes.stemOf("noext"))
        assertEquals("", MediaTypes.extensionOf(".hidden"))
    }

    @Test
    fun `matches sidecar files belonging to a media stem`() {
        assertEquals(".description", MediaTypes.sidecarSuffix("clip.mp4", "clip.description"))
        assertEquals(".info.json", MediaTypes.sidecarSuffix("clip.mp4", "clip.info.json"))
        assertEquals(".srt", MediaTypes.sidecarSuffix("clip.mp4", "clip.srt"))
        assertNull(MediaTypes.sidecarSuffix("clip.mp4", "other.description"))
        assertNull(MediaTypes.sidecarSuffix("clip.mp4", "clip2.description"))
        assertNull(MediaTypes.sidecarSuffix("clip.mp4", "clip.mp4"))
        assertNull(MediaTypes.sidecarSuffix("clip.mp4", ".clip.description"))
        assertNull(MediaTypes.sidecarSuffix("clip.mp4", "clip.txt"))
    }

    @Test
    fun `sidecar detection supports known extensions and info json suffix`() {
        assertEquals(true, MediaTypes.isSidecar("a.description"))
        assertEquals(true, MediaTypes.isSidecar("a.DESCRIPTION"))
        assertEquals(true, MediaTypes.isSidecar("a.info.json"))
        assertEquals(false, MediaTypes.isSidecar("a.jpg"))
        assertEquals(false, MediaTypes.isSidecar(".description"))
    }
}
