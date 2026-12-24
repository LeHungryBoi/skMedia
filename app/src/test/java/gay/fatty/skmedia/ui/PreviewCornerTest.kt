package gay.fatty.skmedia.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewCornerTest {
    private val thumb = 200f
    private val hit = 100f

    @Test
    fun bottomLeftSquareOpensPreview() {
        assertTrue(isPreviewCornerTap(0f, thumb, thumb, hit))
        assertTrue(isPreviewCornerTap(hit, thumb - hit, thumb, hit))
        assertTrue(isPreviewCornerTap(50f, 150f, thumb, hit))
    }

    @Test
    fun restOfThumbnailSelects() {
        assertFalse(isPreviewCornerTap(hit + 1f, thumb - 10f, thumb, hit))
        assertFalse(isPreviewCornerTap(50f, thumb - hit - 1f, thumb, hit))
        assertFalse(isPreviewCornerTap(50f, 50f, thumb, hit))
        assertFalse(isPreviewCornerTap(-1f, thumb, thumb, hit))
    }

    @Test
    fun filenameAreaBelowSquareDoesNotPreview() {
        assertFalse(isPreviewCornerTap(10f, thumb + 5f, thumb, hit))
        assertFalse(isPreviewCornerTap(10f, thumb + 40f, thumb, hit))
    }
}
