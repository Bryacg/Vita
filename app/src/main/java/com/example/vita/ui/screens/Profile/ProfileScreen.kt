package com.example.vita.ui.screens.Profile

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.vita.ui.components.profile.CardFoodPreferences
import com.example.vita.ui.components.profile.PerfilBiometrico
import com.example.vita.ui.components.profile.PerfilHeroHeader
import com.example.vita.ui.components.profile.SeccionLogros
import com.example.vita.ui.components.profile.SeccionRecordatoriosHabitos

@Composable
fun ProfileScreen(
    viewModel          : ProfileViewModel = hiltViewModel(),
    onLogoutSuccess    : () -> Unit,
    onPerfilCompletado : () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navegarAHome.collect {
            onPerfilCompletado()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    Column(
        modifier            = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // ── 1. Cabecera hero ──────────────────────────────────────────────
        // Siempre visible — muestra datos de fallback mientras carga.
        PerfilHeroHeader(
            user                = uiState.user,
            profile             = uiState.profile,
            logrosDesbloqueados = uiState.logros.count { it.unlocked },
            totalLogros         = uiState.logros.size.takeIf { it > 0 } ?: 4,
            rachaActual         = uiState.rachaActual
        )

        // ── 2. Contenido scrollable ───────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {

                // Banner de bienvenida solo en el primer acceso
                if (uiState.esPrimerAcceso) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        color          = MaterialTheme.colorScheme.primaryContainer,
                        shape          = MaterialTheme.shapes.medium,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text       = "Bienvenido a VitaGame",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color      = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text  = "Completa tu perfil biométrico para personalizar tus retos y recomendaciones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Sección de logros
                if (uiState.logros.isNotEmpty()) {
                    SeccionLogros(logros = uiState.logros)
                }

                // Perfil biométrico
                PerfilBiometrico(
                    profile   = uiState.profile,
                    onGuardar = { peso, altura, edad, gender ->
                        viewModel.guardarDatosFisicos(peso, altura, edad, gender)
                    }
                )

                // Preferencias alimentarias
                CardFoodPreferences(
                    preferences        = uiState.foodPreferences,
                    onAddPreference    = { name, type ->
                        viewModel.agregarPreferenciaAlimentaria(name, type)
                    },
                    onRemovePreference = { viewModel.eliminarPreferenciaAlimentaria(it) }
                )

                // Recordatorios y hábitos
                SeccionRecordatoriosHabitos(
                    aguaActivo           = uiState.aguaRecordatorioActivo,
                    aguaHora             = uiState.aguaHora,
                    caminarActivo        = uiState.caminarRecordatorioActivo,
                    caminarHora          = uiState.caminarHora,
                    onCambioRecordatorio = { tipo, activo, horaStr ->
                        if (activo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.actualizarRecordatorio(tipo, activo, horaStr)
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
                uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                // Botón cerrar sesión
                Button(
                    onClick  = { viewModel.cerrarSesion { onLogoutSuccess() } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Cerrar sesión", color = MaterialTheme.colorScheme.onError)
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}