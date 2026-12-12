package com.baphomet.aplicacionv2.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Recordatorio")
data class Recordatorio(
    @PrimaryKey(autoGenerate = true)
    val IdRecordatorio: Int = 0,
    val DiasRepeticion: String,
    val HoraRepeticion: String
)