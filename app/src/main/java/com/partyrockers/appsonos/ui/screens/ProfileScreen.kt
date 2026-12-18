package com.partyrockers.appsonos.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.partyrockers.appsonos.viewmodel.PlayerViewModel

@Composable
fun ProfileScreen(viewModel: PlayerViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Perfil", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Cerrar") }
        }

        Spacer(Modifier.height(16.dp))
        Text("MI SISTEMA", style = MaterialTheme.typography.titleMedium)
        if (viewModel.speakers.isEmpty()) {
            Text("No se encontró ninguna bocina. Busca dispositivos en tu red.", modifier = Modifier.padding(vertical = 8.dp))
        }
        viewModel.speakers.forEach { speaker ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { viewModel.selectSpeaker(speaker) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.material3.Icon(Icons.Filled.Wifi, contentDescription = "Bocina Sonos")
                Column(Modifier.weight(1f)) {
                    Text("${speaker.name} · ${speaker.model}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        speaker.ip + if (speaker == viewModel.currentSpeaker) " · en uso" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = { viewModel.discoverSpeakers() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Buscar bocinas en la Wi-Fi") }

        Button(
            onClick = { viewModel.resetSpeakerConnection() },
            enabled = !viewModel.isTestingConnection,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text(if (viewModel.isTestingConnection) "Recuperando conexión…" else "RESET · Restablecer conexión") }

        Text(
            "Este reset recupera la conexión de la app y vuelve a comprobar la bocina. No es un reinicio eléctrico ni un restablecimiento de fábrica; Sonos no permite ejecutar esos resets por el protocolo de control que usamos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )

        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://support.sonos.com/en/article/connect-sonos-to-a-new-router-or-wi-fi-network"))
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) { Text("Cambiar red Wi-Fi · Guía oficial Sonos") }

        Text(
            "La configuración de una red nueva se completa desde la app oficial Sonos y depende del modelo. Sonos Next no guardará ni enviará contraseñas Wi-Fi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )

        TextButton(onClick = { viewModel.testConnection() }, enabled = !viewModel.isTestingConnection) {
            Text(if (viewModel.isTestingConnection) "Probando…" else "Probar conexión")
        }
        Text(viewModel.sonosStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (viewModel.connectionTestResult.isNotBlank()) {
            Text(viewModel.connectionTestResult, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
