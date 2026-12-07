package mx.edu.utez.fuerzag.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.edu.utez.fuerzag.presentation.theme.RojoAlerta
import mx.edu.utez.fuerzag.presentation.theme.VerdeNormal
import mx.edu.utez.fuerzag.presentation.viewmodel.MonitorUiState

/**
 * Tarjeta principal "FUERZA G": medidor, aceleración en m/s², fuerza G y estado.
 * Diferencia claramente ACELERACIÓN (m/s²) de FUERZA G (adimensional, en G).
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun MedidorCard(estado: MonitorUiState, modifier: Modifier = Modifier) {
    val colorEstado by animateColorAsState(
        if (estado.enAlerta) RojoAlerta else VerdeNormal,
        label = "colorEstado"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (estado.enAlerta) 2.dp else 1.dp, colorEstado.copy(alpha = if (estado.enAlerta) 1f else 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "FUERZA G",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                EstadoPill(enAlerta = estado.enAlerta, color = colorEstado)
            }

            GaugeFuerzaG(
                fuerzaG = estado.fuerzaG,
                umbralMs2 = estado.umbral,
                enAlerta = estado.enAlerta,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricaBox(
                    titulo = "Aceleración",
                    valor = estado.magnitud.f(2),
                    unidad = "m/s²",
                    descripcion = "√(x² + y² + z²)",
                    modifier = Modifier.weight(1f)
                )
                MetricaBox(
                    titulo = "Fuerza G",
                    valor = estado.fuerzaG.f(2),
                    unidad = "G",
                    descripcion = "a ÷ 9.80665",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 14.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                EjeValor("X", estado.x)
                EjeValor("Y", estado.y)
                EjeValor("Z", estado.z)
            }
            Spacer(Modifier.padding(top = 10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DatoSecundario("Sin gravedad (est.)", "${estado.aceleracionLineal.f(2)} m/s²")
                DatoSecundario("Pico sesión", "${estado.picoFuerzaG.f(2)} G")
                DatoSecundario("Eventos", estado.eventosSesion.toString())
            }
        }
    }
}

@Composable
private fun EstadoPill(enAlerta: Boolean, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.14f)) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (enAlerta) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (enAlerta) "Umbral superado" else "Normal",
                color = color,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MetricaBox(titulo: String, valor: String, unidad: String, descripcion: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Text(unidad, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EjeValor(eje: String, valor: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Eje $eje", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${valor.f(2)}", style = MaterialTheme.typography.titleMedium)
        Text("m/s²", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DatoSecundario(titulo: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
