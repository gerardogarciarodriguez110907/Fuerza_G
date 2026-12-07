package mx.edu.utez.fuerzag.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Operaciones de acceso a la tabla "eventos".
 *
 * @author Gerardo García Rodríguez
 */
@Dao
interface EventoDao {

    /** Historial en orden cronológico descendente (más reciente primero). */
    @Query("SELECT * FROM eventos ORDER BY fecha_hora DESC")
    fun observarTodos(): Flow<List<EventoEntity>>

    @Query("SELECT COUNT(*) FROM eventos WHERE estado_envio != 'ENVIADO'")
    fun observarCantidadNoEnviados(): Flow<Int>

    @Insert
    suspend fun insertar(evento: EventoEntity): Long

    @Query("SELECT * FROM eventos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): EventoEntity?

    /** Eventos por reenviar, del más antiguo al más reciente para respetar el orden. */
    @Query("SELECT * FROM eventos WHERE estado_envio != 'ENVIADO' ORDER BY fecha_hora ASC")
    suspend fun obtenerNoEnviados(): List<EventoEntity>

    @Query("UPDATE eventos SET estado_envio = :estado WHERE id = :id")
    suspend fun marcarEstado(id: Long, estado: String)

    /** Registra el resultado de un intento de envío e incrementa el contador de intentos. */
    @Query(
        "UPDATE eventos SET estado_envio = :estado, mensaje_error = :mensajeError, " +
            "intentos = intentos + 1 WHERE id = :id"
    )
    suspend fun registrarIntento(id: Long, estado: String, mensajeError: String?)

    @Query("DELETE FROM eventos")
    suspend fun eliminarTodos()
}
