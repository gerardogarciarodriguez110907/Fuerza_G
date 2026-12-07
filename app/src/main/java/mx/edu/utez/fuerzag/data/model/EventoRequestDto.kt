package mx.edu.utez.fuerzag.data.model

import com.google.gson.annotations.SerializedName

/**
 * Cuerpo JSON que se envía por POST al endpoint del servidor.
 *
 * Ejemplo:
 * {
 *   "aceleracion": 18.5,
 *   "fuerzaG": 1.88,
 *   "umbral": 15.0,
 *   "fecha": "2026-12-07",
 *   "hora": "13:00:00"
 * }
 *
 * Los nombres coinciden exactamente con el contrato indicado para el backend.
 * Si el backend cambia sus campos, sólo hay que ajustar los @SerializedName.
 *
 * @author Gerardo García Rodríguez
 */
data class EventoRequestDto(
    @SerializedName("aceleracion") val aceleracion: Double,
    @SerializedName("fuerzaG") val fuerzaG: Double,
    @SerializedName("umbral") val umbral: Double,
    /** Formato ISO yyyy-MM-dd. */
    @SerializedName("fecha") val fecha: String,
    /** Formato 24 h HH:mm:ss. */
    @SerializedName("hora") val hora: String
)
