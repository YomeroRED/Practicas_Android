package com.example.practica14.presentation

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.practica14.R
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

private fun tienePermisoUbicacion(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

// Convierte un Drawable vectorial en Bitmap (la librería exige Bitmap)
private fun iconoDesdeRecurso(context: Context, recurso: Int): android.graphics.Bitmap {
    val tamano = (40 * context.resources.displayMetrics.density).toInt()
    return ContextCompat.getDrawable(context, recurso)!!.toBitmap(tamano, tamano)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaOSMScreen(viewModel: MapaViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val marcadores by viewModel.marcadores.collectAsState()

    var permisoConcedido by remember { mutableStateOf(tienePermisoUbicacion(context)) }
    var ubicacion by remember { mutableStateOf<GeoPoint?>(null) }
    var estado by remember { mutableStateOf("Esperando permiso de ubicación...") }

    // Toque prolongado: punto pendiente de guardar y su título
    var puntoPendiente by remember { mutableStateOf<GeoPoint?>(null) }
    var tituloNuevo by remember { mutableStateOf("") }

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Obtiene la posición actual con FusedLocationProviderClient
    @SuppressLint("MissingPermission")
    fun obtenerUbicacion() {
        if (!tienePermisoUbicacion(context)) return
        estado = "Obteniendo ubicación..."
        fusedClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            CancellationTokenSource().token
        ).addOnSuccessListener { loc ->
            if (loc != null) {
                ubicacion = GeoPoint(loc.latitude, loc.longitude)
                estado = "Ubicación obtenida"
            } else {
                // Si no hay lectura reciente, se prueba con la última conocida
                fusedClient.lastLocation.addOnSuccessListener { ultima ->
                    if (ultima != null) {
                        ubicacion = GeoPoint(ultima.latitude, ultima.longitude)
                        estado = "Ubicación obtenida (última conocida)"
                    } else {
                        estado = "Sin ubicación. Activa el GPS o fija una ubicación en el emulador."
                    }
                }
            }
        }.addOnFailureListener {
            estado = "Error al obtener la ubicación"
        }
    }

    // Solicitud del permiso en tiempo de ejecución
    val permisoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val concedido = resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        permisoConcedido = concedido
        if (concedido) {
            Toast.makeText(context, "Permiso concedido", Toast.LENGTH_SHORT).show()
            obtenerUbicacion()
        } else {
            estado = "Permiso de ubicación denegado"
            Toast.makeText(context, "Permiso denegado", Toast.LENGTH_SHORT).show()
        }
    }

    fun pedirPermisos() {
        permisoLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // Al abrir la pantalla: si hay permiso obtiene la ubicación, si no lo solicita
    LaunchedEffect(Unit) {
        if (tienePermisoUbicacion(context)) obtenerUbicacion() else pedirPermisos()
    }

    // Íconos rojos del reto (fase 1)
    val iconoPersona = remember { iconoDesdeRecurso(context, R.drawable.ic_ubicacion_roja) }
    val iconoFlecha = remember { iconoDesdeRecurso(context, R.drawable.ic_flecha_roja) }

    // El mapa se crea una sola vez
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.OpenTopo)
            tileProvider.clearTileCache()
            setMultiTouchControls(true)
            controller.setZoom(17.0)
            controller.setCenter(GeoPoint(25.7905, -108.9875)) // Los Mochis, por defecto

            // Detecta el toque prolongado (Long Press) sobre el mapa
            overlays.add(
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?) = false
                    override fun longPressHelper(p: GeoPoint?): Boolean {
                        if (p != null) {
                            tituloNuevo = ""
                            puntoPendiente = p
                        }
                        return true
                    }
                })
            )
        }
    }

    // El mapa sigue el ciclo de vida de la pantalla
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Centra el mapa en la ubicación obtenida
    LaunchedEffect(ubicacion) {
        ubicacion?.let {
            mapView.controller.setZoom(17.0)
            mapView.controller.animateTo(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GPS y Mapa") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {

            // Datos de la ubicación
            Card(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(estado, style = MaterialTheme.typography.bodyMedium)
                    ubicacion?.let {
                        Text("Latitud: ${"%.6f".format(it.latitude)}")
                        Text("Longitud: ${"%.6f".format(it.longitude)}")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (tienePermisoUbicacion(context)) obtenerUbicacion()
                            else pedirPermisos()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (permisoConcedido) "Obtener mi ubicación" else "Permitir ubicación")
                    }
                    Text(
                        "Mantén presionado el mapa para guardar un marcador.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Mapa interactivo
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { mapView },
                update = { map ->
                    // Ubicación en tiempo real con el ícono rojo (se agrega una sola vez)
                    if (permisoConcedido && map.overlays.none { it is MyLocationNewOverlay }) {
                        val overlay = MyLocationNewOverlay(GpsMyLocationProvider(context), map)
                        overlay.setPersonIcon(iconoPersona)
                        overlay.setDirectionArrow(iconoPersona, iconoFlecha)
                        overlay.setPersonAnchor(0.5f, 0.5f)
                        overlay.setDirectionAnchor(0.5f, 0.5f)
                        overlay.enableMyLocation()
                        map.overlays.add(overlay)
                    }

                    // Se redibujan los marcadores
                    map.overlays.removeAll { it is Marker }

                    // Marcador en la ubicación obtenida con FusedLocationProviderClient
                    ubicacion?.let { punto ->
                        val marker = Marker(map)
                        marker.position = punto
                        marker.title = "Mi ubicación"
                        marker.snippet = "${"%.6f".format(punto.latitude)}, ${"%.6f".format(punto.longitude)}"
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        map.overlays.add(marker)
                    }

                    // Marcadores guardados en Room
                    marcadores.forEach { m ->
                        val marker = Marker(map)
                        marker.position = GeoPoint(m.latitud, m.longitud)
                        marker.title = m.titulo
                        marker.snippet = "${"%.6f".format(m.latitud)}, ${"%.6f".format(m.longitud)}"
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        map.overlays.add(marker)
                    }

                    map.invalidate()
                }
            )
        }
    }

    // Diálogo para el título del marcador (después de un toque prolongado)
    puntoPendiente?.let { punto ->
        AlertDialog(
            onDismissRequest = { puntoPendiente = null },
            title = { Text("Nuevo marcador") },
            text = {
                Column {
                    Text("${"%.6f".format(punto.latitude)}, ${"%.6f".format(punto.longitude)}")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tituloNuevo,
                        onValueChange = { tituloNuevo = it },
                        label = { Text("Título") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tituloNuevo.isNotBlank()) {
                        viewModel.guardar(punto.latitude, punto.longitude, tituloNuevo.trim())
                        puntoPendiente = null
                        Toast.makeText(context, "Marcador guardado", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Escribe un título", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { puntoPendiente = null }) { Text("Cancelar") }
            }
        )
    }
}