package mx.edu.utez.fuerzag.domain.model

import kotlin.math.sqrt

/**
 * Lectura cruda del acelerómetro (m/s²) más los cálculos derivados.
 *
 * @author Gerardo García Rodríguez
 */
data class LecturaAceleracion(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestamp: Long
) {
    /** Magnitud del vector: √(x² + y² + z²) en m/s². Incluye la gravedad terrestre. */
    val magnitud: Double get() = calcularMagnitud(x, y, z)

    /** Fuerza G = magnitud / gravedad estándar. En reposo ≈ 1 G. */
    val fuerzaG: Double get() = calcularFuerzaG(magnitud)

    companion object {
        /** Gravedad estándar (m/s²) definida por la CGPM. */
        const val GRAVEDAD_ESTANDAR = 9.80665

        fun calcularMagnitud(x: Float, y: Float, z: Float): Double =
            sqrt((x * x + y * y + z * z).toDouble())

        fun calcularFuerzaG(magnitud: Double): Double = magnitud / GRAVEDAD_ESTANDAR
    }
}

/** Información descriptiva del sensor físico del dispositivo. */
data class InfoSensor(
    val nombre: String,
    val fabricante: String,
    val rangoMaximo: Float,
    val resolucion: Float
)
