<div align="center">

# SUPREME Player

**`SAMURAI EDITION // OFFLINE AUDIO ENGINE`**

Reproductor de música local y 100% offline para Android, inspirado en la velocidad y fluidez de Spotify y vestido con la estética angular **Cyberpunk 2077 / Samurai** de Night City.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-BOM_2024.12.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-1.5.1-FCEE0A?style=for-the-badge&logo=android&logoColor=090A0E)
![Android API](https://img.shields.io/badge/API-26%E2%80%9335-00F0FF?style=for-the-badge&logo=android&logoColor=090A0E)

<br />

![Screenshot](docs/screenshot.png)

</div>

---

## Características principales

- **Escaneo local offline (`MediaStore` + `MediaScannerConnection`):** indexa automáticamente archivos `.mp3`, `.flac`, `.m4a` y `.wav` en `Music/` (incluyendo subcarpetas) forzando el escaneo previo en `MediaStore` para detectar archivos recién agregados desde el emulador o PC.
- **Reproducción en segundo plano (`MediaSessionService`):** impulsada por `ExoPlayer`, mantiene el audio activo al salir de la app o apagar la pantalla, con manejo automático de *audio focus*, pausa al desconectar audífonos y `WAKE_LOCK` local.
- **Gapless playback:** cola continua de `MediaItem` para transiciones limpias y sin silencios entre pistas.
- **Controles de notificación y pantalla de bloqueo:** integración nativa con `DefaultMediaNotificationProvider` e ícono monocromático personalizado.
- **MiniPlayer flotante:** tarjeta angular con barra de progreso neón superior (fondo sutil para la parte no reproducida), ecualizador animado a 120Hz, botón independiente de Play/Pause y expansión animada a pantalla completa.
- **Pantalla `NowPlayingScreen`:** carátula angular hero en `CutCornerShape` con carga en alta resolución (`720px`), barra de progreso neón arrastrable con contadores monoespaciados tabulares y controles completos (**Shuffle**, **Anterior**, **Play/Pause**, **Siguiente** y **Repeat**: `OFF` → `ALL` → `ONE`). Cierre por botón, gesto Atrás o deslizando hacia abajo.
- **Búsqueda en tiempo real:** filtro instantáneo en `LibraryScreen` por título, artista o álbum sin recargar la lista.
- **Carátulas nativas en caché:** carga asíncrona con `loadThumbnail` (API 29+) y `BitmapFactory` con `inSampleSize` (API 26–28) respaldada por `LruCache` de 16 MB — cero librerías externas de imágenes.
- **Permisos adaptativos:** compatibilidad limpia entre `READ_MEDIA_AUDIO` (Android 13+ / API 33+) y `READ_EXTERNAL_STORAGE` (Android 12 o inferior / API 26–32).

---

## Sistema de diseño (`Samurai / Kiroshi`)

| Token | Rol | Hex | Uso |
| :--- | :--- | :---: | :--- |
| **Cyber Background** | Fondo principal (AMOLED Dark) | `#090A0E` | Lienzo raíz optimizado para pantallas OLED |
| **Cyber Surface** | Superficie | `#14161D` | Tarjetas, buscador y `MiniPlayer` flotante |
| **Cyber Yellow** | Acento primario | `#FCEE0A` | Botón Play/Pause, progreso activo, indicadores `LIVE` |
| **Samurai Red** | Acento secundario | `#FF003C` | Acentos estructurales, errores, alertas y estado `HOLD` |
| **Neon Cyan** | Acento terciario / Datos | `#00F0FF` | Contadores técnicos, `Shuffle` / `Repeat` activos, índices |

- **Geometría:** `CutCornerShape` a 45° (`4.dp`–`18.dp`) en botones, carátulas, tarjetas y controles.
- **Tipografía:** `FontFamily.SansSerif` bold para títulos y encabezados; `FontFamily.Monospace` con `fontFeatureSettings = "tnum"` (números tabulares) para relojes, duración, índices y telemetría.
- **Textos:** `#F0F0F5` (principal) y `#8A8D9F` (secundario).

---

## Arquitectura y stack tecnológico

Arquitectura **MVVM** modular, 100% Jetpack Compose (sin layouts XML):

```text
app/src/main/java/com/supreme/player/
├── data/
│   ├── model/
│   │   └── Track.kt                # Modelo @Immutable y formateador MM:SS / H:MM:SS
│   └── repository/
│       └── MusicRepository.kt      # MediaScannerConnection + MediaStore + LruCache de carátulas
├── service/
│   └── MusicService.kt             # MediaSessionService + ExoPlayer en segundo plano
├── ui/
│   ├── components/
│   │   ├── CyberControls.kt        # Botones, carátula, ecualizador e íconos Canvas
│   │   ├── CyberSeekBar.kt         # Barra de progreso neón interactiva + reloj tabular
│   │   └── MiniPlayer.kt           # Mini-reproductor flotante con barra superior
│   ├── screens/
│   │   ├── LibraryScreen.kt        # Biblioteca local, buscador, permisos y estado vacío
│   │   └── NowPlayingScreen.kt     # Reproductor a pantalla completa (Shuffle/Repeat/Seek)
│   ├── theme/
│   │   ├── Color.kt                # Paleta Samurai / Kiroshi
│   │   ├── Theme.kt                # ColorScheme Material 3 y SupremeShapes (CutCornerShape)
│   │   └── Type.kt                 # Tipografía Sans-Serif bold + Monospace tabular
│   └── viewmodel/
│       └── PlayerViewModel.kt      # Estado unificado (MediaController <-> UI)
└── MainActivity.kt                 # Host edge-to-edge y transiciones animadas
```

### Stack

| Capa | Tecnología |
| :--- | :--- |
| Lenguaje | Kotlin `2.0.21` |
| UI | Jetpack Compose (`BOM 2024.12.01`) + Material 3 |
| Motor de audio | AndroidX Media3 `1.5.1` (`media3-exoplayer`, `media3-session`, `media3-ui`) |
| Asincronía | Kotlin Coroutines `1.9.0` + `StateFlow` |
| Arquitectura | AndroidX Lifecycle / ViewModel Compose `2.8.7` |
| Build | Android Gradle Plugin `8.7.3` · Gradle `8.9` · `minSdk 26` · `targetSdk 35` |

> **Cero dependencias innecesarias:** todo el proyecto se apoya únicamente en librerías oficiales de AndroidX, Kotlin Coroutines y Media3. Los íconos industriales están dibujados directamente en Compose `Canvas`.

---

## Cómo clonar, compilar y probar

### 1. Clonar y abrir en Android Studio

```bash
git clone <URL_DEL_REPOSITORIO>
cd "SUPREME Player"
```

Abre la carpeta en **Android Studio** (JDK 17+ recomendado, SDK Platform 35) y espera a que finalice el *Gradle Sync*.

### 2. Compilar desde terminal (opcional)

```powershell
# Windows (PowerShell)
.\gradlew.bat assembleDebug
```

```bash
# macOS / Linux
./gradlew assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

### 3. Probar con archivos `.mp3` en el emulador

1. Ejecuta la app en un **AVD (Android 8.0–15)** y concede el permiso de acceso al audio local cuando se solicite.
2. Copia tus archivos `.mp3`, `.flac`, `.m4a` o `.wav` a `/sdcard/Music/`:
   - **Opción A (Android Studio):** abre **Device Explorer**, navega a `/sdcard/Music/` y sube tus pistas.
   - **Opción B (ADB):**
     ```bash
     adb push "cancion.mp3" /sdcard/Music/
     ```
3. En la app, pulsa el botón de **reescaneo** en la esquina superior derecha (ejecutará `MediaScannerConnection.scanFile` y refrescará `MediaStore` automáticamente).
4. Toca una pista para iniciar la reproducción, pulsa el `MiniPlayer` para abrir `NowPlayingScreen`, y presiona **Home** o bloquea el emulador para validar la reproducción en segundo plano y los controles de notificación.

---

<div align="center">

<sub>Diseñado para uso local y viajes sin conexión · **SUPREME Player (Samurai Edition)**</sub>

</div>
