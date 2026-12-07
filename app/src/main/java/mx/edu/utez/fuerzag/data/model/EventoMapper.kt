package mx.edu.utez.fuerzag.data.model

import mx.edu.utez.fuerzag.data.local.EventoEntity
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.domain.model.Evento
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Conversión entre Entity (Room), modelo de dominio y DTO (Retrofit).
 *
 * @author Gerardo García Rodríguez
 */
private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

fun EventoEntity.aDominio(): Evento = Evento(
    id = id,
    fechaHora = fechaHora,
    aceleracion = aceleracion,
    fuerzaG = fuerzaG,
    umbral = umbral,
    estadoEnvio = EstadoEnvio.desde(estadoEnvio),
    mensajeError = mensajeError,
    intentos = intentos
)

fun EventoEntity.aDto(zona: ZoneId = ZoneId.systemDefault()): EventoRequestDto {
    val momento = Instant.ofEpochMilli(fechaHora).atZone(zona)
    return EventoRequestDto(
        aceleracion = aceleracion.redondear(2),
        fuerzaG = fuerzaG.redondear(2),
        umbral = umbral.redondear(1),
        fecha = momento.format(FORMATO_FECHA),
        hora = momento.format(FORMATO_HORA)
    )
}

internal fun Double.redondear(decimales: Int): Double =
    toBigDecimal().setScale(decimales, RoundingMode.HALF_UP).toDouble()
