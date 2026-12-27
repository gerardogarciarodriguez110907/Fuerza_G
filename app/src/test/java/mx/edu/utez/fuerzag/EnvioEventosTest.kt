package mx.edu.utez.fuerzag

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import mx.edu.utez.fuerzag.data.local.EventoDao
import mx.edu.utez.fuerzag.data.local.EventoEntity
import mx.edu.utez.fuerzag.data.model.EventoRequestDto
import mx.edu.utez.fuerzag.data.model.aDto
import mx.edu.utez.fuerzag.data.remote.ApiService
import mx.edu.utez.fuerzag.data.remote.RetrofitClient
import mx.edu.utez.fuerzag.data.repository.EventoRepositoryImpl
import mx.edu.utez.fuerzag.domain.model.EstadoEnvio
import mx.edu.utez.fuerzag.domain.model.ResultadoEnvio
import mx.edu.utez.fuerzag.domain.repository.SettingsRepository
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.time.Instant
import java.time.ZoneId

/** Pruebas del envío de eventos: JSON, estados según la respuesta y reintentos. */
class EnvioEventosTest {

    private val dao = DaoEnMemoria()

    private fun repositorio(
        url: String = "http://10.0.2.2:8080/api/",
        responder: (EventoRequestDto) -> Response<ResponseBody>
    ) = EventoRepositoryImpl(dao, ApiFalsa(responder), AjustesFijos(url))

    private fun respuesta(codigo: Int): Response<ResponseBody> =
        if (codigo in 200..299) Response.success(codigo, "".toResponseBody())
        else Response.error(codigo, "detalle".toResponseBody())

    /** Registra un evento, lo envía y devuelve el resultado con la fila final. */
    private fun enviarUno(
        url: String = "http://10.0.2.2:8080/api/",
        responder: (EventoRequestDto) -> Response<ResponseBody>
    ): Pair<ResultadoEnvio, EventoEntity> = runBlocking {
        val repo = repositorio(url, responder)
        val id = repo.registrarEvento(18.5, 1.886, 15.0, 1_000)
        repo.enviarEvento(id) to dao.filas.getValue(id)
    }

    @Test
    fun el_evento_se_convierte_al_json_del_contrato() {
        val evento = EventoEntity(
            fechaHora = Instant.parse("2026-12-07T19:00:00Z").toEpochMilli(),
            aceleracion = 18.4999,
            fuerzaG = 1.8864,
            umbral = 15.0,
            estadoEnvio = EstadoEnvio.PENDIENTE.name
        )
        assertEquals(
            EventoRequestDto(18.5, 1.89, 15.0, "2026-12-07", "13:00:00"),
            evento.aDto(ZoneId.of("America/Mexico_City"))
        )
    }

    @Test
    fun respuesta_2xx_marca_el_evento_como_enviado() {
        for (codigo in listOf(200, 201)) {
            val (resultado, fila) = enviarUno { respuesta(codigo) }
            assertTrue(resultado is ResultadoEnvio.Exito)
            assertEquals(EstadoEnvio.ENVIADO.name, fila.estadoEnvio)
            assertNull(fila.mensajeError)
            assertEquals(1, fila.intentos)
        }
    }

    @Test
    fun errores_400_y_404_quedan_como_error() {
        val (r400, fila400) = enviarUno { respuesta(400) }
        assertTrue(r400 is ResultadoEnvio.PeticionInvalida)
        assertEquals(EstadoEnvio.ERROR.name, fila400.estadoEnvio)
        assertNotNull(fila400.mensajeError)

        val (r404, fila404) = enviarUno { respuesta(404) }
        assertTrue(r404 is ResultadoEnvio.NoEncontrado)
        assertEquals(EstadoEnvio.ERROR.name, fila404.estadoEnvio)
    }

    @Test
    fun fallas_temporales_quedan_pendientes() {
        val (servidor, fila500) = enviarUno { respuesta(500) }
        assertTrue(servidor is ResultadoEnvio.ErrorServidor)
        assertEquals(EstadoEnvio.PENDIENTE.name, fila500.estadoEnvio)

        val (tiempo, filaTiempo) = enviarUno { throw SocketTimeoutException() }
        assertTrue(tiempo is ResultadoEnvio.TiempoAgotado)
        assertEquals(EstadoEnvio.PENDIENTE.name, filaTiempo.estadoEnvio)

        val (sinRed, filaSinRed) = enviarUno { throw ConnectException() }
        assertTrue(sinRed is ResultadoEnvio.SinConexion)
        assertEquals(EstadoEnvio.PENDIENTE.name, filaSinRed.estadoEnvio)
    }

    @Test
    fun url_invalida_no_llama_al_servidor_y_conserva_el_evento() {
        var llamadas = 0
        val (resultado, fila) = enviarUno(url = "no es una url") { llamadas++; respuesta(200) }
        assertTrue(resultado is ResultadoEnvio.Inesperado)
        assertEquals(0, llamadas)
        assertEquals(EstadoEnvio.PENDIENTE.name, fila.estadoEnvio)
    }

    @Test
    fun reintento_envia_todos_los_pendientes_del_mas_antiguo_al_mas_reciente() = runBlocking {
        val recibidos = mutableListOf<Double>()
        val repo = repositorio { recibidos += it.aceleracion; respuesta(201) }
        repo.registrarEvento(30.0, 3.06, 15.0, 2_000)
        repo.registrarEvento(20.0, 2.04, 15.0, 1_000)

        val resumen = repo.reenviarPendientes()

        assertEquals(listOf(20.0, 30.0), recibidos)
        assertEquals(2, resumen.enviados)
        assertEquals(0, resumen.fallidos)
        assertEquals(0, repo.reenviarPendientes().total)
    }

    @Test
    fun reintento_se_detiene_si_no_hay_conexion() = runBlocking {
        var llamadas = 0
        val repo = repositorio { llamadas++; throw ConnectException() }
        repeat(3) { repo.registrarEvento(20.0, 2.04, 15.0, it.toLong()) }

        val resumen = repo.reenviarPendientes()

        assertEquals(1, llamadas)
        assertEquals(3, resumen.fallidos)
        assertTrue(resumen.ultimoError is ResultadoEnvio.SinConexion)
    }

    @Test
    fun solo_se_aceptan_urls_http_o_https() {
        assertEquals("http://10.0.2.2:8080/api/", RetrofitClient.normalizarUrl("  http://10.0.2.2:8080/api/ "))
        assertEquals("https://ejemplo.com/api", RetrofitClient.normalizarUrl("https://ejemplo.com/api"))
        assertNull(RetrofitClient.normalizarUrl("ftp://ejemplo.com"))
        assertNull(RetrofitClient.normalizarUrl("10.0.2.2:8080"))
        assertNull(RetrofitClient.normalizarUrl(""))
    }
}

private class ApiFalsa(
    private val responder: (EventoRequestDto) -> Response<ResponseBody>
) : ApiService {
    override suspend fun enviarEvento(url: String, evento: EventoRequestDto) = responder(evento)
}

private class AjustesFijos(url: String) : SettingsRepository {
    override val umbral: Flow<Float> = flowOf(15f)
    override val serverUrl: Flow<String> = flowOf(url)
    override suspend fun guardarUmbral(valor: Float) = Unit
    override suspend fun guardarServerUrl(url: String) = Unit
    override fun validarUrl(url: String): String? = RetrofitClient.normalizarUrl(url)
}

/** Sustituye a Room: mismas reglas que las consultas de [EventoDao]. */
private class DaoEnMemoria : EventoDao {
    val filas = linkedMapOf<Long, EventoEntity>()

    override fun observarTodos(): Flow<List<EventoEntity>> =
        flowOf(filas.values.sortedByDescending { it.fechaHora })

    override fun observarCantidadNoEnviados(): Flow<Int> = flowOf(noEnviados().size)

    override suspend fun insertar(evento: EventoEntity): Long {
        val id = filas.size + 1L
        filas[id] = evento.copy(id = id)
        return id
    }

    override suspend fun obtenerPorId(id: Long): EventoEntity? = filas[id]

    override suspend fun obtenerNoEnviados(): List<EventoEntity> = noEnviados()

    override suspend fun marcarEstado(id: Long, estado: String) {
        filas.computeIfPresent(id) { _, e -> e.copy(estadoEnvio = estado) }
    }

    override suspend fun registrarIntento(id: Long, estado: String, mensajeError: String?) {
        filas.computeIfPresent(id) { _, e ->
            e.copy(estadoEnvio = estado, mensajeError = mensajeError, intentos = e.intentos + 1)
        }
    }

    override suspend fun eliminarTodos() = filas.clear()

    private fun noEnviados() =
        filas.values.filter { it.estadoEnvio != EstadoEnvio.ENVIADO.name }.sortedBy { it.fechaHora }
}
