package com.baphomet.aplicacionv2.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PremioDao {

    @Query("SELECT * FROM Premios WHERE IdUsuario = :idUsuario ORDER BY IdPremio ASC")
    fun obtenerPremiosUsuario(idUsuario: Int): Flow<List<Premios>>

    @Query("SELECT * FROM Premios WHERE IdUsuario = :idUsuario AND Equipado = 1")
    fun obtenerPremiosEquipados(idUsuario: Int): Flow<List<Premios>>

    @Query("SELECT COUNT(*) FROM Premios WHERE IdUsuario = :idUsuario")
    suspend fun contarPremiosUsuario(idUsuario: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(premios: List<Premios>)

    @Update
    suspend fun actualizar(premio: Premios)

    @Query("UPDATE Premios SET Equipado = 0 WHERE IdUsuario = :idUsuario AND Categoria = :categoria")
    suspend fun desequiparCategoria(idUsuario: Int, categoria: String)

    @Query("UPDATE Premios SET Equipado = 1 WHERE IdPremio = :idPremio")
    suspend fun equiparPorId(idPremio: Int)

    @Transaction
    suspend fun alternarEquipamiento(premio: Premios) {
        if (!premio.PremioDesbloqueado) return
        val estabaEquipado = premio.Equipado
        desequiparCategoria(premio.IdUsuario, premio.Categoria)
        if (!estabaEquipado) {
            equiparPorId(premio.IdPremio)
        }
    }
    //para crear copia de seguridad
    @Query("SELECT * FROM Premios WHERE IdUsuario = :idUsuario")
    suspend fun obtenerPremiosUsuarioSync(idUsuario: Int): List<Premios>

    //importar copia
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarRecordatorio(recordatorio: Recordatorio)

    //importa copia
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarPremio(premio: Premios)

}