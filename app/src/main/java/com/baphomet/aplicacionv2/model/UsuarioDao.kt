package com.baphomet.aplicacionv2.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {

    // 1. Observa si existe un usuario en la base (devuelve null si aún no se registra)
    @Query("SELECT * FROM Usuario LIMIT 1")
    fun obtenerUsuarioFlow(): Flow<Usuario?>

    // 2. Consulta directa para verificar al iniciar la app si ya existe registro
    @Query("SELECT * FROM Usuario LIMIT 1")
    suspend fun obtenerUsuario(): Usuario?

    // 3. Verifica con un booleano si ya hay un usuario registrado
    @Query("SELECT EXISTS(SELECT 1 FROM Usuario LIMIT 1)")
    suspend fun existeUsuario(): Boolean

    // 4. Inserta el usuario único (OnConflictStrategy.REPLACE evita duplicados si tiene el mismo ID)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUsuario(usuario: Usuario)

    // 5. Garantiza que solo exista un usuario a la vez al registrarlo por primera vez
    @Transaction
    suspend fun registrarUsuarioUnico(nombre: String) {
        if (!existeUsuario()) {
            val nuevoUsuario = Usuario(
                IdUsuario = 1, // Fijamos ID 1 para mantener siempre un único perfil
                NombreUsuario = nombre.trim(),
                ExperienciaObtenida = 0,
                Racha = 0,
                IdRecordatorio = null
            )
            insertarUsuario(nuevoUsuario)
        }
    }


    // 6. Actualiza el perfil existente (nombre, XP, racha o recordatorio)
    @Update
    suspend fun actualizarUsuario(usuario: Usuario)
    //Actualizar nombre usuario
    @Query("UPDATE Usuario SET NombreUsuario = :nuevoNombre WHERE IdUsuario = 1")
    suspend fun actualizarNombreUsuario(nuevoNombre: String)
    //Consulta para la creacion de respaldo
    @Query("SELECT * FROM Usuario WHERE IdUsuario = :idUsuario LIMIT 1")
    suspend fun obtenerUsuarioPorIdSync(idUsuario: Int): Usuario?

    //importar copias de seguridad
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarOReemplazarUsuario(usuario: Usuario)


}