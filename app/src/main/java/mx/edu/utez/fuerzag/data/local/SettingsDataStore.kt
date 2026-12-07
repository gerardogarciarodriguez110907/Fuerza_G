package mx.edu.utez.fuerzag.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ajustes_fuerza_g")

/**
 * Fuente de datos local para preferencias (DataStore). Conserva el último
 * umbral y la URL del servidor entre ejecuciones de la app.
 *
 * @author Gerardo García Rodríguez
 */
class SettingsDataStore(private val context: Context) {

    private val preferencias: Flow<Preferences> = context.dataStore.data
        .catch { e ->
            if (e is IOException) {
                // Archivo de preferencias dañado o ilegible: se usan valores por defecto.
                Log.e(TAG, "No se pudieron leer las preferencias, se usan valores por defecto", e)
                emit(emptyPreferences())
            } else {
                throw e
            }
        }

    fun leerFloat(clave: String, defecto: Float): Flow<Float> =
        preferencias.map { it[floatPreferencesKey(clave)] ?: defecto }

    fun leerString(clave: String, defecto: String): Flow<String> =
        preferencias.map { it[stringPreferencesKey(clave)] ?: defecto }

    suspend fun guardarFloat(clave: String, valor: Float) {
        context.dataStore.edit { it[floatPreferencesKey(clave)] = valor }
    }

    suspend fun guardarString(clave: String, valor: String) {
        context.dataStore.edit { it[stringPreferencesKey(clave)] = valor }
    }

    private companion object {
        const val TAG = "SettingsDataStore"
    }
}
