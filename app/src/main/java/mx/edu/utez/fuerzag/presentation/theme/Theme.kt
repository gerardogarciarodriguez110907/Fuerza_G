package mx.edu.utez.fuerzag.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tema Material Design 3 de la app.
 *
 * @author Gerardo García Rodríguez
 */

// Colores de estado (se usan en medidor, chips e historial)
val VerdeNormal = Color(0xFF1E9E6A)
val RojoAlerta = Color(0xFFE5484D)
val AmbarPendiente = Color(0xFFE8A317)
val AzulEnviando = Color(0xFF3E7BFA)

private val Claro = lightColorScheme(
    primary = Color(0xFF3346C9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF001257),
    secondary = Color(0xFF00897B),
    secondaryContainer = Color(0xFFC8F0EA),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFF7A4FB5),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6E8F2),
    onSurfaceVariant = Color(0xFF454857),
    error = RojoAlerta,
    errorContainer = Color(0xFFFFDAD8)
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFB8C3FF),
    onPrimary = Color(0xFF002388),
    primaryContainer = Color(0xFF1A2DB0),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFF7DD8CB),
    secondaryContainer = Color(0xFF005048),
    onSecondaryContainer = Color(0xFFC8F0EA),
    tertiary = Color(0xFFD7BAFF),
    background = Color(0xFF111318),
    surface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFF2A2D36),
    onSurfaceVariant = Color(0xFFC5C6D4),
    error = Color(0xFFFF8A8D),
    errorContainer = Color(0xFF5C1517)
)

private val Tipografia = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 56.sp, letterSpacing = (-1).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.2.sp)
)

@Composable
fun FuerzaGTheme(
    oscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (oscuro) Oscuro else Claro,
        typography = Tipografia,
        content = content
    )
}
