package mx.edu.utez.fuerzag.data.remote

import mx.edu.utez.fuerzag.data.model.EventoRequestDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Definición de la API REST con Retrofit.
 *
 * Se usa @Url para que la dirección completa del endpoint
 * (p. ej. http://10.0.2.2:8080/api/) sea configurable desde la app.
 * La respuesta se recibe como ResponseBody para no depender del formato
 * exacto que devuelva el backend (JSON, texto o vacío).
 *
 * @author Gerardo García Rodríguez
 */
interface ApiService {

    @POST
    suspend fun enviarEvento(
        @Url url: String,
        @Body evento: EventoRequestDto
    ): Response<ResponseBody>
}
