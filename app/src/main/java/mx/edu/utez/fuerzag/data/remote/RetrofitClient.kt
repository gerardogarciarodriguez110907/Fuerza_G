package mx.edu.utez.fuerzag.data.remote

import mx.edu.utez.fuerzag.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea y reutiliza la instancia de Retrofit/OkHttp.
 *
 * Tiempos de espera cortos (5 s conexión / 10 s lectura) para que, si el
 * servidor no responde, el evento pase rápido a "Pendiente" sin bloquear nada.
 *
 * @author Gerardo García Rodríguez
 */
object RetrofitClient {

    private const val CONNECT_TIMEOUT_S = 5L
    private const val READ_TIMEOUT_S = 10L
    private const val WRITE_TIMEOUT_S = 10L

    /** Base técnica requerida por Retrofit; la URL real se pasa con @Url. */
    private const val BASE_PLACEHOLDER = "http://localhost/"

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false) // los reintentos los controla la app
            .addInterceptor(logging)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_PLACEHOLDER)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    /**
     * Valida que el texto sea una URL http/https bien formada.
     * Devuelve la URL normalizada o null si es inválida.
     */
    fun normalizarUrl(url: String): String? {
        val limpia = url.trim()
        val http = limpia.toHttpUrlOrNull() ?: return null
        if (http.scheme != "http" && http.scheme != "https") return null
        return http.toString()
    }
}
