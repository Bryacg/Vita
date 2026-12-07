package com.example.vita.domain.usecase.perfil

import android.content.Context
import com.example.vita.work.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ManageReminderUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(
        ReminderScheduler.PREFS, Context.MODE_PRIVATE
    )

    operator fun invoke(tipo: String, activo: Boolean, hora: Int, minuto: Int) {
        val horaStr = "${hora.toString().padStart(2, '0')}:${minuto.toString().padStart(2, '0')}"

        // 1. Guardar primero: el worker lee de aquí la hora vigente
        prefs.edit().apply {
            putBoolean("${tipo}_activo", activo)
            putString("${tipo}_hora", horaStr)
            apply()
        }

        // 2. Matar la cadena vieja "work_<tipo>_daily" que causaba los duplicados
        ReminderScheduler.cancelarLegado(context, tipo)

        // 3. Apagar o reprogramar con una sola cadena
        if (!activo) {
            ReminderScheduler.cancelar(context, tipo)
        } else {
            ReminderScheduler.programar(context, tipo, hora, minuto)
        }
    }

    fun obtenerEstadoGuardado(tipo: String): Pair<Boolean, String> {
        val activo = prefs.getBoolean("${tipo}_activo", false)
        val horaDefault = if (tipo == "agua") "09:00" else "17:30"
        val hora = prefs.getString("${tipo}_hora", horaDefault) ?: horaDefault
        return Pair(activo, hora)
    }
}