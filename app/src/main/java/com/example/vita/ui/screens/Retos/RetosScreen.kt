package com.example.vita.ui.screens.Retos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.vita.ui.components.retos.CardRetosD
import com.example.vita.ui.components.retos.RetosHeroHeader

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetosScreen(viewModel: RetosViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var filtroSeleccionado by remember { mutableStateOf("DIARIO") }

    LaunchedEffect(Unit) {
        viewModel.cargarRetos()
    }

    Column(
        modifier            = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {


    RetosHeroHeader(
            retos        = uiState.retos,
            filtroActual = filtroSeleccionado
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier            = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    if (!uiState.mensajeCarga.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            uiState.mensajeCarga!!,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filtroSeleccionado == "DIARIO",
                    onClick  = { filtroSeleccionado = "DIARIO" },
                    label    = { Text("Diarios") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = filtroSeleccionado == "SEMANAL",
                    onClick  = { filtroSeleccionado = "SEMANAL" },
                    label    = { Text("Semanales") },
                    modifier = Modifier.weight(1f)
                )
            }

            val retosFiltrados = uiState.retos.filter {
                it.type.equals(filtroSeleccionado, ignoreCase = true)
            }

            if (retosFiltrados.isEmpty() && !uiState.isLoading) {
                Box(
                    modifier         = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val mensaje = if (filtroSeleccionado == "SEMANAL")
                        "Los retos semanales se generan cada lunes\ny duran hasta el domingo."
                    else
                        "No tienes retos diarios para hoy."

                    Text(
                        text  = mensaje,
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            retosFiltrados.forEach { reto ->
                key(reto.id, reto.currentValue, reto.status) {
                    CardRetosD(
                        challenger    = reto,
                        onUpdateClick = { viewModel.actualizarProgresoReto(reto) },
                        onLongClick   = { viewModel.completarRetoInstantaneo(reto) }
                    )
                }
            }

            // ── Error ─────────────────────────────────────────────────────
            uiState.error?.let { error ->
                Text(
                    text     = error,
                    color    = MaterialTheme.colorScheme.error,
                    style    = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}