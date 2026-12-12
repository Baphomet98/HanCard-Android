package com.baphomet.aplicacionv2.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordatorioDao {
    @Query("SELECT * FROM Recordatorio LIMIT 1")
    fun obtenerRecordatorioFlow(): Flow<Recordatorio?>

    @Query("SELECT * FROM Recordatorio LIMIT 1")
    suspend fun obtenerRecordatorioUnico(): Recordatorio?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(recordatorio: Recordatorio): Long

    @Update
    suspend fun actualizar(recordatorio: Recordatorio)
    //para la copia de seguridad
    @Query("SELECT * FROM Recordatorio")
    suspend fun obtenerTodosSync(): List<Recordatorio>

    //imporar copia
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarRecordatorio(recordatorio: Recordatorio)

}