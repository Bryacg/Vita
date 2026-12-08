package com.example.vita.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.example.vita.data.local.db.AppDatabase
import com.example.vita.domain.repository.SyncRepository
import com.example.vita.work.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private typealias Fila = Map<String, Any?>

@Singleton
class SyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val firestore: FirebaseFirestore
) : SyncRepository {

    private val mutex = Mutex()
    private val flags = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)

    // El orden importa: food_preference depende de food
    private val tablas = listOf(
        "profile", "progress", "meal", "achievement", "challenge",
        "game_result", "chat_message", "food", "food_preference"
    )

    private fun raiz(uid: String) = firestore.collection("users").document(uid)
    private fun listo(uid: String) = flags.getBoolean(uid, false)
    override fun olvidar(uid: String) {
        flags.edit().remove(uid).apply()
    }

    private fun leer(sql: String, uid: String): List<Fila> =
        db.openHelper.writableDatabase.query(sql, arrayOf<Any?>(uid)).use { c ->
            buildList {
                while (c.moveToNext()) add(c.columnNames.indices.associate { i ->
                    c.getColumnName(i) to when (c.getType(i)) {
                        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                        Cursor.FIELD_TYPE_NULL -> null
                        else -> c.getString(i)
                    }
                })
            }
        }

    private fun consulta(tabla: String) =
        if (tabla == "food")
            "SELECT * FROM food WHERE id IN (SELECT foodId FROM food_preference WHERE userId = ?)"
        else "SELECT * FROM $tabla WHERE userId = ?"

    override suspend fun respaldar(uid: String) = mutex.withLock {
        check(listo(uid)) { "Los datos aún no se han sincronizado" }

        // Foto consistente de la base local
        var usuario: Fila? = null
        val datos = mutableMapOf<String, List<Fila>>()
        db.withTransaction {
            usuario = leer("SELECT * FROM users WHERE idUsuario = ?", uid).firstOrNull()
            tablas.forEach { datos[it] = leer(consulta(it), uid) }
        }
        // Sin usuario local no se sube nada (evita borrar la nube)
        val user = usuario ?: return@withLock

        for (tabla in tablas) {
            val col = raiz(uid).collection(tabla)
            val locales = datos.getValue(tabla).associateBy { it["id"].toString() }
            val sobrantes = col.get(Source.SERVER).await().documents.filter { it.id !in locales }

            // Un batch admite máximo 500 operaciones
            sobrantes.chunked(400).forEach { grupo ->
                val batch = firestore.batch()
                grupo.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            locales.entries.chunked(400).forEach { grupo ->
                val batch = firestore.batch()
                grupo.forEach { batch.set(col.document(it.key), it.value) }
                batch.commit().await()
            }
        }

        // El documento raíz se escribe al final: marca un respaldo completo
        val prefs = context.getSharedPreferences(ReminderScheduler.PREFS, Context.MODE_PRIVATE)
        raiz(uid).set(
            mapOf(
                "usuario" to user,
                "recordatorios" to prefs.all,
                "actualizado" to System.currentTimeMillis()
            )
        ).await()
        Unit
    }

    override suspend fun restaurar(uid: String) = mutex.withLock {
        if (listo(uid)) return@withLock

        // SERVER: si no hay internet falla, en vez de creer que no hay respaldo
        val doc = raiz(uid).get(Source.SERVER).await()
        if (doc.exists()) {
            @Suppress("UNCHECKED_CAST")
            val usuario = doc.get("usuario") as? Fila ?: return@withLock

            // 1. Descargar todo antes de tocar la base local
            val datos = tablas.associateWith { t ->
                raiz(uid).collection(t).get(Source.SERVER).await().documents.mapNotNull { it.data }
            }

            // 2. Reemplazar en una sola transacción
            db.withTransaction {
                val sql = db.openHelper.writableDatabase
                sql.delete("users", "idUsuario = ?", arrayOf<Any?>(uid)) // borra en cascada
                insertar("users", usuario)

                val idsComida = mutableMapOf<Any?, Long>()
                datos.getValue("food").forEach { food ->
                    val nombre = food["name"] as? String ?: return@forEach
                    val existente =
                        sql.query("SELECT id FROM food WHERE name = ?", arrayOf<Any?>(nombre))
                            .use { if (it.moveToFirst()) it.getLong(0) else null }
                    // No se reutiliza el id antiguo: podría pisar otro alimento
                    idsComida[food["id"]] = existente ?: insertar("food", food - "id")
                }

                tablas.filter { it != "food" }.forEach { tabla ->
                    datos.getValue(tabla).forEach { fila ->
                        if (tabla == "food_preference") {
                            val nuevoId = idsComida[fila["foodId"]] ?: return@forEach
                            insertar(tabla, fila + ("foodId" to nuevoId))
                        } else insertar(tabla, fila)
                    }
                }
            }
            restaurarRecordatorios(doc.get("recordatorios") as? Map<*, *>)
        }
        flags.edit().putBoolean(uid, true).apply()
    }

    private fun insertar(tabla: String, fila: Fila): Long {
        val valores = ContentValues()
        fila.forEach { (k, v) ->
            when (v) {
                null -> valores.putNull(k)
                is Long -> valores.put(k, v)
                is Double -> valores.put(k, v)
                is Boolean -> valores.put(k, v)
                else -> valores.put(k, v.toString())
            }
        }
        return db.openHelper.writableDatabase.insert(
            tabla,
            SQLiteDatabase.CONFLICT_REPLACE,
            valores
        )
    }

    private fun restaurarRecordatorios(datos: Map<*, *>?) {
        if (datos == null) return
        val editor =
            context.getSharedPreferences(ReminderScheduler.PREFS, Context.MODE_PRIVATE).edit()
        datos.forEach { (k, v) ->
            if (v is Boolean) editor.putBoolean(k.toString(), v)
            if (v is String) editor.putString(k.toString(), v)
        }
        editor.apply()
        listOf("agua", "caminar").forEach { tipo ->
            if (ReminderScheduler.estaActivo(context, tipo)) {
                val (h, m) = ReminderScheduler.leerHora(context, tipo)
                ReminderScheduler.programar(context, tipo, h, m)
            }
        }
    }
}