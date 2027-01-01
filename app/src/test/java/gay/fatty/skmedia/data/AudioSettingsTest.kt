package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSettingsTest {
    @Test
    fun defaultFlagsMatchSpecification() {
        val defaults = AudioFlagsSettings()
        assertEquals(OtherMediaAudioPolicy.MUTE, defaults.otherMediaPolicy)
        assertEquals(DEFAULT_OTHER_MEDIA_POLICY, defaults.otherMediaPolicy)
        assertEquals(0.25f, defaults.mixVolume, 0.0f)
        assertEquals(0.25f, DEFAULT_MIX_VOLUME, 0.0f)
        assertEquals(0.05f, MIN_MIX_VOLUME, 0.0f)
        assertEquals(0.80f, MAX_MIX_VOLUME, 0.0f)
        assertTrue(defaults.muteOnOpenWhenNoOtherMedia)
        assertTrue(DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA)
    }

    @Test
    fun initialMutedOnOpenCombinesOtherMediaPolicyAndMuteDefault() {
        assertTrue(initialMutedOnOpen(true, OtherMediaAudioPolicy.MUTE, false))
        assertFalse(initialMutedOnOpen(true, OtherMediaAudioPolicy.REDUCED_VOLUME, true))
        assertTrue(initialMutedOnOpen(false, OtherMediaAudioPolicy.REDUCED_VOLUME, true))
        assertFalse(initialMutedOnOpen(false, OtherMediaAudioPolicy.REDUCED_VOLUME, false))
        assertTrue(initialMutedOnOpen(true, OtherMediaAudioPolicy.MUTE, true))
        assertTrue(initialMutedOnOpen(false, OtherMediaAudioPolicy.MUTE, true))
    }

    @Test
    fun mutedAlwaysHasZeroEffectiveVolume() {
        assertEquals(0f, effectiveVideoVolume(true, false, 0.25f), 0.0f)
        assertEquals(0f, effectiveVideoVolume(true, true, 0.8f), 0.0f)
        assertEquals(0f, effectiveVideoVolume(true, true, 0f), 0.0f)
    }

    @Test
    fun volumeWhenUnmutedUsesMixVolumeOnlyWithOtherMediaAndCoercesRange() {
        assertEquals(0.25f, volumeWhenUnmuted(true, 0.25f), 0.0f)
        assertEquals(1f, volumeWhenUnmuted(false, 0.25f), 0.0f)
        assertEquals(1f, volumeWhenUnmuted(true, 1.5f), 0.0f)
        assertEquals(0f, volumeWhenUnmuted(true, -0.2f), 0.0f)
    }

    @Test
    fun effectiveVideoVolumeReflectsUnmuteWithOtherMediaAndAlone() {
        assertEquals(0.25f, effectiveVideoVolume(false, true, 0.25f), 0.0f)
        assertEquals(1f, effectiveVideoVolume(false, false, 0.25f), 0.0f)
    }

    @Test
    fun takeFocusInitialMuteIgnoresMuteWhenNoOtherMediaOnlyWhenOtherMediaPlays() {
        assertFalse(initialMutedOnOpen(true, OtherMediaAudioPolicy.TAKE_FOCUS, true))
        assertFalse(initialMutedOnOpen(true, OtherMediaAudioPolicy.TAKE_FOCUS, false))
        assertTrue(initialMutedOnOpen(false, OtherMediaAudioPolicy.TAKE_FOCUS, true))
        assertFalse(initialMutedOnOpen(false, OtherMediaAudioPolicy.TAKE_FOCUS, false))
    }

    @Test
    fun takeFocusEffectiveVolumeIsFullWhenGrantedAndSilentOtherwise() {
        val policy = OtherMediaAudioPolicy.TAKE_FOCUS
        assertEquals(1f, effectiveVideoVolume(false, true, 0.25f, policy, true), 0.0f)
        assertEquals(1f, effectiveVideoVolume(false, false, 0.25f, policy, true), 0.0f)
        assertEquals(0f, effectiveVideoVolume(false, true, 0.25f, policy, false), 0.0f)
        assertEquals(0f, effectiveVideoVolume(false, false, 0.25f, policy, false), 0.0f)
        assertEquals(0f, effectiveVideoVolume(true, true, 0.25f, policy, true), 0.0f)
        assertEquals(0f, effectiveVideoVolume(true, false, 0.25f, policy, true), 0.0f)
    }

    @Test
    fun shouldRequestTransientFocusOnlyForTakeFocusUnmutedAndPlaying() {
        for (policy in OtherMediaAudioPolicy.entries) {
            for (isMuted in listOf(false, true)) {
                for (isPlaying in listOf(false, true)) {
                    val expected = policy == OtherMediaAudioPolicy.TAKE_FOCUS && !isMuted && isPlaying
                    assertEquals(
                        "$policy muted=$isMuted playing=$isPlaying",
                        expected,
                        shouldRequestTransientFocus(policy, isMuted, isPlaying),
                    )
                }
            }
        }
    }

    @Test
    fun takeFocusPolicyPersistsByNameAndKeepsMuteAsDefault() {
        assertEquals(
            OtherMediaAudioPolicy.TAKE_FOCUS,
            OtherMediaAudioPolicy.valueOf("TAKE_FOCUS"),
        )
        assertEquals(OtherMediaAudioPolicy.MUTE, DEFAULT_OTHER_MEDIA_POLICY)
        assertEquals(OtherMediaAudioPolicy.MUTE, AudioFlagsSettings().otherMediaPolicy)
    }

    @Test
    fun hasOtherMediaPlaybackSubtractsOwnAudiblePlayer() {
        assertFalse(hasOtherMediaPlayback(0, 0))
        assertFalse(hasOtherMediaPlayback(0, 1))
        assertFalse(hasOtherMediaPlayback(1, 1))
        assertTrue(hasOtherMediaPlayback(1, 0))
        assertTrue(hasOtherMediaPlayback(2, 1))
        assertTrue(hasOtherMediaPlayback(2, -1))
        assertTrue(hasOtherMediaPlayback(1, -1))
        assertFalse(hasOtherMediaPlayback(0, -1))
    }
}
