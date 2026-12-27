# Monitor de Fuerza G

[![Pruebas](https://github.com/gerardogarciarodriguez110907/Fuerza_G/actions/workflows/pruebas.yml/badge.svg)](https://github.com/gerardogarciarodriguez110907/Fuerza_G/actions/workflows/pruebas.yml)

Aplicación Android que mide la fuerza G con el acelerómetro, detecta cuándo se supera un umbral y envía cada evento a un servidor. Si no hay conexión, guarda los eventos y los reenvía después.

**Tecnologías:** Kotlin · Jetpack Compose · Material 3 · MVVM · Room · DataStore · Retrofit · Corrutinas y Flow

## Capturas

| En reposo | Umbral superado | Historial | Configuración |
|:---:|:---:|:---:|:---:|
| <img src="docs/capturas/inicio_normal.png" alt="Medidor en 1.00 G con estado Normal" width="200"> | <img src="docs/capturas/inicio_alerta.png" alt="Medidor en 3.06 G con aviso de umbral superado" width="200"> | <img src="docs/capturas/historial.png" alt="Historial con dos eventos enviados" width="200"> | <img src="docs/capturas/configuracion.png" alt="Configuración del servidor y la sensibilidad" width="200"> |

## Funcionalidades

- Medición en tiempo real de los tres ejes, la magnitud y la fuerza G.
- Umbral configurable de 10 a 40 m/s², que se conserva al cerrar la app.
- Historial local con el estado de envío de cada evento.
- Reintento manual, o automático al volver la conexión con la app abierta.
- URL del servidor configurable desde la app, sin recompilar.

## Decisiones técnicas

- **Primero se guarda, luego se envía.** Cada evento se escribe en Room antes del POST, así no se pierde si falla la red.
- **Un golpe, un evento.** El detector combina histéresis y un tiempo mínimo entre eventos para que el ruido del sensor no genere duplicados.
- **Errores clasificados.** Las fallas temporales (sin red, tiempo agotado, 5xx) quedan como *Pendiente*; las de datos o configuración (400, 404) quedan como *Error*.
- **Sensor solo cuando hace falta.** El acelerómetro se libera al salir de la pantalla de monitoreo.

La fuerza G se calcula así: `√(x² + y² + z²) / 9.80665`. En reposo marca cerca de 1 G porque incluye la gravedad.

## Arquitectura

```
app/src/main/java/mx/edu/utez/fuerzag/
├── data/          # Room, DataStore, Retrofit y repositorios
├── domain/        # Modelos y contratos, sin dependencias de Android
├── presentation/  # Pantallas Compose, ViewModel y detector de umbral
├── navigation/    # Navegación entre pantallas
└── sensor/        # Lectura del acelerómetro
```

## Cómo ejecutarlo

Necesitas Android Studio y un emulador o teléfono con Android 13 (API 33) o superior.

1. Clona el repositorio y ábrelo en Android Studio:

   ```bash
   git clone https://github.com/gerardogarciarodriguez110907/Fuerza_G.git
   ```

2. Sincroniza Gradle y ejecuta la app.
3. Para simular movimiento en el emulador, usa *Extended controls → Virtual sensors* o:

   ```bash
   adb emu sensor set acceleration 18:6:9
   ```

### Conectar un servidor

El repositorio no incluye backend. Sin él, la app mide y guarda los eventos como pendientes. Para recibirlos, levanta un servidor que acepte este contrato y cambia la URL en **Configuración**:

| Dispositivo | URL |
|---|---|
| Emulador (valor por defecto) | `http://10.0.2.2:8080/api/` |
| Teléfono en la misma red | `http://IP-DE-TU-PC:8080/api/` |
| Teléfono por USB, con `adb reverse tcp:8080 tcp:8080` | `http://localhost:8080/api/` |

`POST {URL}` con `Content-Type: application/json`:

```json
{ "aceleracion": 18.5, "fuerzaG": 1.88, "umbral": 15.0, "fecha": "2026-12-07", "hora": "13:00:00" }
```

Cualquier respuesta 2xx marca el evento como **Enviado**.

> La app permite HTTP sin cifrar para poder usar un servidor local. En producción debe usarse HTTPS.

## Pruebas

```bash
./gradlew testDebugUnitTest
```

En Windows, usa `gradlew.bat`. Las pruebas cubren el cálculo de la fuerza G, el detector, el JSON que se envía y el manejo de respuestas y errores del servidor. GitHub Actions las ejecuta y compila la app en cada pull request y en cada cambio a `main`.

## Documentación

La [documentación completa](Documentacion_Fuerza_G_Gerardo_Garcia_Rodriguez.html) explica cada parte del proyecto. Descárgala y ábrela en el navegador.

## Autor

Gerardo García Rodríguez ([@gerardogarciarodriguez110907](https://github.com/gerardogarciarodriguez110907))
