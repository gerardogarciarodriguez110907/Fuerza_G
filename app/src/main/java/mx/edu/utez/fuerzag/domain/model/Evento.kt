package mx.edu.utez.fuerzag.domain.model

/**
 * Modelo de dominio de un evento de aceleración que superó el umbral.
 * Es independiente de Room y de Retrofit.
 *
 * @author Gerardo García Rodríguez
 */
data class Evento(
    val id: Long,
    /** Momento de la detección en milisegundos (epoch). */
    val fechaHora: Long,
    /** Magnitud de la aceleración detectada en m/s². */
    val aceleracion: Double,
    /** Fuerza G = aceleración / 9.80665. */
    val fuerzaG: Double,
    /** Umbral configurado en el momento de la detección (m/s²). */
    val umbral: Double,
    val estadoEnvio: EstadoEnvio,
    /** Último mensaje de error del envío (null si no hubo error). */
    val mensajeError: String?,
    /** Número de intentos de envío realizados. */
    val intentos: Int
)

/**
 * Estado de sincronización de un evento con el servidor.
 */
enum class EstadoEnvio(val etiqueta: String) {
    /** Guardado localmente; aún no se envía o falló por conexión/servidor. Se reintenta. */
    PENDIENTE("Pendiente"),
    /** Petición POST en curso. */
    ENVIANDO("Enviando"),
    /** El servidor respondió 2xx. */
    ENVIADO("Enviado"),
    /** El servidor rechazó la petición (400, 404, respuesta inesperada). Se puede reintentar manualmente. */
    ERROR("Error");

    companion object {
        fun desde(valor: String?): EstadoEnvio =
            entries.firstOrNull { it.name == valor } ?: PENDIENTE
    }
}
