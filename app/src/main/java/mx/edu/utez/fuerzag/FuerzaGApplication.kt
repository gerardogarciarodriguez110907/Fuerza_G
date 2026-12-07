package mx.edu.utez.fuerzag

import android.app.Application

/**
 * Clase Application: crea el contenedor de dependencias una sola vez.
 *
 * @author Gerardo García Rodríguez
 */
class FuerzaGApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
