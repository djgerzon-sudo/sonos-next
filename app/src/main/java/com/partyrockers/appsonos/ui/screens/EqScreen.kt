package com.partyrockers.appsonos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.partyrockers.appsonos.viewmodel.PlayerViewModel

/**
 * Controles que sí llegan al audio. No mostrar EQ, compresor ni reverb
 * hasta que exista procesamiento DSP real también para el stream Sonos.
 */
@Composable
fun EqScreen(viewModel: PlayerViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Text("Audio", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Balance estéreo",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "Este control modifica el canal izquierdo y derecho del audio local. En Sonos se aplica por canales cuando la bocina acepta el ajuste.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("L")
            Slider(
                value = viewModel.balance.toFloat(),
                onValueChange = { viewModel.previewBalance(it.toInt()) },
                onValueChangeFinished = { viewModel.updateBalance(viewModel.balance) },
                valueRange = -100f..100f,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text("R")
        }
        Text(
            when {
                viewModel.balance == 0 -> "Centro"
                viewModel.balance < 0 -> "Izquierda ${-viewModel.balance}%"
                else -> "Derecha ${viewModel.balance}%"
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            viewModel.balanceStatus,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
