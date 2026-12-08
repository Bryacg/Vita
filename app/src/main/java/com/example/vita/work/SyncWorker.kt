package com.example.vita.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.vita.domain.repository.AuthRepository
import com.example.vita.domain.repository.SyncRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencias {
        fun auth(): AuthRepository
        fun sync(): SyncRepository
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencias::class.java)
        val uid = deps.auth().getCurrentUserId() ?: return Result.success()
        return try {
            deps.sync().restaurar(uid)
            deps.sync().respaldar(uid)
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("VITA_SYNC", "Error al sincronizar", e)
            Result.retry()
        }
    }

    companion object {
        fun programar(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("vita_sync", ExistingWorkPolicy.KEEP, request)
        }
    }
}