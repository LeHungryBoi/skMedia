package gay.fatty.skmedia.data

import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumPresetsTest {
    @Test
    fun allPresetAlbumsAreValidNames() {
        val all = AlbumPresets.groups.flatMap { it.albums }
        assertTrue(all.isNotEmpty())
        for (name in all) {
            val result = AlbumNames.validate(name)
            assertTrue("Invalid album preset: $name -> $result", result is AlbumNameResult.Valid)
        }
    }
}
