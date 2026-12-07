package mx.edu.utez.fuerzag.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Preferencias persistentes del usuario (umbral y URL del servidor).
 *
 * @author Gerardo García Rodríguez
 */
interface SettingsRepository {
    val umbral: Flow<Float>
    val serverUrl: Flow<String>

    suspend fun guardarUmbral(valor: Float)
    suspend fun guardarServerUrl(url: String)

    /** Devuelve la URL normalizada si es http/https válida, o null si no lo es. */
    fun validarUrl(url: String): String?
}
