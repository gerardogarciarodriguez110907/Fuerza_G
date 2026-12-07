package mx.edu.utez.fuerzag.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "eventos" de Room. Cada fila es una detección que superó el umbral.
 *
 * @author Gerardo García Rodríguez
 */
@Entity(
    tableName = "eventos",
    indices = [Index(value = ["estado_envio"])]
)
data class EventoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Fecha y hora de la detección en milisegundos epoch. */
    @ColumnInfo(name = "fecha_hora")
    val fechaHora: Long,

    /** Magnitud detectada en m/s². */
    @ColumnInfo(name = "aceleracion")
    val aceleracion: Double,

    @ColumnInfo(name = "fuerza_g")
    val fuerzaG: Double,

    /** Umbral configurado en ese momento (m/s²). */
    @ColumnInfo(name = "umbral")
    val umbral: Double,

    /** Nombre del enum EstadoEnvio: PENDIENTE, ENVIANDO, ENVIADO, ERROR. */
    @ColumnInfo(name = "estado_envio")
    val estadoEnvio: String,

    @ColumnInfo(name = "mensaje_error")
    val mensajeError: String? = null,

    @ColumnInfo(name = "intentos")
    val intentos: Int = 0
)
