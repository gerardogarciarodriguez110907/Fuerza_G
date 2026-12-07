package mx.edu.utez.fuerzag.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.fuerzag.BuildConfig
import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.presentation.components.SelectorSensibilidad
import mx.edu.utez.fuerzag.presentation.components.f
import mx.edu.utez.fuerzag.presentation.viewmodel.MainViewModel

/**
 * Pantalla CONFIGURACIÓN: URL del servidor, sensibilidad, datos del sensor,
 * borrado del historial e información del autor.
 *
 * @author Gerardo García Rodríguez
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfiguracionScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val urlGuardada by viewModel.serverUrl.collectAsStateWithLifecycle()
    val monitor by viewModel.monitor.collectAsStateWithLifecycle()
    val eventos by viewModel.eventos.collectAsStateWithLifecycle()

    var urlEditada by rememberSaveable { mutableStateOf("") }
    var editadaPorUsuario by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    // Cargar la URL guardada en el campo mientras el usuario no la haya modificado.
    LaunchedEffect(urlGuardada) {
        if (!editadaPorUsuario) urlEditada = urlGuardada
    }
    val urlValida = viewModel.validarUrl(urlEditada)

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------------- Servidor ----------------
            Seccion("SERVIDOR") {
                Text(
                    "Endpoint al que se envía cada evento por HTTP POST (JSON).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = urlEditada,
                    onValueChange = { urlEditada = it; editadaPorUsuario = true },
                    label = { Text("URL del endpoint") },
                    leadingIcon = { Icon(Icons.Filled.Dns, contentDescription = null) },
                    singleLine = true,
                    isError = urlEditada.isNotBlank() && !urlValida,
                    supportingText = {
                        Text(if (urlValida || urlEditada.isBlank()) "Actual: $urlGuardada" else "URL inválida (usa http:// o https://)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { urlEditada = BuildConfig.DEFAULT_SERVER_URL; editadaPorUsuario = true },
                        label = { Text("Emulador (10.0.2.2)") }
                    )
                    AssistChip(
                        onClick = { urlEditada = "http://localhost:8080/api/"; editadaPorUsuario = true },
                        label = { Text("localhost (adb reverse)") }
                    )
                    AssistChip(
                        onClick = { urlEditada = "http://192.168.1.100:8080/api/"; editadaPorUsuario = true },
                        label = { Text("IP de la PC (físico)") }
                    )
                }
                Button(
                    onClick = {
                        if (viewModel.guardarServerUrl(urlEditada)) editadaPorUsuario = false
                    },
                    enabled = urlValida && urlEditada.trim() != urlGuardada,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar URL") }
                Text(
                    "• Emulador: 10.0.2.2 es el localhost de Windows.\n" +
                        "• Teléfono físico: usa la IP de la PC en la misma red Wi-Fi, " +
                        "o ejecuta «adb reverse tcp:8080 tcp:8080» y usa localhost.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ---------------- Sensibilidad ----------------
            SelectorSensibilidad(
                umbral = monitor.umbral,
                onCambio = viewModel::onUmbralCambiado,
                onConfirmar = viewModel::onUmbralConfirmado,
                onRestablecer = viewModel::restablecerUmbral
            )
            Text(
                "Rango permitido: ${ConfigSensibilidad.MINIMO.f(0)}–${ConfigSensibilidad.MAXIMO.f(0)} m/s² " +
                    "en pasos de ${ConfigSensibilidad.PASO.f(1)}. El mínimo está por encima de la gravedad " +
                    "(9.81 m/s²) para que el teléfono en reposo no genere eventos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // ---------------- Sensor ----------------
            Seccion("SENSOR") {
                val info = monitor.infoSensor
                if (info == null) {
                    Text("Acelerómetro no disponible en este dispositivo.")
                } else {
                    Dato("Tipo", "TYPE_ACCELEROMETER (incluye gravedad)")
                    Dato("Nombre", info.nombre)
                    Dato("Fabricante", info.fabricante)
                    Dato("Rango máximo", "${info.rangoMaximo.f(2)} m/s²")
                    Dato("Resolución", "${info.resolucion.f(4)} m/s²")
                    Dato("Estado", if (monitor.monitoreando) "Activo" else "En pausa (sólo activo en Inicio)")
                }
            }

            // ---------------- Datos ----------------
            Seccion("DATOS LOCALES") {
                Dato("Eventos guardados (Room)", eventos.size.toString())
                OutlinedButton(
                    onClick = { confirmarBorrado = true },
                    enabled = eventos.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Text("  Borrar historial")
                }
            }

            // ---------------- Acerca de ----------------
            Seccion("ACERCA DE") {
                Text("Monitor de Fuerza G", style = MaterialTheme.typography.titleMedium)
                Dato("Desarrollado por", BuildConfig.AUTHOR)
                Dato("Versión", BuildConfig.VERSION_NAME)
                Dato("Arquitectura", "MVVM · Room · Retrofit · Compose M3")
            }
        }
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar historial?") },
            text = { Text("Se eliminarán ${eventos.size} evento(s) guardados en el teléfono, incluidos los pendientes de envío. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmarBorrado = false; viewModel.borrarHistorial() }) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            contenido()
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                etiqueta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
    }
}
