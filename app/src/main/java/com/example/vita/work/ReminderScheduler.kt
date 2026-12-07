package com.example.vita.work

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Única fuente de verdad para programar los recordatorios.
 * Una sola cadena por tipo: "work_agua" y "work_caminar".
 */
object ReminderScheduler {

    const val PREFS = "misiones_prefs"

    // Tolerancia: si el worker corre más de 60 min tarde (teléfono apagado,
    // Doze, etc.) se omite la notificación para no avisar a una hora absurda.
    private const val TOLERANCIA_MINUTOS = 60

    private fun nombreUnico(tipo: String) = "work_${tipo.lowercase()}"

    // ─── Lectura de configuración ─────────────────────────────────────────

    fun estaActivo(context: Context, tipo: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("${tipo}_activo", false)

    fun leerHora(context: Context, tipo: String): Pair<Int, Int> {
        val default = if (tipo == "agua") "09:00" else "17:30"
        val str = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("${tipo}_hora", default) ?: default
        val partes = str.split(":")
        val h = partes.getOrNull(0)?.toIntOrNull() ?: 8
        val m = partes.getOrNull(1)?.toIntOrNull() ?: 0
        return Pair(h, m)
    }

    // ─── Cálculo de tiempo ────────────────────────────────────────────────

    /** Milisegundos hasta la PRÓXIMA ocurrencia de hora:minuto (hoy o mañana). */
    fun calcularDelay(hora: Int, minuto: Int): Long {
        val ahora = Calendar.getInstance()
        val objetivo = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!objetivo.after(ahora)) objetivo.add(Calendar.DAY_OF_YEAR, 1)
        return objetivo.timeInMillis - ahora.timeInMillis
    }

    /** true si ahora está entre la hora objetivo y objetivo + tolerancia. */
    fun estaEnVentana(hora: Int, minuto: Int): Boolean {
        val ahora = Calendar.getInstance()
        val minutosAhora = ahora.get(Calendar.HOUR_OF_DAY) * 60 + ahora.get(Calendar.MINUTE)
        val minutosObjetivo = hora * 60 + minuto
        val diff = (minutosAhora - minutosObjetivo + 1440) % 1440
        return diff <= TOLERANCIA_MINUTOS
    }

    // ─── Programación ─────────────────────────────────────────────────────

    fun programar(context: Context, tipo: String, hora: Int, minuto: Int) {
        val builder = when (tipo.lowercase()) {
            "caminar" -> OneTimeWorkRequestBuilder<WalkReminderWorker>()
            else -> OneTimeWorkRequestBuilder<HydrationReminderWorker>()
        }

        val request = builder
            .setInitialDelay(calcularDelay(hora, minuto), TimeUnit.MILLISECONDS)
            .addTag(tipo)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            nombreUnico(tipo),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /** Cancela la cadena actual y la cadena "legacy" (_daily) del código anterior. */
    fun cancelar(context: Context, tipo: String) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(nombreUnico(tipo))
        wm.cancelUniqueWork("${nombreUnico(tipo)}_daily")
    }

    /** Solo limpia la cadena legacy (se llama antes de programar). */
    fun cancelarLegado(context: Context, tipo: String) {
        WorkManager.getInstance(context).cancelUniqueWork("${nombreUnico(tipo)}_daily")
    }
}