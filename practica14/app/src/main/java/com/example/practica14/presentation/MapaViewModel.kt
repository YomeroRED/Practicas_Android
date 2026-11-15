package com.example.practica14.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.practica14.data.MarcadorEntity
import com.example.practica14.domain.AppDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MapaViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).marcadorDao()

    // El Flow de Room se convierte en estado: el mapa se actualiza solo al agregar un punto
    val marcadores: StateFlow<List<MarcadorEntity>> = dao.obtenerTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun guardar(latitud: Double, longitud: Double, titulo: String) {
        viewModelScope.launch {
            dao.insertar(MarcadorEntity(latitud = latitud, longitud = longitud, titulo = titulo))
        }
    }
}