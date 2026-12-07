package mx.edu.utez.fuerzag

import android.content.Context
import mx.edu.utez.fuerzag.data.local.AppDatabase
import mx.edu.utez.fuerzag.data.local.SettingsDataStore
import mx.edu.utez.fuerzag.data.remote.NetworkMonitor
import mx.edu.utez.fuerzag.data.remote.RetrofitClient
import mx.edu.utez.fuerzag.data.repository.EventoRepositoryImpl
import mx.edu.utez.fuerzag.data.repository.SettingsRepositoryImpl
import mx.edu.utez.fuerzag.domain.repository.EventoRepository
import mx.edu.utez.fuerzag.domain.repository.SettingsRepository
import mx.edu.utez.fuerzag.sensor.AccelerometerManager

/**
 * Contenedor de dependencias manual (inyección de dependencias sin librerías).
 * Crea una sola instancia de cada componente para toda la app.
 *
 * @author Gerardo García Rodríguez
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(SettingsDataStore(appContext), BuildConfig.DEFAULT_SERVER_URL)
    }

    val eventoRepository: EventoRepository by lazy {
        EventoRepositoryImpl(
            dao = AppDatabase.obtener(appContext).eventoDao(),
            api = RetrofitClient.apiService,
            settings = settingsRepository
        )
    }

    val accelerometerManager: AccelerometerManager by lazy { AccelerometerManager(appContext) }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }
}
