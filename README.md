# ImaginaIA Segura (Android)

Aplicación Android nativa (**Kotlin + Jetpack Compose / Material 3**) para generar imágenes desde texto de forma **gratuita** y con **filtro de seguridad obligatorio siempre activo**.

## Descarga del APK

Ve a la sección **[Releases](../../releases/latest)** y descarga `ImaginaIASegura.apk` (Android 7.0 o superior, `minSdk 24` / `targetSdk 35`).

> Para instalarlo en tu teléfono Android, activa «Instalar aplicaciones desconocidas» cuando el sistema te lo solicite.

## Características

- **100% gratuita (sin pagar ni requerir tarjeta):**
  - **AI Horde (comunitario):** clave anónima `0000000000`, modelos SFW seleccionados (`ICBINP`, `Juggernaut XL`, `AlbedoBase XL`, `Stable Diffusion 1.5`), indicador de posición en cola, tiempo estimado y botón **Cancelar**.
  - **Pollinations (clásico):** generación más rápida cuando el servidor tiene disponibilidad.
  - En *Ajustes* puedes introducir opcionalmente claves gratuitas de AI Horde o Pollinations para mayor velocidad.
- **Moderación obligatoria (no desactivable):**
  - Filtro local en español e inglés (`SafetyFilter.kt`) con normalización de tildes, repeticiones y sustituciones tipo leetspeak.
  - Parámetros de seguridad forzados en servidor: `nsfw: false`, `censor_nsfw: true` y prompt negativo obligatorio en AI Horde; `safe=true` en Pollinations.
- **Interfaz Material 3 en español:**
  - Pestañas **Crear**, **Galería** (historial local + visor a pantalla completa) y **Ajustes**.
  - 6 estilos visuales, 4 formatos (`1:1`, `3:4`, `4:3`, `9:16`), guardado en la galería del dispositivo (`MediaStore`) y compartir.

## Compilación

```bash
gradle testDebugUnitTest assembleDebug
```

El APK compilado se genera en `app/build/outputs/apk/debug/app-debug.apk`.
