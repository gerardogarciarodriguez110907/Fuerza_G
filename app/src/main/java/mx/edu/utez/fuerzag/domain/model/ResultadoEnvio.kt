package mx.edu.utez.fuerzag.domain.model

/**
 * Resultado de intentar enviar un evento al servidor.
 * La capa de datos traduce excepciones y códigos HTTP a estos casos.
 *
 * @author Gerardo García Rodríguez
 */
sealed interface ResultadoEnvio {
    val mensaje: String

    /** HTTP 2xx. */
    data class Exito(val codigo: Int, override val mensaje: String) : ResultadoEnvio

    /** HTTP 400: el backend rechazó el JSON (campos o formato incorrectos). */
    data class PeticionInvalida(val codigo: Int, override val mensaje: String) : ResultadoEnvio

    /** HTTP 404: la URL del endpoint no existe. */
    data class NoEncontrado(val codigo: Int, override val mensaje: String) : ResultadoEnvio

    /** HTTP 5xx: error interno del servidor. */
    data class ErrorServidor(val codigo: Int, override val mensaje: String) : ResultadoEnvio

    /** Se agotó el tiempo de espera de la conexión o de la respuesta. */
    data class TiempoAgotado(override val mensaje: String) : ResultadoEnvio

    /** No hay red o el servidor no está escuchando (conexión rechazada, host desconocido). */
    data class SinConexion(override val mensaje: String) : ResultadoEnvio

    /** Cualquier otro código HTTP o excepción no prevista. */
    data class Inesperado(override val mensaje: String) : ResultadoEnvio
}

/** Resumen de un reintento masivo de eventos pendientes. */
data class ResumenReintento(
    val total: Int,
    val enviados: Int,
    val fallidos: Int,
    /** Último resultado de error (para mostrar la causa), o null si todo se envió. */
    val ultimoError: ResultadoEnvio?
)
