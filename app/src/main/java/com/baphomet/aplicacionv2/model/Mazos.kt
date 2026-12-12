package com.baphomet.aplicacionv2.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Mazos",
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
data class Mazos(
    @PrimaryKey(autoGenerate = true)
    val IdMazo: Int = 0,
    val NombreMazo: String,
    val LimiteRepasos: Int = 100,
    val LimiteNuevas: Int = 15,
    val IdUsuario: Int
)