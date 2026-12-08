package com.example.vita.domain.usecase.auth

import com.example.vita.domain.repository.AuthRepository
import com.example.vita.domain.repository.SyncRepository
import com.example.vita.domain.repository.UserRepository
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

class SignOutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val syncRepository: SyncRepository
) {
    suspend operator fun invoke() {
        val uid = authRepository.getCurrentUserId()
        if (uid != null) {
            // Si falla, lanza excepción y NO se borra nada
            withTimeout(20_000) {
                syncRepository.restaurar(uid)
                syncRepository.respaldar(uid)
            }
        }
        authRepository.signOut()
        userRepository.deleteUserData()
        uid?.let { syncRepository.olvidar(it) }
    }
}