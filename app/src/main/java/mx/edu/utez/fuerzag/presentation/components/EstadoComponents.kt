package mx.edu.utez.fuerzag.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.presentation.theme.AmbarPendiente
import mx.edu.utez.fuerzag.presentation.theme.AzulEnviando
import mx.edu.utez.fuerzag.presentation.theme.RojoAlerta
import mx.edu.utez.fuerzag.presentation.theme.VerdeNormal
import mx.edu.utez.fuerzag.presentation.viewmodel.EnvioUiState

/**
 * Componentes visuales reutilizables para mostrar estados de envío y de conexión.
 *
 * @author Gerardo García Rodríguez
 */

fun EstadoEnvio.color(): Color = when (this) {
    EstadoEnvio.ENVIADO -> VerdeNormal
    EstadoEnvio.PENDIENTE -> AmbarPendiente
    EstadoEnvio.ENVIANDO -> AzulEnviando
    EstadoEnvio.ERROR -> RojoAlerta
}

fun EstadoEnvio.icono(): ImageVector = when (this) {
    EstadoEnvio.ENVIADO -> Icons.Filled.CloudDone
    EstadoEnvio.PENDIENTE -> Icons.Filled.Schedule
    EstadoEnvio.ENVIANDO -> Icons.Filled.CloudUpload
    EstadoEnvio.ERROR -> Icons.Filled.ErrorOutline
}

/** Chip con el estado de envío de un evento del historial. */
@Composable
fun EstadoEnvioChip(estado: EstadoEnvio, modifier: Modifier = Modifier) {
    val color = estado.color()
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = color.copy(alpha = 0.14f)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(estado.icono(), contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(estado.etiqueta, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Tarjeta de estado del servidor: refleja EnvioUiState
 * (Loading, Success, Error, Disconnected, Pending) y la conectividad de red.
 */
@Composable
fun EstadoServidorCard(
    envio: EnvioUiState,
    enLinea: Boolean,
    pendientes: Int,
    serverUrl: String,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (color, icono, titulo, detalle) = when {
        !enLinea -> Cuarteto(RojoAlerta, Icons.Filled.CloudOff, "Sin conexión de red", "Los eventos se guardan localmente como pendientes.")
        envio is EnvioUiState.Loading -> Cuarteto(AzulEnviando, Icons.Filled.Sync, "Enviando al servidor…", serverUrl)
        envio is EnvioUiState.Success -> Cuarteto(VerdeNormal, Icons.Filled.CloudDone, "Servidor conectado", envio.mensaje)
        envio is EnvioUiState.Disconnected -> Cuarteto(RojoAlerta, Icons.Filled.CloudOff, "No fue posible conectar con el servidor", envio.mensaje)
        envio is EnvioUiState.Pending -> Cuarteto(AmbarPendiente, Icons.Filled.Schedule, "Envío pendiente", envio.mensaje)
        envio is EnvioUiState.Error -> Cuarteto(RojoAlerta, Icons.Filled.ErrorOutline, "Error del servidor", envio.mensaje)
        else -> Cuarteto(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.CloudQueue, "Servidor en espera", serverUrl)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.10f)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (envio is EnvioUiState.Loading && enLinea) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = color)
            } else {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                if (pendientes > 0) {
                    Text(
                        "$pendientes evento(s) sin enviar",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbarPendiente,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (pendientes > 0 && envio !is EnvioUiState.Loading) {
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            }
        }
    }
}

private data class Cuarteto(val color: Color, val icono: ImageVector, val titulo: String, val detalle: String)

/** Encabezado de sección con estilo uniforme. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier, accion: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        accion?.invoke()
    }
}
