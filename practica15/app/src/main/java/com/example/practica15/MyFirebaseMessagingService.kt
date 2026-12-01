package com.example.practica15

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    // Se ejecuta si el token del dispositivo cambia
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM_TOKEN", "Nuevo token generado: $token")
    }

    // Se ejecuta al recibir un mensaje con la app abierta, o un mensaje solo de datos
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d(
            "FCM_MENSAJE",
            "Notificación: ${remoteMessage.notification?.title} | Datos: ${remoteMessage.data}"
        )

        // Los datos (data payload) tienen prioridad sobre la notificación
        val titulo = remoteMessage.data["titulo"]
            ?: remoteMessage.notification?.title
            ?: "Mensaje push"
        val mensaje = remoteMessage.data["mensaje"]
            ?: remoteMessage.notification?.body
            ?: "Tienes datos nuevos"

        mostrarNotificacion(this, CANAL_ALTA, titulo, mensaje, "push")
    }
}