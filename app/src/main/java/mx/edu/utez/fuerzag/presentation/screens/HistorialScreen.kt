package mx.edu.utez.fuerzag.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.presentation.components.EstadoServidorCard
import mx.edu.utez.fuerzag.presentation.components.EventoItem
import mx.edu.utez.fuerzag.presentation.components.aFecha
import mx.edu.utez.fuerzag.presentation.components.color
import mx.edu.utez.fuerzag.presentation.components.encabezado
import mx.edu.utez.fuerzag.presentation.viewmodel.EnvioUiState
import mx.edu.utez.fuerzag.presentation.viewmodel.MainViewModel

/**
 * Pantalla HISTORIAL: todos los eventos guardados en Room, agrupados por día
 * (del más reciente al más antiguo) con su estado de envío.
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun HistorialScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val eventos by viewModel.eventos.collectAsStateWithLifecycle()
    val envio by viewModel.envio.collectAsStateWithLifecycle()
    val enLinea by viewModel.enLinea.collectAsStateWithLifecycle()
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()
    val reintentando by viewModel.reintentando.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()

    val porDia = remember(eventos) { eventos.groupBy { it.fechaHora.aFecha() } }
    val enviados = eventos.count { it.estadoEnvio == EstadoEnvio.ENVIADO }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Resumen("Total", eventos.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    Resumen("Enviados", enviados.toString(), EstadoEnvio.ENVIADO.color(), Modifier.weight(1f))
                    Resumen("Pendientes", pendientes.toString(), EstadoEnvio.PENDIENTE.color(), Modifier.weight(1f))
                }
            }
            item {
                EstadoServidorCard(
                    envio = envio,
                    enLinea = enLinea,
                    pendientes = 0, // el botón grande de abajo se encarga del reintento
                    serverUrl = serverUrl,
                    onReintentar = {}
                )
            }
            if (pendientes > 0) {
                item {
                    Button(
                        onClick = { viewModel.reintentarPendientes() },
                        enabled = !reintentando && envio !is EnvioUiState.Loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (reintentando) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("Reintentar envío de $pendientes pendiente(s)")
                    }
                }
            }

            if (eventos.isEmpty()) {
                item { HistorialVacio() }
            }

            porDia.forEach { (dia, lista) ->
                item(key = "dia-$dia") {
                    Text(
                        dia.encabezado(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(lista, key = { it.id }) { evento ->
                    EventoItem(evento, onReintentar = viewModel::reintentarEvento)
                }
            }
        }
    }
}

@Composable
private fun Resumen(titulo: String, valor: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = color.copy(alpha = 0.10f)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistorialVacio() {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Text("Sin eventos registrados", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(
            "Cuando la aceleración supere el umbral, el evento aparecerá aquí aunque no haya conexión.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}
