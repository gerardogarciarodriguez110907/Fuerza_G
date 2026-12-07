package mx.edu.utez.fuerzag

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import mx.edu.utez.fuerzag.navigation.AppNavigation
import mx.edu.utez.fuerzag.presentation.theme.FuerzaGTheme
import mx.edu.utez.fuerzag.presentation.viewmodel.MainViewModel

/**
 * Actividad única de la app (Single-Activity + Compose).
 *
 * Proyecto: Monitor de Fuerza G
 * @author Gerardo García Rodríguez
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FuerzaGTheme {
                AppNavigation(viewModel)
            }
        }
    }
}
