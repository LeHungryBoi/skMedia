package gay.fatty.skmedia.data

/** Policy for opening a video while another app is playing media audio. */
enum class OtherMediaAudioPolicy {
    MUTE,
    REDUCED_VOLUME,
    TAKE_FOCUS,
}

val DEFAULT_OTHER_MEDIA_POLICY: OtherMediaAudioPolicy = OtherMediaAudioPolicy.MUTE
const val DEFAULT_MIX_VOLUME: Float = 0.25f
const val MIN_MIX_VOLUME: Float = 0.05f
const val MAX_MIX_VOLUME: Float = 0.80f
const val DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA: Boolean = true

/**
 * Audio defaults applied when a video viewer opens. The default, [OtherMediaAudioPolicy.MUTE],
 * and [OtherMediaAudioPolicy.REDUCED_VOLUME] modes never request audio focus and coexist by
 * adjusting only our own MediaPlayer volume. Only [OtherMediaAudioPolicy.TAKE_FOCUS] requests
 * transient audio focus while the video is audibly playing and releases it on mute/pause/close.
 */
data class AudioFlagsSettings(
    val otherMediaPolicy: OtherMediaAudioPolicy = DEFAULT_OTHER_MEDIA_POLICY,
    val mixVolume: Float = DEFAULT_MIX_VOLUME,
    val muteOnOpenWhenNoOtherMedia: Boolean = DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA,
)

fun initialMutedOnOpen(
    otherMediaPlaying: Boolean,
    policy: OtherMediaAudioPolicy,
    muteWhenNoOtherMedia: Boolean,
): Boolean = if (!otherMediaPlaying) {
    muteWhenNoOtherMedia
} else {
    when (policy) {
        OtherMediaAudioPolicy.MUTE -> true
        OtherMediaAudioPolicy.REDUCED_VOLUME,
        OtherMediaAudioPolicy.TAKE_FOCUS -> false
    }
}

fun volumeWhenUnmuted(otherMediaPlaying: Boolean, mixVolume: Float): Float =
    if (otherMediaPlaying) mixVolume.coerceIn(0f, 1f) else 1f

fun effectiveVideoVolume(
    isMuted: Boolean,
    otherMediaPlaying: Boolean,
    mixVolume: Float,
    policy: OtherMediaAudioPolicy = OtherMediaAudioPolicy.MUTE,
    focusGranted: Boolean = true,
): Float = when {
    isMuted -> 0f
    // Focus mode plays at full volume once we own transient focus; silent until granted/denied.
    policy == OtherMediaAudioPolicy.TAKE_FOCUS -> if (focusGranted) 1f else 0f
    else -> volumeWhenUnmuted(otherMediaPlaying, mixVolume)
}

/**
 * Transient focus is held only in opt-in TAKE_FOCUS mode while the video is unmuted and playing.
 * MUTE and REDUCED_VOLUME never request audio focus.
 */
fun shouldRequestTransientFocus(
    policy: OtherMediaAudioPolicy,
    isMuted: Boolean,
    isPlaying: Boolean,
): Boolean = policy == OtherMediaAudioPolicy.TAKE_FOCUS && !isMuted && isPlaying

/**
 * Playback configurations visible to non-privileged apps exclude client-muted players.
 * Our own player is counted as audible (and subtracted once) only while it is unmuted and playing.
 */
fun hasOtherMediaPlayback(activeMediaConfigCount: Int, ownAudiblePlayers: Int): Boolean =
    activeMediaConfigCount - ownAudiblePlayers.coerceAtLeast(0) > 0
