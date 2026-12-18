package com.partyrockers.appsonos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import android.app.Activity
import androidx.compose.ui.unit.dp
import com.partyrockers.appsonos.data.Playlist
import com.partyrockers.appsonos.ui.components.TrackRow
import com.partyrockers.appsonos.viewmodel.PlayerViewModel

/**
 * Playlists: crear, ver las importadas (.m3u / .wpl) y reordenar
 * las rolas de una lista ya creada (flechas arriba / abajo).
 */
@Composable
fun PlaylistsScreen(viewModel: PlayerViewModel) {
    val context = LocalContext.current
    var openPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var editingPlaylistId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }
    var deletingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var formError by remember { mutableStateOf("") }

    if (openPlaylist == null) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Playlists",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Crear playlist")
                    }
                }
            }
            if (viewModel.playlists.isEmpty()) {
                item {
                    Text(
                        text = "Aún no tienes playlists",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(viewModel.playlists, key = { it.id }) { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openPlaylist = playlist }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "Playlist ${playlist.name}")
                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(text = playlist.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${playlist.source} · ${playlist.trackIds.size} rolas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { editingPlaylistId = playlist.id; editingName = playlist.name; formError = "" }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar nombre de ${playlist.name}")
                    }
                    IconButton(onClick = { deletingPlaylist = playlist }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Borrar playlist ${playlist.name}")
                    }
                }
            }
        }
    } else {
        val playlist = viewModel.playlists.find { it.id == openPlaylist!!.id } ?: openPlaylist!!
        val tracks = viewModel.tracksOf(playlist)
        Column(modifier = Modifier.fillMaxSize()) {
            TextButton(onClick = { openPlaylist = null }) {
                Text("← Todas las playlists")
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(playlist.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { editingPlaylistId = playlist.id; editingName = playlist.name; formError = "" }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar nombre de playlist")
                }
            }
            Text(
                text = "${tracks.size} rolas · La lista conserva este orden al reproducir. Mantén pulsada una rola para más acciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (tracks.isEmpty()) {
                    item {
                        Text(
                            text = "Aún sin rolas en esta playlist",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        track = track,
                        onClick = { viewModel.playPlaylist(playlist, track) },
                        trailing = {
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    viewModel.moveTrackInPlaylist(playlist.id, index, index - 1)
                                },
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir ${track.title}")
                            }
                            IconButton(
                                enabled = index < tracks.lastIndex,
                                onClick = {
                                    viewModel.moveTrackInPlaylist(playlist.id, index, index + 1)
                                },
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Bajar ${track.title}")
                            }
                            IconButton(
                                onClick = {
                                    viewModel.removeTrackFromPlaylist(playlist.id, track.id)
                                },
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Quitar ${track.title}")
                            }
                        },
                        playlists = viewModel.playlists,
                        onAddToPlaylist = { viewModel.addTrackToPlaylist(track.id, it) },
                        onCreatePlaylist = { viewModel.createPlaylistWithTrack(it, track.id) },
                        onHide = { viewModel.hideTrack(track) },
                        onDelete = { (context as? Activity)?.let { activity -> viewModel.deleteTrack(track, activity) } },
                    )
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Crear playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nombre de la playlist") },
                    singleLine = true,
                )
                if (formError.isNotBlank()) Text(formError, color = MaterialTheme.colorScheme.error)
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val created = viewModel.createPlaylist(newName)
                        if (created) {
                            newName = ""
                            formError = ""
                            showCreate = false
                        } else formError = "Escribe un nombre válido y diferente al de tus otras playlists."
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancelar") }
            },
        )
    }

    if (editingPlaylistId != null) {
        AlertDialog(
            onDismissRequest = { editingPlaylistId = null; formError = "" },
            title = { Text("Editar playlist") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editingName,
                        onValueChange = { editingName = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                    )
                    if (formError.isNotBlank()) Text(formError, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = editingName.isNotBlank(), onClick = {
                    if (viewModel.renamePlaylist(editingPlaylistId!!, editingName)) {
                        editingPlaylistId = null
                        formError = ""
                    } else formError = "Ese nombre ya existe o está vacío."
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingPlaylistId = null; formError = "" }) { Text("Cancelar") }
            },
        )
    }

    deletingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPlaylist = null },
            title = { Text("Eliminar playlist") },
            text = { Text("Se eliminará la lista «${target.name}», pero no se borrarán los archivos de música del teléfono.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlaylist(target.id)
                    if (openPlaylist?.id == target.id) openPlaylist = null
                    deletingPlaylist = null
                }) { Text("Eliminar lista") }
            },
            dismissButton = { TextButton(onClick = { deletingPlaylist = null }) { Text("Cancelar") } },
        )
    }

}
