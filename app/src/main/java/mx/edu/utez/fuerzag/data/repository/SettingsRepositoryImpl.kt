package mx.edu.utez.fuerzag.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.edu.utez.fuerzag.data.local.SettingsDataStore
import mx.edu.utez.fuerzag.data.remote.RetrofitClient
import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.domain.repository.SettingsRepository

/**
 * Implementación de preferencias con DataStore.
 *
 * @author Gerardo García Rodríguez
 */
class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore,
    private val urlPorDefecto: String
) : SettingsRepository {

    override val umbral: Flow<Float> =
        dataStore.leerFloat(CLAVE_UMBRAL, ConfigSensibilidad.POR_DEFECTO)
            .map { ConfigSensibilidad.ajustar(it) }

    override val serverUrl: Flow<String> =
        dataStore.leerString(CLAVE_URL, urlPorDefecto)

    override suspend fun guardarUmbral(valor: Float) =
        dataStore.guardarFloat(CLAVE_UMBRAL, ConfigSensibilidad.ajustar(valor))

    override suspend fun guardarServerUrl(url: String) =
        dataStore.guardarString(CLAVE_URL, url.trim())

    override fun validarUrl(url: String): String? = RetrofitClient.normalizarUrl(url)

    private companion object {
        const val CLAVE_UMBRAL = "umbral_ms2"
        const val CLAVE_URL = "server_url"
    }
}
