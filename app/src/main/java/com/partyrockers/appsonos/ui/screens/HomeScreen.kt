package com.partyrockers.appsonos.ui.screens

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.partyrockers.appsonos.viewmodel.PlayerViewModel
import com.partyrockers.appsonos.ui.components.TrackRow

@Composable
fun HomeScreen(viewModel: PlayerViewModel) {
    val context = LocalContext.current
    var showQueue by remember { mutableStateOf(false) }
    val track = viewModel.currentTrack
    val speaker = viewModel.currentSpeaker
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("REPRODUCIENDO EN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text(speaker?.let { "${it.name} · ${it.model}" } ?: "Sin bocina seleccionada", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier.clip(CircleShape).background(if (viewModel.sonosConnected) MaterialTheme.colorScheme.primary.copy(alpha = .15f) else MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (viewModel.sonosConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant))
                    Text(if (viewModel.sonosConnected) "CONECTADA" else "DESCONECTADA", style = MaterialTheme.typography.labelSmall, color = if (viewModel.sonosConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(viewModel.sonosStatus, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(.96f).clip(RoundedCornerShape(26.dp)).background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary.copy(alpha = .28f))),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(210.dp).clip(CircleShape).background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .28f), MaterialTheme.colorScheme.surface.copy(alpha = .25f), MaterialTheme.colorScheme.background))), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MusicNote, contentDescription = "Arte del álbum", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(88.dp))
            }
            if (track != null && track.hasLyrics && track.lyricsLines.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = .94f))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("LETRA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Column(
                        Modifier.fillMaxWidth().height(190.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        track.lyricsLines.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            )
                        }
                    }
                }
            } else {
                Text(if (track == null) "TU MÚSICA, EN TU SISTEMA" else "LETRA NO DISPONIBLE", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(track?.title ?: "No hay música cargada", modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
        Text(if (track != null) "${track.artist} · ${track.album}" else "Selecciona una canción desde tu biblioteca", modifier = Modifier.fillMaxWidth().padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(if (track != null) (if (track.kbps > 0) "${track.kbps} kbps · " else "") + track.durationText else " ", modifier = Modifier.fillMaxWidth().padding(top = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.previousTrack() }, modifier = Modifier.size(54.dp)) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Anterior", modifier = Modifier.size(32.dp)) }
            FilledIconButton(onClick = { viewModel.togglePlayPause() }, modifier = Modifier.padding(horizontal = 22.dp).size(68.dp), shape = CircleShape) {
                Icon(if (viewModel.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (viewModel.isPlaying) "Pausar" else "Reproducir", modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = { viewModel.nextTrack() }, modifier = Modifier.size(54.dp)) { Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(32.dp)) }
        }
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "Volumen", tint = MaterialTheme.colorScheme.primary)
                    Text("VOLUMEN · ${if (viewModel.sonosConnected) "SONOS" else "TELÉFONO"}", modifier = Modifier.weight(1f).padding(start = 9.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("${viewModel.effectiveVolume}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(value = viewModel.volume.toFloat(), onValueChange = { viewModel.updateVolume(it.toInt()) }, valueRange = 0f..100f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sonido en el teléfono", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(if (viewModel.sonosConnected) "Desactívalo para evitar doble reproducción." else "Reproduce por el altavoz del móvil.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = viewModel.phoneSoundOn, onCheckedChange = { viewModel.setPhoneSoundEnabled(it) })
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("BALANCE ESTÉREO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("L", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = viewModel.balance.toFloat(),
                        onValueChange = { viewModel.previewBalance(it.toInt()) },
                        onValueChangeFinished = { viewModel.updateBalance(viewModel.balance) },
                        valueRange = -100f..100f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text("R", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    when {
                        viewModel.balance == 0 -> "Centro"
                        viewModel.balance < 0 -> "Izquierda ${-viewModel.balance}%"
                        else -> "Derecha ${viewModel.balance}%"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    viewModel.balanceStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp).clickable { showQueue = true },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Abrir cola de reproducción", tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("COLA DE REPRODUCCIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("${viewModel.queue.size} canciones · Toca para ver el orden y la siguiente rola", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Ver", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        if (showQueue) {
            AlertDialog(
                onDismissRequest = { showQueue = false },
                title = { Text("Cola de reproducción · ${viewModel.queue.size}") },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        if (viewModel.queue.isEmpty()) {
                            Text("La cola está vacía. Reproduce una canción o una playlist para cargarla.")
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(Modifier.height(360.dp)) {
                                androidx.compose.foundation.lazy.itemsIndexed(viewModel.queue, key = { _, item -> item.id }) { index, queuedTrack ->
                                    Column {
                                        Text(
                                            when {
                                                queuedTrack.id == viewModel.currentTrack?.id -> "REPRODUCIENDO"
                                                index == viewModel.queue.indexOfFirst { it.id == viewModel.currentTrack?.id } + 1 -> "SIGUIENTE"
                                                else -> "${index + 1}."
                                            },
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                                        )
                                        TrackRow(
                                            track = queuedTrack,
                                            onClick = { viewModel.playQueuedTrack(queuedTrack); showQueue = false },
                                            playlists = viewModel.playlists,
                                            onAddToPlaylist = { viewModel.addTrackToPlaylist(queuedTrack.id, it) },
                                            onCreatePlaylist = { viewModel.createPlaylistWithTrack(it, queuedTrack.id) },
                                            onHide = { viewModel.hideTrack(queuedTrack) },
                                            onDelete = { (context as? Activity)?.let { activity -> viewModel.deleteTrack(queuedTrack, activity) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showQueue = false }) { Text("Cerrar") } },
            )
        }
    }
}
