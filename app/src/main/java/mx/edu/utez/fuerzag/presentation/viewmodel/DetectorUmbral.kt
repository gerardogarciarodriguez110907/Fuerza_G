package mx.edu.utez.fuerzag.presentation.viewmodel

/**
 * Lógica anti-duplicados para detectar eventos (máquina de 2 estados).
 *
 *  ARMADO ──(magnitud > umbral y pasó el cooldown)──► genera evento ──► DESARMADO
 *  DESARMADO ──(magnitud < umbral − histéresis)──► ARMADO
 *
 * - Mientras la aceleración siga por encima del umbral NO se generan más eventos,
 *   por lo tanto no se envían peticiones POST repetidas.
 * - La histéresis evita que el ruido del sensor alrededor del umbral
 *   genere muchos eventos seguidos.
 * - El cooldown es un tiempo mínimo entre dos eventos.
 *
 * Es una clase pura (sin Android) para poder probarla con pruebas unitarias.
 *
 * @author Gerardo García Rodríguez
 */
class DetectorUmbral(
    private val histeresis: Double = HISTERESIS_POR_DEFECTO,
    private val cooldownMs: Long = COOLDOWN_POR_DEFECTO_MS
) {
    var armado: Boolean = true
        private set

    private var ultimoEventoMs: Long = Long.MIN_VALUE / 2

    /** @return true si esta lectura constituye un NUEVO evento. */
    fun evaluar(magnitud: Double, umbral: Double, ahoraMs: Long): Boolean {
        if (armado) {
            if (magnitud > umbral && ahoraMs - ultimoEventoMs >= cooldownMs) {
                armado = false
                ultimoEventoMs = ahoraMs
                return true
            }
        } else if (magnitud < umbral - histeresis) {
            armado = true
        }
        return false
    }

    fun reiniciar() {
        armado = true
    }

    companion object {
        const val HISTERESIS_POR_DEFECTO = 1.0
        const val COOLDOWN_POR_DEFECTO_MS = 1_000L
    }
}
