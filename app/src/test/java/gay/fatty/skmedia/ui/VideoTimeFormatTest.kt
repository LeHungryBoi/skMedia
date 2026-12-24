package gay.fatty.skmedia.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoTimeFormatTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("00:00", formatVideoTime(0))
        assertEquals("00:05", formatVideoTime(5_000))
        assertEquals("01:05", formatVideoTime(65_000))
        assertEquals("12:34", formatVideoTime(754_000))
        assertEquals("00:00", formatVideoTime(-500))
    }
}
