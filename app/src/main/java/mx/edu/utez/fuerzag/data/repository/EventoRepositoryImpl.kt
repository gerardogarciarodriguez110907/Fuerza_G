package mx.edu.utez.fuerzag.data.repository

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mx.edu.utez.fuerzag.data.local.EventoDao
import mx.edu.utez.fuerzag.data.local.EventoEntity
import mx.edu.utez.fuerzag.data.model.aDominio
import mx.edu.utez.fuerzag.data.model.aDto
import mx.edu.utez.fuerzag.data.remote.ApiErrorHandler
import mx.edu.utez.fuerzag.data.remote.ApiResult
import mx.edu.utez.fuerzag.data.remote.ApiService
import mx.edu.utez.fuerzag.data.remote.RetrofitClient
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.domain.model.Evento
import mx.edu.utez.fuerzag.domain.model.ResultadoEnvio
import mx.edu.utez.fuerzag.domain.model.ResumenReintento
import mx.edu.utez.fuerzag.domain.repository.EventoRepository
import mx.edu.utez.fuerzag.domain.repository.SettingsRepository

/**
 * Repositorio que centraliza Room (local) y Retrofit (remoto).
 *
 * Regla principal: el evento SIEMPRE se guarda primero en Room; después se
 * intenta el POST y se actualiza el estado según el resultado. Así nunca se
 * pierde un evento aunque no haya conexión.
 *
 * @author Gerardo García Rodríguez
 */
class EventoRepositoryImpl(
    private val dao: EventoDao,
    private val api: ApiService,
    private val settings: SettingsRepository
) : EventoRepository {

    /** Evita que dos reintentos masivos (manual + automático) se ejecuten a la vez. */
    private val mutexReintento = Mutex()

    override fun observarEventos(): Flow<List<Evento>> =
        dao.observarTodos().map { lista -> lista.map { it.aDominio() } }

    override fun observarPendientes(): Flow<Int> = dao.observarCantidadNoEnviados()

    override suspend fun registrarEvento(
        aceleracion: Double,
        fuerzaG: Double,
        umbral: Double,
        fechaHora: Long
    ): Long = dao.insertar(
        EventoEntity(
            fechaHora = fechaHora,
            aceleracion = aceleracion,
            fuerzaG = fuerzaG,
            umbral = umbral,
            estadoEnvio = EstadoEnvio.PENDIENTE.name
        )
    )

    override suspend fun enviarEvento(id: Long): ResultadoEnvio {
        val entidad = dao.obtenerPorId(id)
            ?: return ResultadoEnvio.Inesperado("El evento $id ya no existe en el historial")
        return enviar(entidad)
    }

    override suspend fun reenviarPendientes(): ResumenReintento = mutexReintento.withLock {
        val pendientes = dao.obtenerNoEnviados()
        var enviados = 0
        var ultimoError: ResultadoEnvio? = null

        for (evento in pendientes) {
            val resultado = enviar(evento)
            if (resultado is ResultadoEnvio.Exito) {
                enviados++
            } else {
                ultimoError = resultado
                // Si el servidor no está disponible no tiene caso seguir intentando el resto.
                if (resultado is ResultadoEnvio.SinConexion || resultado is ResultadoEnvio.TiempoAgotado) {
                    break
                }
            }
        }
        ResumenReintento(
            total = pendientes.size,
            enviados = enviados,
            fallidos = pendientes.size - enviados,
            ultimoError = ultimoError
        )
    }

    override suspend fun borrarHistorial() = dao.eliminarTodos()

    // ---------------------------------------------------------------------

    private suspend fun enviar(entidad: EventoEntity): ResultadoEnvio {
        dao.marcarEstado(entidad.id, EstadoEnvio.ENVIANDO.name)

        val url = RetrofitClient.normalizarUrl(settings.serverUrl.first())
        if (url == null) {
            val error = ResultadoEnvio.Inesperado("La URL del servidor no es válida. Revísala en Configuración.")
            dao.registrarIntento(entidad.id, EstadoEnvio.PENDIENTE.name, error.mensaje)
            return error
        }

        val resultado = when (val r = ApiErrorHandler.safeApiCall { api.enviarEvento(url, entidad.aDto()) }) {
            is ApiResult.Success -> ResultadoEnvio.Exito(r.codigo, "Evento enviado (HTTP ${r.codigo})")
            is ApiResult.HttpError -> mapearHttp(r)
            is ApiResult.Timeout -> ResultadoEnvio.TiempoAgotado(r.detalle)
            is ApiResult.NoConnection -> ResultadoEnvio.SinConexion(r.detalle)
            is ApiResult.Unexpected -> ResultadoEnvio.Inesperado(r.detalle)
        }

        val nuevoEstado = estadoPara(resultado)
        val mensajeError = if (resultado is ResultadoEnvio.Exito) null else resultado.mensaje
        dao.registrarIntento(entidad.id, nuevoEstado.name, mensajeError)
        Log.i(TAG, "Evento ${entidad.id} -> $nuevoEstado (${resultado.mensaje})")
        return resultado
    }

    private fun mapearHttp(error: ApiResult.HttpError): ResultadoEnvio = when (error.codigo) {
        400 -> ResultadoEnvio.PeticionInvalida(400, "HTTP 400: el servidor rechazó los datos. ${error.detalle}")
        404 -> ResultadoEnvio.NoEncontrado(404, "HTTP 404: no existe el endpoint. Verifica la URL.")
        in 500..599 -> ResultadoEnvio.ErrorServidor(error.codigo, "HTTP ${error.codigo}: error interno del servidor")
        else -> ResultadoEnvio.Inesperado("Respuesta inesperada HTTP ${error.codigo}: ${error.detalle}")
    }

    /**
     * Fallas temporales (sin red, timeout, 5xx) -> PENDIENTE (se reintentan solas al volver la red).
     * Fallas de datos o configuración (400, 404, inesperado) -> ERROR (reintento manual).
     */
    private fun estadoPara(resultado: ResultadoEnvio): EstadoEnvio = when (resultado) {
        is ResultadoEnvio.Exito -> EstadoEnvio.ENVIADO
        is ResultadoEnvio.SinConexion,
        is ResultadoEnvio.TiempoAgotado,
        is ResultadoEnvio.ErrorServidor -> EstadoEnvio.PENDIENTE
        is ResultadoEnvio.PeticionInvalida,
        is ResultadoEnvio.NoEncontrado,
        is ResultadoEnvio.Inesperado -> EstadoEnvio.ERROR
    }

    private companion object {
        const val TAG = "EventoRepository"
    }
}
