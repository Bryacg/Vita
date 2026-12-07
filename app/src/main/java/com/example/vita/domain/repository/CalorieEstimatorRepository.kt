package com.example.vita.domain.repository

interface CalorieEstimatorRepository {
    /** Estima las calorías totales de una descripción libre ("dos huevos con pan y jugo"). */
    suspend fun estimateCalories(description: String): Result<Int>
}