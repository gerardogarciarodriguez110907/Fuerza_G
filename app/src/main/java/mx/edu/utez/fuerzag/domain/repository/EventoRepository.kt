package mx.edu.utez.fuerzag.domain.repository

import kotlinx.coroutines.flow.Flow
import mx.edu.utez.fuerzag.domain.model.Evento
import mx.edu.utez.fuerzag.domain.model.ResultadoEnvio
import mx.edu.utez.fuerzag.domain.model.ResumenReintento

/**
 * Contrato del repositorio de eventos. El ViewModel sólo conoce esta interfaz;
 * nunca accede directamente a Room ni a Retrofit.
 *
 * @author Gerardo García Rodríguez
 */
interface EventoRepository {

    /** Historial completo, del más reciente al más antiguo. Se actualiza solo. */
    fun observarEventos(): Flow<List<Evento>>

    /** Cantidad de eventos que todavía no se han enviado al servidor. */
    fun observarPendientes(): Flow<Int>

    /** Guarda el evento en Room con estado PENDIENTE y devuelve su id. */
    suspend fun registrarEvento(
        aceleracion: Double,
        fuerzaG: Double,
        umbral: Double,
        fechaHora: Long
    ): Long

    /** Envía por POST el evento indicado y actualiza su estado en Room. */
    suspend fun enviarEvento(id: Long): ResultadoEnvio

    /** Reintenta todos los eventos no enviados (PENDIENTE, ERROR o ENVIANDO interrumpido). */
    suspend fun reenviarPendientes(): ResumenReintento

    /** Elimina todo el historial local. */
    suspend fun borrarHistorial()
}
