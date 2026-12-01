package com.example.practica15

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.practica15.ui.theme.Practica15Theme

class MainActivity : ComponentActivity() {

    // Mensaje recibido por una notificación o un Deep Link; la interfaz lo observa
    private var mensajeRecibido by mutableStateOf<MensajeRecibido?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Solo se procesa al crear la actividad por primera vez (no al rotar la pantalla)
        if (savedInstanceState == null) procesarIntent(intent)

        setContent {
            Practica15Theme {
                val navController = rememberNavController()

                // Si llega un mensaje con destino, se navega a la pantalla de detalle
                LaunchedEffect(mensajeRecibido) {
                    if (mensajeRecibido != null) {
                        navController.navigate("detalle") { launchSingleTop = true }
                    }
                }

                NavHost(navController = navController, startDestination = "inicio") {
                    composable("inicio") { NotificacionScreen() }
                    composable("detalle") {
                        DetalleScreen(mensaje = mensajeRecibido) {
                            mensajeRecibido = null
                            navController.popBackStack()
                        }
                    }
                }
            }
        }
    }

    // Con launchMode singleTop, tocar una notificación con la app abierta llega aquí
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntent(intent)
    }

    private fun procesarIntent(intent: Intent?) {
        if (intent == null) return

        val uri = intent.data
        if ((uri != null) && (uri.scheme == "practica15") && (uri.host == "detalle")) {
            // 1) Deep Link con URI: practica15://detalle?titulo=...&mensaje=...
            mensajeRecibido = MensajeRecibido(
                titulo = uri.getQueryParameter("titulo") ?: "Sin título",
                mensaje = uri.getQueryParameter("mensaje") ?: "Sin mensaje",
                origen = uri.getQueryParameter("origen") ?: "deep link",
            )
        } else if (intent.getStringExtra("destino") == "detalle") {
            // 2) Push recibido en segundo plano: FCM entrega el data payload como extras del Intent
            mensajeRecibido = MensajeRecibido(
                titulo = intent.getStringExtra("titulo") ?: "Sin título",
                mensaje = intent.getStringExtra("mensaje") ?: "Sin mensaje",
                origen = "push (segundo plano)",
            )
        }
    }
}