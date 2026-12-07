# Monitor de Fuerza G

**Autor:** Gerardo García Rodríguez

Aplicación Android (Kotlin + Jetpack Compose + Material 3, arquitectura MVVM) que mide la aceleración con el acelerómetro, calcula la fuerza G, detecta cuándo se supera un umbral configurable en m/s², guarda cada evento en Room y lo envía por HTTP POST (Retrofit) a un servidor REST, con manejo de errores y reintentos.

## Ejecutar

1. Abrir la carpeta `Fuerza_G` en Android Studio y sincronizar Gradle.
2. Levantar el backend en la PC en `http://localhost:8080/api/`.
3. Ejecutar la app en el emulador. La URL por defecto es `http://10.0.2.2:8080/api/` (10.0.2.2 = localhost de Windows visto desde el emulador).
4. En un teléfono físico, cambiar la URL en **Configuración** por la IP de la PC (`http://192.168.x.x:8080/api/`) o usar `adb reverse tcp:8080 tcp:8080` y `http://localhost:8080/api/`.

En el emulador, el acelerómetro se simula en *Extended controls → Virtual sensors* o con:

```
adb emu sensor set acceleration 18:6:9
```

## Contrato del backend

`POST {URL}` con `Content-Type: application/json`:

```json
{ "aceleracion": 18.5, "fuerzaG": 1.88, "umbral": 15.0, "fecha": "2026-12-07", "hora": "13:00:00" }
```

Cualquier respuesta 2xx marca el evento como **Enviado**.

## Compilar y probar

```
gradlew assembleDebug testDebugUnitTest
```

La documentación completa está en `Documentacion_Fuerza_G_Gerardo_Garcia_Rodriguez.html`.
