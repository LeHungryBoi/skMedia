package gay.fatty.skmedia.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import gay.fatty.skmedia.data.AudioFlagsSettings
import gay.fatty.skmedia.data.OtherMediaAudioPolicy
import gay.fatty.skmedia.data.effectiveVideoVolume
import gay.fatty.skmedia.data.hasOtherMediaPlayback
import gay.fatty.skmedia.data.initialMutedOnOpen
import gay.fatty.skmedia.data.shouldRequestTransientFocus
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val MEDIA_PLAYBACK_USAGES = setOf(
    AudioAttributes.USAGE_MEDIA,
    AudioAttributes.USAGE_GAME,
    AudioAttributes.USAGE_UNKNOWN,
)

private class VideoAudioHolder {
    var player: MediaPlayer? = null
    var volume: Float = 0f
}

/**
 * In-window video player using [MediaPlayer.setVolume] for all volume control. Default MUTE and
 * REDUCED_VOLUME modes never request audio focus, so other apps keep playing. Opt-in TAKE_FOCUS
 * mode requests transient focus only while unmuted and playing, releases it on mute, pause,
 * completion, or close so the previous owner can resume, and stays silent without focus.
 */
@Composable
fun VideoPlayer(
    path: String,
    audioFlags: AudioFlagsSettings = AudioFlagsSettings(),
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val holder = remember(path) { VideoAudioHolder() }
    var isPlaying by remember(path) { mutableStateOf(true) }
    var isPrepared by remember(path) { mutableStateOf(false) }
    var duration by remember(path) { mutableIntStateOf(0) }
    var position by remember(path) { mutableIntStateOf(0) }
    var scrubPosition by remember(path) { mutableStateOf<Float?>(null) }

    // Start synchronously muted so no sound can leak before the first external-media query.
    var isMuted by remember(path) { mutableStateOf(true) }
    var otherMediaPlaying by remember(path) { mutableStateOf(false) }
    var otherMediaQueryReady by remember(path) { mutableStateOf(false) }
    var initialPolicyApplied by remember(path) { mutableStateOf(false) }
    var focusGranted by remember(path) { mutableStateOf(false) }

    val holdTransientFocus = shouldRequestTransientFocus(
        policy = audioFlags.otherMediaPolicy,
        isMuted = isMuted,
        isPlaying = isPlaying,
    )
    val holdingFocusNow by rememberUpdatedState(holdTransientFocus)
    val focusRequest = remember(audioManager, path) {
        audioManager?.let { am ->
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                .setOnAudioFocusChangeListener(
                    { focusChange ->
                        when (focusChange) {
                            AudioManager.AUDIOFOCUS_GAIN -> {
                                // Ignore stale gain callbacks delivered after releasing focus.
                                if (holdingFocusNow) focusGranted = true
                            }
                            AudioManager.AUDIOFOCUS_LOSS,
                            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> focusGranted = false
                            else -> Unit
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
                .build()
        }
    }

    val effectiveVolume = effectiveVideoVolume(
        isMuted = isMuted,
        otherMediaPlaying = otherMediaPlaying,
        mixVolume = audioFlags.mixVolume,
        policy = audioFlags.otherMediaPolicy,
        focusGranted = focusGranted,
    )
    holder.volume = effectiveVolume

    val videoView = remember(path) {
        VideoView(context).apply {
            keepScreenOn = true
            isFocusable = false
            isFocusableInTouchMode = false
            // Must precede setVideoPath so openVideo() never requests audio focus.
            setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build(),
            )
            setOnPreparedListener { player ->
                holder.player = player
                val initialVolume = holder.volume
                runCatching { player.setVolume(initialVolume, initialVolume) }
                isPrepared = true
                player.isLooping = false
                duration = player.duration.coerceAtLeast(0)
                start()
                isPlaying = true
            }
            setOnCompletionListener {
                isPlaying = false
                position = duration
            }
            setVideoPath(path)
        }
    }

    // Own player is audible only while prepared, playing, and actually unmuted; client-muted
    // MediaPlayers are already excluded from getActivePlaybackConfigurations().
    val refreshOtherMedia: () -> Unit = {
        val ownAudible = isPrepared && isPlaying && effectiveVolume > 0f &&
            runCatching { holder.player?.isPlaying == true }.getOrDefault(false)
        val configs: List<AudioPlaybackConfiguration>? = runCatching {
            audioManager?.getActivePlaybackConfigurations()
        }.getOrNull()
        if (configs != null) {
            val activeMediaCount = configs.count { config ->
                config.audioAttributes.usage in MEDIA_PLAYBACK_USAGES
            }
            otherMediaPlaying = hasOtherMediaPlayback(
                activeMediaConfigCount = activeMediaCount,
                ownAudiblePlayers = if (ownAudible) 1 else 0,
            )
        } else if (!ownAudible) {
            // Legacy fallback must never count our own audible playback as external media.
            otherMediaPlaying = runCatching {
                @Suppress("DEPRECATION")
                audioManager?.isMusicActive == true
            }.getOrDefault(false)
        }
        otherMediaQueryReady = true
    }
    val currentRefresh by rememberUpdatedState(refreshOtherMedia)

    LaunchedEffect(videoView) {
        currentRefresh()
        while (true) {
            delay(1000L)
            currentRefresh()
        }
    }

    // Apply the initial open policy once; afterwards only the user mute button changes isMuted.
    LaunchedEffect(otherMediaQueryReady, initialPolicyApplied, otherMediaPlaying) {
        if (!initialPolicyApplied && otherMediaQueryReady) {
            isMuted = initialMutedOnOpen(
                otherMediaPlaying = otherMediaPlaying,
                policy = audioFlags.otherMediaPolicy,
                muteWhenNoOtherMedia = audioFlags.muteOnOpenWhenNoOtherMedia,
            )
            initialPolicyApplied = true
        }
    }

    LaunchedEffect(effectiveVolume, isPrepared, videoView) {
        runCatching { holder.player?.setVolume(effectiveVolume, effectiveVolume) }
    }

    DisposableEffect(holdTransientFocus, audioManager, focusRequest) {
        if (holdTransientFocus && audioManager != null && focusRequest != null) {
            val result = runCatching { audioManager.requestAudioFocus(focusRequest) }
                .getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
            // Delayed/failed results are treated as not granted; playback stays silent.
            focusGranted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            onDispose {
                runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
                focusGranted = false
            }
        } else {
            focusGranted = false
            onDispose { }
        }
    }

    DisposableEffect(audioManager) {
        val callback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(
                configs: MutableList<AudioPlaybackConfiguration>?,
            ) {
                currentRefresh()
            }
        }
        runCatching {
            audioManager?.registerAudioPlaybackCallback(
                callback,
                Handler(Looper.getMainLooper()),
            )
        }
        onDispose {
            runCatching { audioManager?.unregisterAudioPlaybackCallback(callback) }
        }
    }

    DisposableEffect(videoView) {
        onDispose {
            runCatching { holder.player?.setVolume(0f, 0f) }
            runCatching { videoView.stopPlayback() }
            holder.player = null
            isPrepared = false
        }
    }

    LaunchedEffect(videoView, isPlaying) {
        while (isPlaying) {
            position = runCatching { videoView.currentPosition }.getOrDefault(0)
            delay(500L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { videoView }, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            val shownPosition = scrubPosition ?: position.toFloat()
            Slider(
                value = shownPosition.coerceIn(0f, duration.coerceAtLeast(1).toFloat()),
                onValueChange = { scrubPosition = it },
                valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
                onValueChangeFinished = {
                    scrubPosition?.let { value ->
                        runCatching { videoView.seekTo(value.toInt()) }
                        position = value.toInt()
                    }
                    scrubPosition = null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        val currentlyPlaying = runCatching { videoView.isPlaying }.getOrDefault(false)
                        if (currentlyPlaying) {
                            runCatching { videoView.pause() }
                            isPlaying = false
                        } else {
                            val atEnd = duration > 0 && position >= duration
                            if (atEnd) {
                                runCatching { videoView.seekTo(0) }
                                position = 0
                            }
                            runCatching { holder.player?.setVolume(effectiveVolume, effectiveVolume) }
                            runCatching { videoView.start() }
                            isPlaying = true
                        }
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("video_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) {
                            Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = if (isMuted) "取消静音" else "静音",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (!isMuted && otherMediaPlaying && audioFlags.mixVolume < 0.995f &&
                    audioFlags.otherMediaPolicy != OtherMediaAudioPolicy.TAKE_FOCUS
                ) {
                    Text(
                        text = "${(audioFlags.mixVolume * 100f).roundToInt()}%",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Text(
                    text = "${formatVideoTime(scrubPosition?.toInt() ?: position)} / ${formatVideoTime(duration)}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal fun formatVideoTime(millis: Int): String {
    val totalSeconds = millis.coerceAtLeast(0) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}
