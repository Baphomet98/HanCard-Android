package com.baphomet.aplicacionv2.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Tarjeta",
    foreignKeys = [
        ForeignKey(
            entity = Mazos::class,
            parentColumns = ["IdMazo"],
            childColumns = ["IdMazo"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["IdMazo"])]
)
data class Tarjeta(
    @PrimaryKey(autoGenerate = true)
    val IdTarjeta: Int = 0,
    val LadoA: String,
    val LadoB: String,
    val FactorFacilidad: Float = 2.5f,
    val Intervalo: Int = 0,
    val ProximoRepaso: Long = 0L,
    val UrlImg: String? = null,
    val IdMazo: Int
)