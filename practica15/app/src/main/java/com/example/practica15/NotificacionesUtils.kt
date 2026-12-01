package com.example.practica15

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

const val CANAL_ALTA = "canal_practica_15"
const val CANAL_BAJA = "canal_practica_15_baja"

// Desde Android 8.0 toda notificación debe pertenecer a un canal
fun crearCanalesNotificacion(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val canalAlto = NotificationChannel(
            CANAL_ALTA, "Alertas importantes", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Con sonido y aviso emergente" }

        val canalBajo = NotificationChannel(
            CANAL_BAJA, "Avisos silenciosos", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Sin sonido ni aviso emergente" }

        manager.createNotificationChannel(canalAlto)
        manager.createNotificationChannel(canalBajo)
    }
}

@SuppressLint("MissingPermission")
fun mostrarNotificacion(
    context: Context,
    idCanal: String,
    titulo: String,
    mensaje: String,
    origen: String
) {
    // Por si el servicio se ejecuta antes de que se abra la app
    crearCanalesNotificacion(context)

    // Deep Link: practica15://detalle?titulo=...&mensaje=...&origen=...
    val uri = Uri.Builder()
        .scheme("practica15")
        .authority("detalle")
        .appendQueryParameter("titulo", titulo)
        .appendQueryParameter("mensaje", mensaje)
        .appendQueryParameter("origen", origen)
        .build()

    val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val idNotificacion = (0..100000).random()

    // PendingIntent: permite que el sistema abra la app al tocar la notificación
    val pendingIntent = PendingIntent.getActivity(
        context,
        idNotificacion,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val prioridad = if (idCanal == CANAL_ALTA) {
        NotificationCompat.PRIORITY_HIGH
    } else {
        NotificationCompat.PRIORITY_LOW
    }

    val builder = NotificationCompat.Builder(context, idCanal)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(titulo)
        .setContentText(mensaje)
        .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
        .setPriority(prioridad)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    NotificationManagerCompat.from(context).notify(idNotificacion, builder.build())
}