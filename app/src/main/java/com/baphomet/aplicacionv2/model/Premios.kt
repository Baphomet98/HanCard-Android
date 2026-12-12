package com.baphomet.aplicacionv2.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Premios",
    foreignKeys = [
        ForeignKey(
            entity = Usuario::class,
            parentColumns = ["IdUsuario"],
            childColumns = ["IdUsuario"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["IdUsuario"])]
)
data class Premios(
    @PrimaryKey(autoGenerate = true)
    val IdPremio: Int = 0,
    val Nombre: String,
    val Descripcion: String,
    val ExperienciaObtenida: Int,
    val UrlIcono: String,
    val PremioDesbloqueado: Boolean = false,
    val Categoria: String,          // CAT_TIPOGRAFIA_TARJETA, CAT_FONDO_TARJETA o CAT_TEMA_APP
    val ClaveRecurso: String,       // Clave exacta de fuente, tarjeta o tema global
    val Equipado: Boolean = false,  // true si está activo actualmente
    val IdUsuario: Int
) {
    companion object {
        const val CAT_TIPOGRAFIA_TARJETA = "TIPOGRAFIA_TARJETA"
        const val CAT_FONDO_TARJETA = "FONDO_TARJETA"
        const val CAT_TEMA_APP = "TEMA_APP"
    }
}