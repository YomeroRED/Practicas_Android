package com.example.practica15

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionScreen() {
    val context = LocalContext.current
    var fcmToken by remember { mutableStateOf("Obteniendo token...") }

    var permisoConcedido by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Solicitud del permiso de notificaciones (Android 13+)
    val permisoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoConcedido = concedido
        Toast.makeText(
            context,
            if (concedido) "Permiso concedido" else "Permiso denegado",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun pedirPermiso() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permisoLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun lanzar(canal: String, titulo: String, mensaje: String) {
        if (permisoConcedido) {
            mostrarNotificacion(context, canal, titulo, mensaje, "local")
        } else {
            pedirPermiso()
        }
    }

    LaunchedEffect(Unit) {
        crearCanalesNotificacion(context)
        if (!permisoConcedido) pedirPermiso()

        // Pedimos a Firebase el token de este dispositivo
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                fcmToken = task.result
                Log.d("FCM_TOKEN", "Tu token es: $fcmToken")
            } else {
                fcmToken = "No se pudo obtener el token. Revisa google-services.json y tu internet."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones y Push FCM") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permiso
            Text(
                text = if (permisoConcedido) "Permiso de notificaciones: concedido"
                else "Permiso de notificaciones: no concedido",
                style = MaterialTheme.typography.titleSmall
            )
            OutlinedButton(
                onClick = {
                    if (permisoConcedido) {
                        Toast.makeText(context, "El permiso ya estaba concedido", Toast.LENGTH_SHORT).show()
                    } else {
                        pedirPermiso()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Solicitar permiso de notificaciones")
            }

            HorizontalDivider()

            // Fase A: notificaciones locales
            Text("Fase A: Notificaciones locales", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = {
                    lanzar(CANAL_ALTA, "Fase A: importancia alta", "¡Notificación local con aviso emergente!")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lanzar notificación (importancia alta)")
            }
            Button(
                onClick = {
                    lanzar(CANAL_BAJA, "Fase A: importancia baja", "Notificación local silenciosa")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lanzar notificación (importancia baja)")
            }
            Text(
                "Al tocar la notificación se abre la pantalla de detalle.",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            // Fase B: token de Firebase
            Text("Fase B: Token de Firebase", style = MaterialTheme.typography.titleMedium)
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = fcmToken,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("FCM token", fcmToken))
                    Toast.makeText(context, "Token copiado", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copiar token")
            }
        }
    }
}