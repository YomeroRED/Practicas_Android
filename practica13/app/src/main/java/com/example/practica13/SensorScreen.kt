package com.example.practica13

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Fuerza (en g) a partir de la cual se considera una sacudida
private const val UMBRAL_SACUDIDA_G = 2.7f
// Tiempo mínimo entre dos sacudidas para no contar la misma varias veces
private const val PAUSA_ENTRE_SACUDIDAS_MS = 1000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorScreen(sensorManager: SensorManager) {
    // Lecturas del acelerómetro
    var ejeX by remember { mutableFloatStateOf(0f) }
    var ejeY by remember { mutableFloatStateOf(0f) }
    var ejeZ by remember { mutableFloatStateOf(0f) }
    var fuerzaG by remember { mutableFloatStateOf(1f) }

    // Sacudidas
    var contadorSacudidas by remember { mutableIntStateOf(0) }
    var sacudidaActiva by remember { mutableStateOf(false) }

    // Posición de la burbuja
    var burbujaX by remember { mutableFloatStateOf(0f) }
    var burbujaY by remember { mutableFloatStateOf(0f) }

    val acelerometro = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

    // Radio máximo que puede recorrer la burbuja, calculado en píxeles desde los dp:
    // círculo de 250dp (radio 125) menos el radio de la burbuja (20) y el borde (4)
    val density = LocalDensity.current
    val radioMaximoPx = with(density) { (125.dp - 20.dp - 4.dp).toPx() }
    // La burbuja llega al borde con unos 5 m/s² (aprox. 30° de inclinación)
    val sensibilidad = radioMaximoPx / 5f

    // DisposableEffect: enciende el sensor al abrir la pantalla y lo apaga al cerrarla
    DisposableEffect(acelerometro) {
        if (acelerometro == null) {
            return@DisposableEffect onDispose { }
        }

        var ultimaSacudida = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val x = it.values[0]
                    val y = it.values[1]
                    val z = it.values[2]

                    ejeX = x
                    ejeY = y
                    ejeZ = z

                    // 1. Burbuja: coordenadas "crudas" según la inclinación
                    val rawX = -x * sensibilidad
                    val rawY = y * sensibilidad

                    // 2. Distancia desde el centro (Teorema de Pitágoras)
                    val distancia = sqrt(rawX * rawX + rawY * rawY)

                    // 3. Si intenta salirse del círculo, se limita al borde
                    if (distancia > radioMaximoPx) {
                        val proporcion = radioMaximoPx / distancia
                        burbujaX = rawX * proporcion
                        burbujaY = rawY * proporcion
                    } else {
                        burbujaX = rawX
                        burbujaY = rawY
                    }

                    // 4. Detección de sacudida: fuerza vectorial en g
                    val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    fuerzaG = g

                    val ahora = SystemClock.elapsedRealtime()
                    if (g > UMBRAL_SACUDIDA_G && ahora - ultimaSacudida > PAUSA_ENTRE_SACUDIDAS_MS) {
                        ultimaSacudida = ahora
                        contadorSacudidas++
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, acelerometro, SensorManager.SENSOR_DELAY_GAME)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // Respuesta visual: la pantalla se pone roja durante 1.5 segundos
    LaunchedEffect(contadorSacudidas) {
        if (contadorSacudidas > 0) {
            sacudidaActiva = true
            delay(1500)
            sacudidaActiva = false
        }
    }

    val colorFondo by animateColorAsState(
        targetValue = if (sacudidaActiva) Color(0xFFC62828) else Color.DarkGray,
        label = "colorFondo"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sensores: acelerómetro") },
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
                .background(colorFondo)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (acelerometro == null) {
                Text(
                    "Este dispositivo no tiene acelerómetro",
                    color = Color.White,
                    fontSize = 20.sp
                )
            } else {
                // Valores de los tres ejes
                Text("Eje X: ${"%.2f".format(ejeX)} m/s²", color = Color.White, fontSize = 20.sp)
                Text("Eje Y: ${"%.2f".format(ejeY)} m/s²", color = Color.White, fontSize = 20.sp)
                Text("Eje Z: ${"%.2f".format(ejeZ)} m/s²", color = Color.White, fontSize = 20.sp)

                HorizontalDivider(color = Color.White.copy(alpha = 0.4f))

                Text(
                    "Fuerza total: ${"%.2f".format(fuerzaG)} g",
                    color = Color.White,
                    fontSize = 18.sp
                )
                Text(
                    "Sacudidas detectadas: $contadorSacudidas",
                    color = Color.White,
                    fontSize = 18.sp
                )

                // Mensaje de sacudida
                Text(
                    text = if (sacudidaActiva) "¡SACUDIDA DETECTADA!" else "Sacude el dispositivo",
                    color = Color.White,
                    fontSize = if (sacudidaActiva) 26.sp else 16.sp,
                    fontWeight = if (sacudidaActiva) FontWeight.Bold else FontWeight.Normal
                )

                // Nivel de burbuja
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .border(4.dp, Color.White, CircleShape)
                        .background(Color.Black, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Marca del centro
                    Box(modifier = Modifier.size(50.dp).border(2.dp, Color.Red, CircleShape))

                    // Burbuja
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(burbujaX.roundToInt(), burbujaY.roundToInt()) }
                            .size(40.dp)
                            .background(Color(0xFF00FF00), CircleShape)
                    )
                }
            }
        }
    }
}