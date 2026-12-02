package com.diego.vitther.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import kotlin.math.PI

/**
 * Escucha la inclinación del dispositivo (vector de rotación con respaldo a acelerómetro)
 * y expone un desplazamiento normalizado en [-1f..1f] para dar profundidad 3D y reflejo de cristal.
 */
@Composable
fun rememberInclinacionVitrina(): State<Offset> {
    val esPreview = LocalInspectionMode.current
    val context = LocalContext.current
    var objetivo by remember { mutableStateOf(Offset.Zero) }

    if (!esPreview) {
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val rotSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelSensor = if (rotSensor == null) {
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            } else {
                null
            }
            val sensorActivo = rotSensor ?: accelSensor

            if (sensorManager == null || sensorActivo == null) {
                return@DisposableEffect onDispose {}
            }

            var inicializado = false
            var baseX = 0f
            var baseY = 0f
            var suaveX = 0f
            var suaveY = 0f
            val rotMatrix = FloatArray(9)
            val orientacion = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val (rawX, rawY) = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientacion)
                        val pitch = (orientacion[1] / (PI.toFloat() / 2f)).coerceIn(-1f, 1f)
                        val roll = (orientacion[2] / (PI.toFloat() / 2f)).coerceIn(-1f, 1f)
                        roll to pitch
                    } else {
                        val g = SensorManager.GRAVITY_EARTH.coerceAtLeast(1f)
                        val x = (-event.values[0] / g).coerceIn(-1f, 1f)
                        val y = (event.values[1] / g).coerceIn(-1f, 1f)
                        x to y
                    }

                    if (!inicializado) {
                        baseX = rawX
                        baseY = rawY
                        inicializado = true
                    } else {
                        // Recalibración lenta para responder con naturalidad en cualquier postura de uso
                        baseX += (rawX - baseX) * 0.035f
                        baseY += (rawY - baseY) * 0.035f
                    }

                    val dx = ((rawX - baseX) * 2.5f).coerceIn(-1f, 1f)
                    val dy = ((rawY - baseY) * 2.5f).coerceIn(-1f, 1f)
                    suaveX += (dx - suaveX) * 0.28f
                    suaveY += (dy - suaveY) * 0.28f
                    objetivo = Offset(suaveX, suaveY)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, sensorActivo, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val animX by animateFloatAsState(
        targetValue = objetivo.x,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "inclinacionX"
    )
    val animY by animateFloatAsState(
        targetValue = objetivo.y,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "inclinacionY"
    )
    return remember { androidx.compose.runtime.derivedStateOf { Offset(animX, animY) } }
}

/** Aplica inclinación 3D en perspectiva a vitrinas y marcos de museo. */
fun Modifier.efectoVitrina3D(
    inclinacion: Offset,
    intensidadRotacion: Float = 7f
): Modifier = graphicsLayer {
    rotationY = inclinacion.x * intensidadRotacion
    rotationX = -inclinacion.y * (intensidadRotacion * 0.7f)
    cameraDistance = 14f * density
}

/** Dibuja un reflejo diagonal de cristal museográfico cuyo brillo se desplaza con la inclinación. */
@Composable
fun ReflejoCristalVitrina(
    inclinacion: Offset,
    modifier: Modifier = Modifier,
    acento: Color = Color(0xFFE8C97A)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shiftX = inclinacion.x * w * 0.36f
        val shiftY = inclinacion.y * h * 0.22f

        val start = Offset(-w * 0.20f + shiftX, h * 0.08f + shiftY)
        val end = Offset(w * 1.15f + shiftX, h * 0.88f + shiftY)

        drawRect(
            brush = Brush.linearGradient(
                0.0f to Color.Transparent,
                0.34f to Color.Transparent,
                0.44f to Color.White.copy(alpha = 0.075f),
                0.49f to acento.copy(alpha = 0.065f),
                0.55f to Color.Transparent,
                1.0f to Color.Transparent,
                start = start,
                end = end
            )
        )
    }
}
