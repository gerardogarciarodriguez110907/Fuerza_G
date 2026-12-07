package mx.edu.utez.fuerzag.domain.model

/**
 * Rango configurable del selector de sensibilidad (m/s²).
 *
 * El mínimo es 10 m/s² porque el acelerómetro incluye la gravedad (~9.81 m/s²):
 * un umbral menor se superaría con el teléfono en reposo sobre la mesa.
 * El máximo de 40 m/s² (~4 G) cubre sacudidas fuertes y caídas.
 *
 * @author Gerardo García Rodríguez
 */
object ConfigSensibilidad {
    const val MINIMO = 10f
    const val MAXIMO = 40f
    const val PASO = 0.5f
    const val POR_DEFECTO = 15f

    /** Número de pasos intermedios para el Slider de Compose. */
    val pasosSlider: Int get() = ((MAXIMO - MINIMO) / PASO).toInt() - 1

    fun ajustar(valor: Float): Float {
        val acotado = valor.coerceIn(MINIMO, MAXIMO)
        return (Math.round(acotado / PASO) * PASO)
    }
}
