package mx.edu.utez.fuerzag.presentation.viewmodel

import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.domain.model.InfoSensor

/**
 * Estado de la pantalla de monitoreo (medidor + sensibilidad).
 *
 * @author Gerardo García Rodríguez
 */
data class MonitorUiState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    /** √(x² + y² + z²) en m/s² (incluye gravedad). */
    val magnitud: Double = 0.0,
    /** magnitud / 9.80665. */
    val fuerzaG: Double = 0.0,
    /** Aceleración estimada SIN gravedad (filtro paso-bajo), en m/s². Solo informativa. */
    val aceleracionLineal: Double = 0.0,
    /** Pico máximo de fuerza G durante la sesión de monitoreo. */
    val picoFuerzaG: Double = 0.0,
    /** Umbral seleccionado en m/s². */
    val umbral: Float = ConfigSensibilidad.POR_DEFECTO,
    /** true mientras la lectura actual está por encima del umbral. */
    val superaUmbral: Boolean = false,
    /** true durante unos segundos después de detectar un evento (indicador visual). */
    val alertaEvento: Boolean = false,
    val eventosSesion: Int = 0,
    val sensorDisponible: Boolean = true,
    val monitoreando: Boolean = false,
    val infoSensor: InfoSensor? = null
) {
    /** "Umbral superado" se muestra si la lectura actual lo supera o si acaba de ocurrir un evento. */
    val enAlerta: Boolean get() = superaUmbral || alertaEvento
}

/**
 * Estado de la comunicación con el servidor (StateFlow).
 */
sealed interface EnvioUiState {
    /** Aún no se ha enviado nada. */
    data object Idle : EnvioUiState

    /** Petición POST en curso. */
    data object Loading : EnvioUiState

    /** El servidor respondió correctamente. */
    data class Success(val mensaje: String) : EnvioUiState

    /** El servidor respondió con error (400, 404, inesperado). */
    data class Error(val mensaje: String) : EnvioUiState

    /** No se pudo conectar con el servidor. */
    data class Disconnected(val mensaje: String) : EnvioUiState

    /** Hay eventos guardados localmente pendientes de envío (timeout, 5xx...). */
    data class Pending(val cantidad: Int, val mensaje: String) : EnvioUiState
}
