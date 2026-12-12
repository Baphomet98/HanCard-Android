package com.baphomet.aplicacionv2.model


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Update
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TarjetaDao {

    @Query("SELECT * FROM Tarjeta WHERE IdMazo = :idMazo ORDER BY IdTarjeta ASC")
    fun obtenerTarjetasPorMazoFlow(idMazo: Int): Flow<List<Tarjeta>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTarjeta(tarjeta: Tarjeta)
    @Update
    suspend fun actualizarTarjeta(tarjeta: Tarjeta)
    @Delete
    suspend fun eliminarTarjeta(tarjeta: Tarjeta)

    //para crear copia de seguridad
    @Query("SELECT * FROM Tarjeta")
    suspend fun obtenerTodasSync(): List<Tarjeta>
    //importa copia
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarTarjeta(tarjeta: Tarjeta)

    //crear pdf
    @Query("SELECT * FROM Tarjeta WHERE IdMazo = :idMazo ORDER BY IdTarjeta ASC")
    suspend fun obtenerTarjetasPorMazoSync(idMazo: Int): List<Tarjeta>
}