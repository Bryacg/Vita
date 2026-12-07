package com.example.vita.ui.screens.Game

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vita.domain.model.GameConfig
import com.example.vita.domain.model.GameResult
import com.example.vita.domain.repository.AuthRepository
import com.example.vita.domain.usecase.juegos.ProcesarResultadoJuegoUseCase
import com.example.vita.domain.usecase.progreso.AgregarXpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val procesarResultadoJuegoUseCase: ProcesarResultadoJuegoUseCase,
    private val agregarXpUseCase: AgregarXpUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _navegarAJuego = MutableSharedFlow<String>()
    val navegarAJuego: SharedFlow<String> = _navegarAJuego.asSharedFlow()


    /**
     * Se llama al presionar "Jugar ahora".
     * 1. Verifica que el juego esté instalado. Si no lo está, NO da XP
     *    y NO intenta abrirlo.
     * 2. Si está instalado, otorga la XP y lanza el juego.
     */
    fun solicitarAbrirJuego(packageName: String = "com.example.atrapasalud") {
        val uid = authRepository.getCurrentUserId() ?: run {
            android.util.Log.e("GameViewModel", "❌ No hay usuario autenticado")
            return
        }

        val nombreJuego = when (packageName) {
            "com.example.atrapasalud" -> "AtrapaSalud"
            "com.example.velocidad" -> "Velocidad"
            else -> "Juego"
        }

        // ✅ Validación ANTES de dar cualquier punto
        if (!isJuegoInstalado(packageName)) {
            android.util.Log.w("GameViewModel", "⚠️ $nombreJuego no está instalado. Sin XP.")
            _uiState.update {
                it.copy(
                    juegoActivo = false,
                    mensajeResultado = null,
                    error = "El juego \"$nombreJuego\" no está instalado en este dispositivo."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(juegoActivo = true, mensajeResultado = null, error = null)
            }

            try {
                procesarResultadoJuegoUseCase(
                    GameResult(
                        id = 0,
                        userId = uid,
                        name = nombreJuego,
                        weight = 10,
                        xpEarned = GameConfig.XP_MINIJUEGO_GODOT,
                        date = System.currentTimeMillis()
                    )
                )
                agregarXpUseCase(uid, GameConfig.XP_MINIJUEGO_GODOT)

                _uiState.update {
                    it.copy(mensajeResultado = "+${GameConfig.XP_MINIJUEGO_GODOT} XP ganados!")
                }
                android.util.Log.d("GameViewModel", "✅ XP otorgada: juego instalado")
            } catch (e: Exception) {
                android.util.Log.e("GameViewModel", "❌ Error otorgando XP: ${e.message}", e)
                _uiState.update { it.copy(juegoActivo = false, error = e.message) }
                return@launch   // si falló el guardado, no abrimos el juego
            }

            _navegarAJuego.emit(packageName)
        }
    }

    /**
     * true solo si el paquete existe Y tiene una actividad lanzable.
     * Es la misma condición que usa GameScreen para abrirlo, así que
     * ambas comprobaciones nunca se contradicen.
     */
    private fun isJuegoInstalado(packageName: String): Boolean =
        context.packageManager.getLaunchIntentForPackage(packageName) != null

    fun onRegresarDeJuego(resultado: String?) {
        android.util.Log.d(
            "GameViewModel",
            "Regresó de Godot. Resultado recibido (ignorado para XP): '$resultado'"
        )
        _uiState.update { it.copy(juegoActivo = false) }
    }
}

data class GameUiState(
    val juegoActivo: Boolean = false,
    val mensajeResultado: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)