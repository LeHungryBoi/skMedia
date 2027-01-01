package gay.fatty.skmedia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gay.fatty.skmedia.data.AudioFlagsSettings
import gay.fatty.skmedia.data.FlagSeparatorStyle
import gay.fatty.skmedia.data.DEFAULT_MIX_VOLUME
import gay.fatty.skmedia.data.DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA
import gay.fatty.skmedia.data.DEFAULT_OTHER_MEDIA_POLICY
import gay.fatty.skmedia.data.DEFAULT_THUMBNAIL_CACHE_MB
import gay.fatty.skmedia.data.DEFAULT_FLAG_SEPARATOR_STYLE
import gay.fatty.skmedia.data.GalleryFlagsSettings
import gay.fatty.skmedia.data.MAX_MIX_VOLUME
import gay.fatty.skmedia.data.MIN_MIX_VOLUME
import gay.fatty.skmedia.data.OtherMediaAudioPolicy
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class FlagFilterTab {
    ALL,
    MODIFIED,
    UNMODIFIED,
}

private fun matchesFlagQuery(
    query: String,
    title: String,
    description: String,
    programmaticName: String,
): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    val q = trimmed.lowercase(Locale.ROOT)
    val slugWithoutHash = programmaticName.removePrefix("#")
    return title.lowercase(Locale.ROOT).contains(q) ||
        description.lowercase(Locale.ROOT).contains(q) ||
        programmaticName.lowercase(Locale.ROOT).contains(q) ||
        slugWithoutHash.lowercase(Locale.ROOT).contains(q)
}

@Composable
fun FlagsScreen(
    initialFlags: AudioFlagsSettings,
    initialGalleryFlags: GalleryFlagsSettings,
    onDismiss: () -> Unit,
    onConfirm: (AudioFlagsSettings, GalleryFlagsSettings) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    var draftPolicy by remember(initialFlags) {
        mutableStateOf(initialFlags.otherMediaPolicy)
    }
    var draftMixVolume by remember(initialFlags) {
        mutableFloatStateOf(initialFlags.mixVolume.coerceIn(MIN_MIX_VOLUME, MAX_MIX_VOLUME))
    }
    var draftMuteWhenNoOtherMedia by remember(initialFlags) {
        mutableStateOf(initialFlags.muteOnOpenWhenNoOtherMedia)
    }
    var draftThumbnailCacheMb by remember(initialGalleryFlags) {
        mutableIntStateOf(initialGalleryFlags.thumbnailCacheMb)
    }
    var draftSeparatorStyle by remember(initialGalleryFlags) {
        mutableStateOf(initialGalleryFlags.separatorStyle)
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(FlagFilterTab.ALL) }

    val isPolicyModified = draftPolicy != DEFAULT_OTHER_MEDIA_POLICY
    val isMixVolumeModified = abs(draftMixVolume - DEFAULT_MIX_VOLUME) >= 0.005f
    val isMuteDefaultModified = draftMuteWhenNoOtherMedia != DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA
    val isThumbnailCacheModified = draftThumbnailCacheMb != DEFAULT_THUMBNAIL_CACHE_MB
    val isSeparatorStyleModified = draftSeparatorStyle != DEFAULT_FLAG_SEPARATOR_STYLE
    val policyLabel = when (draftPolicy) {
        OtherMediaAudioPolicy.MUTE -> "默认（静音）"
        OtherMediaAudioPolicy.REDUCED_VOLUME -> "降低音量同时播放"
        OtherMediaAudioPolicy.TAKE_FOCUS -> "暂停其他媒体"
    }

    val policyTitle = "其他媒体播放时的音频策略"
    val policyDesc =
        "打开视频时若其他应用正在播放媒体声音：可保持静音；降低音量同时播放（不申请音频焦点）；" +
            "或接管音频焦点——以临时焦点暂停其他媒体，关闭、静音或暂停本视频后归还焦点，" +
            "让其他媒体自动续播。默认静音，不针对特定应用。— 音频"
    val policySlug = "#other-media-audio-policy"

    val mixTitle = "其他媒体并存时的混音音量"
    val mixDesc =
        "取消静音播放视频且其他媒体仍在发声时（「降低音量同时播放」策略，或未申请音频焦点时手动取消静音），" +
            "本视频播放器使用的本地音量比例（不影响系统媒体音量，也不改变其他应用音量）。" +
            "默认 25%，取 20%–30% 的中间值。选择「接管焦点」时其他媒体会被暂停，视频以正常音量播放。— 音频"
    val mixSlug = "#mixed-playback-volume"

    val muteTitle = "无其他媒体时默认静音打开视频"
    val muteDesc =
        "没有检测到其他媒体播放时，打开视频是否默认静音；关闭后无其他媒体时直接以正常音量播放。" +
            "单独播放时不会主动抢占音频焦点；仅当「其他媒体播放时的音频策略」设为接管焦点时，" +
            "才按该策略申请临时焦点。— 音频"
    val muteSlug = "#mute-on-open-no-other-media"

    val thumbCacheTitle = "缩略图缓存内存上限"
    val thumbCacheDesc =
        "已解码缩略图占用的内存缓存硬上限（LRU，超出自动淘汰最久未用的），同时决定图库打开后" +
            "后台预读能往后解多少页（缓存预算的 60%，最多 24 页）。默认 48 MB，应用后立即生效。— 图库"
    val thumbCacheSlug = "#thumbnail-cache-budget"
    val thumbCacheLabel = if (draftThumbnailCacheMb == DEFAULT_THUMBNAIL_CACHE_MB) {
        "默认 (48 MB)"
    } else {
        "$draftThumbnailCacheMb MB"
    }

    val sepStyleTitle = "Flags 分隔线样式"
    val sepStyleDesc =
        "条目之间分隔线的画法：两端渐隐让分隔线左右各留出边距、不碰最外侧边缘，并在线条两端平滑渐隐到透明；" +
            "通栏实线则是贯穿整行的 2dp 实色线。选择后页面立即预览，点击「应用」后保存。— 界面"
    val sepStyleSlug = "#flag-separator-style"
    val sepStyleLabel = when (draftSeparatorStyle) {
        FlagSeparatorStyle.FADE -> "两端渐隐（默认）"
        FlagSeparatorStyle.SOLID -> "通栏实线（2dp）"
    }

    fun matchesTab(modified: Boolean): Boolean = when (selectedTab) {
        FlagFilterTab.ALL -> true
        FlagFilterTab.MODIFIED -> modified
        FlagFilterTab.UNMODIFIED -> !modified
    }

    val showPolicyItem = matchesTab(isPolicyModified) &&
        matchesFlagQuery(searchQuery, policyTitle, policyDesc, policySlug)
    val showMixItem = matchesTab(isMixVolumeModified) &&
        matchesFlagQuery(searchQuery, mixTitle, mixDesc, mixSlug)
    val showMuteItem = matchesTab(isMuteDefaultModified) &&
        matchesFlagQuery(searchQuery, muteTitle, muteDesc, muteSlug)
    val showThumbItem = matchesTab(isThumbnailCacheModified) &&
        matchesFlagQuery(searchQuery, thumbCacheTitle, thumbCacheDesc, thumbCacheSlug)
    val showSepStyleItem = matchesTab(isSeparatorStyleModified) &&
        matchesFlagQuery(searchQuery, sepStyleTitle, sepStyleDesc, sepStyleSlug)

    BackHandler(onBack = onDismiss)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("flags_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                            ),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 6.dp, end = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("flags_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回",
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "搜索开关",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = { focusManager.clearFocus() },
                                            ),
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("flags_search_input"),
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable { searchQuery = "" }
                                                .testTag("flags_search_clear_button"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "清除搜索",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    draftPolicy = DEFAULT_OTHER_MEDIA_POLICY
                                    draftMixVolume = DEFAULT_MIX_VOLUME
                                    draftMuteWhenNoOtherMedia = DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA
                                    draftThumbnailCacheMb = DEFAULT_THUMBNAIL_CACHE_MB
                                    draftSeparatorStyle = DEFAULT_FLAG_SEPARATOR_STYLE
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("flags_reset_default_button"),
                            ) {
                                Text(
                                    text = "全部重置",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Text(
                            text = "skMedia Flags · 实验性默认值（音频 / 图库）。更改点击「应用」后保存，音频设置下次打开视频时生效，缓存上限立即生效。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Tab(
                            selected = selectedTab == FlagFilterTab.ALL,
                            onClick = { selectedTab = FlagFilterTab.ALL },
                            text = {
                                Text(
                                    text = "全部",
                                    maxLines = 1,
                                    fontWeight = if (selectedTab == FlagFilterTab.ALL) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                )
                            },
                            modifier = Modifier.testTag("flags_tab_all"),
                        )
                        Tab(
                            selected = selectedTab == FlagFilterTab.MODIFIED,
                            onClick = { selectedTab = FlagFilterTab.MODIFIED },
                            text = {
                                Text(
                                    text = "已更改",
                                    maxLines = 1,
                                    fontWeight = if (selectedTab == FlagFilterTab.MODIFIED) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                )
                            },
                            modifier = Modifier.testTag("flags_tab_modified"),
                        )
                        Tab(
                            selected = selectedTab == FlagFilterTab.UNMODIFIED,
                            onClick = { selectedTab = FlagFilterTab.UNMODIFIED },
                            text = {
                                Text(
                                    text = "未更改",
                                    maxLines = 1,
                                    fontWeight = if (selectedTab == FlagFilterTab.UNMODIFIED) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                )
                            },
                            modifier = Modifier.testTag("flags_tab_unmodified"),
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                            ),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "更改点击「应用」后保存：音频策略下次打开视频时生效，图库缓存上限立即生效。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flags_bottom_hint"),
                        )
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("flags_cancel_button"),
                        ) {
                            Text(text = "取消", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                onConfirm(
                                    AudioFlagsSettings(
                                        otherMediaPolicy = draftPolicy,
                                        mixVolume = draftMixVolume.coerceIn(
                                            MIN_MIX_VOLUME,
                                            MAX_MIX_VOLUME,
                                        ),
                                        muteOnOpenWhenNoOtherMedia = draftMuteWhenNoOtherMedia,
                                    ),
                                    GalleryFlagsSettings(
                                        thumbnailCacheMb = draftThumbnailCacheMb,
                                        separatorStyle = draftSeparatorStyle,
                                    ),
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("flags_apply_button"),
                        ) {
                            Text(text = "应用", maxLines = 1)
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("flags_list_container"),
            ) {
                if (!showPolicyItem && !showMixItem && !showMuteItem && !showThumbItem && !showSepStyleItem) {
                    val emptyText = when {
                        searchQuery.isNotBlank() -> "没有匹配的开关。"
                        selectedTab == FlagFilterTab.MODIFIED -> "暂无已更改的开关。"
                        selectedTab == FlagFilterTab.UNMODIFIED -> "所有开关均已更改。"
                        else -> "没有匹配的开关。"
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 28.dp)
                            .testTag("flags_empty_state"),
                    )
                }

                if (showPolicyItem) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("flag_item_other_media_policy"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FlagLeftColumn(
                                modifier = Modifier.weight(1f),
                                title = policyTitle,
                                description = policyDesc,
                                slug = policySlug,
                                isModified = isPolicyModified,
                                dotTag = "flag_dot_other_media_policy",
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FlagSelector(
                                    label = policyLabel,
                                    isModified = isPolicyModified,
                                    selectorTag = "flag_other_media_policy_selector",
                                ) { closeMenu ->
                                    DropdownMenuItem(
                                        text = { Text("静音（默认）") },
                                        onClick = {
                                            draftPolicy = OtherMediaAudioPolicy.MUTE
                                            closeMenu()
                                        },
                                        modifier = Modifier.testTag("flag_policy_option_mute"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("降低音量同时播放") },
                                        onClick = {
                                            draftPolicy = OtherMediaAudioPolicy.REDUCED_VOLUME
                                            closeMenu()
                                        },
                                        modifier = Modifier.testTag("flag_policy_option_reduced"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("接管焦点（暂停其他媒体）") },
                                        onClick = {
                                            draftPolicy = OtherMediaAudioPolicy.TAKE_FOCUS
                                            closeMenu()
                                        },
                                        modifier = Modifier.testTag("flag_policy_option_take_focus"),
                                    )
                                }
                                FlagItemResetButton(
                                    title = policyTitle,
                                    isModified = isPolicyModified,
                                    onReset = { draftPolicy = DEFAULT_OTHER_MEDIA_POLICY },
                                    tag = "flag_reset_other_media_policy_button",
                                )
                            }
                        }
                    }
                    if (showMixItem || showMuteItem || showThumbItem || showSepStyleItem) {
                        FlagItemDivider(draftSeparatorStyle)
                    }
                }

                if (showMixItem) {
                    val draftMixPct = (draftMixVolume * 100f).roundToInt()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("flag_item_mix_volume"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FlagLeftColumn(
                                modifier = Modifier.weight(1f),
                                title = mixTitle,
                                description = mixDesc,
                                slug = mixSlug,
                                isModified = isMixVolumeModified,
                                dotTag = "flag_dot_mix_volume",
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FlagSelector(
                                    label = "$draftMixPct%",
                                    isModified = isMixVolumeModified,
                                    selectorTag = "flag_mix_volume_selector",
                                ) { closeMenu ->
                                    listOf(
                                        0.10f to "10%",
                                        0.20f to "20%",
                                        DEFAULT_MIX_VOLUME to "默认 (25%)",
                                        0.30f to "30%",
                                        0.50f to "50%",
                                    ).forEach { (preset, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                draftMixVolume = preset
                                                closeMenu()
                                            },
                                        )
                                    }
                                }
                                FlagItemResetButton(
                                    title = mixTitle,
                                    isModified = isMixVolumeModified,
                                    onReset = { draftMixVolume = DEFAULT_MIX_VOLUME },
                                    tag = "flag_reset_mix_volume_button",
                                )
                            }
                        }

                        Slider(
                            value = draftMixVolume,
                            onValueChange = { draftMixVolume = it },
                            valueRange = MIN_MIX_VOLUME..MAX_MIX_VOLUME,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .testTag("flag_mix_volume_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "5%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "默认：25%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "80%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (showMuteItem || showThumbItem || showSepStyleItem) {
                        FlagItemDivider(draftSeparatorStyle)
                    }
                }

                if (showMuteItem) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("flag_item_mute_on_open_no_other_media"),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FlagLeftColumn(
                            modifier = Modifier.weight(1f),
                            title = muteTitle,
                            description = muteDesc,
                            slug = muteSlug,
                            isModified = isMuteDefaultModified,
                            dotTag = "flag_dot_mute_on_open_no_other_media",
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FlagSelector(
                                label = if (draftMuteWhenNoOtherMedia) "开启（默认）" else "关闭",
                                isModified = isMuteDefaultModified,
                                selectorTag = "flag_mute_on_open_selector",
                            ) { closeMenu ->
                                DropdownMenuItem(
                                    text = { Text("开启（默认）") },
                                    onClick = {
                                        draftMuteWhenNoOtherMedia = true
                                        closeMenu()
                                    },
                                    modifier = Modifier.testTag("flag_mute_on_option_on"),
                                )
                                DropdownMenuItem(
                                    text = { Text("关闭") },
                                    onClick = {
                                        draftMuteWhenNoOtherMedia = false
                                        closeMenu()
                                    },
                                    modifier = Modifier.testTag("flag_mute_on_option_off"),
                                )
                            }
                            FlagItemResetButton(
                                title = muteTitle,
                                isModified = isMuteDefaultModified,
                                onReset = {
                                    draftMuteWhenNoOtherMedia = DEFAULT_MUTE_ON_OPEN_WHEN_NO_OTHER_MEDIA
                                },
                                tag = "flag_reset_mute_on_open_button",
                            )
                        }
                    }
                    if (showThumbItem || showSepStyleItem) {
                        FlagItemDivider(draftSeparatorStyle)
                    }
                }

                if (showThumbItem) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("flag_item_thumbnail_cache_budget"),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FlagLeftColumn(
                            modifier = Modifier.weight(1f),
                            title = thumbCacheTitle,
                            description = thumbCacheDesc,
                            slug = thumbCacheSlug,
                            isModified = isThumbnailCacheModified,
                            dotTag = "flag_dot_thumbnail_cache_budget",
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FlagSelector(
                                label = thumbCacheLabel,
                                isModified = isThumbnailCacheModified,
                                selectorTag = "flag_thumbnail_cache_selector",
                            ) { closeMenu ->
                                listOf(
                                    24 to "24 MB",
                                    32 to "32 MB",
                                    DEFAULT_THUMBNAIL_CACHE_MB to "默认 (48 MB)",
                                    64 to "64 MB",
                                    96 to "96 MB",
                                    128 to "128 MB",
                                ).forEach { (mb, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            draftThumbnailCacheMb = mb
                                            closeMenu()
                                        },
                                        modifier = Modifier.testTag("flag_thumbnail_cache_option_$mb"),
                                    )
                                }
                            }
                            FlagItemResetButton(
                                title = thumbCacheTitle,
                                isModified = isThumbnailCacheModified,
                                onReset = { draftThumbnailCacheMb = DEFAULT_THUMBNAIL_CACHE_MB },
                                tag = "flag_reset_thumbnail_cache_budget_button",
                            )
                        }
                    }
                    if (showSepStyleItem) {
                        FlagItemDivider(draftSeparatorStyle)
                    }
                }

                if (showSepStyleItem) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("flag_item_separator_style"),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FlagLeftColumn(
                            modifier = Modifier.weight(1f),
                            title = sepStyleTitle,
                            description = sepStyleDesc,
                            slug = sepStyleSlug,
                            isModified = isSeparatorStyleModified,
                            dotTag = "flag_dot_separator_style",
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FlagSelector(
                                label = sepStyleLabel,
                                isModified = isSeparatorStyleModified,
                                selectorTag = "flag_separator_style_selector",
                            ) { closeMenu ->
                                listOf(
                                    FlagSeparatorStyle.FADE to "两端渐隐（默认）",
                                    FlagSeparatorStyle.SOLID to "通栏实线（2dp）",
                                ).forEach { (style, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            draftSeparatorStyle = style
                                            closeMenu()
                                        },
                                        modifier = Modifier.testTag("flag_separator_style_option_${style.name}"),
                                    )
                                }
                            }
                            FlagItemResetButton(
                                title = sepStyleTitle,
                                isModified = isSeparatorStyleModified,
                                onReset = { draftSeparatorStyle = DEFAULT_FLAG_SEPARATOR_STYLE },
                                tag = "flag_reset_separator_style_button",
                            )
                        }
                    }
                    FlagItemDivider(draftSeparatorStyle)
                }
            }
        }
    }
}

@Composable
private fun FlagLeftColumn(
    modifier: Modifier,
    title: String,
    description: String,
    slug: String,
    isModified: Boolean,
    dotTag: String,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isModified) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                        )
                        .testTag(dotTag),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
        )
        Text(
            text = slug,
            style = MaterialTheme.typography.labelSmall.copy(
                textDecoration = TextDecoration.Underline,
            ),
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FlagSelector(
    label: String,
    isModified: Boolean,
    selectorTag: String,
    menuContent: @Composable (closeMenu: () -> Unit) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable { menuExpanded = true }
            .testTag(selectorTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isModified) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isModified) {
                null
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, top = 5.dp, end = 4.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isModified) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = if (isModified) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            menuContent { menuExpanded = false }
        }
    }
}

@Composable
private fun FlagItemResetButton(
    title: String,
    isModified: Boolean,
    onReset: () -> Unit,
    tag: String,
) {
    IconButton(
        onClick = onReset,
        enabled = isModified,
        modifier = Modifier.testTag(tag),
    ) {
        Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = "将“$title”恢复默认",
            tint = if (isModified) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FlagItemDivider(style: FlagSeparatorStyle) {
    val lineColor = MaterialTheme.colorScheme.outline
    if (style == FlagSeparatorStyle.FADE) {
        // Inset from both edges and cross-fade the ends into transparent over the
        // surface behind it. Pure GPU gradient fill, negligible cost per frame.
        val brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to lineColor.copy(alpha = 0f),
                0.07f to lineColor.copy(alpha = 0.55f),
                0.14f to lineColor,
                0.86f to lineColor,
                0.93f to lineColor.copy(alpha = 0.55f),
                1.00f to lineColor.copy(alpha = 0f),
            ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(2.dp)
                .background(brush),
        )
    } else {
        HorizontalDivider(
            thickness = 2.dp,
            color = lineColor,
        )
    }
}
