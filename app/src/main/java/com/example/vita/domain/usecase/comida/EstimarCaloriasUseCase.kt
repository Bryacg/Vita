package com.example.vita.domain.usecase.comida

import com.example.vita.domain.repository.CalorieEstimatorRepository
import javax.inject.Inject

class EstimarCaloriasUseCase @Inject constructor(
    private val repository: CalorieEstimatorRepository
) {
    suspend operator fun invoke(descripcion: String): Result<Int> {
        if (descripcion.isBlank()) {
            return Result.failure(IllegalArgumentException("Describe qué comiste"))
        }
        return repository.estimateCalories(descripcion.trim())
    }
}