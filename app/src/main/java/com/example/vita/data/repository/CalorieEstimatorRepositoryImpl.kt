package com.example.vita.data.repository

import com.example.vita.data.remote.gemini.GeminiCaloriasDataSource
import com.example.vita.domain.repository.CalorieEstimatorRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalorieEstimatorRepositoryImpl @Inject constructor(
    private val dataSource: GeminiCaloriasDataSource
) : CalorieEstimatorRepository {

    override suspend fun estimateCalories(description: String): Result<Int> =
        try {
            Result.success(dataSource.estimarCalorias(description))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}