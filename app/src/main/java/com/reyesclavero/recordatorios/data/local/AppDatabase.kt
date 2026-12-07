package com.reyesclavero.recordatorios.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

// La base de datos: declara qué tablas tiene y su VERSIÓN.
// Si en el futuro cambia la estructura de una tabla, se sube la versión y se escribe una migración.
@Database(
    entities = [RecordatorioEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    // Room genera la implementación de este DAO al compilar
    abstract fun recordatorioDao(): RecordatorioDao
}

