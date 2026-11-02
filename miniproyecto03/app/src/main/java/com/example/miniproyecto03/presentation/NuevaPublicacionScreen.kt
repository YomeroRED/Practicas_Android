package com.example.miniproyecto03.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.example.miniproyecto03.data.FotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun fechaDeHoy(): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevaPublicacionScreen(viewModel: PublicacionViewModel, onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // rememberSaveable conserva lo escrito al volver de la cámara
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf(fechaDeHoy()) }
    var fotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    var mostrarCalendario by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // Reemplaza la foto actual y borra la anterior
    fun reemplazarFoto(nuevaRuta: String) {
        fotoPath?.let { File(it).delete() }
        fotoPath = nuevaRuta
    }

    // Cámara: la foto se guarda directo en el archivo que le entregamos
    val camaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        val ruta = pendingPath
        if (exito && ruta != null) {
            reemplazarFoto(ruta)
        } else {
            ruta?.let { File(it).delete() }
        }
        pendingPath = null
    }

    fun abrirCamara() {
        val archivo = FotoHelper.crearArchivo(context)
        pendingPath = archivo.absolutePath
        camaraLauncher.launch(FotoHelper.uriParaCamara(context, archivo))
    }

    // Permiso de cámara en tiempo de ejecución
    val permisoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    // Galería: selector de fotos del sistema (no requiere permisos)
    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val archivo = withContext(Dispatchers.IO) {
                    FotoHelper.copiarDesdeUri(context, uri)
                }
                if (archivo != null) {
                    reemplazarFoto(archivo.absolutePath)
                } else {
                    Toast.makeText(context, "No se pudo cargar la imagen", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nueva publicación") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Fecha: automática (hoy), con opción de cambiarla
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Fecha: $fecha", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { mostrarCalendario = true }) {
                    Text("Cambiar fecha")
                }
            }

            // Vista previa de la foto
            Text("Fotografía", style = MaterialTheme.typography.titleMedium)
            val ruta = fotoPath
            if (ruta != null) {
                AsyncImage(
                    model = File(ruta),
                    contentDescription = "Foto seleccionada",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text("Sin foto seleccionada", style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        val tienePermiso = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (tienePermiso) abrirCamara()
                        else permisoLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tomar foto")
                }
                OutlinedButton(
                    onClick = {
                        galeriaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Galería")
                }
            }

            HorizontalDivider()

            // GUARDAR
            Button(
                onClick = {
                    if (titulo.isBlank() || descripcion.isBlank()) {
                        Toast.makeText(
                            context,
                            "Completa el título y la descripción",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        val fotoUri = fotoPath?.let { File(it).toUri().toString() } ?: ""
                        viewModel.guardar(titulo.trim(), descripcion.trim(), fotoUri, fecha)
                        Toast.makeText(context, "Publicación guardada", Toast.LENGTH_SHORT).show()
                        onVolver()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar publicación")
            }
        }
    }

    // Calendario para cambiar la fecha
    if (mostrarCalendario) {
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        formatter.timeZone = TimeZone.getTimeZone("UTC")
                        fecha = formatter.format(Date(millis))
                    }
                    mostrarCalendario = false
                }) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}