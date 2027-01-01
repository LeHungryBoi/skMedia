package gay.fatty.skmedia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gay.fatty.skmedia.BuildConfig
import gay.fatty.skmedia.data.MediaScanner
import gay.fatty.skmedia.data.SimulatedMedia
import gay.fatty.skmedia.util.StoragePermission
import java.io.File

@Composable
fun SettingsScreen(
    state: SkMediaUiState,
    onAddSource: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onSaveAlbumRoot: (String) -> Unit,
    onToggleBlur: (Boolean) -> Unit,
    onToggleSimulatedMedia: (Boolean) -> Unit,
    onResetSimulatedMedia: () -> Unit,
    onOpenFlags: () -> Unit = {},
) {
    val context = LocalContext.current
    var rootInput by remember(state.albumRoot) { mutableStateOf(state.albumRoot) }
    var rootError by remember { mutableStateOf<String?>(null) }
    var newSource by remember { mutableStateOf("") }
    var sourceError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("所有文件访问权限", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "已授予，可读写内部存储",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { StoragePermission.openAllFilesSettings(context) }) {
                    Text("系统设置")
                }
            }
        }

        SectionCard(
            title = "相册根目录",
            subtitle = "相册名直接作为根目录下的一个文件夹：<根目录>/<相册名>。修改根目录不会移动已有文件。",
        ) {
            OutlinedTextField(
                value = rootInput,
                onValueChange = {
                    rootInput = it
                    rootError = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("根目录路径") },
                singleLine = true,
                isError = rootError != null,
                supportingText = rootError?.let { error -> { Text(error) } },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = {
                    val trimmed = rootInput.trim()
                    if (trimmed.isEmpty() || !trimmed.startsWith("/")) {
                        rootError = "请输入以 / 开头的绝对路径"
                    } else {
                        rootError = null
                        onSaveAlbumRoot(trimmed)
                    }
                }) { Text("保存") }
            }
        }

        SectionCard(
            title = "图库来源目录（${state.sources.size}）",
            subtitle = "只列出这些目录（含子目录）里的图片和视频。移除来源不会删除文件。",
        ) {
            if (state.sources.isEmpty()) {
                Text(
                    text = "还没有来源目录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.sources.forEach { source ->
                val exists = File(source).isDirectory
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = if (exists) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = MediaScanner.sourceLabel(source),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (exists) source else "目录不存在：$source",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (exists) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onRemoveSource(source) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "移除来源",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = newSource,
                onValueChange = {
                    newSource = it
                    sourceError = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("添加来源目录") },
                placeholder = { Text("/storage/emulated/0/Pictures/...") },
                singleLine = true,
                isError = sourceError != null,
                supportingText = sourceError?.let { error -> { Text(error) } },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = {
                    val trimmed = newSource.trim()
                    val canonical = if (trimmed.startsWith("/")) {
                        runCatching { File(trimmed).canonicalPath }.getOrNull()
                    } else {
                        null
                    }
                    val duplicate = canonical != null && state.sources.any { source ->
                        runCatching { File(source).canonicalPath }.getOrNull() == canonical
                    }
                    val error = when {
                        trimmed.isEmpty() -> "路径不能为空"
                        !trimmed.startsWith("/") -> "请输入以 / 开头的绝对路径"
                        !File(trimmed).isDirectory -> "目录不存在"
                        duplicate -> "该目录已在来源列表中"
                        else -> null
                    }
                    if (error != null) {
                        sourceError = error
                    } else {
                        sourceError = null
                        onAddSource(trimmed)
                        newSource = ""
                    }
                }) { Text("添加") }
            }
        }

        Card(
            onClick = onOpenFlags,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "实验开关" }
                .testTag("settings_flags_card"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Flags / 实验开关", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "调整视频默认静音、其他媒体并存时的音频策略与混音音量默认值，以及缩略图缓存内存上限。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(
            title = "调试",
            subtitle = "调试用开关：模糊所有媒体；开启后图库改用模拟文件，不读取真实来源目录。",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "模糊所有媒体",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.blurMedia,
                    onCheckedChange = onToggleBlur,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "模拟文件模式",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = if (state.simulatedMediaEnabled) {
                            "当前只显示模拟文件（${SimulatedMedia.COUNT} 个）"
                        } else {
                            "使用 App 专属目录中的 ${SimulatedMedia.COUNT} 个模拟文件替代真实来源"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.simulatedMediaEnabled,
                    onCheckedChange = onToggleSimulatedMedia,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onResetSimulatedMedia) {
                    Text("重置模拟文件")
                }
            }
        }

        Text(
            text = "skMedia ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content()
        }
    }
}
