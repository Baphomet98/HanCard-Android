package com.baphomet.aplicacionv2.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Update
import androidx.room.Delete

@Dao
interface MazoDao {

    // Obtiene todos los mazos ordenados por ID (o alfabéticamente si prefieres)
    @Query("SELECT * FROM Mazos ORDER BY IdMazo ASC")
    fun obtenerTodosLosMazosFlow(): Flow<List<Mazos>>

    // Inserta un nuevo mazo en SQLite
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMazo(mazo: Mazos)

    @Update
    suspend fun actualizarMazo(mazo: Mazos)

    @Delete
    suspend fun eliminarMazo(mazo: Mazos)
    // para crear copia seguridad
    @Query("SELECT * FROM Mazos WHERE IdUsuario = :idUsuario")
    suspend fun obtenerMazosUsuarioSync(idUsuario: Int): List<Mazos>
    //importar copia
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarMazo(mazo: Mazos): Long

    //imprimir mazo
    @Query("SELECT * FROM Mazos WHERE IdMazo = :idMazo LIMIT 1")
    suspend fun obtenerMazoPorIdSync(idMazo: Int): Mazos?
}