# ImaginaIA Segura (Android)

Aplicación Android nativa (**Kotlin + Jetpack Compose / Material 3**) para generar imágenes desde texto de forma **gratuita** y con **filtro de seguridad obligatorio siempre activo**.

## Descarga del APK

Descarga directa (**v1.1.0**): **[ImaginaIASegura.apk (17 MB)](https://github.com/joel2003a16d-hue/ImaginaIASegura/raw/main/releases/ImaginaIASegura.apk)**

- Compatibilidad: Android 7.0 o superior (`minSdk 24` / `targetSdk 35`)
- SHA-256: `079e601b91f01227be7853c756f44ebf599b3dd6c155cea5bcab96e8967edd33`

> Para instalarlo (o actualizar desde v1.0.0 sin perder tu historial), abre el archivo descargado y acepta la instalación.

## Novedades v1.1.0

- **Traducción automática `ES → EN`** (activable/desactivable) para mejorar el realismo en modelos SDXL/Flux, con **doble filtro de seguridad** (antes y después de traducir).
- **Cola y velocidad en vivo en AI Horde:** consulta el número de GPUs activas y el tiempo estimado (`eta`) de cada modelo SFW, con botón de refresco y selección automática del más rápido.
- **Auto-reintento inteligente en Pollinations** ante errores temporales `503`/`402` con cuenta regresiva y cronómetro en espera.
- **Controles creativos desplegables:** calidad/pasos (`Rápido 16`, `Equilibrado 24`, `Detalle 32`), semilla (`seed`) fija o aleatoria (con opción para reutilizarla desde el visor) y prompt negativo extra sumado siempre al filtro obligatorio.

## Características

- **100% gratuita (sin pagar ni requerir tarjeta):**
  - **AI Horde (comunitario):** clave anónima `0000000000`, modelos SFW seleccionados (`ICBINP`, `Juggernaut XL`, `AlbedoBase XL`, `AlbedoBase XL 3.1`, `Stable Diffusion 1.5`), indicador de posición en cola, tiempo estimado y botón **Cancelar**.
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
