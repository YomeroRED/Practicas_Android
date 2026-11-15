package com.example.practica14.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MarcadorDao {
    @Query("SELECT * FROM marcadores")
    fun obtenerTodos(): Flow<List<MarcadorEntity>>

    @Insert
    suspend fun insertar(marcador: MarcadorEntity)
}