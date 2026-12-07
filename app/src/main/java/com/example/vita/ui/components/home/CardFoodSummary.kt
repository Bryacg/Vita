package com.example.vita.ui.components.home


import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// ─── Formulario de registro simplificado ─────────────────────────────────────

@Composable
fun CardAddMealForm(
    onSave: (nombre: String, kcal: Int) -> Unit,
    onCancel: () -> Unit,
    onEstimarCalorias: suspend (String) -> Result<Int>
) {
    var foodName by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var isEstimating by remember { mutableStateOf(false) }
    var caloriesFromAi by remember { mutableStateOf(false) }
    var aiMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    fun estimar(texto: String) {
        if (texto.isBlank() || isEstimating) return
        scope.launch {
            isEstimating = true
            aiMessage = null
            onEstimarCalorias(texto).fold(
                onSuccess = { kcal ->
                    calories = kcal.toString()
                    caloriesFromAi = true
                },
                onFailure = {
                    aiMessage = "No se pudo calcular con la IA. Ingresa las calorías manualmente."
                }
            )
            isEstimating = false
        }
    }

    // Diálogo de voz del sistema (no requiere permiso RECORD_AUDIO)
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val texto = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (texto.isNotBlank()) {
                foodName = texto.replaceFirstChar { it.uppercase() }
                calories = ""
                caloriesFromAi = false
                estimar(texto) // calcula calorías automáticamente tras dictar
            }
        }
    }

    fun iniciarVoz() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-EC")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dime qué comiste y cuánto")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            aiMessage = "Tu dispositivo no tiene reconocimiento de voz disponible."
        }
    }

    ElevatedCard(
        modifier  = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(
                1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                CardDefaults.elevatedShape
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Text(
                text  = "Registrar alimento",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = "Escribe o dicta lo que comiste: la IA estima las calorías.",
                    style    = MaterialTheme.typography.labelSmall,
                    color    = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value         = foodName,
                onValueChange = {
                    foodName = it
                    caloriesFromAi = false
                },
                label         = { Text("¿Qué comiste?") },
                modifier      = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 3,
                trailingIcon = {
                    IconButton(onClick = { iniciarVoz() }, enabled = !isEstimating) {
                        Icon(Icons.Default.Mic, contentDescription = "Dictar comida por voz")
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { estimar(foodName) },
                enabled = foodName.isNotBlank() && !isEstimating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isEstimating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Calculando con IA...")
                } else {
                    Icon(
                        Icons.Default.AutoAwesome, contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Calcular calorías con IA")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value           = calories,
                onValueChange = {
                    if (it.all { c -> c.isDigit() }) {
                        calories = it
                        caloriesFromAi = false
                    }
                },
                label           = { Text("Calorías (kcal)") },
                modifier        = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine      = true,
                enabled = !isEstimating,
                supportingText  = {
                    Text(
                        text = if (caloriesFromAi)
                            "Estimado por IA (aproximado). Puedes corregirlo."
                        else
                            "Más de ${com.example.vita.domain.model.GameConfig.LIMITE_CALORIAS_INGESTA} kcal se clasifica como \"Poco sano\"",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )

            aiMessage?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) { Text("Cancelar") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val kcal = calories.toIntOrNull() ?: return@Button
                        if (foodName.isNotBlank() && kcal > 0) {
                            onSave(foodName.trim(), kcal)
                        }
                    },
                    enabled = foodName.isNotBlank() && calories.isNotBlank() && !isEstimating
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}