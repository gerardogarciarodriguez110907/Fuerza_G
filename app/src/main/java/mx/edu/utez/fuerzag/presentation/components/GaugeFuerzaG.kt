package mx.edu.utez.fuerzag.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.edu.utez.fuerzag.domain.model.LecturaAceleracion
import mx.edu.utez.fuerzag.presentation.theme.RojoAlerta
import mx.edu.utez.fuerzag.presentation.theme.VerdeNormal
import kotlin.math.cos
import kotlin.math.sin

/**
 * Medidor semicircular de fuerza G con marca del umbral.
 * Escala de 0 a [maxG] G. El arco cambia a rojo al superar el umbral.
 *
 * @author Gerardo García Rodríguez
 */
@Composable
fun GaugeFuerzaG(
    fuerzaG: Double,
    umbralMs2: Float,
    enAlerta: Boolean,
    modifier: Modifier = Modifier,
    maxG: Float = 4.5f
) {
    val progreso by animateFloatAsState(
        targetValue = (fuerzaG.toFloat() / maxG).coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "progresoG"
    )
    val colorArco by animateColorAsState(
        targetValue = if (enAlerta) RojoAlerta else VerdeNormal,
        label = "colorArco"
    )
    val pistaColor = MaterialTheme.colorScheme.surfaceVariant
    val marcaColor = MaterialTheme.colorScheme.onSurface
    val umbralG = (umbralMs2 / LecturaAceleracion.GRAVEDAD_ESTANDAR).toFloat()
    val fraccionUmbral = (umbralG / maxG).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .semantics { contentDescription = "Fuerza G actual ${fuerzaG.f(2)}" },
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.matchParentSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val grosor = size.minDimension * 0.11f
            val diametro = minOf(size.width, size.height * 2f) - grosor
            val topLeft = Offset((size.width - diametro) / 2f, grosor / 2f)
            val arcoSize = Size(diametro, diametro)

            drawArc(pistaColor, 180f, 180f, false, topLeft, arcoSize, style = Stroke(grosor, cap = StrokeCap.Round))
            drawArc(colorArco, 180f, 180f * progreso, false, topLeft, arcoSize, style = Stroke(grosor, cap = StrokeCap.Round))

            // Marca del umbral
            val centro = Offset(size.width / 2f, topLeft.y + diametro / 2f)
            val angulo = Math.toRadians((180.0 + 180.0 * fraccionUmbral))
            val rInt = diametro / 2f - grosor * 0.9f
            val rExt = diametro / 2f + grosor * 0.9f
            drawLine(
                color = marcaColor,
                start = Offset(centro.x + rInt * cos(angulo).toFloat(), centro.y + rInt * sin(angulo).toFloat()),
                end = Offset(centro.x + rExt * cos(angulo).toFloat(), centro.y + rExt * sin(angulo).toFloat()),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
            Text(
                text = fuerzaG.f(2),
                style = MaterialTheme.typography.displayLarge,
                color = colorArco
            )
            Text(
                text = "G",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
