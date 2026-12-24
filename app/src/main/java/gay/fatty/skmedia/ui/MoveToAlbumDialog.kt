package gay.fatty.skmedia.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gay.fatty.skmedia.data.Album
import gay.fatty.skmedia.data.AlbumNameResult
import gay.fatty.skmedia.data.AlbumNames
import java.io.File

@Composable
fun MoveToAlbumDialog(
    selectedCount: Int,
    albumRoot: String,
    albums: List<Album>,
    currentAlbum: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val validation = remember(name) { AlbumNames.validate(name) }
    val candidates = remember(albums, currentAlbum) { albums.filter { it.name != currentAlbum } }
    val rootLeaf = remember(albumRoot) { File(albumRoot).name.ifEmpty { albumRoot } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("移动 $selectedCount 个文件到相册") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("相册名") },
                    placeholder = { Text("例如 ABCD") },
                    singleLine = true,
                    isError = name.isNotEmpty() && validation is AlbumNameResult.Invalid,
                    supportingText = {
                        when (validation) {
                            is AlbumNameResult.Valid -> Text(
                                "→ $rootLeaf/${validation.segments.joinToString("/")}",
                            )
                            is AlbumNameResult.Invalid -> Text(
                                if (name.isEmpty()) "每个字符会变成一级文件夹" else validation.reason,
                            )
                        }
                    },
                )
                if (candidates.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "已有相册",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    candidates.forEach { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { name = album.name }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoAlbum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${album.itemCount} 项",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { (validation as? AlbumNameResult.Valid)?.let { onConfirm(it.name) } },
                enabled = validation is AlbumNameResult.Valid,
            ) { Text("移动") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
