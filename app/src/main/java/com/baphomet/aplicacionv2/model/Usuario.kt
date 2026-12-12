package com.baphomet.aplicacionv2.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Usuario",
    foreignKeys = [
        ForeignKey(
            entity = Recordatorio::class,
            parentColumns = ["IdRecordatorio"],
            childColumns = ["IdRecordatorio"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["IdRecordatorio"], unique = true)]
)
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val IdUsuario: Int = 0,
    val NombreUsuario: String,
    val ExperienciaObtenida: Int = 0,
    val Nivel:Int =1,
    val Racha: Int = 0,
    val UltimodiaRacha: Long=0L,
    val IdRecordatorio: Int? = null
)