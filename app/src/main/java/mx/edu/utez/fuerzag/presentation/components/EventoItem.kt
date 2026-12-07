package mx.edu.utez.fuerzag.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.domain.model.Evento

/**
 * Fila del historial: fecha, hora, aceleración, fuerza G y estado de envío.
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun EventoItem(
    evento: Evento,
    onReintentar: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val color = evento.estadoEnvio.color()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = color.copy(alpha = 0.14f)) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = color)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${evento.fuerzaG.f(2)} G",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${evento.aceleracion.f(2)} m/s²",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${evento.fechaHora.fechaCorta()} · ${evento.fechaHora.hora()} · umbral ${evento.umbral.f(1)} m/s²",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EstadoEnvioChip(evento.estadoEnvio)
                    if (evento.intentos > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${evento.intentos} intento(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (evento.estadoEnvio != EstadoEnvio.ENVIADO && !evento.mensajeError.isNullOrBlank()) {
                    Text(
                        evento.mensajeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                        maxLines = 2
                    )
                }
            }
            if (evento.estadoEnvio == EstadoEnvio.PENDIENTE || evento.estadoEnvio == EstadoEnvio.ERROR) {
                FilledTonalIconButton(onClick = { onReintentar(evento.id) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reintentar envío")
                }
            }
        }
    }
}
