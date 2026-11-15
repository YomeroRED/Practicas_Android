package com.example.practica14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.practica14.presentation.MapaOSMScreen
import com.example.practica14.ui.theme.Practica14Theme
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configuración de osmdroid: caché y firma de la app para descargar los mapas
        val ctx = applicationContext
        Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = "Practica14_RaulHernandez_UAS/1.0"

        setContent {
            Practica14Theme {
                MapaOSMScreen()
            }
        }
    }
}