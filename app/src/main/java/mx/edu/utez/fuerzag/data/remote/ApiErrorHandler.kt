package mx.edu.utez.fuerzag.data.remote

import android.util.Log
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Manejo CENTRALIZADO de errores de red.
 *
 * Toda llamada a Retrofit pasa por [safeApiCall], que convierte:
 *  - Respuestas 2xx  -> ApiResult.Success
 *  - 4xx / 5xx / otros -> ApiResult.HttpError (con el cuerpo de error como detalle)
 *  - SocketTimeoutException -> ApiResult.Timeout
 *  - ConnectException / UnknownHostException / IOException -> ApiResult.NoConnection
 *  - JSON mal formado u otra excepción -> ApiResult.Unexpected
 *
 * Ninguna excepción se ignora: todas se registran con Log y se transforman en un
 * resultado que el repositorio y el ViewModel pueden mostrar al usuario.
 *
 * @author Gerardo García Rodríguez
 */
object ApiErrorHandler {

    private const val TAG = "ApiErrorHandler"
    private const val MAX_DETALLE = 200

    suspend fun <T> safeApiCall(llamada: suspend () -> Response<T>): ApiResult<T?> {
        return try {
            val respuesta = llamada()
            if (respuesta.isSuccessful) {
                // body() puede ser null en 204 No Content: se acepta como éxito.
                ApiResult.Success(respuesta.code(), respuesta.body())
            } else {
                val detalle = leerCuerpoError(respuesta)
                Log.w(TAG, "HTTP ${respuesta.code()}: $detalle")
                ApiResult.HttpError(respuesta.code(), detalle)
            }
        } catch (e: CancellationException) {
            // Cancelación de corrutina: se propaga para no romper la concurrencia estructurada.
            throw e
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Tiempo de espera agotado", e)
            ApiResult.Timeout("El servidor tardó demasiado en responder")
        } catch (e: InterruptedIOException) {
            Log.w(TAG, "Tiempo de espera agotado (llamada interrumpida)", e)
            ApiResult.Timeout("El servidor tardó demasiado en responder")
        } catch (e: ConnectException) {
            Log.w(TAG, "Conexión rechazada", e)
            ApiResult.NoConnection("No fue posible conectar con el servidor (¿está encendido?)")
        } catch (e: UnknownHostException) {
            Log.w(TAG, "Host desconocido / sin Internet", e)
            ApiResult.NoConnection("Sin conexión a Internet o dirección del servidor desconocida")
        } catch (e: NoRouteToHostException) {
            Log.w(TAG, "Sin ruta al host", e)
            ApiResult.NoConnection("No hay ruta de red hacia el servidor")
        } catch (e: SSLException) {
            Log.e(TAG, "Error SSL", e)
            ApiResult.Unexpected("Error de seguridad SSL: ${e.message}", e)
        } catch (e: IOException) {
            Log.w(TAG, "Error de E/S de red", e)
            ApiResult.NoConnection("No fue posible conectar con el servidor")
        } catch (e: JsonParseException) {
            Log.e(TAG, "Respuesta con formato inesperado", e)
            ApiResult.Unexpected("El servidor envió una respuesta con formato inesperado", e)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "URL o petición inválida", e)
            ApiResult.Unexpected("URL del servidor inválida: ${e.message}", e)
        } catch (e: Exception) {
            Log.e(TAG, "Excepción no prevista durante la comunicación", e)
            ApiResult.Unexpected("Error inesperado: ${e.javaClass.simpleName}", e)
        }
    }

    private fun leerCuerpoError(respuesta: Response<*>): String {
        val texto = try {
            respuesta.errorBody()?.string()
        } catch (e: IOException) {
            Log.w(TAG, "No se pudo leer el cuerpo de error", e)
            null
        }
        val base = texto?.takeIf { it.isNotBlank() } ?: respuesta.message()
        return base.take(MAX_DETALLE)
    }
}
