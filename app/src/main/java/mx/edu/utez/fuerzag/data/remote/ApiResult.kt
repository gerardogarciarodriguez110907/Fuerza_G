package mx.edu.utez.fuerzag.data.remote

/**
 * Resultado de una llamada HTTP, independiente de excepciones.
 *
 * @author Gerardo García Rodríguez
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val codigo: Int, val datos: T) : ApiResult<T>
    data class HttpError(val codigo: Int, val detalle: String) : ApiResult<Nothing>
    data class Timeout(val detalle: String) : ApiResult<Nothing>
    data class NoConnection(val detalle: String) : ApiResult<Nothing>
    data class Unexpected(val detalle: String, val causa: Throwable? = null) : ApiResult<Nothing>
}
