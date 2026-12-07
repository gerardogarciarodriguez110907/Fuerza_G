package mx.edu.utez.fuerzag.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import mx.edu.utez.fuerzag.domain.model.InfoSensor
import mx.edu.utez.fuerzag.domain.model.LecturaAceleracion

/**
 * Envuelve SensorManager + TYPE_ACCELEROMETER como un Flow de lecturas.
 *
 * Ciclo de vida: el listener se REGISTRA cuando alguien empieza a recolectar
 * el Flow y se DESREGISTRA automáticamente (awaitClose) cuando la recolección
 * se cancela. El ViewModel sólo recolecta mientras la pantalla de monitoreo
 * está en primer plano, así el sensor no consume batería innecesariamente.
 *
 * TYPE_ACCELEROMETER entrega la aceleración en m/s² en los ejes X, Y, Z
 * INCLUYENDO la gravedad terrestre (en reposo la magnitud ≈ 9.81 m/s²).
 *
 * @author Gerardo García Rodríguez
 */
class AccelerometerManager(context: Context) {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val acelerometro: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val estaDisponible: Boolean get() = acelerometro != null

    val info: InfoSensor?
        get() = acelerometro?.let {
            InfoSensor(
                nombre = it.name,
                fabricante = it.vendor,
                rangoMaximo = it.maximumRange,
                resolucion = it.resolution
            )
        }

    /**
     * Flujo de lecturas. SENSOR_DELAY_GAME (~50 Hz) capta picos breves
     * (golpes, sacudidas) mejor que SENSOR_DELAY_UI y sigue siendo eficiente.
     */
    fun lecturas(frecuencia: Int = SensorManager.SENSOR_DELAY_GAME): Flow<LecturaAceleracion> {
        val sensor = acelerometro
        if (sensor == null) {
            Log.w(TAG, "El dispositivo no tiene acelerómetro")
            return emptyFlow()
        }
        return callbackFlow {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    trySend(
                        LecturaAceleracion(
                            x = event.values[0],
                            y = event.values[1],
                            z = event.values[2],
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    Log.d(TAG, "Precisión del acelerómetro: $accuracy")
                }
            }
            val registrado = sensorManager.registerListener(listener, sensor, frecuencia)
            Log.i(TAG, "Acelerómetro registrado: $registrado")
            if (!registrado) {
                close(IllegalStateException("No se pudo registrar el acelerómetro"))
            }
            awaitClose {
                sensorManager.unregisterListener(listener)
                Log.i(TAG, "Acelerómetro liberado")
            }
        }
    }

    private companion object {
        const val TAG = "AccelerometerManager"
    }
}
