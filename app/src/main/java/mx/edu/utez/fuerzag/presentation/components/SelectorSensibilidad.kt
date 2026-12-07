package mx.edu.utez.fuerzag.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.domain.model.LecturaAceleracion

/**
 * Selector de SENSIBILIDAD: Slider en m/s² con valor numérico y su equivalente en G.
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun SelectorSensibilidad(
    umbral: Float,
    onCambio: (Float) -> Unit,
    onConfirmar: () -> Unit,
    onRestablecer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "SENSIBILIDAD",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRestablecer) { Text("Restablecer") }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Sensibilidad: ", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${umbral.f(1)} m/s²",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "≈ ${(umbral / LecturaAceleracion.GRAVEDAD_ESTANDAR).f(2)} G · se genera un evento al superar este valor",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = umbral,
                onValueChange = onCambio,
                onValueChangeFinished = onConfirmar,
                valueRange = ConfigSensibilidad.MINIMO..ConfigSensibilidad.MAXIMO,
                // Track continuo; el ViewModel redondea a pasos de 0.5 m/s² (ConfigSensibilidad.ajustar).
                modifier = Modifier
                    .padding(top = 8.dp)
                    .semantics { contentDescription = "Umbral de sensibilidad en metros por segundo al cuadrado" }
            )
            Row {
                Text(
                    "${ConfigSensibilidad.MINIMO.f(0)} m/s² · más sensible",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "menos sensible · ${ConfigSensibilidad.MAXIMO.f(0)} m/s²",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
