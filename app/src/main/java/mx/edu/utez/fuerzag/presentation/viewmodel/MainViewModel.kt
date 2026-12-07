package mx.edu.utez.fuerzag.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.fuerzag.FuerzaGApplication
import mx.edu.utez.fuerzag.data.remote.NetworkMonitor
import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.domain.model.Evento
import mx.edu.utez.fuerzag.domain.model.LecturaAceleracion
import mx.edu.utez.fuerzag.domain.model.ResultadoEnvio
import mx.edu.utez.fuerzag.domain.repository.EventoRepository
import mx.edu.utez.fuerzag.domain.repository.SettingsRepository
import mx.edu.utez.fuerzag.sensor.AccelerometerManager
import kotlin.math.max
import kotlin.math.sqrt

/**
 * ViewModel principal (MVVM).
 *
 * Responsabilidades:
 *  - Recibir las lecturas del acelerómetro y calcular magnitud y fuerza G.
 *  - Gestionar el umbral de sensibilidad (y persistirlo).
 *  - Detectar eventos sin duplicados ([DetectorUmbral]).
 *  - Pedir al repositorio que guarde en Room y envíe por POST.
 *  - Exponer estados (StateFlow) y mensajes para la interfaz.
 *
 * La interfaz NUNCA toca Room ni Retrofit: todo pasa por aquí y por el Repository.
 *
 * @author Gerardo García Rodríguez
 */
class MainViewModel(
    private val eventoRepository: EventoRepository,
    private val settingsRepository: SettingsRepository,
    private val accelerometer: AccelerometerManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    // ----------------------------- Estados -----------------------------

    private val _monitor = MutableStateFlow(
        MonitorUiState(
            sensorDisponible = accelerometer.estaDisponible,
            infoSensor = accelerometer.info
        )
    )
    val monitor: StateFlow<MonitorUiState> = _monitor.asStateFlow()

    private val _envio = MutableStateFlow<EnvioUiState>(EnvioUiState.Idle)
    val envio: StateFlow<EnvioUiState> = _envio.asStateFlow()

    private val _enLinea = MutableStateFlow(true)
    val enLinea: StateFlow<Boolean> = _enLinea.asStateFlow()

    private val _reintentando = MutableStateFlow(false)
    val reintentando: StateFlow<Boolean> = _reintentando.asStateFlow()

    val eventos: StateFlow<List<Evento>> = eventoRepository.observarEventos()
        .catch { e ->
            Log.e(TAG, "Error leyendo el historial de Room", e)
            _envio.value = EnvioUiState.Error("No se pudo leer el historial local")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendientes: StateFlow<Int> = eventoRepository.observarPendientes()
        .catch { e ->
            Log.e(TAG, "Error contando pendientes", e)
            emit(0)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val serverUrl: StateFlow<String> = settingsRepository.serverUrl
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** Mensajes de una sola vez para el Snackbar. */
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    // ----------------------------- Internos -----------------------------

    private val detector = DetectorUmbral()
    private var sensorJob: Job? = null
    private var alertaJob: Job? = null
    private var guardarUmbralJob: Job? = null
    private var reintentoJob: Job? = null

    /** Estimación de la gravedad por eje (filtro paso-bajo) para la aceleración lineal. */
    private val gravedad = FloatArray(3)
    private var gravedadInicializada = false

    init {
        viewModelScope.launch {
            val guardado = settingsRepository.umbral.first()
            _monitor.update { it.copy(umbral = guardado) }
        }
        viewModelScope.launch {
            var anterior: Boolean? = null
            networkMonitor.estaEnLinea.collect { enLinea ->
                _enLinea.value = enLinea
                if (!enLinea) {
                    _envio.value = EnvioUiState.Disconnected("Sin conexión de red. Los eventos se guardarán como pendientes.")
                } else if (anterior != true) {
                    // Volvió la red: se limpia el aviso de desconexión.
                    if (_envio.value is EnvioUiState.Disconnected) _envio.value = EnvioUiState.Idle
                    // Si hay pendientes se reintenta automáticamente (también al iniciar la app).
                    val porEnviar = eventoRepository.observarPendientes().first()
                    if (porEnviar > 0) reintentarPendientes(automatico = true)
                }
                anterior = enLinea
            }
        }
    }

    // ------------------------- Ciclo de vida del sensor -------------------------

    /** Llamado cuando la pantalla de monitoreo entra en primer plano. */
    fun iniciarMonitoreo() {
        if (sensorJob?.isActive == true) return
        if (!accelerometer.estaDisponible) {
            _monitor.update { it.copy(sensorDisponible = false, monitoreando = false) }
            return
        }
        detector.reiniciar()
        gravedadInicializada = false
        sensorJob = viewModelScope.launch {
            _monitor.update { it.copy(monitoreando = true) }
            accelerometer.lecturas()
                .catch { e ->
                    Log.e(TAG, "Error en el acelerómetro", e)
                    _mensajes.send("No se pudo leer el acelerómetro: ${e.message}")
                    _monitor.update { it.copy(monitoreando = false) }
                }
                .collect { procesarLectura(it) }
        }
    }

    /** Llamado cuando la pantalla de monitoreo sale de primer plano: libera el sensor. */
    fun detenerMonitoreo() {
        sensorJob?.cancel()
        sensorJob = null
        _monitor.update { it.copy(monitoreando = false, superaUmbral = false) }
    }

    // ------------------------- Cálculos -------------------------

    private fun procesarLectura(lectura: LecturaAceleracion) {
        val magnitud = lectura.magnitud            // √(x² + y² + z²)
        val fuerzaG = lectura.fuerzaG              // magnitud / 9.80665
        val lineal = aceleracionSinGravedad(lectura)
        val umbral = _monitor.value.umbral.toDouble()
        val supera = magnitud > umbral

        _monitor.update {
            it.copy(
                x = lectura.x,
                y = lectura.y,
                z = lectura.z,
                magnitud = magnitud,
                fuerzaG = fuerzaG,
                aceleracionLineal = lineal,
                picoFuerzaG = max(it.picoFuerzaG, fuerzaG),
                superaUmbral = supera
            )
        }

        if (detector.evaluar(magnitud, umbral, lectura.timestamp)) {
            onEventoDetectado(magnitud, fuerzaG, umbral, lectura.timestamp)
        }
    }

    /**
     * El acelerómetro incluye la gravedad. Con un filtro paso-bajo se estima
     * el vector gravedad y se resta para obtener la aceleración "lineal".
     */
    private fun aceleracionSinGravedad(l: LecturaAceleracion): Double {
        val valores = floatArrayOf(l.x, l.y, l.z)
        if (!gravedadInicializada) {
            valores.copyInto(gravedad)
            gravedadInicializada = true
        }
        var suma = 0.0
        for (i in 0..2) {
            gravedad[i] = ALFA_FILTRO * gravedad[i] + (1 - ALFA_FILTRO) * valores[i]
            val lin = valores[i] - gravedad[i]
            suma += lin * lin
        }
        return sqrt(suma)
    }

    // ------------------------- Umbral -------------------------

    /** Se llama en cada movimiento del Slider: actualiza el umbral de inmediato. */
    fun onUmbralCambiado(valor: Float) {
        val ajustado = ConfigSensibilidad.ajustar(valor)
        _monitor.update { it.copy(umbral = ajustado) }
        // Persistencia con "debounce" para no escribir en disco en cada píxel del Slider.
        guardarUmbralJob?.cancel()
        guardarUmbralJob = viewModelScope.launch {
            delay(400)
            guardarUmbral(ajustado)
        }
    }

    /** Al soltar el Slider se guarda de inmediato. */
    fun onUmbralConfirmado() {
        guardarUmbralJob?.cancel()
        val valor = _monitor.value.umbral
        viewModelScope.launch { guardarUmbral(valor) }
    }

    fun restablecerUmbral() {
        onUmbralCambiado(ConfigSensibilidad.POR_DEFECTO)
        onUmbralConfirmado()
    }

    private suspend fun guardarUmbral(valor: Float) {
        ejecutarSeguro("guardar el umbral") { settingsRepository.guardarUmbral(valor) }
    }

    // ------------------------- Eventos y envío -------------------------

    private fun onEventoDetectado(magnitud: Double, fuerzaG: Double, umbral: Double, momento: Long) {
        mostrarAlerta()
        _monitor.update { it.copy(eventosSesion = it.eventosSesion + 1) }

        viewModelScope.launch {
            // 1) Guardar en Room ANTES de intentar el envío.
            val id = ejecutarSeguro("guardar el evento") {
                eventoRepository.registrarEvento(magnitud, fuerzaG, umbral, momento)
            } ?: return@launch

            // 2) Enviar por POST y 3) actualizar el estado según el resultado.
            _envio.value = EnvioUiState.Loading
            val resultado = ejecutarSeguro("enviar el evento") { eventoRepository.enviarEvento(id) }
                ?: return@launch
            _envio.value = aUiState(resultado)
            if (resultado !is ResultadoEnvio.Exito) {
                _mensajes.send("Evento guardado como pendiente. ${resultado.mensaje}")
            }
        }
    }

    private fun mostrarAlerta() {
        alertaJob?.cancel()
        alertaJob = viewModelScope.launch {
            _monitor.update { it.copy(alertaEvento = true) }
            delay(DURACION_ALERTA_MS)
            _monitor.update { it.copy(alertaEvento = false) }
        }
    }

    /** Reintenta todos los eventos no enviados (botón del historial o al volver la red). */
    fun reintentarPendientes(automatico: Boolean = false) {
        if (reintentoJob?.isActive == true) return
        reintentoJob = viewModelScope.launch {
            _reintentando.value = true
            _envio.value = EnvioUiState.Loading
            val resumen = ejecutarSeguro("reintentar los pendientes") { eventoRepository.reenviarPendientes() }
            _reintentando.value = false
            if (resumen == null) return@launch

            when {
                resumen.total == 0 -> {
                    _envio.value = EnvioUiState.Success("No hay eventos pendientes")
                    if (!automatico) _mensajes.send("No hay eventos pendientes de envío")
                }
                resumen.fallidos == 0 -> {
                    _envio.value = EnvioUiState.Success("Se enviaron ${resumen.enviados} evento(s) pendientes")
                    _mensajes.send("Se enviaron ${resumen.enviados} evento(s) pendientes")
                }
                else -> {
                    val error = resumen.ultimoError
                    _envio.value = if (error != null) aUiState(error) else
                        EnvioUiState.Pending(resumen.fallidos, "Quedan ${resumen.fallidos} pendientes")
                    _mensajes.send(
                        "Enviados ${resumen.enviados} de ${resumen.total}. ${error?.mensaje ?: ""}".trim()
                    )
                }
            }
        }
    }

    /** Reintenta un solo evento desde el historial. */
    fun reintentarEvento(id: Long) {
        viewModelScope.launch {
            _envio.value = EnvioUiState.Loading
            val resultado = ejecutarSeguro("reenviar el evento") { eventoRepository.enviarEvento(id) }
                ?: return@launch
            _envio.value = aUiState(resultado)
            _mensajes.send(resultado.mensaje)
        }
    }

    fun borrarHistorial() {
        viewModelScope.launch {
            ejecutarSeguro("borrar el historial") { eventoRepository.borrarHistorial() } ?: return@launch
            _envio.value = EnvioUiState.Idle
            _mensajes.send("Historial eliminado")
        }
    }

    // ------------------------- Configuración del servidor -------------------------

    /** @return true si la URL es válida y se guardó. */
    fun guardarServerUrl(url: String): Boolean {
        val normalizada = settingsRepository.validarUrl(url)
        if (normalizada == null) {
            viewModelScope.launch { _mensajes.send("URL inválida. Ejemplo: http://10.0.2.2:8080/api/") }
            return false
        }
        viewModelScope.launch {
            ejecutarSeguro("guardar la URL") { settingsRepository.guardarServerUrl(normalizada) }
                ?: return@launch
            _mensajes.send("URL del servidor guardada")
        }
        return true
    }

    fun validarUrl(url: String): Boolean = settingsRepository.validarUrl(url) != null

    // ------------------------- Utilidades -------------------------

    private fun aUiState(resultado: ResultadoEnvio): EnvioUiState = when (resultado) {
        is ResultadoEnvio.Exito -> EnvioUiState.Success(resultado.mensaje)
        is ResultadoEnvio.SinConexion -> EnvioUiState.Disconnected(resultado.mensaje)
        is ResultadoEnvio.TiempoAgotado,
        is ResultadoEnvio.ErrorServidor -> EnvioUiState.Pending(max(pendientes.value, 1), resultado.mensaje)
        is ResultadoEnvio.PeticionInvalida,
        is ResultadoEnvio.NoEncontrado,
        is ResultadoEnvio.Inesperado -> EnvioUiState.Error(resultado.mensaje)
    }

    /**
     * Manejo centralizado de excepciones locales (Room/DataStore) en el ViewModel.
     * Registra el error, informa al usuario y nunca deja que la app se cierre.
     */
    private suspend fun <T> ejecutarSeguro(accion: String, bloque: suspend () -> T): T? =
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al $accion", e)
            _envio.value = EnvioUiState.Error("Error al $accion: ${e.message ?: e.javaClass.simpleName}")
            _mensajes.send("Ocurrió un error al $accion")
            null
        }

    override fun onCleared() {
        detenerMonitoreo()
        super.onCleared()
    }

    companion object {
        private const val TAG = "MainViewModel"
        private const val ALFA_FILTRO = 0.8f
        private const val DURACION_ALERTA_MS = 2_000L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FuerzaGApplication
                val c = app.container
                MainViewModel(
                    eventoRepository = c.eventoRepository,
                    settingsRepository = c.settingsRepository,
                    accelerometer = c.accelerometerManager,
                    networkMonitor = c.networkMonitor
                )
            }
        }
    }
}
