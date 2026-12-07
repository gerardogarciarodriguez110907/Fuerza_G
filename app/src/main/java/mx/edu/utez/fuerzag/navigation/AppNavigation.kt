package mx.edu.utez.fuerzag.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import mx.edu.utez.fuerzag.presentation.screens.ConfiguracionScreen
import mx.edu.utez.fuerzag.presentation.screens.HistorialScreen
import mx.edu.utez.fuerzag.presentation.screens.InicioScreen
import mx.edu.utez.fuerzag.presentation.viewmodel.MainViewModel

/**
 * Navegación inferior con 3 destinos: Inicio, Historial y Configuración.
 * Las tres pantallas comparten el mismo MainViewModel.
 *
 * @author Gerardo García Rodríguez
 */
enum class Destino(
    val ruta: String,
    val titulo: String,
    val iconoActivo: ImageVector,
    val iconoInactivo: ImageVector
) {
    INICIO("inicio", "Inicio", Icons.Filled.Home, Icons.Outlined.Home),
    HISTORIAL("historial", "Historial", Icons.Filled.History, Icons.Outlined.History),
    CONFIGURACION("configuracion", "Configuración", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()

    // Mensajes de una sola vez del ViewModel -> Snackbar.
    LaunchedEffect(Unit) {
        viewModel.mensajes.collect { snackbarHostState.showSnackbar(it) }
    }

    val entrada by navController.currentBackStackEntryAsState()
    val destinoActual = entrada?.destination
    val tituloActual = Destino.entries.firstOrNull { d ->
        destinoActual?.hierarchy?.any { it.route == d.ruta } == true
    }?.titulo ?: "Fuerza G"

    fun navegar(destino: Destino) {
        navController.navigate(destino.ruta) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (tituloActual == "Inicio") "Monitor de Fuerza G" else tituloActual) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            NavigationBar {
                Destino.entries.forEach { destino ->
                    val seleccionado = destinoActual?.hierarchy?.any { it.route == destino.ruta } == true
                    NavigationBarItem(
                        selected = seleccionado,
                        onClick = { navegar(destino) },
                        icon = {
                            val icono = if (seleccionado) destino.iconoActivo else destino.iconoInactivo
                            if (destino == Destino.HISTORIAL && pendientes > 0) {
                                BadgedBox(badge = { Badge { Text(pendientes.toString()) } }) {
                                    Icon(icono, contentDescription = destino.titulo)
                                }
                            } else {
                                Icon(icono, contentDescription = destino.titulo)
                            }
                        },
                        label = { Text(destino.titulo) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destino.INICIO.ruta,
            modifier = Modifier.padding(padding)
        ) {
            composable(Destino.INICIO.ruta) {
                InicioScreen(viewModel, onVerHistorial = { navegar(Destino.HISTORIAL) })
            }
            composable(Destino.HISTORIAL.ruta) { HistorialScreen(viewModel) }
            composable(Destino.CONFIGURACION.ruta) { ConfiguracionScreen(viewModel) }
        }
    }
}
