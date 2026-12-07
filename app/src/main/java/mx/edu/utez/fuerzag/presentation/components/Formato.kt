package mx.edu.utez.fuerzag.presentation.components

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Utilidades de formato para la interfaz.
 *
 * @author Gerardo García Rodríguez
 */
private val LOCALE_MX = Locale.forLanguageTag("es-MX")
private val FMT_FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", LOCALE_MX)
private val FMT_FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_MX)
private val FMT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss", LOCALE_MX)

fun Double.f(decimales: Int): String = String.format(LOCALE_MX, "%.${decimales}f", this)
fun Float.f(decimales: Int): String = toDouble().f(decimales)

fun Long.aFecha(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
fun Long.fechaCorta(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(FMT_FECHA_CORTA)
fun Long.hora(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(FMT_HORA)

fun LocalDate.encabezado(): String {
    val hoy = LocalDate.now()
    return when (this) {
        hoy -> "Hoy"
        hoy.minusDays(1) -> "Ayer"
        else -> format(FMT_FECHA).replaceFirstChar { it.titlecase(LOCALE_MX) }
    }
}
