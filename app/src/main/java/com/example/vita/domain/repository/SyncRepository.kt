package com.example.vita.domain.repository

interface SyncRepository {
    /** Descarga el respaldo si este dispositivo aún no está sincronizado. */
    suspend fun restaurar(uid: String)

    /** Sube a la nube todos los datos locales del usuario. */
    suspend fun respaldar(uid: String)

    /** Se llama al cerrar sesión. */
    fun olvidar(uid: String)
}