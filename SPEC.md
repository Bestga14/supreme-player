# SPEC.md — SUPREME Player (Samurai Edition)

## 1. Visión y Objetivo
Reproductor de música local/offline para Android inspirado en la velocidad, fluidez y minimalismo de Spotify, pero con una identidad visual **Cyberpunk 2077 / Samurai**. Diseñado para viajes y uso sin conexión a internet.

* **Entorno de pruebas principal:** Emulador de Android Studio (AVD).
* **Compatibilidad:**
  * `minSdk`: 26 (Android 8.0 Oreo — soporta celulares antiguos sin sacrificar APIs modernas).
  * `targetSdk` / `compileSdk`: 35 (Android 15 — optimizado para dispositivos modernos como Samsung S25 con pantallas AMOLED 120Hz).

## 2. Reglas para el Agente IA (Orquestación)
1. **No inventar dependencias:** Usa únicamente librerías oficiales de AndroidX, Kotlin Coroutines y Media3. Evita librerías de terceros innecesarias o abandonadas.
2. **Trabajo por fases:** Completa, compila y verifica una fase a la vez. **No avances a la siguiente fase** hasta que el usuario lo apruebe.
3. **Código limpio y modular:** Arquitectura MVVM estricta. Separar UI (`ui/`), lógica de audio (`service/`), datos (`data/`) y tema (`ui/theme/`).
4. **Compatibilidad de permisos:** Implementar correctamente el cambio de permisos de almacenamiento entre Android 12 o inferior (`READ_EXTERNAL_STORAGE`) y Android 13+ (`READ_MEDIA_AUDIO`).

## 3. Stack Tecnológico Cerrado
* **Lenguaje:** Kotlin
* **UI:** Jetpack Compose + Material 3 (sin XML para vistas).
* **Motor de Audio:** `androidx.media3:media3-exoplayer` + `androidx.media3:media3-session` + `androidx.media3:media3-ui`.
* **Carga de imágenes (carátulas):** Coil (`io.coil-kt:coil-compose`) o `BitmapFactory` nativo desde `MediaStore`.
* **Asincronía:** Kotlin Coroutines & StateFlow.
* **Persistencia ligera (favoritos/colas si aplica):** SharedPreferences o DataStore (`androidx.datastore:datastore-preferences`).

## 4. Sistema de Diseño (Tema "Samurai / Kiroshi")
* **Colores principales (`Theme.kt`):**
  * Fondo principal (AMOLED Dark): `#090A0E`
  * Superficie de tarjetas / Mini-reproductor: `#14161D`
  * Acento primario (Cyberpunk Yellow): `#FCEE0A`
  * Acento secundario (Samurai Red): `#FF003C`
  * Acento terciario / Datos (Neon Cyan): `#00F0FF`
  * Texto principal: `#F0F0F5`
  * Texto secundario: `#8A8D9F`
* **Geometría:** Usar `CutCornerShape` (esquinas cortadas en 45°, ej. `8.dp` o `12.dp`) en botones, carátulas y tarjetas para lograr el estilo angular industrial.
* **Tipografía:** Sans-serif bold/condensada para títulos; **Monoespaciada (`FontFamily.Monospace`)** para contadores de tiempo, duración, bitrate y etiquetas técnicas.

## 5. Arquitectura de Carpetas
```text
app/src/main/java/com/supreme/player/
├── data/
│   ├── model/Track.kt              # Modelo de canción (id, title, artist, album, duration, uri, artUri)
│   └── repository/MusicRepository.kt # Escáner de MediaStore (offline)
├── service/
│   └── MusicService.kt             # MediaSessionService + ExoPlayer en segundo plano
├── ui/
│   ├── theme/                      # Color.kt, Theme.kt, Type.kt
│   ├── components/                 # CyberButton, MiniPlayer, SeekBar personalizada
│   ├── screens/
│   │   ├── LibraryScreen.kt        # Lista de canciones locales y buscador rápido
│   │   └── NowPlayingScreen.kt     # Reproductor a pantalla completa
│   └── viewmodel/PlayerViewModel.kt # Estado unificado (MediaController <-> UI)
└── MainActivity.kt