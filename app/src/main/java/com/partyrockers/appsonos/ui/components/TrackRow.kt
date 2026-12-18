package com.partyrockers.appsonos.ui.components

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.partyrockers.appsonos.data.Playlist
import com.partyrockers.appsonos.data.Track

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    playlists: List<Playlist> = emptyList(),
    onAddToPlaylist: (String) -> Unit = {},
    onCreatePlaylist: (String) -> Boolean = { false },
    onHide: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    var dialog by remember { mutableStateOf("closed") }
    var playlistName by remember { mutableStateOf("") }
    var actionError by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { dialog = "menu" })
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = "Portada de ${track.album}",
                tint = MaterialTheme.colorScheme.onPrimary)
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(track.title, style = MaterialTheme.typography.bodyLarge)
            Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(track.durationText, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (trailing != null) trailing()
    }

    when (dialog) {
        "menu" -> AlertDialog(
            onDismissRequest = { dialog = "closed" },
            title = { Text(track.title) },
            text = { Column {
                TextButton(onClick = { dialog = "playlists" }) { Text("Agregar a playlist") }
                TextButton(onClick = { playlistName = ""; dialog = "create" }) { Text("Crear playlist y agregar") }
                TextButton(onClick = { onHide(); dialog = "closed" }) { Text("Ocultar de la biblioteca") }
                TextButton(onClick = { dialog = "delete" }) { Text("Eliminar archivo del dispositivo") }
            } },
            confirmButton = { TextButton(onClick = { dialog = "closed" }) { Text("Cerrar") } },
        )
        "playlists" -> AlertDialog(
            onDismissRequest = { dialog = "closed" },
            title = { Text("Agregar a playlist") },
            text = { Column {
                if (playlists.isEmpty()) Text("Todavía no tienes playlists. Crea una para guardar esta canción.")
                playlists.forEach { playlist ->
                    TextButton(onClick = { onAddToPlaylist(playlist.id); dialog = "closed" }) {
                        Text("${playlist.name} · ${playlist.trackIds.size} canciones")
                    }
                }
                TextButton(onClick = { playlistName = ""; dialog = "create" }) { Text("＋ Crear playlist nueva") }
            } },
            confirmButton = { TextButton(onClick = { dialog = "closed" }) { Text("Cerrar") } },
        )
        "create" -> AlertDialog(
            onDismissRequest = { dialog = "closed"; actionError = "" },
            title = { Text("Crear playlist") },
            text = { Column {
                OutlinedTextField(value = playlistName, onValueChange = { playlistName = it; actionError = "" },
                    label = { Text("Nombre") }, singleLine = true)
                if (actionError.isNotBlank()) Text(actionError, color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { TextButton(enabled = playlistName.isNotBlank(), onClick = {
                if (onCreatePlaylist(playlistName)) { dialog = "closed"; actionError = "" }
                else actionError = "Ese nombre ya existe o está vacío."
            }) { Text("Crear y agregar") } },
            dismissButton = { TextButton(onClick = { dialog = "closed" }) { Text("Cancelar") } },
        )
        "delete" -> AlertDialog(
            onDismissRequest = { dialog = "closed" },
            title = { Text("Eliminar archivo") },
            text = { Text("Se solicitará autorización de Android para borrar ${track.title} del dispositivo.") },
            confirmButton = { TextButton(onClick = { onDelete(); dialog = "closed" }) { Text("Continuar") } },
            dismissButton = { TextButton(onClick = { dialog = "closed" }) { Text("Cancelar") } },
        )
    }
}
