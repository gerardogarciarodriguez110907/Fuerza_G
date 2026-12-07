package mx.edu.utez.fuerzag.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.fuerzag.domain.model.Evento
import mx.edu.utez.fuerzag.presentation.components.EstadoServidorCard
import mx.edu.utez.fuerzag.presentation.components.EventoItem
import mx.edu.utez.fuerzag.presentation.components.MedidorCard
import mx.edu.utez.fuerzag.presentation.components.SelectorSensibilidad
import mx.edu.utez.fuerzag.presentation.components.TituloSeccion
import mx.edu.utez.fuerzag.presentation.viewmodel.MainViewModel
import mx.edu.utez.fuerzag.presentation.viewmodel.MonitorUiState

/**
 * Pantalla INICIO: medidor de fuerza G, selector de sensibilidad,
 * estado del servidor y los últimos eventos.
 *
 * El acelerómetro sólo está activo mientras esta pantalla está en primer
 * plano (LifecycleStartEffect: ON_START registra, ON_STOP/dispose libera).
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun InicioScreen(
    viewModel: MainViewModel,
    onVerHistorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleStartEffect(viewModel) {
        viewModel.iniciarMonitoreo()
        onStopOrDispose { viewModel.detenerMonitoreo() }
    }

    val monitor by viewModel.monitor.collectAsStateWithLifecycle()
    val envio by viewModel.envio.collectAsStateWithLifecycle()
    val enLinea by viewModel.enLinea.collectAsStateWithLifecycle()
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val eventos by viewModel.eventos.collectAsStateWithLifecycle()
    val recientes = eventos.take(3)

    val estadoServidor: @Composable () -> Unit = {
        EstadoServidorCard(
            envio = envio,
            enLinea = enLinea,
            pendientes = pendientes,
            serverUrl = serverUrl,
            onReintentar = { viewModel.reintentarPendientes() }
        )
    }
    val medidor: @Composable () -> Unit = { Medidor(monitor) }
    val sensibilidad: @Composable () -> Unit = {
        SelectorSensibilidad(
            umbral = monitor.umbral,
            onCambio = viewModel::onUmbralCambiado,
            onConfirmar = viewModel::onUmbralConfirmado,
            onRestablecer = viewModel::restablecerUmbral
        )
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            // Diseño adaptable: tablets / horizontal en dos columnas.
            Row(
                Modifier.fillMaxSize().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    estadoServidor()
                    medidor()
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    sensibilidad()
                    HistorialReciente(recientes, onVerHistorial, viewModel::reintentarEvento)
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { estadoServidor() }
                item { medidor() }
                item { sensibilidad() }
                item {
                    TituloSeccion("HISTORIAL") {
                        TextButton(onClick = onVerHistorial) { Text("Ver todo") }
                    }
                }
                if (recientes.isEmpty()) {
                    item { SinEventos() }
                } else {
                    items(recientes, key = { it.id }) { evento ->
                        EventoItem(evento, onReintentar = viewModel::reintentarEvento)
                    }
                }
                item {
                    Text(
                        "Desarrollado por Gerardo García Rodríguez",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Medidor(monitor: MonitorUiState) {
    if (monitor.sensorDisponible) {
        MedidorCard(monitor)
    } else {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.SensorsOff, contentDescription = null)
                Text("Este dispositivo no tiene acelerómetro", style = MaterialTheme.typography.titleMedium)
                Text(
                    "No es posible medir la fuerza G. En el emulador usa Extended controls › Virtual sensors.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HistorialReciente(
    recientes: List<Evento>,
    onVerHistorial: () -> Unit,
    onReintentar: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TituloSeccion("HISTORIAL") {
            TextButton(onClick = onVerHistorial) { Text("Ver todo") }
        }
        if (recientes.isEmpty()) SinEventos()
        recientes.forEach { EventoItem(it, onReintentar = onReintentar) }
    }
}

@Composable
private fun SinEventos() {
    Text(
        "Aún no hay eventos. Agita el teléfono por encima del umbral para registrar uno.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        textAlign = TextAlign.Center
    )
}
