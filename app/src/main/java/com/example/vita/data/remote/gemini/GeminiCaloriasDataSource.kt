package com.example.vita.data.remote.gemini

import android.util.Log
import com.example.vita.di.ChatBotApi
import com.google.ai.client.generativeai.GenerativeModel
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiCaloriasDataSource @Inject constructor(
    @ChatBotApi private val model: GenerativeModel
) {
    private val gson = Gson()

    suspend fun estimarCalorias(descripcion: String): Int = withContext(Dispatchers.IO) {
        val prompt = """
            Eres un nutricionista. Estima las calorías TOTALES (kcal) de lo que comió una persona.
            Descripción: "$descripcion"
            Reglas:
            - Si no hay cantidades, asume porciones típicas de una persona adulta en Ecuador.
            - Suma todos los alimentos mencionados en un solo número.
            - Responde SOLO con JSON, sin texto adicional ni bloques de código.
            Formato exacto: {"calorias": 450}
        """.trimIndent()

        val raw = model.generateContent(prompt).text
            ?: throw IllegalStateException("La IA devolvió una respuesta vacía")
        Log.d("VITA_LOG", "GeminiCalorias respuesta: $raw")

        val start = raw.indexOf("{")
        val end = raw.lastIndexOf("}")
        check(start != -1 && end > start) { "La IA no devolvió un JSON válido" }

        val dto = gson.fromJson(raw.substring(start, end + 1), CaloriasDto::class.java)
        check(dto.calorias > 0) { "La IA no pudo estimar las calorías" }

        dto.calorias.coerceAtMost(5000) // tope de seguridad contra respuestas absurdas
    }
}

private data class CaloriasDto(
    @SerializedName("calorias") val calorias: Int = 0
)