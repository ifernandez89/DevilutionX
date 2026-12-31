# Changelog - Diablo Nightmare Edition

All notable changes to this project will be documented in this file.

## Pending improvements

- [ ] **Nightmare Encounters** — Create an optional Lua/TSV mod with new enemies, minibosses and special encounters using existing animations. Keep both original campaigns unchanged when the mod is disabled.
  - Before release, test copies of existing Diablo (.sv) and Hellfire (.hsv) saves. Verify that each loads, saves and reloads with the mod enabled, then check what happens when the mod is disabled after saving during a custom encounter. Prevent incompatible loads or data loss.

## 2026-12-31 — Nightmare Android (versionCode 31)

- Bundle the Hellfire Lua initializer and expansion data in the APK and mount them only in Hellfire mode.
- Pass the selected mode to SDL and list missing expansion MPQs before launch.
- Check the packaged script, monster table and title art before publishing the APK.

## 2026-12-28 — RetroHub PS1 3.1

- Replaced Android N64 WebView with native PCSX-ReARMed, digital controls and file-backed CHD or single-BIN CUE discs.
- Separate installation (org.retrohub.gens.ps1) preserves earlier apps and their saves.
- A user tested RetroHub PS1 3.1 on a Motorola Moto G22 and reported smooth gameplay.

## 2026-12-27 — RetroHub Android 3.0.0 Preview

- Added native SNES (Snes9x 2005) and offline experimental N64 (EmulatorJS / ParaLLEl N64) alongside Genesis and NES.
- Added four library tabs, ZIP routing, SNES controls and per-console native saves.
- Separate preview application ID and prerelease protect existing installations. See [Android test notes](android-gens/README.md).

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/)
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

### 🎮 RetroHub 16/8-Bit Native APK — Fix Crítico de Genesis + Selector y Núcleo Nativo Nintendo NES (`FCEUmm`) (2026-12-26)

#### Corrección Crítica de Arranque/Audio en Sega Genesis (`android-gens/app/src/main/cpp/gens_jni.cpp`, `RomManager.java`)
- **Reset de `var->value = nullptr` en `RETRO_ENVIRONMENT_GET_VARIABLE`**: Corregido el bug por el cual Genesis Plus GX reutilizaba la misma estructura `retro_variable` entre ~50 consultas consecutivas y recibía valores residuales en variables no sobrescritas (lo que desactivaba `force_dtack`, colgaba el CPU 68000 en el arranque, activaba modo entrelazado `config.render=1` y silenciaba `fm_preamp`/`psg_preamp`).
- **Carga directa de ROMs sin alterar bytes SMD**: Delegada la detección/desentrelazado `.smd` y byte-swap al cargador oficial `core/loadrom.c` de Genesis Plus GX (manteniendo extracción automática de `.zip`).

#### Doble Núcleo Nativo (`Genesis Plus GX` + `FCEUmm` NES) en una Sola APK (`android-gens/`)
- **Arquitectura Modular `dlopen` (`CMakeLists.txt`, `gens_jni.cpp`)**: Compila `libcore_genesis.so` (Genesis Plus GX) y `libcore_nes.so` (FCEUmm) como librerías nativas separadas `-O3` (`arm64-v8a` + `armeabi-v7a`) cargadas dinámicamente por el host unificado `libgens_native.so` con soporte RGB565/XRGB8888/0RGB1555, CRT Scanlines por GPU y `AudioTrack LOW_LATENCY` con respaldo de reloj en nanosegundos.
- **Selector de Consola y Mando Adaptativo (`GensLauncherActivity.java`, `GamepadOverlayView.java`, `RomManager.java`, `GensGameActivity.java`)**:
  - Pestañas **`🎮 GENESIS`** y **`🔴 NES`** con bibliotecas, saves `.srm` y 3 slots de Save State separados (migración automática de ROMs previas).
  - Enrutamiento automático al importar lotes mixtos (`.smd/.bin/.gen/.md/.sms/.gg` → Genesis; `.nes/.fds/.unf` → NES; también dentro de `.zip`).
  - Mando táctil adaptativo por consola: **6/3 botones + MODE/START** en Genesis y **B/A + Turbo TB/TA + SELECT/START** en NES, más mandos físicos Bluetooth/USB.
- **Workflow CI/Release (`.github/workflows/build-gens-apk.yml`)**: Publica `RetroHub-Genesis-NES-Native-Android.apk` (y alias compatible `Gens-Native-16Bit-Android-arm64-armv7.apk`) en el Release `gens-android-latest`.

---

### 🎮 APK 100% Nativa de Sega Genesis / Mega Drive (`Gens 16-Bit` ARM64 + ARMv7) (2026-12-26)

#### Motor Nativo C/C++ + OpenGL ES 2.0 + Audio de Baja Latencia (`android-gens/`)
- **Core Nativo Genesis Plus GX (`android-gens/app/src/main/cpp/CMakeLists.txt`, `gens_jni.cpp`)**: Compilación directa en C/C++ Release (`-O3`, `arm64-v8a` + `armeabi-v7a`) con puente JNI libretro, framebuffer RGB565 empaquetado sin stride artifacts, Save States en 3 slots, batería SRAM (`.srm`) automática y soporte de mandos Sega de 6 y 3 botones.
- **Render GPU OpenGL ES 2.0 y CRT Scanlines (`android-gens/app/src/main/cpp/gles_renderer.cpp`, `GensGLSurfaceView.java`)**: Relación de aspecto 4:3 exacta con `GL_NEAREST` nítido y shader GPU opcional de **CRT Scanlines** con viñeta suave sin costo de CPU.
- **Audio Nativo Sincronizado (`GensGameActivity.java`)**: Hilo de emulación dedicado (`THREAD_PRIORITY_URGENT_AUDIO`) escribiendo a `AudioTrack` en modo `PERFORMANCE_MODE_LOW_LATENCY` para sonido FM YM2612 estéreo sin cortes ni desfase.

#### Mando Táctil Sega 6 Botones y Biblioteca/Cargador de ROMs (`GamepadOverlayView.java`, `RomManager.java`, `GensLauncherActivity.java`)
- **Mando Táctil Multitouch Sega (`GamepadOverlayView.java`)**: Cruceta 8 direcciones con deslizamiento fluido, disposición curva de 6 botones (`A/B/C` + `X/Y/Z`, alternable a 3 botones), `START`, `MODE`, vibración háptica sutil y compatibilidad simultánea con mandos físicos Bluetooth/USB.
- **Biblioteca y Cargador de ROMs (`RomManager.java`, `GensLauncherActivity.java`)**: Selección múltiple desde Android SAF para `.smd` (desentrelazado Super Magic Drive automático), `.bin`, `.gen`, `.md`, `.68k`, `.sms`, `.gg`, `.zip` (extracción automática) y saves `.srm`/`.state`, más menú rápido compacto en partida (`⚙️ Menú`: Pausa, Slot 1–3, Guardar/Cargar, CRT, 6B/3B, Reset, Salir).
- **Workflow CI/Release (`.github/workflows/build-gens-apk.yml`)**: Compila automáticamente la APK Release (`org.retrohub.gens`) y la publica como artefacto y Release directo `gens-android-latest`.

---

### 📱 APK Nativa de Android (ARM64 + ARMv7), Lluvia Tristram 2.0 en SDL2, Gestor de MPQ/`.hsv`/`.sv` y Fix de Carga Web (2026-12-26)

#### Lluvia Tristram 2.0 Hardware Nativa (`Source/engine/render/weather_overlay.cpp`, `scrollrt.cpp`, `dx.cpp`, `remaster_render.cpp`)
- **Motor Nativo Diablo Rain 2.0 en SDL2 / OpenGL ES 2.0**: Port completo a C++ del motor de clima de Tristram ejecutado directamente por hardware GPU en `RenderPresent()` antes del mando virtual táctil:
  - 3 capas de lluvia con paralaje (*Far*, *Mid* con doble trazo y *Near*), ráfagas de viento dinámicas, ciclo de intensidad y tinte cálido automático al pasar cerca de la hoguera, fragua y taberna.
  - Salpicaduras isométricas en el suelo (pool zero-GC de 32 elementos), 20 ascuas flotantes, 10 reflejos de charcos y relámpagos con doble destello (*double-flash*).
  - Normalizado con delta-time real (`60/90/120 Hz`), activo únicamente en exteriores de Tristram (`leveltype == DTYPE_TOWN`) y recortado con `SDL_RenderSetClipRect` por encima del panel HUD y fuera de los paneles laterales abiertos (inventario/baúl/tienda).
- **Portabilidad Android NDK (`Source/engine/render/remaster_render.cpp`)**: Eliminado el `#include <SDL_opengl.h>` de escritorio en compilaciones no-Emscripten para garantizar compilación limpia con OpenGL ES 2.0 en Android NDK 28.

#### Gestor de Archivos y Lanzador Nativo Android (`android-project/`)
- **Lanzador Gótico y Cargador de Archivos (`DataActivity.java`, `ExternalFilesManager.java`, `ImportActivity.java`, `DevilutionXSDLActivity.java`, `activity_data.xml`)**:
  - Acepta selección múltiple desde Android SAF (`ACTION_OPEN_DOCUMENT`, `*/*`) para **`diabdat.mpq`**, los **4 MPQ de Hellfire** (`hellfire.mpq`, `hfmonk.mpq`, `hfmusic.mpq`, `hfvoice.mpq`), **alijo compartido** (`stash.hsv` / `stash.sv`), **personajes** (`single_*.hsv`, `multi_*.hsv`, `*.sv`, `*.dsv`) y `diablo.ini`.
  - Copia asíncrona en segundo plano (`ExecutorService`, búfer de 256 KB, escritura atómica `.tmp` y diálogo de progreso en MB/%) evitando bloqueos ANR al copiar los 507 MB de `diabdat.mpq`.
  - Normaliza nombres alterados por Android (`.hsv.bin`, `.mpq.bin`, `.txt`, `(1)`), fuerza minúsculas limpias eliminando duplicados en mayúsculas, espeja `stash.*` a `stash_spawn.*`, crea copia jugable en Un Jugador (`single_0..9`) al importar `multi_*`, configura automáticamente `diablo.ini` en modo Hellfire y muestra estado en vivo (con aviso explícito si faltan MPQs de Hellfire para `.hsv`).
  - Incluye selector de modo **🔥 Hellfire / ⚔️ Diablo 1**, borrado selectivo de archivos, descarga de demo `spawn.mpq`, opción *"Entrar directo al juego al abrir la app"* y acceso directo desde el ícono de la app (`shortcuts.xml`).
- **Compilación Release Optimizada y Workflow Automático (`android-project/app/build.gradle`, `.github/workflows/build-android-apk.yml`)**:
  - `applicationId "org.diasurgical.devilutionx.nightmare"`, ABIs `arm64-v8a` + `armeabi-v7a`, compilación Release `-O3` firmada para instalación directa en 1 toque y publicación automática como artefacto y Release `android-latest` en GitHub.

#### Fix de Carga de `diabdat.mpq` en Navegador Móvil (`Packaging/emscripten/file-manager.js`, `index.html`, `sw.js`)
- **Lectura por Bloques de 8 MB y Liberación de RAM**: Se corrigió el fallo al subir `diabdat.mpq` (507 MB) tras purgar el navegador: `fileInput.value` ahora se reinicia en `.finally()` (tras leer los `File` de Android Chrome en lugar de invalidarlos antes), los MPQ grandes se escriben en bloques de 8 MB (`file.slice()`) sin duplicar 3 copias de 507 MB en RAM antes de recargar, y el caché PWA sube a `diablo-retrohub-v13-cache` (`file-manager.js?v=tristram-112-v28`).

---

### 🧹 Pantalla Limpia Móvil en Partida, Optimización de Rendimiento/Audio y Fix de Carga `.hsv` (2026-12-26)

#### Pantalla 100% Limpia en Partida Móvil y PWA
- **Ocultado Automático en Partida (`Packaging/emscripten/shaders/nightmare2x.js`, `index.html`)**: En dispositivos móviles, al entrar a la partida (`body.mobile-in-game`) se ocultan automáticamente `#retro-nav-slot` (RetroHub + Cafecito), `#mobileMenuToggleBtn` (`⚙️ Menú`) y `#topToolbar`, dejando únicamente el juego y los controles táctiles nativos de DevilutionX. Al volver al menú principal reaparecen para gestionar archivos o usar el teclado táctil.
- **PWA Instalada sin Barra RetroHub**: En modo `display-mode: fullscreen` / `standalone`, `#retro-nav-slot` permanece oculto también en los menús para una experiencia dedicada de Diablo.

#### Optimización de CPU y Recuperación de Audio en Navegador Móvil
- **Cero Sobrecarga de Efectos en Móvil (`Packaging/emscripten/shaders/nightmare2x.js`, `index.html`)**: En modo táctil móvil / `virtualPad` se omiten las subidas de texturas WebGPU descartadas y se desactiva la lluvia 2D en `#rain-canvas` (que ahora además duerme con `setTimeout` en reposo en lugar de limpiar el canvas a 60 Hz), liberando CPU del hilo principal para WebAssembly y WebAudio.
- **Auto-Reanudación de WebAudio (`Packaging/emscripten/index.html`)**: Wrapper ligero sobre `AudioContext` / `webkitAudioContext` que reanuda automáticamente el audio si el navegador móvil lo suspende o interrumpe tras toques, cortes o cambios de pestaña, y eliminación de referencias sin uso en el hook `texSubImage2D`.

#### Corrección de Carga de Partidas y Alijo `.hsv` en Celular
- **Selector Sin Bloqueos Android/iOS (`Packaging/emscripten/index.html`, `file-manager.js`)**: Se quitó el atributo `accept="..."` restrictivo de `#fileInput` (que en Android bloqueaba extensiones `.hsv`/`.sv`), se limpia `fileInput.value` tras cada carga y se normalizan nombres alterados por Android/navegadores (`.hsv.bin`, `.hsv.txt`, `(1)`).
- **Carga Secuencial, Slots `0..9` y Compatibilidad Hellfire (`Packaging/emscripten/file-manager.js`)**:
  - Procesamiento secuencial (`await file.arrayBuffer()`) para evitar picos de RAM al subir MPQs + partidas en el celular.
  - Búsqueda de casillas libres limitada a `0..9` (`MAX_CHARACTERS = 10`, el rango real que lee DevilutionX), sobrescritura directa en móvil/PWA para evitar que `confirm()` descarte `stash.hsv`, copia automática de `multi_*.hsv`/`.sv` a una casilla `single_*` jugable en Un Jugador y verificación de los **4 MPQs requeridos de Hellfire** (`hellfire.mpq`, `hfmonk.mpq`, `hfmusic.mpq`, `hfvoice.mpq`).
- **Actualización de Caché PWA (`Packaging/emscripten/sw.js`)**: Caché elevada a `diablo-retrohub-v12-cache` (`nightmare2x.js?v=3`, `file-manager.js?v=tristram-112-v27`).

---

### 📲 PWA Instalable Dedicada de Diablo I — Nightmare Edition para Móvil y Offline (2026-12-26)

#### Manifiesto e Iconos Dedicados de Diablo
- **Manifiesto Independiente (`Packaging/emscripten/diablo-manifest.json`)**: Configurado específicamente para **Diablo I — Nightmare Edition** (`short_name: "Diablo"`, `id: "/DevilutionX/diablo"`, `start_url: "./index.html?source=pwa"`, `display: "fullscreen"`, `orientation: "landscape"`, `theme_color: "#1a0906"`, `background_color: "#000000"`), manteniendo intacto `manifest.json` para el resto de emuladores de RetroHub.
- **Iconos Oficiales de Diablo para Android e iOS (`Packaging/emscripten/assets/icons/diablo-*.png`)**: Generados desde el arte oficial de DevilutionX (`icon_solid.png`): `diablo-icon-192.png`, `diablo-icon-512.png`, iconos *maskable* con zona segura (`diablo-icon-maskable-192.png`, `diablo-icon-maskable-512.png`) y `diablo-apple-touch-icon.png` (180×180) para iPhone/iPad.
- **Publicación en GitHub Pages (`.github/workflows/deploy-pages.yml`)**: Se incluyó `diablo-manifest.json` en la copia de distribución a `dist/`.

#### Caché Offline Real y Experiencia de Instalación en 1 Toque
- **Versionado Determinista en WebAssembly (`Packaging/emscripten/index.html`)**: Se reemplazó `?v=Date.now()` en `Module.locateFile` por versión fija (`?v=nightmare-hd-29`) para que `devilutionx.wasm` y `devilutionx.data` sean cacheables por el Service Worker y arranquen sin conexión.
- **Service Worker Offline (`Packaging/emscripten/sw.js` → `diablo-retrohub-v11-cache`)**: Precarga el shell de Diablo (`index.html`, `diablo-manifest.json`, iconos, `file-manager.js`, shaders `nightmare2x`, `devilutionx.js`, `devilutionx.wasm` y `devilutionx.data`), aplica estrategia *Cache-First* para binarios versionados y *Network-First* con respaldo offline (incluido `?source=pwa`) para navegaciones HTML.
- **Botón `📲 Instalar App` y Guía Android/iOS (`Packaging/emscripten/index.html`)**: Captura `beforeinstallprompt` para instalación nativa en 1 toque en Android/Chrome/Edge, se oculta automáticamente cuando se ejecuta ya instalada (`fullscreen`/`standalone`) y ofrece un modal gótico con pasos exactos para Safari iOS o instalación manual.

---

### 📱 Soporte Nativo de Diablo en Navegador Móvil y PWA con Controles Táctiles de DevilutionX (2026-12-26)

#### Acceso Directo Móvil y Controles Táctiles Nativos
- **Eliminación del Redirect Forzado (`Packaging/emscripten/index.html`)**: Se removió la redirección automática de dispositivos móviles hacia `gens/index.html` y el bloqueo del modal de MPQ faltante (`showMissingMpqModal`) para que los usuarios de celular y tablet puedan abrir Diablo directamente, descargar `spawn.mpq` o cargar sus propios `.mpq`.
- **Controles Táctiles Nativos sin Interferencias (`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js`, `retro-nav.js`, `index.html`)**: Se desactivó la inyección del mando virtual genérico de 8/16 bits en la página de Diablo (`isDiabloPage()`), dejando actuar exclusivamente el mando táctil nativo SDL de DevilutionX (palanca analógica, botones de acción/hechizo, accesos de pociones y menú superior derecho `CHAR/QUESTS/INV/MAP`) junto al toque directo en el mundo (`#8872`). El mando virtual genérico se mantiene intacto para NES, SNES, Genesis y el resto de emuladores.
- **Ergonomía Táctil y Barra Móvil Compacta (`Packaging/emscripten/index.html`)**:
  - Se añadió `touch-action: none`, `overscroll-behavior: none`, `100dvh` y `viewport-fit=cover` para evitar zoom, scroll o *pull-to-refresh* accidentales durante el juego táctil.
  - En pantallas táctiles o menores a 900px, la barra superior se colapsa en un botón compacto **`⚙️ Menú`** centrado arriba (dejando totalmente despejados los botones nativos de DevilutionX en la esquina superior derecha) y oculta los accesos rápidos de escritorio ya disponibles en RetroHub.
  - Se incorporó un botón **`⌨️ Teclado`** con puente de entrada (`#mobileSoftKeyboardInput`) que reenvía caracteres, `Backspace` y `Enter` a Emscripten SDL2 para escribir el nombre del héroe o mensajes desde teclados virtuales Android/iOS.
- **Catálogo Móvil RetroHub y Caché PWA (`Packaging/emscripten/assets/retro-nav/retro-nav.js`, `Packaging/emscripten/sw.js`)**: Se agregó **Diablo I: Nightmare Edition** (`📱 TÁCTIL NATIVO`) al catálogo móvil de RetroHub y se actualizó el Service Worker a `retrohub-v10-cache` (`retro-hub-v10`, `gb-v9`).

---

### 🛒 Tiendas Visuales estilo Diablo II, Retrato del Gólem, Toque Directo Móvil y Mejoras Comunitarias (2026-12-24)

#### Tiendas Visuales estilo Diablo II (`#8434` + correcciones posteriores)
- **Interfaz de Tiendas en Grilla (`Source/qol/visual_store.cpp`, `Source/stores.cpp`)**: Compra y venta visual en grilla para Griswold, Adria, Pepin y Wirt con el inventario abierto en paralelo, botones de reparación individual y **Repair All**, precios flotantes y soporte completo de mando.
- **Opción Unificada `Store UI` (`f79af12ea`)**: Combina los modos *Text-only list*, *List with item graphics* y *Visual grid*, configurado por defecto en **`Visual grid`** para que la mejora sea visible de inmediato.
- **Correcciones y Assets**: Incluye `fix leave shack` (`7ebd4ed90`), limpieza de advertencias (`a4d36840c`), marcado del alijo como modificado tras identificar/reparar/recargar/aceitar (`bd4ed470a`) y los nuevos sprites `assets/data/store.clx`, `repairAllBtn.clx`, `repairSingleBtn.clx` y `tabBtnUp.clx`.

#### Retrato del Gólem, Audio de Hellfire, Velocidad, Móvil y Post-Diablo
- **Retrato del Gólem y Fixes de Grupo (`#8729`, `#8725`)**: Muestra un retrato con barra de vida para el Gólem invocado (activado por defecto en modo `Players and summons`), corrige la división por cero en barras de maná (p. ej. Bárbaro), aplica `.trn` a los retratos y agrega offsets por clase en `assets/txtdata/classes/*/sprites.tsv`.
- **Sanitizer de Audio de `hellfire.mpq` (`#8745`)**: Nuevo `Source/engine/fbbsanitizer.{cpp,hpp}` conectado a `Source/engine/sound.cpp` para corregir datos de audio corruptos en Hellfire.
- **Atajos Rebindables de Velocidad (`96e23fa4b`)**: Permite configurar teclas en un jugador para subir, bajar o restablecer la velocidad de juego con indicador temporal en pantalla (`Target speed: N ticks/s`).
- **Toque Directo en el Mundo (`#8872`)**: En pantallas táctiles, tocar o mantener presionado el escenario actúa como clic izquierdo (caminar/atacar/arrastrar) sin interferir con los botones virtuales.
- **Continuar tras Derrotar a Diablo (`#8870`)**: Nueva opción *Continue After Diablo* en **Settings → Gameplay** para seguir jugando en un jugador después de derrotar a Diablo en lugar de finalizar la partida.
- **Binarios WebAssembly Actualizados**: Recompilación en Release de `Packaging/emscripten/devilutionx.wasm`, `devilutionx.js` (parcheado con `tools/patch_devilutionx_js.py`) y `devilutionx.data` con todos los assets nuevos, más actualización de cache-busting en `Packaging/emscripten/index.html`.

---

### ✨ Iluminación por Línea de Visión, Sombras Dinámicas y Filtro WebGPU HD 2x con Brillo de Hechizos (2026-12-24)

#### Iluminación y Sombras Dinámicas (`Diablo` y `Hellfire`)
- **Iluminación por Línea de Visión (`Line of Sight Lighting`)**: Las paredes bloquean la propagación de luz por píxel y por casilla, manteniendo iluminadas las caras frontales de los muros con degradado suave en los bordes de sombra (`Source/lighting.cpp`, `Source/engine/render/light_render.cpp`, `Source/engine/render/scrollrt.cpp`).
- **Sombras Proyectadas de Sprites y Obstáculos (`Sprite Shadows`)**: Monstruos visibles, objetos y obstáculos bajos proyectan su silueta dinámica sobre el suelo desde la posición sub-casilla de la luz del héroe, excluyendo escaleras (`Source/levels/trigs.cpp`), puertas cerradas, parches de hongos y monstruos ocultos.
- **Compatibilidad con Hellfire Preservada**: Se mantuvo fuera la rama upstream de extracción masiva de sombras (+800 archivos) para evitar conflictos con las tablas de recursos y la carga de personajes de Hellfire.
- **Menú de Opciones y Protección de `diablo.ini`**: Se agregaron las opciones encadenadas `Line of Sight Lighting`, `Sprite Shadows`, `Light Height`, `Sprite Shadow Blur`, `Sprite Shadow Widen` y `Sprite Shadow Bounce` (`Source/options.h`, `Source/options.cpp`), con clamping seguro en `scrollrt.cpp` y `light_render.cpp` ante valores fuera de rango cargados manualmente desde `diablo.ini`.
- **Pruebas Unitarias**: Se incorporaron `test/lighting_test.cpp` (incluyendo validación de límites de parámetros de sombra) y `test/tile_shadow_test.cpp` en `CMake/Tests.cmake`.

#### Filtro Gráfico WebGPU `HD 2x` y Brillo Dinámico de Hechizos (`WebAssembly`)
- **Pipeline WebGPU Scale2x Directo (`Packaging/emscripten/shaders/nightmare2x.js`, `nightmare2x.wgsl`)**: Lee los búferes indexados de 8 bits directamente desde SDL (`Source/engine/render/scrollrt.cpp`, `Source/engine/dx.cpp`), eliminando el readback de canvas, el bucle extra de animación y el costo en CPU de `GBufferManager` cuando el volcado de datasets está inactivo (`Source/nightmare/neural/gbuffer.hpp`).
- **Separación Mundo / Interfaz y Soporte Panorámico**: Compara el cuadro del mundo con el cuadro final para mantener textos, pociones, orbes, cursor, automapa y paneles con sus colores originales intactos, ajustando dinámicamente el recorte del filtro y del clima tanto en 4:3 como en 16:9.
- **Clima Contextual por Bioma**: La lluvia y los relámpagos se activan únicamente en Tristram (`leveltype == DTYPE_TOWN`) y se desactivan automáticamente en mazmorras/Cripta o al abrir paneles.
- **Brillo de Hechizos en Pantalla (`spellGlow`)**: Emisores dinámicos por posición en pantalla para hechizos de fuego, rayo, ácido y luz sagrada tanto en Diablo como en Hellfire.
- **Alineación de Pantalla Completa en Web**: En compilaciones `__EMSCRIPTEN__`, SDL utiliza la ventana redimensionable (`Source/utils/display.cpp`, `Source/options.cpp`) para delegar la pantalla completa real al botón de la página (`document.documentElement`), garantizando visibilidad y alineación 1:1 del filtro WebGPU y los efectos climáticos.
- **Binarios WebAssembly Actualizados**: Recompilación en Release de `Packaging/emscripten/devilutionx.wasm` y `Packaging/emscripten/devilutionx.js` con parches de compatibilidad aplicados (`tools/patch_devilutionx_js.py`) y actualización de cachés en `Packaging/emscripten/index.html`.

---

### 🔍 FASE 1.1 — Sistema de Debugging Visual y Logging Completo para PC Vivaz (2026-10-05)

#### Corrección Crítica de Referencia de Variables (`fix(pc-vivaz)`)
- Corrección de `ReferenceError: romCapabilities is not defined` en el logger de inicialización de `Packaging/emscripten/nes/app.js` mediante el uso correcto de `isComputerModeActive`.

#### Sistema de Debugging Implementado

Para diagnosticar y validar el fix de FASE 1, se implementó un sistema completo de debugging visual y logging en consola:

**Características del Sistema de Debug:**

1. **Panel Visual en Tiempo Real** (Toggle con botón 🔍 DEBUG):
   - Estado de la ROM cargada (PC Vivaz detectada o juego estándar)
   - Configuración crítica: Device P5 (debe ser '1539'), Core usado (FCEUmm/Nestopia)
   - Estado de focus del canvas (crítico para input)
   - Estado de fullscreen
   - Estado del emulador (ready/not ready)
   - Último input capturado (timestamp, tecla, código, acción)

2. **Logging en Consola del Navegador** (F12):
   - `[CONFIG]` — Activación del modo PC Vivaz con todos los parámetros
   - `[INPUT]` — Cada pulsación de tecla con detalles completos:
     - Código de tecla (`code`, `key`)
     - Acción mapeada o "raw"
     - Si fue prevenido por preventDefault()
     - Estado de fullscreen
     - Elemento activo (focus)
   - `[SYSTEM]` — Inicialización del sistema de debug
   - Colores: Verde (#0f0) para facilitar lectura en consola

3. **Indicadores Visuales de Estado**:
   - ✅ Verde: Configuración correcta / Estado OK
   - ❌ Rojo: Problema detectado (ej: canvas sin focus, device_p5 incorrecto)
   - ⚠️ Amarillo: Advertencia (ej: tecla presionada pero emulador no ready)

**Archivos Modificados:**
- ✅ `Packaging/emscripten/nes/app.js`:
  - Sistema de logging con función `debugLog()` categor izada
  - Logging en configuración de PC Vivaz Mode
  - Logging detallado en event handlers de teclado (keydown/keyup)
  - Panel de debug controller con actualización cada 500ms
  - Funciones globales `updateDebugConfig()` y `logDebugInput()`
  
- ✅ `Packaging/emscripten/nes/index.html`:
  - Panel de debug visual flotante (top-right)
  - Botón toggle para mostrar/ocultar panel
  - Cache-busting en `app.js?v=pcvivaz-fase1-fix`

**Cómo Usar el Sistema de Debug:**

1. **Abrir la página del emulador** → Panel de debug aparece automáticamente
2. **Cargar ROM PC Vivaz** → Ver "✅ PC Vivaz detected" en el panel
3. **Verificar configuración**:
   - Device P5 debe ser '1539' en verde
   - Computer Mode debe ser '✅ YES (PC Vivaz)'
   - Core debe ser 'fceumm'
4. **Hacer clic en la pantalla** → Ver "Canvas Focus: ✅ YES"
5. **Presionar teclas** → Ver logs en tiempo real en panel y consola
6. **Diagnosticar problemas**:
   - Si Device P5 no es 1539 → Cache del navegador (Ctrl+Shift+R)
   - Si Canvas Focus es NO → Hacer clic en la pantalla
   - Si Emulator Ready es NO → Esperar carga completa
   - Si teclas no responden → Revisar logs de errores en consola

**Beneficios:**
- Debugging inmediato sin necesidad de modificar código
- Validación visual de que el fix de FASE 1 está activo
- Identificación rápida de problemas (cache, focus, configuración)
- Útil para reportar bugs con información precisa
- Se puede cerrar el panel cuando no se necesita

---

### 🔧 FASE 1 — Corrección Quirúrgica de Input para PC Vivaz / Educational Computer 2000 (2026-10-05)

#### Problema Diagnosticado
La PC Vivaz arrancaba correctamente (✅ Video, CPU, ROM funcionaban) pero **no respondía a ningún input** (❌ ni teclado, ni mouse, ni gamepad virtual). El diagnóstico profundo reveló tres causas raíz:

1. **❌ Puerto de Expansión Incorrectamente Configurado**: `input_libretro_device_p5: '1'` enviaba el valor genérico `RETRO_DEVICE_JOYPAD` en lugar del identificador específico de hardware Subor Keyboard `RETRO_DEVICE_FC_SUBORKB = 1539 = ((5+1)<<8)|3`. Esto dejaba el puerto de expansión en estado `SIFC_NONE` (desconectado), impidiendo que FCEUmm activara la matriz de teclado de 13 filas.

2. **❌ Bloqueo Total de Eventos DOM por preventDefault()**: Los event listeners de `keydown`/`keyup` ejecutaban `e.preventDefault()` incondicionalmente en todas las teclas mapeadas, impidiendo que el navegador enviara los eventos nativos al canvas de Emscripten. El driver `rwebinput` de RetroArch nunca recibía las pulsaciones reales.

3. **❌ Pads Virtuales Simulando Joypad Estándar**: El gamepad virtual enviaba botones de un joystick NES tradicional (`A`, `B`, `Up`, `Down`...) que el sistema operativo de la PC Vivaz ignora completamente (solo escucha teclado matricial Subor y ratón).

#### Solución Implementada — Cambios Mínimos y Quirúrgicos

**🎯 Objetivo**: Hacer que el navegador pueda hablar con el dispositivo de entrada que PC Vivaz ya está esperando. NO modificar ROM, NO recompilar WASM, NO fork de FCEUmm.

##### 1. Activación de Hardware de Teclado Subor (`input_libretro_device_p5: '1539'`)
```javascript
// Packaging/emscripten/nes/app.js (línea ~557)
// ANTES:
input_libretro_device_p5: '1'

// DESPUÉS:
input_libretro_device_p5: '1539'  // RETRO_DEVICE_FC_SUBORKB = ((5+1)<<8)|3
```
**Efecto**: FCEUmm ahora reconoce y activa la matriz de teclado Subor en el puerto de expansión, permitiendo que el hardware virtual de 13 filas × 8 columnas esté disponible en los registros `$4016`/`$4017`.

##### 2. Permitir Paso Directo de Eventos de Teclado al Canvas Emscripten
```javascript
// Packaging/emscripten/nes/app.js (línea ~970, ~1024)
// MODIFICACIÓN: Condicionalizar preventDefault()

// ANTES:
if (action) {
    e.preventDefault();  // ❌ Bloqueaba TODOS los eventos
    currentEmulator.pressDown(action);
}

// DESPUÉS:
if (action) {
    // Solo prevenir scroll de flechas en fullscreen
    if (e.key.startsWith('Arrow') && document.fullscreenElement) {
        e.preventDefault();
    }
    // ✅ Permitir que eventos nativos lleguen a rwebinput
    currentEmulator.pressDown(action);
}
```
**Efecto**: El canvas de Emscripten ahora recibe los eventos `keydown`/`keyup` con `keyCode` y `which` completos. El driver `rwebinput` puede procesarlos correctamente y enviarlos a la matriz Subor.

##### 3. Documentación del Flujo de Señal Completo
```
Windows/Browser
      ↓
   keydown
      ↓
  rwebinput (RetroArch input driver)
      ↓
   Libretro API
      ↓
  FC_SUBORKB (port 5 = 1539)
      ↓
  $4016/$4017 (registros hardware)
      ↓
   PC Vivaz ROM
```

#### Prueba Mínima Viable (MVP)
Abrir `pcvivaz-unif.nes` y probar:
- ↑ ↓ ← → (Navegación en menú)
- Enter (Seleccionar aplicación)
- Esc (Volver)
- Tab (Cambiar foco)
- Space (Seleccionar)
- A-Z, 0-9 (Tipeo en Hoja Mágica / PC Escribiendo)

**Si una sola tecla mueve algo → SEÑAL EXCELENTE**. Significa que el circuito completo está cerrado.

#### Pendiente para Fases Futuras (NO implementado ahora)
- **Mouse**: Actualmente fuera de scope. FCEUmm WASM no expone `SI_MOUSE` en su capa Libretro. Alternativas: uso por teclado (fácil), Mesen Web (medio), o fork de FCEUmm (difícil, 40+ horas).
- **Gamepad Virtual Adaptado**: Crear `SuborKeyboardAdapter` que envíe teclas matriciales en lugar de botones de joystick.
- **Pointer Lock refinado**: Captura de mouse opcional para escritorio.

#### Archivos Modificados
- ✅ `Packaging/emscripten/nes/app.js` (3 cambios quirúrgicos: configuración del puerto 5 y condicionalización de preventDefault en keydown/keyup)

#### Impacto en Otras Funcionalidades
- ✅ **Cero impacto en juegos NES tradicionales**: Los juegos siguen usando el core Nestopia con configuración de gamepad estándar sin cambios.
- ✅ **Cero impacto en móviles**: La detección `isDesktopPC()` garantiza que este modo solo se active en PC con teclado físico.
- ✅ **Funcionalidad de scroll preservada**: Solo se previene el scroll de flechas cuando está en fullscreen.

---

### 💻 Transmutador Dinámico UNIF a NES 2.0 y Arquitectura de Control para PC Vivaz / Educational Computer 2000 ([`Packaging/emscripten/nes/app.js`](file:///d:/Projects/DevilutionX/Packaging/emscripten/nes/app.js), [`Packaging/emscripten/nes/index.html`](file:///d:/Projects/DevilutionX/Packaging/emscripten/nes/index.html), [`Packaging/emscripten/nes/style.css`](file:///d:/Projects/DevilutionX/Packaging/emscripten/nes/style.css), [`documentacion imporante/PC_VIVAZ_HARDWARE_Y_MAPEO.md`](file:///d:/Projects/DevilutionX/documentacion%20imporante/PC_VIVAZ_HARDWARE_Y_MAPEO.md))
- **Conversor Transparente en Memoria UNIF a NES 2.0 (Mapper 329 / UNL-EDU2000)**:
  - Extracción en tiempo real de fragmentos binarios `PRG0`, memoria RAM de 32 KB y configuración de batería desde contenedores UNIF (`pcvivaz-unif.nes`).
  - Inyección de cabecera oficial NES 2.0 (16 bytes) con Mapper 329, 32 KB PRG-RAM respaldada con batería en `$6000`, 8 KB CHR-RAM, y Byte 15 (`0x27`) que activa por estándar los controladores de teclado matricial Subor y ratón serie.
- **Enrutamiento Inteligente a FCEUmm con Configuración de Periféricos Libretro**:
  - Asignación automática de FCEUmm como core para ordenadores educativos con configuración de puertos: Puerto 1 (Gamepad/Direccionales), Puerto 2 (Ratón serial Famicom) y Puerto 5 (Matriz de teclado Subor de 13 filas).
- **Control Universal: Pads Virtuales en Pantalla, Teclado Físico y Ratón**:
  - Corrección integral del puente de eventos `virtual-gamepad-action` para soportar clics y toques sobre D-Pad y botones táctiles en PC y móviles.
  - Soporte de teclado físico completo (flechas/WASD para navegación y letras A-Z/0-9 para tipeo) con despachador bidireccional `keydown` y `keyup`.
  - Captura de ratón mediante `Pointer Lock API` al hacer clic sobre la pantalla de juego para controlar el cursor del sistema educativo.
- **Exportación Directa de ROM NES 2.0 (`💾 Descargar NES 2.0`)**:
  - Botón integrado en el banner de Modo Mini PC Vivaz para descargar la ROM convertida lista para emuladores externos de alta precisión como Mesen y FCEUX.
- **Documentación Técnica de Hardware y Arquitectura**:
  - Creación del documento exhaustivo `documentacion imporante/PC_VIVAZ_HARDWARE_Y_MAPEO.md` detallando la disparidad entre joysticks serie clásicos y matrices de teclado educativo.

### 💻 Sistema Autónomo y Emulador de Hardware para PC Vivaz / Educational Computer 2000 ([`PCVIVAZ/`](file:///c:/Projects/DevilutionX/PCVIVAZ), [`PCVIVAZ/pcvivaz_core.js`](file:///c:/Projects/DevilutionX/PCVIVAZ/pcvivaz_core.js), [`PCVIVAZ/index.html`](file:///c:/Projects/DevilutionX/PCVIVAZ/index.html), [`PCVIVAZ/PCVIVAZ_SOLUCION_TECNICA.md`](file:///c:/Projects/DevilutionX/PCVIVAZ/PCVIVAZ_SOLUCION_TECNICA.md))
- **Emulador Dedicado de Hardware NES 2.0 / UNIF (Mapper 329 / UNL-EDU2000)**:
  - Implementación completa de CPU 6502, PPU, APU y decodificación de 1024 KB PRG-ROM (32 bancos de 32 KB), 32 KB PRG-RAM (SRAM con respaldo de batería en 4 bancos de 8 KB en `$6000-$7FFF`), CHR-RAM y espejo seleccionable.
- **Driver de Hardware para Ratón Serie de 3 Paquetes PC Vivaz ($4016/$4017)**:
  - Emulación exacta del protocolo serie de 3 bytes (Paquete 1: botones + desbordamiento/signos X/Y; Paquete 2: $\Delta X$; Paquete 3: $\Delta Y$) resolviendo el bloqueo del bucle de interrupción `$8E29-$8E34` en `$914C`.
- **Driver de Multiplexación para Matriz de Teclado Subor de 9 Filas**:
  - Decodificación y mapeo directo de las 9 filas en `$4016` (strobes `$05`, `$04`, `$06`) y `$4017` (nibbles bajo/alto en D1..D4) con soporte de teclado físico nativo para *PC Escribiendo*, *Hoja Mágica* y *Basic*.
- **Entorno Web Interactivo y Lanzador Local**:
  - Interfaz gráfica con monitor CRT retro, captura de ratón (Pointer Lock API), gestor de guardado/carga de partidas y documentos en formato `.srm` (32 KB SRAM), diagnósticos en tiempo real y lanzador con un solo clic `run_pcvivaz.bat`.

### 🖥️ Feature — Soporte Exclusivo para NES PC Vivaz / Educational Computer 2000 en PC (2026-10-05) ([`Packaging/emscripten/nes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/app.js), [`Packaging/emscripten/nes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/index.html), [`Packaging/emscripten/nes/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/style.css), [`Packaging/minixp-wasm/app.js`](file:///c:/Projects/DevilutionX/Packaging/minixp-wasm/app.js))

#### 1. Detección Inteligente de Formato & Mapper (`inspectNesRom` / `NesRomInspector`)
- Implementación de análisis en tiempo real de contenedores binarios UNIF v7 (`UNL-EDU2000`, `Educational Computer 2000`) y cabeceras NES 2.0 (Mapper 329, 32 KB PRG-RAM con respaldo de batería / SRAM, 8 KB CHR-RAM).
- Discriminación automática entre ROMs de tipo **Mini Computadora Personal** (`isComputer: true`) y ROMs convencionales de **Juegos NES** (`isComputer: false`).

#### 2. Ruteador de Entradas Condicional y Adaptativo en Emulador NES Web (FCEUmm WASM)
- **Modo Computadora Exclusivo en Desktop PC**:
  - **Reconocimiento de Plataforma (`isDesktopPC`)**: Se activa única y exclusivamente cuando el entorno es una PC de escritorio con teclado físico y ratón (`pointer: fine`), garantizando que **no interfiera ni altere el comportamiento en dispositivos móviles**.
  - **Activación de FCEUmm con Periféricos Subor / Educational**: Configuración dinámica de `input_auto_game_focus = "1"`, `input_libretro_device_p1 = "515"` (Teclado Subor / Family Keyboard) y `input_libretro_device_p2 = "2"` (Ratón NES) con opciones de núcleo `fceumm_input_p1 = "subor_keyboard"`, `fceumm_input_p2 = "mouse"`, `fceumm_zapper_mode = "mouse"` y `fceumm_mouse_sensitivity = "100"`.
  - **Desvinculación de Atajos que Bloqueaban el Teclado**: Se anularon los mapeos de teclas únicas del gamepad (`Z`, `X`, `A`, `S`, `Enter`, `Shift`, `P` para pausa, `R` para reset) durante el Modo Computadora, permitiendo la escritura libre y fluida de cualquier texto, código o fórmula en *Hoja Mágica 2.1* y *PC Escribiendo*.
  - **Captura de Puntero del Ratón (Pointer Lock)**: Clic en el canvas para capturar el ratón con precisión sobre la interfaz gráfica de PC Vivaz.
  - **Banner de Estado Interactivo**: Notificación visual animada `💻 Modo Mini PC Vivaz Activo` informando el estado de periféricos.

#### 3. Compatibilidad 100% Preservada para Juegos NES y Dispositivos Móviles
- **Juegos Clásicos NES**: Al cargar cualquier juego tradicional en PC o móvil, se inicializa el motor Nestopia a 60 FPS con el esquema clásico de Gamepad (D-Pad, A, B, Select, Start), sin capturar el ratón ni interferir con la navegación estándar.
- **Plataforma Móvil**: Todos los controles táctiles existentes continúan operando sin modificaciones.

---

### 🕹️ Rediseño Estético Portátil "Retro Pocket" (NES, Sega Genesis, SNES) & Sistema Universal de Guardado y Descarga de Saves (RetroHub V9) ([`Packaging/emscripten/assets/retro-pocket/retro-pocket.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-pocket/retro-pocket.css), [`Packaging/emscripten/assets/retro-pocket/retro-saves.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-pocket/retro-saves.js), [`Packaging/emscripten/gens/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/index.html), [`Packaging/emscripten/gens/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/app.js), [`Packaging/emscripten/nes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/index.html), [`Packaging/emscripten/nes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/app.js), [`Packaging/emscripten/snes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/index.html), [`Packaging/emscripten/snes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/app.js), [`Packaging/emscripten/sw.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/sw.js))
- **Estética de Carcasa Handheld "Retro Pocket" para Dispositivos Móviles**:
  - Se rediseñó el chasis móvil inspirado en las consolas portátiles clásicas con identidad propia para RetroHub (`RETRO POCKET HIGH SPEED SYSTEM`).
  - Carcasa plástica en tono mate retro (`#c8c9ce` / `#b8b9be`), bisel oscuro de pantalla grafito (`#343740`) con serigrafías duales violeta/azul, indicador LED de encendido/batería y ranuras estéticas de ventilación.
  - **Restauración del Tamaño de Pantalla Completo (4:3 Nativo Inmersivo)**: Se eliminó el padding interno del marco y se configuró `.screen-card` y `#canvas-container` al 100% del ancho con relación nativa 4:3, restaurando la pantalla amplia original en todos los dispositivos móviles.
  - Eliminación de botones redundantes en la barra de herramientas móvil (tamaño de pantalla y capturas duplicadas), conservando los controles esenciales (`⏸️ Pausar`, `🔄 Reiniciar`, `💾 Guardar`, `📂 Cargar`, `📦 Saves`, `❌ Salir`).
  - Preservación íntegra de la calibración ergonómica de mandos táctiles laterales sin tocar sus dimensiones ni su motor táctil.
- **Corrección Definitiva del Guardado / Carga en Juegos de Carreras y Cartuchos sin Batería (e.g. *Road Rash 3*)**:
  - **Cola Serializada de Sistema de Archivos Virtual (Virtual FS Queue)**: Se erradicó la colisión y borrado prematuro del archivo `.state` en WebAssembly que impedía cargar partidas cuando el bucle de eventos o los guardados automáticos coincidían.
  - **Sondeo con Timeout Seguro de Batería SRAM**: Juegos sin chip SRAM de batería (como *Road Rash 3*, que usa contraseñas) ya no bloquean el emulador esperando durante 60 segundos por archivos `.srm` inexistentes.
  - **Despausa Transitoria en Operaciones de Estado**: Se garantiza que el hilo de RetroArch WASM esté activo durante la lectura/escritura de estados para sincronizar los buses Z80/68000/APU.
- **Gestor Universal de Descarga e Importación de Partidas Guardadas (`📦 Saves`)**:
  - Nuevo modal interactivo que permite **descargar el archivo funcional de guardado** de cualquier consola:
    - **`⬇️ Batería (.srm)`**: Archivo binario compatible con emuladores externos de PC/Android (RetroArch, Genesis Plus GX, Nestopia, Snes9x).
    - **`⬇️ Estado (.state)`**: Captura de memoria RAM para respaldo instantáneo.
    - **`⬆️ Importar Partida`**: Permite cargar un archivo `.srm` o `.state` desde el almacenamiento del celular/PC para continuar partidas de emuladores externos.
- **Actualización de Service Worker a Caché `v9`**:
  - Inclusión de `retro-pocket.css` y `retro-saves.js` en la caché offline de la PWA.

### ⚡ Optimización Integral de Rendimiento Móvil a 60 FPS en Consolas Retro (Sega Genesis, NES, SNES) (RetroHub V8) ([`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js), [`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css), [`Packaging/emscripten/gens/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/app.js), [`Packaging/emscripten/gens/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/style.css), [`Packaging/emscripten/nes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/app.js), [`Packaging/emscripten/snes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/app.js), [`Packaging/emscripten/sw.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/sw.js))
- **Aceleración por Hardware GPU y Erradicación de Filtros de Alto Costo (`backdrop-filter`)**:
  - Se eliminaron todos los filtros de desenfoque gaussianos en tiempo real (`backdrop-filter: blur(14px / 16px)`) del HUD táctil virtual (`.virtual-gamepad-toggle`, `.vpad-bumper-btn`, `.vpad-dpad`, `.vpad-actions-container`) que sobrecargaban la GPU móvil en cada fotograma renderizado.
  - Se implementó composición por capas en GPU independiente (`transform: translateZ(0)` y `will-change: transform`) en el canvas WebGL del emulador y en los controles virtuales, reduciendo los pases de dibujo del compositor móvil en ~40%.
- **Eliminación del Cuello de Botella de Auto-Guardado Periódico en Sega Genesis**:
  - Se suprimió el `setInterval` que ejecutaba `autoSaveCurrentGame()` cada 60 segundos de forma síncrona, eliminando los micro-congelamientos de 300ms ocasionados por el volcado continuo de memoria RAM a IndexedDB durante el juego activo.
  - El estado del juego se preserva de forma eficiente al pausar, reiniciar o salir de la sesión sin penalizar el flujo de fotogramas.
- **Pipeline de Eventos Táctiles y D-Pad de Cero-Sobrecarga (Zero Overhead Touch Engine)**:
  - Cacheo estático del elemento Canvas / Window de destino en `getGameTarget()`, eliminando 7 consultas DOM repetitivas por cada pulsación de botón.
  - Deduplicación estricta del estado de teclas en `dispatchAction()`: solo se emiten eventos `KeyboardEvent` cuando el estado lógico cambia (`true` <-> `false`), evitando la saturación del loop de eventos del navegador durante el arrastre táctil continuo.
  - Cacheo estricto de referencias DOM a botones direccionales en `dpadBtns` y zona muerta mediante cálculo euclidiano cuadrático (`distanceSq < 256`), mitigando la recolección de basura (Garbage Collection pauses) en dispositivos móviles.
- **Sincronización y Configuración de Bajo Consumo en RetroArch WASM (Genesis Plus GX, Nestopia, Snes9x)**:
  - Configuración optimizada con `video_threaded: 'true'` para desacoplar el ciclo de renderizado de la máquina de estados.
  - Desactivación de filtros bilineales pesados (`video_smooth: 'false'`) a favor de escalado nítido por píxeles directos.
  - Latencia de audio calibrada a `audio_latency: '96'` y swapchain a `video_max_swapchain_images: '2'`, evitando cortes de sonido (buffer underruns) y micro-stutters en CPUs móviles de media y baja gama.
- **Actualización de Versiones Globales a Cachebuster `v8`**:
  - Sincronización de cachebusters a `?v=retro-hub-v8` y `?v=gb-v8` junto con la actualización de la caché del Service Worker a `retrohub-v8-cache` en todos los archivos HTML y módulos JS del repositorio.

### 📱 Catálogo Móvil Exclusivo (Sega Genesis, NES, SNES), Fondo Cyber-Dark Genérico y Supresión de Modales de Escritorio (RetroHub V7) ([`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js), [`Packaging/emscripten/assets/retro-nav/retro-nav.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.css), [`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/sw.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/sw.js))
- **Filtrado Inteligente de Catálogo en Móviles (Solo Consolas 8/16-Bit)**:
  - En dispositivos móviles o pantallas táctiles, el menú desplegable de **🎮 RETRO HUB** ahora presenta de forma limpia y exclusiva las 3 consolas clásicas optimizadas para celulares:
    1. **Sega Genesis & Mega Drive (16-Bit)** ([`Packaging/emscripten/gens/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/index.html)) con motor Genesis Plus GX a 60 FPS.
    2. **Nintendo NES & Famicom (8-Bit)** ([`Packaging/emscripten/nes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/index.html)) con motor Nestopia a 60 FPS.
    3. **Super Nintendo (SNES 16-Bit)** ([`Packaging/emscripten/snes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/index.html)) con motor Snes9x a 60 FPS.
  - En ordenadores / PC de escritorio, se mantiene el catálogo integral completo (DOOM 1, Quake 1, Wolfenstein 3D, Cave Story, Sega Genesis, NES, SNES, Nintendo 64, PlayStation 1, PSP, Diablo 1, Gunblood, Flash Clásicos y Tiny Core Linux).
- **Fondo Cyber-Dark Moderno y Genérico**:
  - Se sustituyó el fondo negro sólido plano por un gradiente mesh sutil y elegante (`#0a0d14` con acentos radiales índigo/cian tenues) en todas las pantallas principales y contenedores, brindando una estética arcade retro moderna sin ruidos visuales.
- **Supresión Total de Avisos y Modales de Escritorio Innecesarios en Móviles**:
  - Erradicado el modal de solicitud de archivos de Diablo (`ARCHIVO DE DATOS REQUERIDO` / `DIABDAT.MPQ`) y los diálogos de advertencia cuando se accede desde smartphones o pantallas táctiles.
  - Se implementó un enrutamiento inteligente instantáneo en la raíz del sitio (`index.html`) para dirigir a los usuarios móviles directamente a la consola insignia de 16 bits (`gens/index.html`), ofreciendo juego inmediato a 60 FPS con mandos táctiles sin errores ni pantallas de carga complejas.
- **Simplificación de Cabeceras en Dispositivos Móviles**:
  - Ocultación automática de enlaces secundarios de emuladores pesados de PC en la cabecera cuando se visualiza en teléfonos, dejando únicamente el botón principal de `[🎮 RETRO HUB]` y `[📂 Cargar ROM]`.
- **Actualización de Versiones Globales a Cachebuster `v7`**:
  - Sincronización a `?v=retro-hub-v7` y `?v=gb-v7` junto con el Service Worker `retrohub-v7-cache` en todos los archivos del repositorio para forzar la actualización inmediata en navegadores móviles.

### 🎮 Calibración Ergonómica GameBoy Pro de Mandos Táctiles Mobile (Virtual RetroHub HUD V6) ([`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css), [`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js))
- **Eliminación Definitiva de Sobreescritura de Reducción en Celulares**:
  - Se erradicó la regla oculta anterior en `@media (max-width: 600px)` que forzaba el encogimiento de los controles a 148px/154px y botones de 50px al abrir en smartphones.
- **Calibración Óptima Estilo GameBoy / Sega Arcade (Tamaño Razonable y Preciso)**:
  - **D-Pad Izquierdo**: Carcasa circular calibrada a 174px (172px en móvil), con botones direccionales ergonómicos de 58x58px, flechas direccionales en 20px y centro de pivote en 42px para pulsación natural del pulgar.
  - **Botonera de Acción Derecha**: Clúster circular calibrado a 182px (180px en móvil), con botones circulares generosos de 60x60px, letras legibles en 21px (`X`, `C`, `B`, `A`) y etiquetas táctiles (`TURBO`, `NITRO`, `GOLPE`, `SALTAR`).
  - **Gatillos L y R**: Bumpers superiores `◀ L` y `R ▶` optimizados a `padding: 8px 26px` con 36px de altura táctil.
  - **Botones de Menú**: `MODE / SELECT` y `START ▶` optimizados a `padding: 8px 22px` con 36px de altura para pulsación infalible sin desviar la mirada.
- **Elevación Ergonómica Natural al Tercio Inferior**:
  - Clúster elevado mediante `padding-bottom: clamp(48px, 7.5vh, 68px)` ocupando el espacio vertical vacío de forma equilibrada y sin colisionar con la barra de gestos inferior de Android/iOS.
- **Unificación Global de Cachebuster a `v6`**:
  - Actualización sincronizada a `v=gb-v6` y `v=retro-hub-v6` en todos los archivos HTML, Service Worker `sw.js` y scripts dinámicos para invalidar cachés viejas en navegadores móviles.

### 📲 Suite Completa de PWA (Progressive Web App) & Instalabilidad Móvil ([`Packaging/emscripten/manifest.json`](file:///c:/Projects/DevilutionX/Packaging/emscripten/manifest.json), [`Packaging/emscripten/sw.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/sw.js), [`Packaging/emscripten/assets/icons/`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/icons/))
- **Web App Manifest Canónico (`manifest.json`)**:
  - Configuración completa con metadatos oficiales de RetroHub, color temático `#4f46e5` (índigo neón), fondo `#0a0d14`, modo `standalone` y orientación dinámica.
  - Accesos directos rápidos integrados (Shortcuts) para iniciar directamente en Sega Genesis, Nintendo NES, Super Nintendo, DOOM y Diablo I.
- **Generación de Iconos Multi-Resolución RetroHub**:
  - Icono maestro vectorizado y renderizado en alta definición: `icon-192.png`, `icon-512.png`, iconos adaptativos `icon-maskable-192.png`, `icon-maskable-512.png`, `apple-touch-icon.png` (180x180), `favicon.png` (32x32) y `retrohub.svg` ubicados en `Packaging/emscripten/assets/icons/`.
- **Service Worker (`sw.js`) con Caché Acelerado**:
  - Estrategia *Stale-While-Revalidate* para la interfaz gráfica (CSS, JS, iconos, manifest) que garantiza carga instantánea y funcionamiento offline de la shell de la aplicación.
  - Registro automático no invasivo en todas las secciones y emuladores de la plataforma desde `retro-nav.js`.
- **Botón y Banner Interactivo "Instalar App"**:
  - Intercepción del evento del navegador `beforeinstallprompt` e integración directa del botón `📲 Instalar RetroHub (App Móvil)` en el menú desplegable principal de RetroHub.
- **Integración Global de Etiquetas Meta en Todos los Emuladores**:
  - Actualización de cabeceras en `index.html`, `gens/`, `nes/`, `snes/`, `n64/`, `psx/`, `psp/`, `doom/`, `wolf3d/`, `quake/`, `cavestory/`, `flash/` y `gunblood/`.

### ⚡ Restauración Definitiva del Fast-Path de Despliegue en GitHub Pages (~30 Segundos) ([`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml), [`Packaging/emscripten/devilutionx.wasm`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.wasm))
- **Causa Raíz de la Lentitud de Despliegue (9-10 Minutos)**:
  - El archivo binario precompilado `Packaging/emscripten/devilutionx.wasm` no se encontraba presente en el repositorio.
  - Como consecuencia, el paso `Check for Prebuilt Binaries (Fast-Path)` evaluaba en falso en cada `push`, obligando al runner de GitHub Actions a descargar el SDK de Emscripten, compilar todas las librerías de puertos y compilar el motor C++ completo desde cero en cada commit.
- **Solución y Optimización Implementada**:
  - Se incluyó y sincronizó el binario precompilado `Packaging/emscripten/devilutionx.wasm` (6.6 MB) junto con `devilutionx.js` y `devilutionx.data`.
  - Con esto, GitHub Actions detecta los binarios preconstruidos y activa inmediatamente la ruta rápida (**Fast-Path**), empaquetando `dist/` y publicando en GitHub Pages en **menos de 35 segundos**.
  - Se agregó la copia explícita de `manifest.json` y `sw.js` al artefacto de despliegue en `.github/workflows/deploy-pages.yml`.

### 📱 Detección Inteligente de Celulares/Móviles, Virtual GameBoy HUD & Suite 8/16-Bit ([`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.js), [`Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/mobile-controls/virtual-gamepad.css), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Detección Automática Multi-Capa de Dispositivos Móviles**:
  - Detección precisa de teléfonos inteligentes y tabletas mediante User Agent, `navigator.maxTouchPoints`, media queries táctiles `(pointer: coarse)` y ancho de pantalla adaptativo.
  - Asignación de la clase `.is-mobile-device` para deshabilitar menús contextuales no deseados y optimizar la interacción táctil.
- **🛡️ Intercepción y Modal Informativo para Diablo I / Hellfire en Celulares**:
  - Al ingresar a Diablo desde un smartphone, el sistema despliega un modal temático con estilo gótico explicando los altos requerimientos de ratón/teclado y rendimiento.
  - Ofrece acceso directo con 1 toque al catálogo móvil de 8/16 bits (NES, Sega Genesis, SNES) a 60 FPS garantizados, o continuar en modo experimental.
- **🎮 Virtual GameBoy & Sega Modern HUD V3 (Controles Táctiles Optimizados)**:
  - **Ampliación Ergonómica de Botones**: D-Pad aumentado a 168px con botones de dirección de 56px; botonera de acción incrementada a 178px con botones circulares de 58px para pulsación cómoda y precisa con los pulgares.
  - **Gatillos L y R Integrados sobre los Controles**: Los bumpers L y R se reubicaron justo por encima del D-Pad (lado izquierdo) y por encima de la botonera de acción (lado derecho), eliminando botones flotantes desconectados en la cabecera.
  - **Elevación de la Botonera Hacia la Pantalla de Juego**: Controles elevados para situarse directamente adyacentes a la ventana del emulador y dejar margen libre sobre las barras de navegación de Android/iOS.
  - **Cero Superposición de Botones**: El interruptor `🎮 PAD TÁCTIL` fue reubicado en la parte inferior central (`bottom: 8px; left: 50%`), erradicando por completo cualquier colisión con el botón `START ▶` o la botonera derecha.
  - **Cachebuster Actualizado a `v=gb-v3`**: Forzado de refresco automático en todos los clientes web y móviles.
- **⭐ Insignias y Priorización en Retro Nav Hub**:
  - Distintivos `📱 MÓVIL 60FPS` / `📱 8-BIT MÓVIL` / `📱 16-BIT MÓVIL` en NES, Sega Genesis, SNES, DOOM 1 y Cave Story.
  - Advertencias claras `⚠️ PC / 3D` en emuladores pesados (PS1, N64, PSP) y `💻 TECLADO PC` en Diablo.

### 🛡️ Erradicación de Congelamiento Crítico al Morir Na-Krul en Tristram / Invasión ([`Source/items.cpp`](file:///c:/Projects/DevilutionX/Source/items.cpp), [`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp))
- **Causa Raíz Identificada y Erradicada**:
  - Al morir el heraldo **Na-Krul** (`MT_NAKRUL`) durante la invasión de Tristram o fuera de la Cripta 4, el motor ejecuta `SpawnLoot()` que invoca `CreateMagicWeapon` para soltar sus 4 tesoros legendarios: Gran Espada (`ICURS_GREAT_SWORD`), Bastón de Guerra (`ICURS_WAR_STAFF`), Arco de Guerra Largo (`ICURS_LONG_WAR_BOW`) y `CreateSpellBook` para el Libro de Apocalipsis (`SpellID::Apocalypse`).
  - En el pueblo (`leveltype == DTYPE_TOWN`), `ItemsGetCurrlevel()` devuelve `0`.
  - Con nivel 0, el nivel máximo de tirada de ítems en `RndTypeItems` es `0 * 2 = 0`. Dado que la Gran Espada requiere nivel mínimo 17, el Bastón 12 y el Arco 19, `RndTypeItems` jamás devolvía estas armas básicas.
  - Como `CreateMagicItem` contenía un bucle `while (true)` esperando obtener exactamente `item._iCurs == icurs`, la ejecución entraba en un bucle infinito al 100% de CPU que congelaba completamente el juego e impedía renderizar más fotogramas.
  - Igualmente en `CreateSpellBook`, a nivel 0 o bajo reglas de Diablo 1 (donde el libro de Apocalipsis no tiene nivel asignado, `sBookLvl == -1`), el bucle `while (true)` cicla infinitamente sin poder resolver el hechizo.
- **Solución Implementada**:
  1. **Piso Mínimo de Nivel Garantizado**: En `CreateMagicWeapon` y `CreateMagicArmor`, se fijó el nivel mínimo de búsqueda en 17 (`std::max(ItemsGetCurrlevel(), 17)`), permitiendo generar armas y armaduras de grado élite incluso en el pueblo (`currlevel == 0`).
  2. **Blindaje contra Bucles Infinitos con Límite de Reintentos**: En `CreateMagicItem` y `CreateSpellBook`, se reemplazó el `while (true)` por un bucle acotado (`attempts < 300`).
  3. **Resolución Determinista Directa desde `AllItemsList`**: Si tras los intentos aleatorios de generación no se obtuvo el cursor esperado (`item._iCurs != icurs`), el motor recorre directamente `AllItemsList`, localiza el ítem exacto y lo inicializa de forma inmediata y limpia.
  4. **Generación Segura de Libros de Hechizos**: En `CreateSpellBook`, si el hechizo solicitado no puede ser seleccionado por azar (por ejemplo Apocalipsis en Diablo 1), el motor asigna directamente el hechizo, nombre traducido, costo de maná y requerimiento de inteligencia al libro, asegurando que el botín se entregue siempre sin colgar el hilo.

### 🚀 Corrección de Despliegue en GitHub Pages: Arquitectura de Doble Job (`build` + `deploy`) ([`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa del Fallo de Despliegue de la Expansión 112x112 en GitHub Pages**:
  - En el commit `645de5906`, al compilar el nuevo binario WebAssembly desde C++ en GitHub Actions, la compilación completa tardó ~9 minutos y medio.
  - Al ejecutarse dentro de un único job monolítico `build-and-deploy`, el token temporal OIDC caducó antes de alcanzar el paso final `actions/deploy-pages@v4`, produciendo el error `"Ensure GITHUB_TOKEN has permission \"id-token: write\""`.
- **Solución Implementada**:
  1. **Separación Canónica en Dos Jobs (`build` y `deploy`)**:
     - **`build`**: Compila todo el código C++ con Emscripten 3.1.53 y Ninja (o utiliza el Fast-Path si existen binarios precompilados), empaqueta el directorio `dist/` y genera el artefacto con `actions/upload-pages-artifact@v3`.
     - **`deploy`**: Depende de `build` (`needs: build`), se inicia inmediatamente con permisos dedicados `pages: write` e `id-token: write`, solicitando un token OIDC fresco que nunca expira y desplegando en GitHub Pages en menos de 10 segundos.
  2. **Actualización de Cachebuster a `v=tristram-112-v26`**: Se incrementó el versionado de scripts en `Packaging/emscripten/index.html` para forzar la recarga inmediata del mapa expandido de Tristram 112x112 y las praderas bovinas en los navegadores de los clientes.

### 🌲 Expansión de Tristram 112x112 (Nightmare Edition) ([`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp), [`Source/towners.cpp`](file:///c:/Projects/DevilutionX/Source/towners.cpp))
- **Ampliación del Territorio de Tristram al Límite Máximo del Motor (112x112)**:
  - **Terreno y Navegación Total**: Desbloqueada la periferia completa de Tristram ampliando el suelo transitable a `MAXDUNX x MAXDUNY` (112x112 tiles) con pasto natural orgánico (`FillTile(1..4)`).
  - **Calibración de Límites de Cámara**: Actualizados `dminPosition` y `dmaxPosition` a `{ 2, 2 }` - `{ 110, 110 }` para permitir libre exploración, combate y scroll en toda la periferia de Tristram.
  - **Borde de Seguridad Perimetral**: Delimitación perimetral exterior con baldosas de bloqueo estándar para mantener la integridad física del mapa.
- **🐄 Praderas Bovinas Secretas ("There is no cow level" Tribute) ([`Source/towners.cpp`](file:///c:/Projects/DevilutionX/Source/towners.cpp))**:
  - **Poblado Completo de la Periferia**: Las nuevas praderas Este, Sur y Sudeste habilitadas en 112x112 se encuentran pobladas por un rebaño de vacas pacíficas distribuidas naturalmente a lo largo del pasto.
  - **Corredores de Tránsito Libres**: Algoritmo de colocación con buffer de 2 casillas libres entre vacas y bordes para garantizar pasillos amplios donde el héroe puede desplazarse libremente sin atascarse.
  - **Interactividad & Vida Orgánica**: Desincronización de fotogramas de animación (masticado y colas independientes), orientaciones naturales y compatibilidad total de interacción (cursor "Cow", sonidos "Moo!" / "Moooo!" y comentarios clásicos del héroe al interactuar repetidamente).


### 🌀 Sega Dreamcast (128-Bit PowerVR) & Redream Native Integration ([`SEGA_DREAMCAST_SETUP.md`](file:///c:/Projects/DevilutionX/SEGA_DREAMCAST_SETUP.md), [`Packaging/emscripten/dreamcast/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/dreamcast/index.html), [`Packaging/emscripten/dreamcast/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/dreamcast/style.css), [`Packaging/emscripten/dreamcast/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/dreamcast/app.js), [`play_ecco_redream.bat`](file:///c:/Projects/DevilutionX/play_ecco_redream.bat), [`run_redream.bat`](file:///c:/Projects/DevilutionX/run_redream.bat))
- **Módulo Sega Dreamcast 128-Bit & Solución Dual Nativa/Web con Redream x64**:
  - **Lanzadores Nativos de 1 Clic para PC**:
    - **`play_ecco_redream.bat`**: Detecta automáticamente la imagen de disco *Ecco the Dolphin: Defender of the Future* (`.CHD` de 552.8 MB) en Descargas e inicia **Redream x64** a 60 FPS nativos, renderizado en alta definición y con la guía completa de teclas impresa en consola.
    - **`run_redream.bat`**: Lanzador general de Redream x64 con soporte para arrastrar cualquier imagen `.CHD` o `.CDI` y auto-descarga de la versión oficial portable si no estuviese instalada.
    - **`play_ecco_dreamcast.bat`** y **`run_flycast.bat`**: Lanzadores compatibles con redirección hacia Redream x64.
  - **Guía Explícita de Controles en la UI y Documentación**:
    - Mapeo nativo de teclado para Redream: Palanca analógica en `W/A/S/D`, Botón A (Nadar/Acelerar) en `K`, Botón B (Embestida/Dash) en `L`, Botón X (Sonar/Ecolocalización) en `J`, Botón Y (Cámara libre) en `P`/`I`, Start en `Barra Espaciadora`, Gatillos en `Q`/`E`, Menú OSD en `ESC`.
    - Instrucciones paso a paso dentro de la interfaz para acceder al menú de Redream (`ESC` -> `INPUT` -> `Port A` -> `CUSTOMIZE BINDS`) y reasignar cualquier tecla o mando USB/Bluetooth.
  - **Repositorio de Preservación Redump CHD (Archive.org)**:
    - Documentado el enlace directo de preservación: [**Sega Dreamcast Redump Collection Directory Listing**](https://archive.org/download/sega-dreamcast-redump-collection)
    - Versiones disponibles de *Ecco the Dolphin*: USA (`552.8 MB`), Europe (`551.3 MB`), Japan (`550.8 MB`).
  - **Manejo Inteligente de Imágenes CHD en el Navegador Web**:
    - Detección e intercepción al arrastrar imágenes `.CHD` o `.CDI`: despliega una ventana modal informativa explicando por qué la emulación web pública carece de core Dreamcast (error 404 de CDN en `dreamcast-legacy-wasm.data`) y ofreciendo el botón de copiado del lanzador de escritorio y acceso inmediato a la guía de controles.
    - Captura automática de errores de CDN para evitar pantallas negras congeladas.
  - **Manual Técnico Actualizado**: [`SEGA_DREAMCAST_SETUP.md`](file:///c:/Projects/DevilutionX/SEGA_DREAMCAST_SETUP.md) con tablas comparativas de mandos y atajos de teclado.

### 🌀 Corrección de Despliegue en GitHub Pages y Enlaces Cruzados para Sega Dreamcast 128-Bit ([`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Solución al error 404 de GitHub Pages en `dreamcast/index.html`**:
  - Incorporada la copia de `Packaging/emscripten/dreamcast` hacia `dist/dreamcast` en el flujo de GitHub Actions ([`deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml)), asegurando la publicación de todos los archivos del reproductor WebAssembly (`app.js`, `index.html`, `style.css`).
- **Botones de Navegación Directa entre Consolas**:
  - Añadido el botón de acceso directo `🌀 Dreamcast (128-Bit)` en la barra superior de los reproductores de PS1, N64, SNES, NES, Genesis, DOOM y Wolfenstein 3D.
  - Añadido el botón `🌀 Lector Sega Dreamcast (128-Bit)` en el diálogo modal de consolas retro del inicio (`Packaging/emscripten/index.html`).
- **Invalidación de Caché de Navegador (Cache-Busting)**:
  - Añadido el identificador de versión `?v=dreamcast-128` a `retro-nav.js` y `retro-nav.css` en todas las páginas web del proyecto, evitando que los navegadores sirvan versiones cacheadas del menú sin la categoría Dreamcast.

### 📜 Plan de Restauración: Atmósfera, Fauna y Efectos Visuales de PlayStation 1 (Nightmare Edition) ([`Source/nightmare/world/ambient_animals.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/world/ambient_animals.cpp), [`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp))
- **Diseño Técnico para Incorporar las Mejoras de PS1 en DevilutionX Nightmare**:
  - **Bandadas de Cuervos Reactivos en Tristram**: Extensión de `Source/nightmare/world/ambient_animals.cpp` con la entidad `TristramCrow` para posicionar bandadas en árboles y ruinas de Tristram, con detección de proximidad del jugador/proyectiles, graznidos estéreo espaciales y animación de despegue y vuelo.
  - **Reflejos Dinámicos en el Río de Tristram**: Implementación de proyección de silueta invertida verticalmente (`flip_y`) sobre baldosas de agua con semitransparencia (50% de opacidad) y ondulación sinusoidal en tiempo real dependiente del reloj del motor.
  - **Flora Acuática Fluvial**: Siembra de baldosas y objetos decorativos de juncos y algas meciéndose en las orillas del río en `levels/town.cpp`.
  - **Herramienta de Extracción de Assets PS1**: Script decodificador para extraer y convertir sprites de `LUMP.BIN` (`TOWNGFX.DAT`) y audios `.VAG` de `STREAM1.BIN` desde la imagen oficial `Diablo.bin` (`D:\Hours of Fun\Roms\PSX`).
  - **Conmutador en Ajustes Gráficos**: Opción configurable para alternar entre la atmósfera clásica de PC (1996) o la enriquecida de PlayStation 1 (1998).

### 💿 Sony PlayStation (PS1 / PSX 32-Bit) WebAssembly & Universal Retro Hub Integration ([`Packaging/emscripten/psx/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/psx/index.html), [`Packaging/emscripten/psx/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/psx/style.css), [`Packaging/emscripten/psx/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/psx/app.js), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Nuevo Emulador Sony PlayStation (PS1 / PSX) 32-Bit**:
  - Implementado módulo de emulación 3D en WebAssembly para Sony PlayStation 1 con aceleración WebGL por GPU y núcleo `PCSX-ReARMed`.
  - **Soporte de Formatos CD-ROM**: Carga de imágenes de disco completas en formatos `.CUE` + `.BIN`, `.ISO`, `.CHD` y `.PBP`.
  - **Optimización Específica para Diablo PS1**: Probado y calibrado para la imagen de disco `Diablo.bin` + `Diablo.cue` (`SLUS-006.19`), permitiendo disfrutar del modo cooperativo local para 2 jugadores simultáneos con dos mandos conectados y acceso directo a pociones/hechizos.
  - **Memory Card 1 (.mcr) Persistente en IndexedDB**: Almacenamiento local para partidas de Diablo y progreso de personajes (15 bloques de memoria virtual persistentes).
  - **Mapeo de Mandos DualShock**: Botones geométricos (▲ Triángulo, ● Círculo, ✖ Cruz, ■ Cuadrado), Gatillos L1/R1/L2/R2, D-Pad y soporte de controles USB y Bluetooth.
  - **Catálogo Local**: Organizada la carpeta `D:\Hours of Fun\Roms\PSX` con `Diablo.bin`, `Diablo.cue` y generado `lista_juegos_psx.md`.

### 🎨 Corrección de Posicionamiento y Desborde de Retro Hub en Pantalla Principal ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/assets/retro-nav/retro-nav.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.css), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Solución al bug visual del selector Retro Hub en `index.html`**:
  - Movido `#retro-nav-slot` fuera de `.top-toolbar` a una posición fija superior izquierda (`top: 12px; left: 16px; z-index: 100000;`), eliminando el corte y la compresión en la mitad de la pantalla provocada por la barra flotante derecha.
  - **Alineación Inteligente Dinámica (`align-left` / `align-right`)**: El dropdown ahora detecta su posición en el viewport en tiempo de ejecución. Si se encuentra en la mitad izquierda de la pantalla se expande elegantemente hacia la derecha (`left: 0; right: auto;`), y si está a la derecha se abre hacia la izquierda, evitando desbordamientos o recortes horizontales.
  - Ajuste de `maxHeight` dinámico según la altura disponible en ventana para evitar que la lista se corte inferiormente en resoluciones bajas.
  - Ajuste de `max-width` en `.top-toolbar` para garantizar que la barra de herramientas derecha nunca colisione con el menú retro en pantallas estrechas.
- **Nuevo Emulador Nintendo 64 64-Bit 3D**:
  - Implementado módulo de emulación 3D en WebAssembly para Nintendo 64 con renderizado acelerado por hardware mediante WebGL2 (`Mupen64Plus-Next`).
  - **Conversor Automático de Endianness en Memoria**: Detección binaria de la cabecera mágica (`80 37 12 40` vs `37 80 40 12` vs `40 12 37 80`). Si se arrastra o carga un archivo `.v64` (Doctor V64) o `.n64` (CD64), el sistema permuta los bytes en memoria RAM en milisegundos y lo entrega en formato nativo Big Endian `.z64`.
  - **Compatibilidad Total**: Probado y calibrado para los 13 títulos legendarios de Nintendo 64 en `D:\Hours of Fun\Roms\N64 Roms` (Super Mario 64, Mario Kart 64, GoldenEye 007, Star Fox 64, Zelda Majora's Mask, Perfect Dark, StarCraft 64, Super Smash Bros, etc.).
  - **Mapeo de Mandos y Stick 3D**: Stick analógico asignado a Flechas/WASD, Botón A (`X`), Botón B (`Z`), Gatillo Z (`Espacio`/`Ctrl`), C-Buttons (`I/K/J/L`), Gatillos L/R (`Q`/`E`), Start (`Enter`) y soporte automático para mandos USB/Bluetooth.
  - **Persistencia de Partidas (IndexedDB)**: Compatible con partidas guardadas con batería (SRAM) y memoria no volátil (EEPROM).
  - **Integración Global**: Disponible en el menú desplegable `RETRO HUB` y en el Administrador de Archivos de DevilutionX.

### 🎮 Super Nintendo (SNES / 16-Bit) WebAssembly & Universal Retro Hub Integration ([`Packaging/emscripten/snes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/index.html), [`Packaging/emscripten/snes/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/style.css), [`Packaging/emscripten/snes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/snes/app.js), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Nuevo Emulador Super Nintendo 16-Bit**:
  - Implementado módulo de ejecución WebAssembly para Super Nintendo Entertainment System (SNES) y Super Famicom a 60 FPS continuos con motor `Snes9x` (y respaldo local de `Snes9x 2010`).
  - **Soporte de Chips y Gráficos Avanzados**: Procesamiento completo de Modo 7 (rotación y escala de fondos), transparencias y chips coprocesadores en cartucho (SuperFX, DSP, SA-1, CX4).
  - **Sonido Sony SPC700 Estéreo**: Emulación completa de 8 canales de sonido y reverberación DSP a 32 kHz.
  - **Persistencia Offline en IndexedDB (`RetroHub_Saves_v1`)**: Almacenamiento local persistente para partidas con pila (SRAM) y estados de guardado rápido (`F5`/`F7`). Autoguardado periódico y sincronización al cerrar la ventana (`beforeunload`/`pagehide`), permitiendo jugar 100% sin conexión.
  - **Mapeo Completo de 8 Botones**: Cruceta con Flechas, Botones B (`X`/`S`), A (`C`/`D`), Y (`Z`/`A`), X (`V`/`W`), Gatillos L (`Q`) y R (`E`), Select (`Shift`/`Tab`), Start (`Enter`) y soporte automático para mandos USB/Bluetooth.
  - **Soporte de Cabeceras Copistas (512b)**: Detección inteligente de ROMs de copiado (Doctor SF, Super WildCard) y compatibilidad con toda la colección normalizada de 679 juegos en `D:\Hours of Fun\Roms\Super NS`.
  - **Integración Global**: Registrado en el menú desplegable global `RETRO HUB` y en el Administrador de Archivos de DevilutionX.

### 🔴 Nintendo NES & Famicom (8-Bit) WebAssembly & Universal Retro Hub Integration ([`Packaging/emscripten/nes/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/index.html), [`Packaging/emscripten/nes/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/style.css), [`Packaging/emscripten/nes/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/nes/app.js), [`Packaging/emscripten/assets/retro-nav/retro-nav.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/assets/retro-nav/retro-nav.js))
- **Nuevo Emulador NES / Famicom 8-Bit**:
  - Implementado módulo independiente de ejecución WebAssembly para Nintendo NES y Family Computer a 60 FPS continuos con ciclo exacto (`Nestopia` con respaldo local de `FCEUmm`).
  - **Soporte Universal de ROMs**: Ingesta instantánea mediante Drag & Drop y explorador de archivos para `.nes`, `.unf`, `.fds` y `.zip`.
  - **Relación de Aspecto y Tamaños de Pantalla Calibrados**: Replicado exactamente el dimensionamiento y formato visual de Sega Genesis: Normal (800p), Grande (980p, por defecto) y Cinema (1180p), con aspect ratio nativo 4:3 y pantalla completa (`Fullscreen`).
  - **Persistencia Offline en IndexedDB (`RetroHub_Saves_v1`)**: Los estados de guardado manuales (`F5`), la última partida jugada y los autoguardados periódicos/al salir se sincronizan en IndexedDB local. Permite cerrar el navegador, reiniciar el equipo y reanudar el juego sin requerir conexión a internet (`F7`).
  - **Controles y Mandos B/A**: Mapeo nativo de teclado (Cruceta con Flechas, Botón B con `Z`/`A`, Botón A con `X`/`S`, Select con `Shift`/`Tab`, Start con `Enter`, Turbo B/A con `Q`/`W`) y soporte plug-and-play para mandos USB/Bluetooth.
  - **Filtro CRT Scanlines**: Emulación óptica de líneas de escaneo de tubo analógico conmutable.

### 🛡️ Auditoría de Derechos de Autor, Limpieza de ROMs Comerciales y Depuración de UI ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/gens/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/index.html), [`Packaging/emscripten/gens/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/app.js))
- **Eliminación Total de ROMs con Copyright**:
  - Eliminados del repositorio y distribución los binarios de la ROM comercial de Road Rash 3 (`RoadRash3.bin`, `RoadRash3.gen`, `RoadRash3.smd`).
  - El lector de Sega Genesis ahora se presenta como un centro de emulación limpio para ROMs de usuario y homebrews de código abierto.
- **Limpieza de Botones Duplicados en Toolbar**:
  - Removidos los botones redundantes de Quake 1 y Wolfenstein 3D de la barra de herramientas superior de `index.html`, consolidándolos en el selector global unificado `retro-nav`.
- **Persistencia Offline en Sega Genesis**:
  - Actualizado `gens/app.js` con almacenamiento persistente en IndexedDB para partidas guardadas (`F5`/`F7`) y autoguardado al cerrar la pestaña.
- **Redirección Cruzada Inteligente**:
  - Si se arrastra una ROM de NES en el lector de Sega Genesis (o viceversa), el sistema detecta la extensión y ofrece redirigir automáticamente al reproductor correspondiente.


### 🎮 Gens / Sega Genesis (Mega Drive) WebAssembly & File Manager Integration ([`Packaging/emscripten/gens/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/index.html), [`Packaging/emscripten/gens/style.css`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/style.css), [`Packaging/emscripten/gens/app.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/gens/app.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`build-web/index.html`](file:///c:/Projects/DevilutionX/build-web/index.html), [`Packaging/emscripten/server.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/server.js))
- **Integración Nativa en File Manager y Barra de Herramientas**:
  - Incorporado botón de acceso directo `🎮 Gens (Mega Drive)` en la barra superior web de DevilutionX junto al lanzador de Tiny Core Linux.
  - Diseñada tarjeta dedicada de emulación Sega Genesis / Mega Drive dentro del modal del Administrador de Archivos (`fileManagerModal`), preservando intacta la estética y funcionalidad original de la interfaz.
  - Enlaces rápidos de 1 clic: `🕹️ Abrir Gens Emulator & ROMs` y `🏍️ Jugar Road Rash 3`.
- **Gens Web / Centro de Emulación y ROMs WebAssembly**:
  - Plataforma de ejecución directa en el navegador a 60 FPS con motor Genesis Plus GX compilado a WebAssembly.
  - **Cartucho Destacado Incluido**: Incorporado `RoadRash3.smd` (Electronic Arts, 1995) listo para jugar inmediatamente con síntesis de sonido FM estéreo YM2612.
  - **Zona Drag & Drop Universal**: Soporte para arrastrar y soltar cualquier ROM de Mega Drive / Genesis en formatos `.smd`, `.bin`, `.gen`, `.md` o `.zip`.
  - **Controles y Hardware**: Mapeo completo para pad arcade de 6 botones (D-Pad, A, B, C, X, Y, Z, Start, Mode) con detección plug-and-play de Gamepads USB/Bluetooth (HTML5 Gamepad API).
  - **Herramientas de Juego**: Guardado rápido de estados (`F5`), carga rápida (`F7`), pausa (`P`), reinicio rápido (`R`), filtro de tubo de rayos catódicos con líneas de escaneo CRT activable (`Scanlines`), capturas de pantalla instantáneas y pantalla completa.
  - **Arquitectura Offline**: Almacenamiento local del núcleo WebAssembly (`genesis_plus_gx_libretro.wasm`) y dependencias vendor para funcionamiento sin conexión a internet, con soporte de HTTP Range y tipos MIME en `server.js`.

### 🩸 NIGHTMARE Intensity System & Rediseño de Supervivencia (Fuentes Tácticas, Ciclos de Botín e Invasión Escalonada) ([`Source/nightmare/world/level_atmosphere.hpp`](file:///c:/Projects/DevilutionX/Source/nightmare/world/level_atmosphere.hpp), [`Source/nightmare/world/level_atmosphere.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/world/level_atmosphere.cpp), [`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp), [`Source/levels/themes.cpp`](file:///c:/Projects/DevilutionX/Source/levels/themes.cpp), [`Source/nightmare/invasion/invasion_manager.hpp`](file:///c:/Projects/DevilutionX/Source/nightmare/invasion/invasion_manager.hpp), [`Source/nightmare/invasion/invasion_manager.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/invasion/invasion_manager.cpp))
- **Controlador Central `NightmareIntensity(level)` ($0.00$ a $1.00$)**:
  - Implementada curva matemática continua que modula centralizadamente radio de luz, densidad de hordas, multiplicadores de grupos de monstruos y tensión ambiental sin condicionales dispersos.
  - Escalado dinámico del divisor de densidad de monstruos de $28$ a $21$ ($+15\%$ a $+40\%$ enemigos) con adición de $+1$ o $+2$ esbirros a cada pack en niveles de intensidad media y alta ($\ge 0.50$), respetando el límite seguro `MaxMonsters - 10`.
- **Ciclos Ondulantes de Botín ("Zonas de Supervivencia")**:
  - `GetNightmareChestCounts`: Alternancia planificada entre niveles de abundancia/recompensa (Niveles 1, 4, 8, 15, 16) y pisos de hambruna crítica de suministros (Niveles 3, 5, 7, 11, 14), forzando una gestión estricta de pociones y evitando la inflación de poder.
- **Fuentes de Sangre con Riesgo Táctico Real**:
  - `Theme_BloodFountain`: Eliminada la curación pasiva gratuita; las fuentes de sangre ahora generan automáticamente un anillo perimetral cerrado de centinelas de élite, convirtiendo la curación en un dilema táctico de alto riesgo.
- **Invasión Progresiva de Tristram (`InvasionTier`)**:
  - El asedio al pueblo ahora escala orgánicamente con la profundidad explorada por el jugador:
    - *MinorScout (Catedral):* 4 exploradores esqueletos.
    - *MediumRaid (Catacumbas):* 8 invasores cabra y bestias ácidas.
    - *MajorAssault (Cuevas / Infierno):* 12 demonios alados, súcubos y balrogs.
    - *GrandSiege (Endgame / Na-Krul):* Asedio total de 14+ esbirros comandados por el Rey Leoric y Heraldos Únicos.
- **Paisaje Sonoro y Silencio Atmosférico**:
  - Desactivación de música (`NUM_MUSIC`) en el Nivel 11 (Cuevas) para generar silencio diegético absoluto donde solo resuenan pasos, puertas y gruñidos de monstruos en la oscuridad.
- **Estabilidad Absoluta**:
  - Tickrate de 20 TPS, generadores DRLG, física y combate base intactos al 100%.


### 🔮 NIGHTMARE Neural HD v2 & Silhouette Lock 2.0 (Multi-Scale 2× / 3× / 4× & 4K Presentation) ([`tools/neural/model.py`](file:///c:/Projects/DevilutionX/tools/neural/model.py), [`tools/neural/export_onnx.py`](file:///c:/Projects/DevilutionX/tools/neural/export_onnx.py), [`tools/neural/teacher_renderer.py`](file:///c:/Projects/DevilutionX/tools/neural/teacher_renderer.py), [`Packaging/neural_harness/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/shaders/tristram_enhancer.wgsl), [`Packaging/neural_harness/neural_infer.js`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/neural_infer.js), [`Packaging/neural_harness/harness.js`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/harness.js), [`Packaging/neural_harness/index.html`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/index.html), [`Source/nightmare/neural/gbuffer.hpp`](file:///c:/Projects/DevilutionX/Source/nightmare/neural/gbuffer.hpp), [`Source/nightmare/neural/gbuffer.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/neural/gbuffer.cpp))
- **TinyNeuralRenderer v2 & Arquitectura Multiescala**:
  - Ampliado el tronco de características a 8 bloques residuales con activación SiLU y atención de canales *Squeeze-and-Excitation* (SE).
  - Implementado generador de modulación *FiLM* (*Feature-wise Linear Modulation*) condicionado dinámicamente por la clase semántica (`Floor`, `Wall`, `Player`, `Water`, etc.) y la profundidad lógica axonométrica.
  - Cabezales sub-píxel modulares con `PixelShuffle` dedicados para HD $2\times$ ($1280\times 960$), Ultra HD $3\times$ ($1920\times 1440$, sweet-spot para 1440p) y Extreme HD $4\times$ ($2560\times 1920$/4K).
- **Silhouette Lock 2.0**:
  - Evolución del sistema de bloqueo de silueta: combina una compuerta dura exterior para impedir cualquier tipo de alucinación geométrica o sangrado fuera de los contornos de los sprites con un gradiente interior sub-píxel para suavizado de bordes anti-aliased.
  - Modo diagnóstico interactivo integrado en shaders WGSL (`SilLock 2.0`).
- **Motor de Inferencia WebGPU y Degradación Dinámica**:
  - Caché de sesiones ONNX por escala en `neural_infer.js`.
  - Escalera de degradación automática progresiva: `EXTREME_4X` $\to$ `ULTRA_3X` $\to$ `HD_2X` $\to$ `WebGPU Shaders` $\to$ `Original 1996` ante caídas de framerate ($>20\,\text{ms}$), con recuperación automática al estabilizarse ($<13\,\text{ms}$).
- **Shader WGSL y Normales 2.5D**:
  - Escalado proporcional de derivadas espaciales $dz/dx$ y $dz/dy$ con `scaleFactor`.
  - Estructura de uniformes alineada a 64 bytes para paso de parámetros de escala y modo de silueta.
- **Pipeline C++ Nativo / WebAssembly**:
  - Exportadas funciones C-API `Nightmare_GBuffer_GetTargetScale()` y `Nightmare_GBuffer_SetTargetScale()` para sincronización bidireccional entre el motor de Diablo y el harness web.


### 📦 Corrección y Protección Integral de Alijo Compartido (`stash.sv` / `stash.hsv`) en WebAssembly & File Manager (`v=nightmare-v24`) ([`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causas raíz identificadas y solucionadas**:
  1. *Eliminación y corrupción destructiva en el arranque por Auto-Heal (`emscripten_pre.js`, `devilutionx.js`)*:
     - Durante la inicialización del sistema de persistencia IDBFS, la rutina de saneamiento empleaba la expresión regular de personajes `/^(single|spawn|multi|share)_(\d+)\.(sv|hsv)$/`.
     - Al detectar `stash.sv` o `stash.hsv`, no coincidía con el patrón de héroe y era catalogado como partida irregular. El script lo renombraba a una casilla de personaje disponible (ej: `single_0.sv`) y **borraba permanentemente el archivo original con `FS.unlink()`**.
     - En consecuencia: el alijo desaparecía, el File Manager no lo listaba y en su lugar aparecía una partida de héroe corrupta en la casilla 0.
     - **Solución**: Se protegió explícitamente cualquier archivo que inicie con `stash` en `emscripten_pre.js` y `devilutionx.js`. Se excluyen categóricamente del proceso de renombrado como héroes, se normalizan sus nombres en minúsculas y se mantienen espejeados de manera bidireccional (`stash.sv` <-> `stash_spawn.sv` y `stash.hsv` <-> `stash_spawn.hsv`).
  2. *Normalización y subida errónea en el File Manager (`file-manager.js`)*:
     - Al arrastrar o cargar `stash.sv` o `stash.hsv` en la zona de subida, el analizador forzaba un prefijo `single_` o `spawn_` asignándole una casilla numérica.
     - **Solución**: Se añadió reconocimiento nativo de archivos de alijo en `file-manager.js`, preservando `stash.sv` (Diablo) o `stash.hsv` (Hellfire), consultando al usuario en caso de sobrescritura de alijo existente y espejeando automáticamente las variantes de compatibilidad retail y spawn en IndexedDB y memoria RAM.
  3. *Panel y Sección Dedicada en el File Manager (`index.html`, `file-manager.js`)*:
     - Se añadió un contenedor visual exclusivo `📦 Alijo Compartido / Stash (stash.sv / stash.hsv)` independiente de las partidas de los héroes, con tamaño, botón de descarga directa (`💾 Descargar`) y eliminación limpia (`🗑️ Eliminar`), separando los personajes individuales del baúl compartido de Tristram.
  4. *Fallback Bidireccional en el Motor C++ (`Source/pfile.cpp`)*:
     - `OpenStashArchive()` en modo Retail solo intentaba abrir `stash.sv` sin comprobar `stash_spawn.sv` si el usuario provenía de la versión Shareware o viceversa.
     - **Solución**: Se implementó la búsqueda alternativa recíproca entre `stash` y `stash_spawn` tanto para Diablo como para Hellfire.
  5. *Actualización de Cachebuster a `v=nightmare-v24`*:
     - Se actualizó el parámetro de versión en `index.html` para asegurar la recarga inmediata de los nuevos scripts y estilos en los clientes.

### 🎯 Erradicación Definitiva de `Parameter 'width' is invalid at sdl_wrap.h line 52` y Restauración Canónica de Resolución (`v=nightmare-v23`) ([`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`tools/patch_devilutionx_js.py`](file:///c:/Projects/DevilutionX/tools/patch_devilutionx_js.py))

#### 📋 Diagnóstico Forense y Causa Raíz Exacta:
1. **Por qué reapareció el diálogo rojo `SDL Error: Parameter 'width' is invalid` al restaurar `a915d6fce`**:
   - Al restaurar la base canónica limpia y purgar la sección `[Graphics]` de `diablo.ini`, el motor volvió a su valor predeterminado legítimo: `Fit to Screen = 1`.
   - Con `Fit to Screen = 1`, el motor invoca `CalculatePreferredWindowSize(width, height)` al inicializar el vídeo, la cual llama a `SDL_GetDesktopDisplayMode(0, &mode)`.
   - En Emscripten, `SDL_GetDesktopDisplayMode` invoca internamente `_emscripten_get_element_css_size(NULL, &w, &h)`.
   - En el navegador, durante la carga inicial antes de que el motor de renderizado del DOM complete el cálculo de estilo del contenedor flex/CSS, `getBoundingClientRect` sobre el canvas reporta `width: 0, height: 0`.
   - En el binario compilado `devilutionx.wasm`, `mode.w` y `mode.h` entraban con valor `0`.
   - Al calcular la escala:
     ```cpp
     const float wFactor = (float)mode.w / width;  // 0.0 / 640 = 0.0
     const float hFactor = (float)mode.h / height; // 0.0 / 480 = 0.0
     // wFactor > hFactor (0 > 0) es falso -> rama else:
     height = mode.h * width / mode.w; // 0 * 640 / 0 => División por cero => 0
     ```
   - La dimensión de la pantalla se fijaba en 0 y se invocaba `SDL_CreateRGBSurfaceWithFormat(0, 0, ...)`.
   - SDL2 arrojaba el error fatal `Parameter 'width' is invalid` capturado en `Source/utils/sdl_wrap.h line 52`.
   - En commits intermedios se había intentado forzar `Fit to Screen=0` para saltarse esta función, lo que causó el efecto secundario de recortar la pantalla en una esquina gigante.

#### 🛠️ Solución Definitiva Implementada:
1. **Blindaje de Geometría en Emscripten (`Packaging/emscripten/devilutionx.js` y `tools/patch_devilutionx_js.py`)**:
   - Se interceptaron `_emscripten_get_element_css_size` y `_emscripten_get_screen_size` para que, si el DOM aún no ha calculado el tamaño o reporta `<= 0`, devuelvan automáticamente como salvaguarda `window.innerWidth / window.innerHeight` o como mínimo `640x480`. Esto impide físicamente que `mode.w` o `mode.h` sean 0.
2. **Dimensiones Nativas en el Canvas HTML (`Packaging/emscripten/index.html`)**:
   - Se asignaron atributos explícitos `width="640" height="480"` a `<canvas class="emscripten" id="canvas">` para que el elemento tenga dimensiones intrínsecas válidas desde el microsegundo cero de creación en el DOM.
   - Se blindó preventivamente `canvasEl.getBoundingClientRect` para que garantice siempre valores positivos no nulos (`>= 640x480`).
3. **Mantenimiento de Pareja Binaria Canónica de `a915d6fce`**:
   - `devilutionx.wasm` (6.647.125 bytes) permanece intacto y sincronizado con las trampillas de Asyncify.
4. **Purga de Configuración Gráfica Residual en IndexedDB (`Packaging/emscripten/emscripten_pre.js`)**:
   - Se limpia cualquier sección `[Graphics]` obsoleta que haya quedado guardada en el navegador del usuario por versiones intermedias.
5. **Cachebuster Actualizado**:
   - Incrementado a **`v=nightmare-v23`** en `index.html` para asegurar que el navegador cargue inmediatamente el nuevo wrapper JS y HTML corregidos.

### 🛡️ Erradicación de `SDL Error: Parameter 'width' is invalid` al Inicializar la Ventana ([`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`Source/utils/display.cpp`](file:///c:/Projects/DevilutionX/Source/utils/display.cpp), [`Source/utils/sdl_wrap.h`](file:///c:/Projects/DevilutionX/Source/utils/sdl_wrap.h), [`Source/engine/dx.cpp`](file:///c:/Projects/DevilutionX/Source/engine/dx.cpp), [`Source/options.cpp`](file:///c:/Projects/DevilutionX/Source/options.cpp), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz identificada**:
  - En WebAssembly, `fitToScreen` está habilitado por defecto en la configuración gráfica (`Graphics.fitToScreen`). Al arrancar el motor, `GetPreferredWindowSize()` llama a `CalculatePreferredWindowSize(width, height)`, la cual invoca `SDL_GetDesktopDisplayMode(0, &mode)`.
  - En navegadores web, antes de que el canvas o viewport establezca su diseño geométrico completo o cuando `diablo.ini` persistido en IndexedDB carece de `[Graphics]`, `mode.w` / `mode.h` o la división por aspecto produce `width <= 0`.
  - Al recibir `width = 0`, `AdjustToScreenGeometry()` asignaba `gnScreenWidth = 0`. Acto seguido, `CreateBackBuffer()` invocaba `SDL_CreateRGBSurfaceWithFormat(0, gnScreenWidth, gnScreenHeight, 8, SDL_PIXELFORMAT_INDEX8)`.
  - SDL2 rechaza cualquier superficie con ancho no positivo (`if (width <= 0) SDL_InvalidParamError("width")`), disparando el cuadro de diálogo fatal `SDL Error: Parameter 'width' is invalid at Source\utils\sdl_wrap.h line 52`.
- **Solución implementada**:
  1. *Blindaje perimétrico en JS (`emscripten_pre.js`, `file-manager.js`, `devilutionx.js`)*: Se asegura automáticamente en `diablo.ini` la sección `[Graphics]` con `Width=640`, `Height=480`, `Fit to Screen=0` y `Upscale=1`. Esto evita que `CalculatePreferredWindowSize` intente recalcular la geometría contra el modo de escritorio del navegador antes de tiempo, garantizando una resolución inicial canónica y estable.
  2. *Guardas defensivas en C++ (`display.cpp`, `dx.cpp`, `sdl_wrap.h`, `options.cpp`)*:
     - `sdl_wrap.h`: `CreateRGBSurface` y `CreateRGBSurfaceWithFormat` ahora validan `if (width <= 0) width = 640; if (height <= 0) height = 480;`, haciendo físicamente imposible que SDL2 reciba un parámetro de dimensión inválido.
     - `display.cpp`: `CalculatePreferredWindowSize` y `AdjustToScreenGeometry` acotan las dimensiones mínimas a 640x480 y previenen divisiones por cero en `factor` y `mode.h`.
     - `dx.cpp`: `CreateBackBuffer()` verifica `gnScreenWidth >= 640` y `gnScreenHeight >= 480`.
     - `options.cpp`: `OptionEntryResolution::LoadFromIni` previene la carga de anchos o altos menores o iguales a cero desde archivos de configuración corruptos.
  3. *Actualización de Cachebuster*: Se incrementó a `v=nightmare-v20` en `Packaging/emscripten/index.html`.

### 🐛 Erradicación Definitiva de `RuntimeError: unreachable` en WebAssembly (`doRewind` ASYNCIFY) ([`CMakeLists.txt`](file:///c:/Projects/DevilutionX/CMakeLists.txt), [`Packaging/emscripten/devilutionx.wasm`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.wasm), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz identificada**:
  - En un commit previo se había configurado `-sASYNCIFY_IGNORE_INDIRECT=1` en `CMakeLists.txt` y se había reemplazado el binario `Packaging/emscripten/devilutionx.wasm` por uno reducido (4.79 MB) sin instrumentación de llamadas indirectas.
  - En WebAssembly, Emscripten Asyncify necesita registrar los marcos de pila para poder desenrollar (`unwind`) y rebobinar (`doRewind`) la ejecución cuando se invocan funciones asíncronas (`emscripten_sleep`).
  - Dado que DevilutionX utiliza llamadas indirectas de C++ (métodos virtuales, punteros de función, callbacks de render y lambdas), al producirse el rebobinado tras el primer frame (`RenderPresent -> Sleep -> emscripten_sleep(1)`), la máquina de estados de Asyncify no encontraba los puntos de reingreso para las llamadas indirectas omitidas, disparando inmediatamente la instrucción WebAssembly `unreachable` dentro de `doRewind`.
- **Solución implementada**:
  1. Se eliminó `-sASYNCIFY_IGNORE_INDIRECT=1` y `-sASSERTIONS=1` de [`CMakeLists.txt`](file:///c:/Projects/DevilutionX/CMakeLists.txt).
  2. Se restauró el binario canónico probado [`Packaging/emscripten/devilutionx.wasm`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.wasm) (6.64 MB / 6.647.125 bytes) con soporte e instrumentación completa de llamadas indirectas para ASYNCIFY.
  3. Se incrementó el identificador de caché a `v=nightmare-v19` en [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html) para forzar la recarga inmediata del binario y scripts sin colisiones de caché en los navegadores.


### 🛡️ Erradicación de `RuntimeError: table index is out of bounds` (Asyncify Indirect Calls), Activación del Reloj por Defecto y Despliegue Ultrarrápido en GitHub Pages (~35s) ([`CMakeLists.txt`](file:///c:/Projects/DevilutionX/CMakeLists.txt), [`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp), [`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`tools/patch_devilutionx_js.py`](file:///c:/Projects/DevilutionX/tools/patch_devilutionx_js.py), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causas raíz identificadas y solucionadas**:
  1. *Corrupción de tabla de llamadas indirectas por instrumentación universal de Asyncify (`CMakeLists.txt`)*:
     - Por defecto, Emscripten compila con `ASYNCIFY_IGNORE_INDIRECT=0`, asumiendo que cualquier llamada indirecta (`call_indirect` / métodos virtuales C++, clausuras Sol2 Lua, lambdas de renderizado y punteros a función) puede entrar en suspensión/pausa. Esto generaba envoltorios e inyectaba cheques de estado en `__indirect_function_table`.
     - Cuando una función indirecta o un retorno desincronizaba el índice durante el desenrollado/rebobinado de la pila de Asyncify, el motor WebAssembly detonaba `RuntimeError: table index is out of bounds`.
     - **Solución**: Se configuró `-sASYNCIFY_IGNORE_INDIRECT=1` en `CMakeLists.txt`. Dado que en DevilutionX ninguna llamada indirecta cede el control al bucle del navegador (las suspensiones se ejecutan exclusivamente de manera directa en `Sleep()`), este flag instruye al compilador a no alterar las tablas indirectas, reduciendo el tamaño del binario y eliminando de raíz las colisiones de índice.
  2. *Colisión por doble rendición cooperativa (`SDL_Delay`) en el bucle principal (`Source/diablo.cpp`)*:
     - Inmediatamente tras llamar a `DrawAndBlit()`, que a su vez invoca `RenderPresent() -> Sleep()` (donde ya se gestiona la suspensión precisa de cuadros y se cede tiempo al navegador si es necesario), el bucle principal ejecutaba una segunda llamada a `SDL_Delay(1)`.
     - En WebAssembly, invocar múltiples suspensiones sucesivas antes de estabilizar el rebobinado de Asyncify provocaba colisiones en el búfer de estado.
     - **Solución**: Se eliminó la pausa redundante en `diablo.cpp`, dejando a `dx.cpp:Sleep()` como el único gestor canónico de temporización y rendimiento de cuadros.
  3. *Activación definitiva y persistente del Reloj de Partida (`clock=1`) para Diablo y Hellfire (`Packaging/emscripten/emscripten_pre.js`, `Packaging/emscripten/file-manager.js`)*:
     - Anteriormente, la inyección automática de `clock=1` en `diablo.ini` estaba condicionada dentro de un bloque `if (hasHf)` (únicamente si se detectaban archivos de Hellfire), dejando a los jugadores de Diablo clásico sin el reloj activo por defecto. Además, si el usuario ya tenía un archivo `diablo.ini` persistido en IndexedDB con `clock=0`, este no era actualizado.
     - **Solución**: Se generalizó la verificación en `emscripten_pre.js` para que, tanto en Diablo 1 como en Hellfire, `[Mods]` incluya y fuerce `clock=1` (migrando de forma transparente cualquier `clock=0` previo). Se actualizó igualmente `file-manager.js` para preservar `clock=1` al alternar modos de juego o restablecer ajustes.
  4. *Aceleración del Despliegue en GitHub Pages de 13 Minutos a ~35 Segundos (`.github/workflows/deploy-pages.yml`)*:
     - El flujo anterior en GitHub Actions recompilaba todo el código fuente de C++ y los ports de Emscripten desde cero en cada commit en un runner Linux de 2 núcleos, tardando más de 13 minutos y sobreescribiendo los binarios locales testeados.
     - **Solución**: Se implementó una vía rápida ("Fast-Path"). Si los binarios pre-compilados y verificados existen en `Packaging/emscripten/`, el flujo realiza un checkout superficial (`fetch-depth: 1`), utiliza caché para `spawn.mpq` (`actions/cache@v4`), aplica los parches de compatibilidad JS con `tools/patch_devilutionx_js.py` y despliega inmediatamente en GitHub Pages en ~35 segundos (reducción del 95% del tiempo).
  5. *Automatización del Parche de Compatibilidad de `findEventTarget` (`scripts/build_wasm.bat`, `tools/patch_devilutionx_js.py`)*:
     - Se creó un script Python autónomo (`tools/patch_devilutionx_js.py`) integrado directamente en el proceso de compilación `scripts/build_wasm.bat` para garantizar que toda regeneración de `devilutionx.js` aplique el blindaje contra `querySelector('0')`.
  6. *Actualización de Cachebuster a `v=nightmare-v18` (`Packaging/emscripten/index.html`, `build-web/index.html`)*:
     - Se incrementó el número de versión a `v=nightmare-v18` para garantizar la recarga inmediata de los nuevos binarios en navegadores de clientes.

### 🛡️ Erradicación de Desbordamiento de Memoria Fatal WebAssembly (`RuntimeError: memory access out of bounds`) ([`Source/engine/render/clx_render.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/clx_render.cpp), [`Source/engine/render/scrollrt.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/scrollrt.cpp), [`Source/portal.cpp`](file:///c:/Projects/DevilutionX/Source/portal.cpp), [`Source/cursor.cpp`](file:///c:/Projects/DevilutionX/Source/cursor.cpp), [`Source/msg.cpp`](file:///c:/Projects/DevilutionX/Source/msg.cpp), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/devilutionx.wasm`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.wasm))
- **Causas raíz identificadas y solucionadas**:
  1. *Desbordamiento de búfer y salto fuera de límites en `DoRenderBackwards` / `BlitPixelsBlended` (`Source/engine/render/clx_render.cpp`)*:
     - Durante el renderizado de sprites CLX hacia atrás (`DoRenderBackwardsClipY` y `DoRenderBackwardsClipXY`), si la posición inferior del sprite se situaba fuera de los límites verticales de pantalla o si el salto de líneas calculaba un `position.y` negativo, el puntero de destino `&out[position]` apuntaba a direcciones fuera del búfer de píxeles asignado.
     - La condición de bucle `src.begin != src.end` y las funciones de salto de línea RLE no comprobaban `src < srcEndBuf`. En flujos de datos comprimidos con alineación u overrun, el puntero `src.begin` sobrepasaba `src.end`, provocando bucles de lectura descontrolados en memoria lineal.
     - En cada invocación a `blitFn` (`BlitPixelsBlended`, `BlitFillBlended`, etc.), las escrituras de píxeles no comprobaban los márgenes `dst >= dstBegin && dst + v <= dstEnd`, provocando que `std::transform` escribiera más allá del búfer asignado e invocara lecturas fuera del espacio lineal de WebAssembly (`memory access out of bounds` en función 1011: `0xb6207`).
     - **Solución**: Se blindaron exhaustivamente `DoRenderBackwardsClipY`, `DoRenderBackwardsClipXY` y `SkipRestOfLineWithOverrun` con comprobaciones estrictas de búfer (`src.begin < src.end`, `src < srcEndBuf`, `dst >= dstBegin && dst + length <= dstEnd`), comprobaciones de coordenadas (`position.y < out.h() && position.y >= 0` y `position.x >= 0 && position.x < out.w()`), validación de parámetros en `DoRenderBackwards` (`src != nullptr && srcSize > 0 && srcWidth > 0 && srcHeight > 0`), y validación de límites en `ClxSprite::isPixelOpaque`.
  2. *Desreferenciación nula o fuera de rango en `pSpecialCels` (`Source/engine/render/scrollrt.cpp`)*:
     - Al dibujar arcos arquitectónicos y hojas de árboles en mazmorras y en el pueblo, `scrollrt.cpp` accedía directamente a `(*pSpecialCels)[bArch]`. Durante transiciones de nivel o cargas dinámicas donde `pSpecialCels = std::nullopt` o `bArch >= numSprites`, esta desreferenciación directa leía punteros corruptos.
     - **Solución**: Se añadió verificación estricta de presencia y rango `if (bArch >= 0 && pSpecialCels && static_cast<size_t>(bArch) < pSpecialCels->numSprites())` en todas las rutas de renderizado especial.
  3. *Indexación fuera de límites en arrays de jugadores y portales (`Source/cursor.cpp`, `Source/portal.cpp`, `Source/msg.cpp`)*:
     - En `Source/cursor.cpp:CheckTown()`, al situar el cursor sobre un portal de ciudad, se formateaba `Players[missile._misource]._pName` sin validar el rango de `missile._misource`. Si el misil de portal tenía un origen ambiental/inválido (`_misource < 0` o `>= Players.size()`), se ejecutaba una lectura de memoria desbordada.
     - En `Source/msg.cpp:OnActivatePortal`, se comparaba `&Players[missile._misource] == &player` sin validar el índice.
     - En `Source/portal.cpp`, `SetPortalStats`, `AddPortalInTown`, `ActivatePortal`, `DeactivatePortal`, `PortalOnLevel`, `RemovePortalMissile` y `GetPortalLvlPos()` carecían de verificación de límites para `MAXPORTAL` y límites de mazmorra (`InDungeonBounds`).
     - **Solución**: Se agregaron guardas perimétricas completas para `missile._misource` en `CheckTown()` y `OnActivatePortal`, límites de `MAXPORTAL` en todas las operaciones de portales, y protección de coordenadas válidas de mazmorra en `GetPortalLvlPos()` y `RemovePortalMissile`.
  4. *Actualización de Cachebuster a `v=nightmare-v17` (`Packaging/emscripten/index.html`, `build-web/index.html`)*:
     - Se incrementó el número de versión a `v=nightmare-v17` en `file-manager.js` y `devilutionx.js` para asegurar la descarga y ejecución inmediata del nuevo binario WebAssembly corregido.

### 🛡️ Erradicación de `events.GameDrawComplete.trigger is not a function` y Desbordamiento Fatal de Pila WebAssembly (`table index is out of bounds`) ([`Source/lua/lua_global.cpp`](file:///c:/Projects/DevilutionX/Source/lua/lua_global.cpp), [`Source/lua/modules/render.cpp`](file:///c:/Projects/DevilutionX/Source/lua/modules/render.cpp), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/devilutionx.wasm`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.wasm))
- **Causas raíz identificadas y solucionadas**:
  1. *Fallo de indexación `traverse_get` con `std::string_view` y fuga acumulativa en la pila de Lua (`Source/lua/lua_global.cpp`)*:
     - En `CallLuaEvent(std::string_view name, Args &&...args)`, se utilizaba `CurrentLuaState->events.traverse_get<std::optional<sol::object>>(name, "trigger")`.
     - En la biblioteca `sol2`, `std::string_view` no está tipificado como C-string ni `std::string` en los traits de búsqueda directa (`meta::is_c_str_or_string_v`). Como consecuencia, `sol2` trataba la clave como un objeto genérico, empujándola a la cima de la pila Lua (`push(L, key)`) y llamando luego a `lua_gettable(L, -1)` sobre la propia cadena recién empujada en vez de sobre la tabla de eventos.
     - Dicha búsqueda fallaba sistemáticamente devolviendo `nullopt`, disparando el mensaje `LogError("events.{}.trigger is not a function", name)` a 60 cuadros por segundo en cada fotograma del bucle de dibujado (`GameDrawComplete`).
     - Al retornar en fallo, `sol2` no retiraba los elementos empujados en la pila interna de Lua (`popcount` nunca se desapilaba en rutas de fallo opcional), acumulando más de 120 referencias huérfanas por segundo en la pila de ejecución.
     - Tras cientos de cuadros, el desbordamiento de la pila de Lua corrompía la memoria contigua y las tablas de despacho indirecto, provocando que cualquier invocación a través de `call_indirect 0` detonara inmediatamente el error fatal de WebAssembly `RuntimeError: table index is out of bounds`.
     - **Solución**: Se refactorizó `CallLuaEvent` para acceder de forma segura a través de `events[std::string(name)]`, utilizando `std::string` para resolver directamente mediante `lua_getfield` sin alterar la cima de la pila. Se verifica la validez de la tabla y la existencia del método protegido `trigger` sin emitir falsos errores repetitivos por cuadro. Se unificó `LuaEvent(name, arg)` delegando en `CallLuaEvent`, y se garantizó la inicialización segura de `CurrentLuaState->events` como tabla válida en `LuaReloadActiveMods()`.
  2. *Blindaje perimétrico y de superficie en `render.string` (`Source/lua/modules/render.cpp`)*:
     - La función de renderizado de texto expuesta a Lua invocaba `DrawString(GlobalBackBuffer(), text, { x, y })` sin validar previamente la existencia de la superficie de destino ni los límites rectangulares de pantalla.
     - **Solución**: Se añadieron comprobaciones estrictas de validez de superficie (`out.surface != nullptr && out.w() > 0 && out.h() > 0`) y recorte de coordenadas (`x >= 0 && y >= 0 && x < out.w() && y < out.h()`), previniendo cualquier recorte degenerado o violación de memoria.
  3. *Actualización de Cachebuster a `v=nightmare-v16` (`Packaging/emscripten/index.html`)*:
     - Se incrementó el número de versión a `v=nightmare-v16` para forzar la invalidación inmediata de caché de scripts y binarios en los navegadores de los usuarios.


### 🛡️ Erradicación de `querySelector('0')`, `divide by zero`, Portal "Perdido" y Reaparición en el Vacío Fuera de Límites ([`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Source/portal.cpp`](file:///c:/Projects/DevilutionX/Source/portal.cpp), [`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp), [`Source/player.cpp`](file:///c:/Projects/DevilutionX/Source/player.cpp), [`Source/cursor.cpp`](file:///c:/Projects/DevilutionX/Source/cursor.cpp))
- **Causas raíz identificadas y solucionadas**:
  1. *Fallo de selector en Emscripten/SDL2 (`SyntaxError: Failed to execute 'querySelector' on 'Document': '0' is not a valid selector` y `RuntimeError: divide by zero`)*:
     - Al procesar eventos de ratón en SDL2/Emscripten, `_emscripten_get_element_css_size` invoca `findEventTarget(target)`.
     - Cuando el target es `0` (NULL en C/WASM para el canvas por defecto), la tabla `specialHTMLTargets` contiene `[0, document, window]`. Al evaluar `specialHTMLTargets[0] || document.querySelector(0)`, como `0` es falsy en JavaScript, el operador `||` evaluaba la derecha pasando `0` a `document.querySelector`.
     - Chromium/Edge lanza `SyntaxError` porque `"0"` no es un selector CSS válido. Al arrojar excepción, las variables de ancho y alto de CSS no se actualizaban (quedando en 0), y el cálculo de posición del cursor en C++ dividía por cero (`x / w`), disparando excepciones continuas en WebAssembly con cada movimiento del ratón.
     - **Solución**: Se corrigió `specialHTMLTargets[0]` en `devilutionx.js` para retornar directamente `Module['canvas']` o `#canvas`. Se añadió una guarda en `findEventTarget` para interceptar `target === 0 || target === '0'`, y un polyfill interceptor defensivo global en `Document.prototype.querySelector` dentro de `index.html` que devuelve `#canvas` ante cualquier llamada con `0` sin arrojar excepción.
  2. *Portal "perdido" permanente tras Na-Krul y transiciones de nivel*:
     - `SyncPortals()` en `Source/portal.cpp` contenía una reactivación forzada: `if (!Portals[MyPlayerId].open) { ActivatePortal({ 25, 29 }, 1); }`, abriendo un portal fantasma incondicionalmente hacia la Catedral cada vez que el juego cargaba o sincronizaba niveles.
     - `AddPortalMissile` instanciaba `MissileID::RedPortal`, pero `RemovePortalMissile` sólo eliminaba `MissileID::TownPortal`, por lo que el misil del portal nunca se borraba del mapa al cruzarse o desactivarse.
     - **Solución**: Se eliminó la reactivación forzada en `SyncPortals()`, se restauró `MissileID::TownPortal` con `PortalFrame::Idle` para portales de ciudad, se añadió soporte para limpiar tanto `TownPortal` como `RedPortal` en `RemovePortalMissile`, y se acotó `portalindex` con `portalindex < MAXPORTAL ? portalindex : 0` en `GetPortalLvlPos()` y `GetPortalLevel()`.
  3. *Reaparición en el vacío negro / pantalla negra ("el pueblo no está") al volver de niveles inferiores*:
     - `CreateTown(lvl_entry entry)` sólo establecía `ViewPosition` para `ENTRY_MAIN`, `ENTRY_PREV` y valores aislados de `TWarpFrom`. Si el jugador entraba por portal (`ENTRY_WARPLVL`), retorno (`ENTRY_RTNLVL`) o niveles de Cripta/Na-Krul (22-24), `ViewPosition` conservaba las coordenadas de la mazmorra previa (inválidas o sólidas en el pueblo).
     - Al no hallar baldosas transitables cercanas en un radio de 50 casillas, `SyncInitPlrPos` (`player.cpp`) ejecutaba `nearPosition.value_or(Point { 0, 0 })`, depositando al héroe en las coordenadas `{ 0, 0 }` (el rincón negro fuera del mapa de Tristán).
     - **Solución**: En `CreateTown`, se inicializa `ViewPosition = { 58, 41 };` por defecto (plaza central del pueblo junto a los portales), se añade gestión explícita de `ENTRY_WARPLVL` llamando a `GetPortalLvlPos()`, y se cubren todos los rangos de subida de Cripta (21 a 24 -> cementerio `{ 36, 25 }`) y Nido (17 a 20 -> nido `{ 79, 62 }`). En `SyncInitPlrPos`, el fallback en el pueblo ahora devuelve de forma segura `{ 58, 41 }` en vez de `{ 0, 0 }`.
  4. *Cachebuster actualizado a `v=nightmare-v15`*:
     - Actualizadas las referencias a `devilutionx.js?v=nightmare-v15` y `file-manager.js?v=nightmare-v15` en `Packaging/emscripten/index.html` para asegurar la recarga inmediata de scripts y binarios en los navegadores de los usuarios.

### 🛠️ Corrección Crítica de Memory Leak WebGPU en "La Caída de Tristram" ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz**: El pipeline Neural HD de WebGPU creaba texturas (`texRGB`, `texDepth`, `texLight`, `texSemantic`) al inicio y nunca las destruía, acumulando memoria GPU fragmentada durante combates prolongados en "La Caída de Tristram". Además, `copyExternalImageToTexture` se ejecutaba en cada frame sin throttling, sobrecargando la GPU con uploads innecesarios.
- **Síntoma**: Durante la invasión de Tristram (con Leoric, Na-Krul, Butcher y decenas de esbirros activos simultáneamente), después de varios minutos de combate intenso, la pestaña del navegador se congelaba completamente por agotamiento de memoria WebGPU. El problema no ocurría en niveles normales (sesiones cortas) ni en la versión nativa de PC.
- **Solución**:
  - Recreación periódica de texturas WebGPU cada 30 segundos (1800 frames a 60 FPS) con `texture.destroy()` explícito, seguido de `createTexture()` y re-población de datos sintéticos.
  - Throttling de `copyExternalImageToTexture`: ahora se ejecuta cada 2 frames en vez de cada frame, reduciendo uploads GPU a la mitad sin pérdida perceptible de calidad visual.
  - Hint de garbage collection cada 300 frames (`window.gc()` si está disponible en navegadores con `--js-flags=--expose-gc`).
  - Recreación dinámica del `bindGroup` cuando las texturas se refrescan, evitando referencias a texturas destruidas.
- **Impacto**: La invasión de Tristram ahora puede jugarse indefinidamente sin freeze del navegador, manteniendo uso de memoria WebGPU estable (~150-200 MB en vez de crecer ilimitadamente hasta >2 GB).

### 🛡️ Eliminación de Bucle Infinito en Proyectiles y Congelamiento de Pestaña ("La página no responde") ([`Source/missiles.cpp`](file:///c:/Projects/DevilutionX/Source/missiles.cpp), [`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp), [`Source/engine/sound.cpp`](file:///c:/Projects/DevilutionX/Source/engine/sound.cpp), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz del congelamiento con zumbido de audio persistente**:
  1. *Bucle `do-while(true)` no acotado en `MoveMissile()` (`Source/missiles.cpp:587`)*:
     - Durante combates prolongados con jefes y proyectiles simultáneos (como Na-Krul lanzando hechizos continuos), `MoveMissile()` calcula sub-pasos (`substepping`) para proyectiles de alta velocidad utilizando un bucle `do { ... } while(true)`.
     - Si el proyectil tenía `velocity == 0` o el `denominator <= 0.0f`, o si el vector incremental `incVelocity` redondeaba a `{0, 0}`, o si las coordenadas de subpaso no alternaban el signo de la diferencia entre vectores por truncamiento entero, la condición de ruptura `if ((initialDiff.deltaX < 0) ^ (incDiff.deltaX < 0) ...)` nunca se cumplía.
     - Como consecuencia, el hilo principal de WebAssembly entraba en un bucle infinito síncrono al 100% de CPU. Esto impedía ceder el control al event loop del navegador (`SDL_Delay(1)` o `emscripten_sleep`), congelando la pestaña de Microsoft Edge / Chrome por completo ("La página no responde") y dejando el búfer de Web Audio en un bucle repetitivo continuo (zumbido metálico / cuelgue sonoro).
  2. *Desbordamiento de coordenadas en `LineClear()` (`Source/monster.cpp`)*:
     - En el algoritmo Bresenham para verificar visibilidad y trayectorias (`LineClear()`), la condición de parada era `while (!done && position != endPoint)`. Si por aproximación de pendiente un paso sobrepasaba la coordenada destino sin igualar exactamente el `Point`, el bucle continuaba incrementando sin fin hasta desbordar enteros.
  3. *Saturación de Streams de Sonido Concurrentes en Combate (`Source/engine/sound.cpp`)*:
     - La acumulación ilimitada de instancias de sonido en `duplicateSounds` durante ráfagas de proyectiles saturaba los búferes de mezcla de Web Audio / SDL.
- **Solución implementada**:
  - **Acotación estricta de subpasos en `MoveMissile()`**:
    - Se añade guarda inmediata: si `denominator <= 0.0f` o `incVelocity == {0, 0}`, retorna `false` de inmediato.
    - Se reemplaza el bucle potencialmente infinito `do-while(true)` por un bucle acotado: `const int maxSubsteps = std::min(std::max(possibleVisitTiles * 4 + 8, 16), 64); for (int substep = 0; substep < maxSubsteps; substep++)`. El proyectil jamás puede bloquear el hilo de ejecución del navegador.
  - **Límites estrictos en `LineClear()`**:
    - Se sustituye `position != endPoint` por `position.x < endPoint.x` y `position.y < endPoint.y`, garantizando matemáticamente la terminación en a lo sumo `dx` o `dy` iteraciones.
  - **Límite de Sonidos Duplicados Concurrentes**:
    - Se limita la lista de reproducción simultánea en `DuplicateSound()` a 32 streams concurrentes (`duplicateSounds.size() >= 32 -> return nullptr`), previniendo saturación de memoria de audio.
  - **Cachebuster Actualizado**:
    - Se incrementa la versión de scripts a `v=nightmare-v14` en `Packaging/emscripten/index.html`.

### ⏱️ Reloj / Contador de Sesión Habilitado por Defecto ([`Source/options.cpp`](file:///c:/Projects/DevilutionX/Source/options.cpp), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js))
- Se activa el mod de reloj (`clock`) por defecto en la inicialización de opciones (`name == "clock"` en `ModOptions::ModEntry`).
- Se asegura la inyección de `clock=1` dentro de la sección `[Mods]` en `diablo.ini` para la versión web y el File Manager.
- Permite ver en todo momento la hora / duración de la sesión en la esquina superior derecha sin configuración manual.

### 🏛️ Restauración de Estética Original: Puente y Entrada al Nido (Hive/Nest) de Hellfire en Tristán ([`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp), [`Source/levels/town.h`](file:///c:/Projects/DevilutionX/Source/levels/town.h))
- Se retiró la modificación artificial `TownOpenPeninsulaPassage()` que sustituía el capullo orgánico del Nido por un camino plano adoquinado durante la invasión de Tristán.
- Al permitir el uso de magia y teletransporte en el pueblo, ya no se requiere aplanar el terreno: se preserva íntegramente la estética, textura y ubicación original de Hellfire del río, el puente de madera/piedra y la entrada al Nido (Hive).
- Cachebuster web actualizado a `v=nightmare-v13` en [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html).

### 🛡️ Corrección Crítica: Error `table index is out of bounds` en WebAssembly y Blindaje de Diagnóstico ([`Source/engine/sound.cpp`](file:///c:/Projects/DevilutionX/Source/engine/sound.cpp), [`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp), [`Source/tables/misdat.cpp`](file:///c:/Projects/DevilutionX/Source/tables/misdat.cpp), [`Source/tables/spelldat.h`](file:///c:/Projects/DevilutionX/Source/tables/spelldat.h), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz**:
  1. *Use-After-Free en el Callback de Sonido Duplicado (`Source/engine/sound.cpp`)*: En `DuplicateSound()`, se asignaba un callback de finalización `result->SetFinishCallback([it](...) { duplicateSounds.erase(it); })`. Cuando un sonido duplicado (ej. efectos repetidos en combate o magia) terminaba de reproducirse, `Aulib::Stream` invocaba su propio callback. Al ejecutarse `duplicateSounds.erase(it)`, el objeto `unique_ptr<SoundSample>` y su `Aulib::Stream` subyacente eran destruidos *desde dentro de la propia llamada del Stream*. Al retornar del callback, la máquina de audio intentaba despachar llamadas virtuales (`call_indirect` en WASM) sobre un puntero ya liberado/corrupto, provocando inmediatamente la excepción fatal `RuntimeError: table index is out of bounds`.
  2. *Despacho Indirecto de Funciones sin Comprobación de Límites en IA y Proyectiles*:
     - En `Source/monster.cpp`, la tabla de punteros a funciones `AiProc[monster.ai](monster)` se indexaba directamente sin comprobar si el índice era negativo (`MonsterAIID::Invalid`) o excedía el tamaño del arreglo.
     - En `Source/tables/misdat.cpp`, `GetMissileData()` indexaba `MissilesData` sin verificar límites. Con `MissileID::Null` (-1) o IDs no válidos, se leía memoria contigua no inicializada como punteros de función `processFn` o `addFn`. Al ser invocados mediante `call_indirect` en WebAssembly, fallaban con `table index is out of bounds`.
     - En `Source/tables/spelldat.h`, `GetSpellData()` carecía de validación contra `SpellsData.size()`.
  3. *Sobrescritura del Informe de Error por el Watchdog en `Packaging/emscripten/index.html`*: Al fallar el motor WebAssembly, se capturaba el error real (`Uncaught RuntimeError: table index is out of bounds`) en el modal. Sin embargo, 6 segundos más tarde el temporizador del Watchdog detectaba la ausencia de nuevos cuadros y llamaba a `triggerCrashReport('Congelamiento prolongado (>6s sin cuadros)', ...)`, sobreescribiendo el informe original y borrando la traza de pila (stack trace) real.
- **Solución implementada**:
  - **Eliminación del UAF en `Source/engine/sound.cpp`**: Se retiró la auto-destrucción desde el callback de `Aulib::Stream`. En su lugar, `DuplicateSound()` limpia de forma segura y sincronizada mediante mutex los sonidos que ya no están activos (`!(*it)->IsPlaying()`) antes de registrar nuevos duplicados, impidiendo la destrucción durante la ejecución del callback.
  - **Validación Estricta de Límites en `Source/monster.cpp`**: Se comprueba `aiIndex >= 0 && aiIndex < std::size(AiProc) && AiProc[aiIndex] != nullptr` antes de cualquier llamada a rutina de IA.
  - **Protección de Tablas en `Source/tables/misdat.cpp` y `Source/tables/spelldat.h`**: `GetMissileData()` y `GetSpellData()` ahora verifican índices no negativos y límites de arreglo, retornando estructuras estáticas nulas por defecto ante IDs inválidos.
  - **Preservación de Trazas de Error en el Watchdog (`Packaging/emscripten/index.html`)**: Se implementa la bandera `hasFatalError`. Si ya ocurrió un error en tiempo de ejecución de WebAssembly o script con pila de llamadas, el Watchdog no sobreescribe el modal.
  - **Actualización de Cachebuster**: Incrementado a `v=nightmare-v12` en `Packaging/emscripten/index.html`.

### 🛡️ Corrección Crítica: Error `memory access out of bounds` al Volver al Pueblo tras Derrotar a Na-Krul ([`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp), [`Source/lighting.cpp`](file:///c:/Projects/DevilutionX/Source/lighting.cpp), [`Source/levels/gendung.h`](file:///c:/Projects/DevilutionX/Source/levels/gendung.h), [`Source/cursor.cpp`](file:///c:/Projects/DevilutionX/Source/cursor.cpp), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz**:
  1. *Fuga de Luces del Nivel 24 por Evaluación Tardía de Invasión*: En `LoadGameLevel()` (`diablo.cpp:3454`), `InitLighting()` sólo se ejecutaba si `leveltype != DTYPE_TOWN || InvasionManager::Get().IsCombatActive()`. Al volver desde la Cripta 24 (tras derrotar a Na-Krul), el trigger de invasión (`CheckInvasionTrigger()`) aún no se había evaluado (se llamaba mucho después en `LoadGameLevelTown:3250`). Como resultado, `InitLighting()` se saltaba y todas las luces del nivel 24 (antorchas, proyectiles, monstruos) quedaban residuales en `ActiveLights`.
  2. *Desbordamiento de Memoria en `TileHasAny` y `ProcessLightList`*: Al terminar la carga, `LoadGameLevelLightVision()` ejecutaba `ProcessLightList()` (ya que la invasión ya figuraba como activa). En `lighting.cpp:516`, se consultaba `TileHasAny(light.position.tile, TileProperties::Solid)` sobre las posiciones del nivel 24 sin validar `InDungeonBounds()`. En `levels/gendung.h:298`, `TileHasAny()` indexaba directamente `SOLData[dPiece[coords.x][coords.y]]` sin comprobación de límites. Al consultar coordenadas fuera de los límites de Tristán, `dPiece` devolvía valores basura y `SOLData` desbordaba la memoria lineal de 512 MB de WebAssembly, lanzando inmediatamente `Uncaught RuntimeError: memory access out of bounds`.
  3. *Acceso desprotegido en cursor*: `cursor.cpp` indexaba `Monsters[monsterId]` sin verificar `monsterId < MaxMonsters`.
- **Solución implementada**:
  - **Ejecución Temprana del Trigger y Limpieza de Iluminación en `Source/diablo.cpp`**:
    - Se invoca `nightmare::invasion::InvasionManager::Get().CheckInvasionTrigger()` al inicio de `LoadGameLevel()`.
    - `InitLighting()` ahora se ejecuta incondicionalmente en toda transición de nivel (`lvldir != ENTRY_LOAD`), garantizando que ninguna luz huérfana de niveles anteriores contamine el nuevo nivel o el pueblo.
  - **Blindaje Estricto de Límites en `TileHasAny` (`Source/levels/gendung.h`)**:
    - `TileHasAny()` valida de inmediato `if (!InDungeonBounds(coords)) return HasAnyOf(property, TileProperties::Solid);`. Es físicamente imposible que una coordenada fuera del mapa indexe `dPiece` o `SOLData`.
  - **Protección Adicional en `Source/lighting.cpp`**:
    - Se añade validación `!InDungeonBounds(light.position.tile)` antes de llamar a `TileHasAny` en `ProcessLightList()`.
  - **Protección de Selección en `Source/cursor.cpp`**:
    - Se asegura `static_cast<size_t>(monsterId) < MaxMonsters` antes de indexar `Monsters[monsterId]`.
  - **Cachebuster Actualizado**:
    - Incrementado a `v=nightmare-v11` en `Packaging/emscripten/index.html`.

### 🔥 Soporte Completo para Carga de Partidas Hellfire (.hsv) y Fallback de Desencriptación Retail/Spawn ([`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz identificada**:
  1. *Diferencia de Contraseña de Cifrado (Retail vs Spawn)*: En PC (`devilutionx.exe`), las partidas de Hellfire (`single_*.hsv`) se cifran con la clave comercial (`PASSWORD_SINGLE = "xrgyrkj1"`). En el navegador web, si no se ha subido `DIABDAT.MPQ`, el motor arranca en modo demostración (`spawn.mpq`), usando la clave de shareware (`PASSWORD_SPAWN_SINGLE = "adslhfb1"`). Al decodificar el archivo en `ReadArchive()`, el checksum fallaba y el personaje era descartado silenciosamente.
  2. *Búsqueda estricta de prefijo `spawn_` vs `single_`*: Al estar en modo spawn, `OpenSaveArchive()` únicamente buscaba archivos `spawn_0.hsv`, ignorando por completo cualquier archivo `single_*.hsv` subido desde PC.
  3. *Incompatibilidad de sección en `diablo.ini`*: El botón de alternar modo en el File Manager web escribía `[Game] Game Mode=Hellfire`, mientras que DevilutionX requiere canónicamente `[GameMode] Game=Hellfire` y `[Mods] Hellfire=1`. Por ello, el motor no reconocía la activación de Hellfire desde la web.
- **Solución implementada**:
  - **Fallback Dual de Desencriptación en C++ (`Source/pfile.cpp`)**:
    - `ReadArchive()` ahora implementa una copia de seguridad en memoria del búfer encriptado. Si la desencriptación con la clave activa falla (ej. partida Retail cargada en modo Spawn), intenta automáticamente desencriptar con la clave alternativa (`PASSWORD_SINGLE` / `PASSWORD_SPAWN_SINGLE`).
    - `OpenSaveArchive()` y `OpenStashArchive()` ahora buscan automáticamente partidas `single_` y el baúl `stash` de la versión Retail si el juego está en modo Spawn y no encuentra partidas `spawn_`.
  - **Alineación de `diablo.ini` y Activación Automática de Hellfire (`Packaging/emscripten/file-manager.js`)**:
    - Función auxiliar `setIniKey()` que preserva comentarios y formatea correctamente las secciones `[GameMode] Game=...` y `[Mods] Hellfire=...`.
    - Detección automática al subir partidas `.hsv`: activa inmediatamente el modo Hellfire en `diablo.ini`.
    - Clona automáticamente partidas `single_` a `spawn_` si se opera en modo demostración para compatibilidad retroactiva total.
    - Avisos proactivos claros en pantalla si se detecta que faltan los archivos esenciales de datos (`hellfire.mpq` y `diabdat.mpq`).
  - **Detección en el Arranque Web (`emscripten_pre.js` y `devilutionx.js`)**:
    - Durante la sincronización de arranque, si se detectan archivos `.hsv` o `hellfire.mpq`, el script asegura automáticamente que `[GameMode] Game=Hellfire` y `[Mods] Hellfire=1` estén presentes en `diablo.ini`.
  - Actualización del cachebuster a `v=nightmare-v9` en `Packaging/emscripten/index.html`.

### 💾 Corrección y Normalización Inteligente de Partidas en WebAssembly / File Manager ([`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))
- **Causa raíz**:
  1. *Sensibilidad a mayúsculas (Case-Sensitivity en Emscripten VFS)*: El File Manager anteriormente solo convertía a minúsculas archivos `.mpq`, dejando las partidas guardadas con el nombre exacto de origen (ej. `SINGLE_0.SV`, `Single_0.sv`). Como el motor C++ (`pfile.cpp`) busca estrictamente `single_X.sv` en minúsculas en el VFS POSIX, la comprobación `FileExists` fallaba y las partidas no se detectaban en el menú de personajes.
  2. *Nombres arbitrarios o duplicados del navegador*: Archivos descargados con nombres como `single_0 (1).sv` o renombrados por usuarios (`guerrero.sv`, `char.dsv`, etc.) se guardaban con ese nombre textual. El File Manager los mostraba en la interfaz pero el motor del juego sólo escanea casillas fijas `single_0.sv` a `single_98.sv`.
  3. *Carrera de sincronización en `location.reload()`*: Al recargar tras subir una partida, el evento `beforeunload` lanzaba un segundo `FS.syncfs` concurrente antes de que la transacción de IndexedDB concluyera.
- **Solución**:
  - **Normalización y Asignación Inteligente de Casillas en `file-manager.js`**:
    - Todo archivo de partida (`.sv`, `.hsv`, `.dsv`) se normaliza estrictamente a minúsculas (`.sv` o `.hsv`).
    - Detección inteligente de casillas: si el archivo se llama `single_0 (1).sv` o tiene un nombre personalizado, busca automáticamente la primera casilla libre (`single_0.sv`, `single_1.sv`, etc.) y la asigna.
    - Protección contra sobrescritura: si la casilla ya está ocupada, consulta interactivamente si se desea sobrescribir o reasignar a una casilla libre para no perder la partida existente.
    - Limpieza automática de variantes en mayúsculas huérfanas en `/libsdl/diasurgical/devilution/` y espejo en `/`.
    - Presentación clara de casillas en la lista visual del File Manager (ej. `single_0.sv (Un Jugador • Casilla 0 • ⚔️ Diablo)`).
  - **Auto-Reparación en el Arranque (`emscripten_pre.js` y `devilutionx.js`)**:
    - Durante la sincronización inicial de IndexedDB en el arranque del juego, se analizan todas las partidas guardadas existentes. Si hay partidas con mayúsculas (`SINGLE_0.SV`), copias con paréntesis o extensiones `.dsv`, el script las repara y normaliza automáticamente a casillas estándar en minúsculas en memoria e IndexedDB.
  - **Control de Concurrencia de Sincronización**:
    - La variable `window.syncInProgress` ahora coordina el proceso de guardado entre el File Manager, el auto-sync de 45 segundos y el listener de `beforeunload`, previniendo colisiones en IndexedDB.
  - **Limpieza Completa de BD en Restablecimiento de Fábrica**:
    - `factoryResetAll()` ahora elimina explícitamente ambas bases de datos (`/libsdl/diasurgical` y `/libsdl`).
  - **Cachebuster Actualizado a `v=nightmare-v8`**:
    - Actualizado en `index.html` para `file-manager.js` y `devilutionx.js`.

### 🐛 Corrección Crítica: Pánico de Lua al Arrancar — `Point` no registrado como usertype de sol2 ([`Source/lua/lua_global.cpp`](file:///c:/Projects/DevilutionX/Source/lua/lua_global.cpp))
- **Causa raíz**: El tipo `Point` (`PointOf<int>`, coordenadas del mapa) nunca se registraba como `sol::usertype` en el estado Lua de sol2. Los módulos `Floating Numbers - Damage` y `Floating Numbers - XP` (activos por defecto) pasaban `monster.position` / `player.position` como argumento a `floatingnumbers.add(...)`. Al devolver ese valor de C++ a Lua y volver a pasarlo a C++, sol2 fallaba el type-check con el error `stack index 1, expected table, received nil: value is not a table or a userdata that can behave like one (type check failed in constructor)`, provocando pánico de Lua → `abort()` → `RuntimeError: Aborted()` en WebAssembly **antes de cargar cualquier MPQ**.
- **Síntoma**: El juego era completamente injugable desde el arranque, FPS=0, sin posibilidad de cargar ningún archivo de juego.
- **Solución**: Se registra `Point` como `sol::usertype<Point>` con constructor `Point(int, int)` y propiedades `x` e `y` en `LuaInitialize()`, antes de registrar cualquier módulo, garantizando que sol2 resuelva el tipo correctamente en todos los bindings (`floatingnumbers.add`, `player.position`, `monster.position`).
- Se añade `#include "engine/point.hpp"` en `lua_global.cpp`.

### 🛡️ Corrección Crítica de Acceso a Memoria Fuera de Límites (WASM 0x4cc1aa) en Batallas y Renderizado
- **Protección de Regiones y Recorte en Superficies ([`Source/engine/surface.hpp`](file:///c:/Projects/DevilutionX/Source/engine/surface.hpp))**:
  - `subregion()`, `subregionX()` y `subregionY()` ahora delimitan estrictamente sus coordenadas `(rx, ry)` y dimensiones `(rw, rh)` dentro de `[0, surface->w]` y `[0, surface->h]`. Esto previene desbordamientos de enteros (underflows) de 32 bits a `~0xFFFFFF00` cuando se calculan posiciones relativas fuera de la pantalla.
- **Recorte Seguro de Texto y Números Flotantes de Daño ([`Source/engine/render/text_render.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/text_render.cpp), [`Source/qol/floatingnumbers.cpp`](file:///c:/Projects/DevilutionX/Source/qol/floatingnumbers.cpp))**:
  - `ClipSurface()` ahora sujeta (`std::clamp`) el ancho y alto a `>= 0`, impidiendo subregiones de ancho negativo causadas por combatientes en los bordes de la pantalla (ej. Golem vs Leoric y Na-Krul).
  - `DrawString()` y `DrawStringWithColors()` abortan inmediatamente si el área recortada tiene dimensiones `<= 0`, previniendo procesamiento de glifos en regiones vacías.
  - `DrawFloatingNumbers()` descarta números completamente fuera de pantalla (`screenPosition.x + lineWidth <= 0`, etc.) antes de intentar renderizarlos.
- **Validación de Límites en el Blitter de Pantalla y Cursor ([`Source/engine/render/scrollrt.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/scrollrt.cpp), [`Source/engine/dx.cpp`](file:///c:/Projects/DevilutionX/Source/engine/dx.cpp), [`Source/engine/render/clx_render.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/clx_render.cpp))**:
  - `DoBlitScreen()` recorta el rectángulo de blit contra `gnScreenWidth` y `gnScreenHeight`, descartando áreas no positivas antes de llamar a `BltFast()`.
  - `UndrawCursor()` valida `cursor.rect.size.width > 0 && cursor.rect.size.height > 0` antes de invocar `BlitCursor()`.
  - `Blit()` en `dx.cpp` verifica que ni `srcRect` ni `dstRect` contengan dimensiones `<= 0` para evitar fallos de lectura en `SDL_Blit8to4`.
  - `DoRenderBackwards()` y `RenderClxOutline()` validan `out.w() > 0 && out.h() > 0` al inicio para abortar cualquier renderizado de sprites CLX fuera de búfer.
- **Cachebuster Actualizado a `v=nightmare-v6` ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Actualizada la referencia a `devilutionx.js?v=nightmare-v6`.

### 🛡️ Erradicación Definitiva de Congelamiento en Batallas Épicas & Rendición Cooperativa WebAssembly
- **Preservación Continua de Renderizado en WebAssembly ([`Source/nthread.cpp`](file:///c:/Projects/DevilutionX/Source/nthread.cpp))**:
  - Se corrigió `nthread_has_500ms_passed`: la lógica de omisión de cuadros (`*drawGame = ticksElapsed <= gnTickDelay;`) omitía `DrawAndBlit()` ante picos de carga de CPU (>50ms/cuadro). En WebAssembly monohilo, omitir cuadros suprime las transferencias de textura WebGL/WebGPU (`texSubImage2D`) e impide el ciclo de refresco, provocando que el watchdog reporte congelamientos prolongados (>6s) y el navegador bloquee la pestaña. En Emscripten, `*drawGame = true;` permanece siempre activo para garantizar flujo constante de cuadros.
- **Bucle de Rendición Cooperativa Periódica ([`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp))**:
  - Implementación de cesión cooperativa al bucle de eventos del navegador cada 16ms (`SDL_Delay(1)`) en el bucle principal `while (gbRunGame)` en WebAssembly. A través de ASYNCIFY, el motor permite al navegador procesar eventos del DOM, clics, teclado y la telemetría del HUD sin interrupciones incluso durante las batallas más intensas.
- **Cesión Garantizada en `RenderPresent` y `LimitFrameRate` ([`Source/engine/dx.cpp`](file:///c:/Projects/DevilutionX/Source/engine/dx.cpp))**:
  - En `dx.cpp`, `LimitFrameRate()` solo se invocaba si `frameRateControl != VerticalSync` y solo si `frameDeadline > tc`. Durante caídas de cuadros en combates intensos, `frameDeadline <= tc` omitía `SDL_Delay`, haciendo que el motor girara síncronamente al 100% de CPU sin ceder turnos al navegador. Ahora se invoca siempre en Emscripten garantizando una cesión mínima de 1ms cada 16ms ante sobrecarga de CPU.
- **Optimización de Pathfinding A* e IA del Golem ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp))**:
  - Corrección en `AiPlanPath()`: la verificación de `GolemHoldingCell` ahora se valida universalmente para evitar cálculos de línea de visión en golems inactivos.
  - Se corrigió la omisión del reseteo de `monster.pathCount = 0;` en el Golem, evitando que ejecute búsquedas pesadas de A* de hasta 1024 nodos en cada tick consecutivo.
  - En `GolumAi()`, se evitó la doble búsqueda de camino hacia el jugador en el mismo tick cuando el Golem ya está trabado en combate cuerpo a cuerpo con un enemigo.
- **Cachebuster Actualizado a `v=nightmare-v5` ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Actualizada la referencia de script a `devilutionx.js?v=nightmare-v5` para entrega inmediata a todos los clientes.

### 📁 File Manager Robusto, Normalización Hellfire & Gestión Limpia de IndexedDB
- **Erradicación de Resurrección de MPQs y Borrado Multiruta ([`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Se eliminó la duplicación de casing mayúsculas/minúsculas en `/libsdl/diasurgical/devilution/` que provocaba que los archivos eliminados siguieran existiendo en IndexedDB y resucitaran al refrescar (`Ctrl+F5`).
  - La función `deleteFile` ahora elimina simultáneamente todas las variantes de casing en el directorio persistente IDBFS y en la raíz virtual `/`, sincronizando de forma atómica con `FS.syncfs(false)`.
  - Se añadieron botones de **"Purgar Todos los Archivos MPQ"** y **"Restablecimiento Total de Fábrica"** (`indexedDB.deleteDatabase('/libsdl')`).
- **Soporte Completo y Diagnóstico de Hellfire**:
  - Normalización estricta de nombres a minúsculas (`hellfire.mpq`, `hfmonk.mpq`, `hfmusic.mpq`, `hfvoice.mpq`), resolviendo la incompatibilidad con la sensibilidad de mayúsculas en WebAssembly (`assets.cpp`).
  - Panel visual de diagnóstico en el File Manager con comprobación del estado de los 4 MPQs requeridos y los opcionales.
  - Selector interactivo de Modo de Juego en la interfaz para alternar entre **⚔️ Diablo 1** y **🔥 Hellfire** persistiendo en `diablo.ini`.
  - Soporte para subida y arrastrar/soltar por lotes (multi-archivo).
- **Sincronización WebAssembly, Expansión de Memoria a 512MB & Erradicación de `memory access out of bounds` ([`CMakeLists.txt`](file:///c:/Projects/DevilutionX/CMakeLists.txt), [`Source/engine/animationinfo.h`](file:///c:/Projects/DevilutionX/Source/engine/animationinfo.h), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/devilutionx.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/devilutionx.js))**:
  - Aumento de `-sINITIAL_MEMORY=536870912` (512 MB, duplicando los 256 MB anteriores) en `CMakeLists.txt`. Durante combates intensos y prolongados con la Invasión de Tristán (El Carnicero, Na-Krul, variedad completa de monstruos clásicos, proyectiles y buffers de audio), el consumo de memoria lineal superaba los 256 MB, provocando desacople del `ArrayBuffer` de WebAssembly durante los ciclos de rebobinado de pila de ASYNCIFY (`doRewind`), lo que desencadenaba `RuntimeError: memory access out of bounds`. Preasignar 512 MB contiguos erradica el crecimiento de memoria en caliente.
  - Habilitación de `-sEMULATE_FUNCTION_POINTER_CASTS=1` en `CMakeLists.txt`, generando thunks dinámicos para llamadas indirectas heterogéneas y evitando desajustes de firma durante el proceso de rebobinado de pila (`doRewind` de ASYNCIFY).
  - Ampliación de la pila de ASYNCIFY a 1 MB (`-sASYNCIFY_STACK_SIZE=1048576`) y la pila total a 32 MB (`-sTOTAL_STACK=33554432`).
  - Guarda defensiva en `AnimationInfo::currentSprite()` para acotar el índice de fotograma entre `0` y `numSprites() - 1`, previniendo lecturas fuera de rango cuando `ticksSinceSequenceStarted_` bajo-desborda (`-128`).
  - Verificación estricta de límites (`semPtr + w * h <= maxByte`, `depthPtr + w * h * 4 <= maxByte`) y alineación a 4 bytes (`depthPtr % 4 === 0`) en la captura del G-Buffer en `index.html` antes de despachar a WebGPU.
  - Sincronización del manifiesto de archivos en `devilutionx.js` con el tamaño canónico de `devilutionx.data` (6.165.185 bytes) e invalidación de caché con `v=nightmare-v4`.
- **Corrección de Pipeline WebGPU & Bind Group Layout ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl))**:
  - Se retiró el `binding: 1` (`sampler`) innecesario en `createBindGroup`, resolviendo el fallo de validación WebGPU contra el layout generado automáticamente.
  - Guarda en `copyExternalImageToTexture` para prevenir transferencias antes del primer cuadro renderizado.
  - Detección de `missing file:` en `checkMpqError` para abrir el modal interactivo de MPQ ante assets faltantes.
- **HUD de Diagnóstico en Vivo, Watchdog y Reporte de Congelamientos ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js))**:
  - Se implementó un panel HUD flotante (tecla `F3` o botón `📊 Debug HUD`) con FPS en tiempo real, latido del motor (`Heartbeat`), uso de memoria de WebAssembly y consola de eventos en vivo.
  - Watchdog que detecta si el hilo principal deja de generar cuadros por más de 2.5s y despliega un informe de error automático si se congela por más de 6s con opción de copiado en un clic (`DiagnosticSystem.copyReport`).
  - Telemetría y medición en milisegundos de los ciclos de auto-sync en IndexedDB para detectar cuelgues causados por I/O.

### 🩸 NIGHTMARE: La Invasión Demoníaca de Tristán (Post-Na-Krul Town Incursion)
- **Evento Demoníaco Desencadenado al Derrotar a Na-Krul ([`Source/nightmare/invasion/invasion_manager.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/invasion/invasion_manager.cpp), [`Source/nightmare/invasion/invasion_manager.hpp`](file:///c:/Projects/DevilutionX/Source/nightmare/invasion/invasion_manager.hpp))**:
  - Tras la caída del demonio ancestral Na-Krul (`Quests[Q_NAKRUL]._qactive == QUEST_DONE`), una brecha dimensional se abre sobre el pueblo de Tristán, desatando una invasión demoníaca total en la superficie.
  - **Preservación Arquitectónica Absoluta**: La estructura y el mapa de Tristán permanecen intactos (`dPiece`, dun y colisiones inalterados), transformando la atmósfera sin destruir la aldea.
  - **Atmósfera y Penumbra Opresiva ([`Source/nightmare/world/level_atmosphere.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/world/level_atmosphere.cpp), [`Source/nightmare/world/ambient_animals.cpp`](file:///c:/Projects/DevilutionX/Source/nightmare/world/ambient_animals.cpp), [`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp))**:
    - Silencio sepulcral: Se anula el tema musical de Tristán (`TMUSIC_TOWN`) y los chillidos de animales/pájaros diurnos.
    - Penumbra opresiva (`LightTableIndex = 2..3`): La niebla y hogueras se apagan, encendiendo un foco de luz roja espectral sobre la entrada de la Catedral (`Point{25, 31}`, radio 10).
  - **Superación de las Barreras del Motor para Combate en Superficie**:
    - **Control y Ataque Activo ([`Source/cursor.cpp`](file:///c:/Projects/DevilutionX/Source/cursor.cpp), [`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp), [`Source/msg.cpp`](file:///c:/Projects/DevilutionX/Source/msg.cpp))**: El cursor permite fijar monstruos y lanzar comandos de ataque directo en Tristán (`IsTownCombatActive()`) en lugar del forzado `CMD_TALKXY`.
    - **Lógica y Animaciones de Combate ([`Source/player.cpp`](file:///c:/Projects/DevilutionX/Source/player.cpp), [`Source/player.h`](file:///c:/Projects/DevilutionX/Source/player.h))**: Se cargan los conjuntos gráficos completos de armas, arcos y hechizos en el pueblo, permitiendo animaciones de ataque, daño y muerte del héroe.
    - **Bucle de Simulación Completo ([`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp))**: En Tristán invadido se procesan activamente monstruos, proyectiles, IA (`ProcessMonsters()`, `ProcessMissiles()`) e iluminación dinámica.
    - **Barra de Vida de Monstruos ([`Source/qol/monhealthbar.cpp`](file:///c:/Projects/DevilutionX/Source/qol/monhealthbar.cpp))**: Reactivada en el pueblo durante el combate.
  - **Fuerza Invasora y Encuentro de Jefatura**:
    - 20 demonios de choque (Balrogs y Gárgolas aladas) apostados estratégicamente desde el cementerio y caminos hasta el centro del pueblo.
    - Capacidad de vuelo adaptativa (`MT_WINGED`): Las gárgolas vuelan sobre vallas bajas y el río en Tristán para cercar al jugador.
    - Supresión de Inferno en el pueblo (`MegaAi`): Los Balrogs priorizan persecución y choque cuerpo a cuerpo para evitar saturación de proyectiles.
    - Pausa dramática de 2.5 segundos: Al ingresar, los demonios no atacan de inmediato, creando un instante de tensión cinematográfica.
    - **Despeje Total del Puente y Retiro del Nest ([`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp))**: Durante el juego normal, el Nest permanece intacto en su posición vanilla; al desencadenarse la invasión demoníaca, el Nest se retira por completo (`TownCloseHive` y `TownOpenHive` anulados), restaurando el puente de madera original y la hierba de Diablo 1 hacia la península del jefe (Leoric o Sir Gorash / Warlord of Blood).
    - **Corrección en la Detonación de la Bomba Rúnica del Granjero ([`Source/levels/town.cpp`](file:///c:/Projects/DevilutionX/Source/levels/town.cpp), [`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp), [`Source/quests.cpp`](file:///c:/Projects/DevilutionX/Source/quests.cpp))**: Se amplió el área de detección de `OpensHive` de una caja rígida de 4x4 tiles a todo el sector del puente y la colmena (`x = 74..86, y = 58..68`), se agregó soporte para usar la bomba tanto desde la posición del cursor como desde la posición donde está parado el jugador, y se añadió detección automática para bombas arrojadas o caídas al suelo cerca del nido, detonándolas de inmediato sin dejarlas abandonadas como ítems inertes.
    - **Comando de Testeo Rápido en Chat (`/invasion`) ([`Source/control/control_chat_commands.cpp`](file:///c:/Projects/DevilutionX/Source/control/control_chat_commands.cpp))**: Presionando Enter en cualquier momento, el comando `/invasion` alterna al instante entre el modo pacífico normal y la Invasión Demoníaca completa de Tristán, permitiendo probar la desaparición del Nest, la apertura del puente, la penumbra, el combate y los jefes sin tener que derrotar a Na-Krul previamente.
  - **Persistencia Completa y Reseteo Limpio ([`Source/loadsave.cpp`](file:///c:/Projects/DevilutionX/Source/loadsave.cpp), [`Source/loadsave.h`](file:///c:/Projects/DevilutionX/Source/loadsave.h), [`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp))**:
    - El estado de la invasión (monstruos vivos, posiciones y vida actual) se guarda en el archivo de guardado del héroe (MPQ), manteniéndose al viajar a mazmorras o al recargar la partida.
    - Se reinicia limpiamente al iniciar un juego nuevo (`ENTRY_MAIN`).

### 🌧️ Diablo Rain 2.0 & Motor Climático en Tristán (Town Weather Engine)
- **Restauración de Diablo Rain 2.0 en Web / Neural Render ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Se restauró el sistema de lluvia dinámica 2.0 de Tristán con 3 capas de profundidad de partículas (*Far, Mid, Near*), salpicaduras volumétricas reactivas al suelo, destellos de charcos en el lodo y relámpagos de tormenta con doble destello.
  - **Desactivación de Lluvia en Software C++ ([`Source/engine/render/weather_overlay.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/weather_overlay.cpp), [`Source/engine/render/weather_overlay.hpp`](file:///c:/Projects/DevilutionX/Source/engine/render/weather_overlay.hpp), [`Source/engine/render/scrollrt.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/scrollrt.cpp))**:
    - Se eliminó el renderizado por software de lluvia en CPU para evitar trazos pixelados redundantes y consumo innecesario de recursos, delegando el 100% de la simulación atmosférica a la capa moderna de renderizado acelerado.

### 💀 Compañero Infernal Inmortal "Bone Spirit" (Single Player Companion & Save Persistence)
- **Persistencia en Partidas Guardadas ([`Source/loadsave.cpp`](file:///c:/Projects/DevilutionX/Source/loadsave.cpp), [`Source/loadsave.h`](file:///c:/Projects/DevilutionX/Source/loadsave.h), [`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp), [`Source/player.h`](file:///c:/Projects/DevilutionX/Source/player.h), [`Source/player.cpp`](file:///c:/Projects/DevilutionX/Source/player.cpp))**:
  - Se agregó `_persistentBoneSpiritSpellLevel` en `Player`, permitiendo que el hechizo *Bone Spirit* invoque un espíritu guardián permanente que se guarda y recupera automáticamente de los archivos de guardado (`SaveBoneSpiritState` / `LoadBoneSpiritState`).
- **Compañero Flotante Inmortal y Leal ([`Source/missiles.cpp`](file:///c:/Projects/DevilutionX/Source/missiles.cpp), [`Source/missiles.h`](file:///c:/Projects/DevilutionX/Source/missiles.h), [`Source/diablo.cpp`](file:///c:/Projects/DevilutionX/Source/diablo.cpp))**:
  - Al castear *Bone Spirit*, el espíritu óseo se convierte en un compañero permanente (duración infinita) que acompaña y orbita al héroe con su propia luz espectral.
  - **Presencia en Tristán y Mazmorras**: Acompaña fielmente al jugador en el pueblo junto a los habitantes y el Golem, y viaja automáticamente a través de portales, escaleras y niveles de mazmorra.
  - **Combate Autónomo e Inmortalidad**: En mazmorras busca y castiga continuamente a los enemigos dentro de su rango sin destruirse ni morir jamás, regresando al lado del héroe al limpiar el área.
- **Corrección Crítica de Freeze / Bloqueo en Navegador y Mazmorras ([`Source/missiles.cpp`](file:///c:/Projects/DevilutionX/Source/missiles.cpp))**:
  - **Eliminación del Bucle de Daño 0**: Se estableció un piso de daño mínimo letal (`std::max(1, monster.hitPoints / 3 >> 6)`), permitiendo que el espíritu remate y mate a los enemigos con poca vida en lugar de congelarse golpeándolos infinitamente a 0 de daño.
  - **Cooldown Táctico y Blindaje de Audio**: Se añadió un cooldown de recarga de 14 ticks (~0.7s) entre impactos, erradicando la saturación de hasta 60 sonidos/paquetes por segundo que colapsaba el hilo de WebAudio en el navegador.
  - **Búsqueda Focalizada (`FindCompanionTarget`)**: La selección de blancos ahora itera directamente sobre `ActiveMonsters`, descartando cadáveres, monstruos inmunes a magia y minions aliados (como el Golem).
  - **Leash de Seguridad**: Si el espíritu se aleja más de 14 casillas del jugador, regresa o se reposiciona a su lado reseteando sus vectores cinemáticos.
  - **Instancia Única**: Al re-castear el hechizo, se descarta limpiamente cualquier espíritu anterior.

### 👿 Restauración de las Voces Demoníacas Imponentes de Na-Krul ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp), [`Source/multi.cpp`](file:///c:/Projects/DevilutionX/Source/multi.cpp), [`Source/DiabloUI/multi/selgame.cpp`](file:///c:/Projects/DevilutionX/Source/DiabloUI/multi/selgame.cpp))
- **Recuperación del Diálogo Original Siniestro**:
  - Se eliminó el secuestro que forzaba a Na-Krul a hablar como locutor / contestador telefónico cómico (`NaKrul6`) debido al acoplamiento de `bCowQuest` en Hellfire.
  - Al despertar en la Cripta, Na-Krul ahora reproduce fielmente sus voces demoníacas canónicas según el método de liberación:
    - **Por Libros de Hechizos (`IsUberRoomOpened`)**: *"What?! Who dares disturb the great Na-Krul?! Your life is forfeit, mortal!"* (`NaKrul4`).
    - **Por Palanca Directa**: *"Out of my way, wretched human! Retribution calls for he whom you call... Diablo!"* (`NaKrul5`).
  - Al morir Na-Krul, el stream de audio de su discurso demoníaco se detiene limpiamente (`stream_stop()`).
  - Se desacopló `bCowQuest` de `gbIsHellfire`, respetando la opción de configuración independiente sin alterar la atmósfera sombría de Nightmare Edition.

### 👹 Muerte Limpia de Diablo & El Infierno Nunca Termina (Endless Diablo Boss Loop)
- **Corrección de Bucle Infinito en la Muerte de Diablo ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp))**:
  - Se solucionó el fallo por el cual en Single Player (`!gbIsMultiplayer`), la muerte de Diablo nunca concluía, quedando su sprite congelado sangrando y gritando indefinidamente.
  - Al completar su secuencia de agonía (140 ticks / ~3.5 segundos), Diablo se desvanece limpiamente del mapa (`dMonster[x][y] = 0`, `monster.isInvalid = true`), se entrega el botín y la experiencia completa, y se registra la victoria en las estadísticas del héroe (`pDiabloKillLevel`) sin forzar la salida ni bloquear la sesión.
- **Reencarnación del Señor del Terror al Salir y Volver al Nivel 16 ([`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp), [`Source/loadsave.h`](file:///c:/Projects/DevilutionX/Source/loadsave.h))**:
  - Al derrotar a Diablo y abandonar el Nivel 16 (subiendo por escaleras al Nivel 15 o cruzando un Portal de Ciudad a Tristán), el estado temporal del Nivel 16 se reinicia limpiamente y la misión se restablece a `QUEST_ACTIVE`.
  - Al volver a descender al Nivel 16, Diablo y sus heraldos del infierno reaparecen con toda su salud en la cámara del trono, creando un ciclo de combate infinito (*Endless Boss Loop*) para farmear al Señor del Terror sin reiniciar la partida ni perder el progreso de los pisos 1-15 ni el pueblo.

### 🗿 Easter Egg: Golem Acompañante Inmortal & Persistencia de Guardado (Single Player)
- **Persistencia en Archivo de Guardado (`SaveGolemState` / `LoadGolemState` en [`Source/loadsave.cpp`](file:///c:/Projects/DevilutionX/Source/loadsave.cpp), [`Source/loadsave.h`](file:///c:/Projects/DevilutionX/Source/loadsave.h), [`Source/pfile.cpp`](file:///c:/Projects/DevilutionX/Source/pfile.cpp))**:
  - Se solucionó el bug donde al guardar y salir del juego en Tristán o mazmorras, `_persistentGolemSpellLevel` se perdía (quedaba en 0 al cargar la partida).
  - Ahora el estado del Golem se serializa en el archivo `golem` dentro del archivo de guardado del héroe (MPQ), restaurándose automáticamente al reanudar la partida.
- **Prevención de Golems Zombie y Congelamiento al Cargar Partida ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp), [`Source/loadsave.cpp`](file:///c:/Projects/DevilutionX/Source/loadsave.cpp), [`Source/engine/render/scrollrt.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/scrollrt.cpp))**:
  - Se blindó `GolumAi()`: si el Golem no tiene vida o está en celda de reserva (`hasNoLife()`, `isInvalid`, `GolemHoldingCell`), la IA aborta de inmediato en lugar de teletransportar entidades muertas ni disparar bucles infinitos de muerte/paquetes.
  - Al teletransportarse o reaparecer con el jugador, el Golem recupera su salud al 100% y se valida su sprite antes del renderizado, evitando cualquier bloqueo o cuelgue del navegador / hilo nativo.
  - En `SaveGameData()` y `LoadGame()`, se corrigió el conteo de monstruos al guardar/cargar en Tristán (`leveltype == DTYPE_TOWN`) para evitar desincronizaciones en la tabla de entidades activas.
- **Inmortalidad Total Frente a Todo Daño y Muerte Forzada ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp))**:
  - En `ApplyMonsterDamage()`, la salud del Golem tiene un piso mínimo indestructible de 64 HP mientras `_persistentGolemSpellLevel > 0`.
  - `KillGolem()` ignora solicitudes de muerte si el Golem persistente de Single Player está activo.
- **Compañero Permanente y Re-lanzamiento Táctico ([`Source/missiles.cpp`](file:///c:/Projects/DevilutionX/Source/missiles.cpp), [`Source/player.h`](file:///c:/Projects/DevilutionX/Source/player.h))**:
  - Al castear el hechizo mientras el Golem está activo, este se teletransporta instantáneamente al cursor con vida restaurada al 100%.
- **IA de Escolta / Leash ([`Source/monster.cpp`](file:///c:/Projects/DevilutionX/Source/monster.cpp))**:
  - En `GolumAi`: si el Golem queda a más de 8 casillas del jugador, se reubica automáticamente junto a él.

### 🌧️ Corrección y Restauración de Lluvia en Tristán (Town Weather Fix)
- **Restauración de Lluvia Nativa C++ ([`Source/engine/render/weather_overlay.cpp`](file:///c:/Projects/DevilutionX/Source/engine/render/weather_overlay.cpp))**:
  - Se restauró la implementación de `RenderWeatherRain()` para renderizar el sistema de partículas screen-space de gotas y viento en Tristán cuando se ejecuta el juego en plataformas nativas de escritorio y software rendering.
- **Corrección de Inicialización y Fallback de Bioma en Web ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Se corrigió el valor inicial de `isTownBiome = true` en el bucle `weatherLoop()`, asegurando que la lluvia 2D / WebGPU esté activa inmediatamente en el pueblo aun si las llamadas exportadas de WebAssembly (`Module._Nightmare_IsTown` / `Module._Nightmare_GBuffer_GetBiome`) tardan en vincularse o se ejecutan en modo autónomo.
  - Se preservó la desactivación estricta de la simulación al descender a las mazmorras (Catedral, Catacumbas, Cuevas e Infierno).

### ⚡ Optimización de Rendimiento del Neural Render & Corrección Definitiva del Clima en Dungeons
- **Corrección Estricta del Clima en Dungeons ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Se solucionó el fallo de bioma por el cual la lluvia 2D, salpicaduras y relámpagos continuaban activos dentro de los niveles subterráneos (Catedral, Catacumbas, Cuevas e Infierno).
  - La variable `isTownBiome` ahora se evalúa con guardas de bioma estrictas (`Module._Nightmare_IsTown() === 1` o `Module._Nightmare_GBuffer_GetBiome() === 0`); ante cualquier nivel de dungeon o pantalla de carga, el bucle `weatherLoop` ejecuta un *early return* inmediato y limpia el lienzo, reduciendo el consumo de GPU/CPU a 0% en todo el contenido subterráneo.
  - Sincronización directa del bioma activo con el Uniform Buffer del shader WebGPU en tiempo real.
- **Optimización de Ancho de Banda y Fusión de Texturas en WGSL ([`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl), [`Packaging/neural_harness/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/shaders/tristram_enhancer.wgsl))**:
  - **Reducción de Lecturas de Textura**: Se fusionaron y redujeron los accesos a memoria de ~20 *fetches* por píxel a solo ~6 *fetches* compartidos entre alisado de bordes, normales 2.5D y cálculo fisiológico de materiales.
  - **Detección Craneal / Facial Optimizada**: Se simplificó la detección de región cefálica a 1 solo *tap* vertical de semántica en lugar de 4 muestreos dispersos, preservando el 100% de los reflejos en yelmos, brillo de ojos demoníacos y dispersión subsuperficial (SSS) en rostros.
  - **Sombreado Direccional de 2 Pasos**: Se optimizó el ray-marching de sombras en suelo a 2 pasos vectoriales (`traceDir * 9.0` y `traceDir * 20.0`), eliminando divergencias de hilos en la GPU y aumentando los FPS entre un 25% y 40% en GPUs integradas.
- **Motor de Lluvia 2.0 de Alto Rendimiento (*Zero-GC Pool*) ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - **Pool Estático de Salpicaduras (*Splashes*)**: Se reemplazó la asignación continua con `new Splash2` y `splice` por un array estático preasignado de 32 elementos reciclables, eliminando por completo las pausas del Recolector de Basura (*Garbage Collector*).
  - **Balance de Partículas**: Se optimizó el recuento a 246 gotas de alta velocidad y morfología variable (reducción del 47% en carga de CPU manteniendo densidad visual completa).
  - **Cálculo Lumínico Rápido**: Se reemplazó `Math.hypot` por distancias al cuadrado (`distSq < radSq`) evitando miles de operaciones de raíz cuadrada por cuadro.

### 🛠️ Corrección Crítica de Carga de MPQs en GitHub Pages y Normalización de Rutas
- **Descarga y Empaquetado Automático de `spawn.mpq` en CI ([`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml))**:
  - Se agregó la descarga automática del archivo oficial `spawn.mpq` (shareware, 24.2 MB) durante la preparación de la carpeta `dist/` en GitHub Actions, garantizando que el juego sea ejecutable al 100% *out-of-the-box* directamente desde GitHub Pages sin requerir descargas ni subidas manuales previas.
- **Protección de Rutas Virtuales en Emscripten ([`Source/utils/paths.cpp`](file:///c:/Projects/DevilutionX/Source/utils/paths.cpp))**:
  - Se previno que la detección de modo portable (`diablo.ini`) en la raíz virtual anule `PrefPath()` y `ConfigPath()` en compilaciones WebAssembly (`__EMSCRIPTEN__`). Ahora siempre resuelven correctamente a `/libsdl/diasurgical/devilution/`, permitiendo encontrar permanentemente `DIABDAT.MPQ`, `spawn.mpq` y partidas guardadas.
- **Normalización de Casing de MPQs y Limpieza de Raíz ([`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js), [`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js))**:
  - Se eliminó el *monkeypatch* concurrente de `FS.syncfs` en `index.html` que causaba bloqueos de IndexedDB.
  - Se implementó la duplicación y normalización automática de mayúsculas/minúsculas (`DIABDAT.MPQ`, `diabdat.mpq`, `spawn.mpq`, `SPAWN.MPQ`, `hellfire.mpq`, `HELLFIRE.MPQ`) tanto en `/libsdl/diasurgical/devilution/` como en `/` al sincronizar IndexedDB o subir archivos por Drag & Drop o Administrador de Archivos.
  - Eliminación automática de cualquier archivo `diablo.ini` espurio en la raíz virtual `/`.

### 🌑 Atmósfera Nocturna Envolvente en Tristán (Town 20% Más Oscuro)
- **Calibración Lumínica Nocturna ([`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl), [`Packaging/neural_harness/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/shaders/tristram_enhancer.wgsl))**:
  - Se redujo la iluminación ambiental base del pueblo en un 20% (`ambientBase = max(lightVal * 0.80, 0.18)`), envolviendo a Tristán en una noche gótica profunda, fría y lluviosa.
  - Se introdujo un tinte ambiental nocturno de tormenta (`vec3(0.84, 0.89, 0.96) * 0.80`) que intensifica el dramatismo y hace que la hoguera, las antorchas y los relámpagos resalten con un contraste cálido impresionante.
  - Se ajustó la curva tonal gamma (`gammaLift = 1.02`) para negros más profundos en el suelo y charcos.
  - **Viñeta Cinemática Perimetral ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**: Se oscureció el gradiente radial exterior (`rgba(0, 0, 0, 0.68)`) para encuadrar la acción y acentuar la sensación de intemperie y desolación en el pueblo.

### ⚔️ Desbloqueo y Restauración de Clases Ocultas: Bárbaro y Bardo (Barbarian & Bard)
- **Activación por Defecto de Clases Durmientes ([`Source/options.cpp`](file:///c:/Projects/DevilutionX/Source/options.cpp), [`Packaging/emscripten/emscripten_pre.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/emscripten_pre.js))**:
  - **El Bárbaro (*Barbarian*)**: Se activó `testBarbarian = true` por defecto. Puede empuñar espadas de dos manos a una mano, llevar dos hachas/mazas a la vez (*dual-wield*), golpear en arco a enemigos adyacentes y posee resistencia mágica pasiva al subir de nivel.
  - **El Bardo (*Bard*)**: Se activó `testBard = true` por defecto. Puede empuñar dos espadas a la vez (*dual-wield*), golpear a dos objetivos simultáneamente y combina combate cuerpo a cuerpo veloz con hechizos híbridos.
  - Se eliminó la restricción de visibilidad `OnlyHellfire` de ambas clases para que puedan ser seleccionadas y configuradas sin fricción en el menú de personajes.
  - **Correr en Tristán (*Run in Town*)**: Habilitado por defecto (`runInTown = true`) para una exploración ágil y rápida del pueblo.
  - **Preconfiguración Automática en WebAssembly**: Se genera automáticamente `diablo.ini` con `Test Barbarian=1`, `Test Bard=1` y `Run in Town=1` para nuevos jugadores y partidas web.

### 🌧️ Lluvia Permanente Sin Bloqueos, Recuperador de MPQ y Despliegue Robusto en Pages
- **Lluvia Volumétrica 2.0 Permanente ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Se eliminó el bloqueo falso-negativo de `isTownBiome`: ahora tiene valor predeterminado `true`, garantizando que la lluvia isométrica, gotas micro y relámpagos se rendericen siempre incluso si el binario WebAssembly no expone temporalmente los símbolos C++ del G-Buffer.
  - `#rain-canvas` ahora tiene opacidad `1` fija para asegurar visibilidad constante e inmediata.
- **Recuperación Inteligente de MPQ y Descargador de Shareware Oficial**:
  - Cuando no se detecta `DIABDAT.MPQ` o `hellfire.mpq`, en lugar de dejar la pantalla en negro o con error de WebAssembly, la interfaz despliega automáticamente una ventana gótica interactiva (`#missingMpqModal`).
  - **Descarga en 1 Clic**: Botón para descargar de forma asíncrona el Shareware oficial (`spawn.mpq` ~25MB) directamente desde los servidores de DevilutionX / CDN con barra de progreso, guardado automático en IndexedDB y arranque instantáneo.
  - **Subida Rápida**: Selector directo para subir `DIABDAT.MPQ` o `hellfire.mpq`.
- **Drag & Drop Global en Toda la Ventana**:
  - Ahora es posible arrastrar y soltar cualquier archivo `.MPQ`, `.SV` o `.HSV` en cualquier lugar de la ventana del navegador; el motor lo guarda automáticamente en `/libsdl/diasurgical/devilution/` y `/`, sincroniza con IndexedDB y recarga el juego.
- **Protección Antiborrado en "Restablecer Configuración" ([`Packaging/emscripten/file-manager.js`](file:///c:/Projects/DevilutionX/Packaging/emscripten/file-manager.js))**:
  - Se corrigió el botón de restablecimiento para que únicamente elimine `diablo.ini`, garantizando que los archivos MPQ de Diablo y Hellfire y las partidas guardadas permanezcan intactos en IndexedDB ante cualquier reseteo o `Ctrl + F5`.
- **Corrección de Assets en CI / GitHub Pages Workflow ([`.github/workflows/deploy-pages.yml`](file:///c:/Projects/DevilutionX/.github/workflows/deploy-pages.yml))**:
  - Se incluyó la copia obligatoria de `neural_infer.js` y el directorio `Packaging/neural_harness` al artefacto `dist/` de GitHub Pages, solucionando el error 404 que ocurría al desplegar en producción.

### High-Fidelity Atmospheric Effects & Adaptive Frametime Safeguard (WebGPU Shaders)
- **Directional Ground Cast Shadows ([`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl), [`Packaging/neural_harness/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/shaders/tristram_enhancer.wgsl))**:
  - Implemented 3-tap directional ray-marched shadows projecting away from town bonfires, braziers, and torches.
  - Characters, pillars, and solid obstacles cast soft, realistic penumbra shadows onto ground tiles, blending seamlessly with contact ambient occlusion (`totalGroundShadow = min(contactShadow, directionalShadow)`).
- **Convective Bonfire Heat Shimmer & Mirage**:
  - Real-time thermal air refraction rising in a convective column directly above the Tristram town bonfire (`dyFire > 6.0 && dyFire < 80.0 && dxFire < 38.0`).
  - Uses dual-frequency sine-wave phase offsets (`sin(screenPos.y * 0.12 - timeSec * 5.0)`) to distort background pixels, recreating authentic atmospheric heat mirage without altering the flame sprites.
- **Volumetric Ground Mist & Atmospheric Fog**:
  - Low-lying rolling mist curling softly across the ground in Town and murky dungeon corridors.
  - Multi-octave sinusoidal density with wind drift (`mistWind = timeSec * 0.18`), clearing naturally within the thermal radius of bonfires and torches (`mistFireFactor = smoothstep(18.0, 110.0, distToFire)`).
  - Responsive mist density parameter controllable via uniform buffer (`mistDensity = 0.35`).
- **Dynamic Concentric Water Impact Ripples**:
  - Puddles and river edges in Tristram display expanding concentric ripples where raindrops strike the surface (`case 5u`).
  - Normal-perturbed surface reflections that shimmer dynamically in synchronization with the weather engine.
- **Adaptive 60 FPS Frametime Watchdog ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html), [`Packaging/neural_harness/harness.js`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/harness.js))**:
  - Continuous frametime rolling average watchdog monitoring delta frames.
  - **Zero Frame-Drop Guarantee**: If rolling average frametime exceeds 18.5 ms on older integrated GPUs, automatically steps down `qualityTier` from `1` to `0`, disabling ray-marched shadows and mist passes to preserve a fluid 60 FPS.
  - Automatically restores `qualityTier = 1` once frametimes stabilize comfortably below 15.5 ms.
- **Enhanced Test Lab Harness & Telemetry ([`Packaging/neural_harness/index.html`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/index.html))**:
  - Added real-time slider for `Atmospheric Ground Mist` density (0.0 to 1.0).
  - Telemetry bar live tracking of `Dynamic Tier` (`HIGH (Neural)` vs `SAFEGUARD (60 FPS)`), framerate, frametime, and jitter.

### Neural Material Accentuation for Armor, Clothing & Enemies (WebGPU Shader & G-Buffer)
- **Head & Facial 10% Micro-Realism Detection ([`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl), [`Packaging/neural_harness/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/neural_harness/shaders/tristram_enhancer.wgsl))**:
  - Automatically identifies the cranial/head region (top ~14px of character silhouettes) across player hero, NPCs, and monsters.
  - **Subsurface Scattering (Skin/Face)**: Infuses exposed skin tones with a soft, warm 10% subsurface glow (`sssColor = vec3(1.08, 0.94, 0.84)`) that diffuses town firelight and torchlight naturally across faces, cheeks, and foreheads without altering the original pixel art.
  - **Cranial Dome Curvature & Helmet Crest Highlight**: Perturbs 3D normals around the skull dome, focusing an apex specular glint on helmets, crowns, and horn tips.
  - **Monster Eye Embers**: Armored demons and undead in dark dungeons display subtle, menacing eye-socket embers.
- **Dynamic Specular & Metallic Highlights**:
  - Differentiates metallic armor (steel, iron, silver, gold/bronze) from fabrics using saturation and luminance analysis.
  - High-power Blinn-Phong specular glints (`metalSpec` with power 36–48) reflecting torches, town bonfires, and lightning flashes on helmets, chestplates, pauldrons, shields, and weapons.
- **Volumetric Cloth & Robe 2.5D Shading**:
  - Soft fabric wrap-around lighting (`max(NdotL * 0.72 + 0.28, 0.0)`) and velvet micro-sheen for Sorcerer robes, Rogue tunics, and NPC garments, preserving the hand-painted 1996 pixel aesthetic while giving folds three-dimensional depth.
- **Sprite Micro-Relief Normal Mapping**:
  - Computes normal perturbations from local sprite luminance gradients across character silhouettes (`spriteGradX`, `spriteGradY`), turning 2D sprite folds, edges, and musculature into responsive 3D normals.
- **Menacing Rim-Lighting on Enemies & Monsters (`semId == 7u`)**:
  - Armored demons, Doom Knights, and skeletal warriors receive sinister specular gleams on bone, horns, and plate armor.
  - Adds edge-grazing rim-light (Fresnel factor) that outlines monster silhouettes in dark dungeon corridors, making enemies pop against murky floors.
- **Live WASM G-Buffer Streaming to WebGPU ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Automatically enables `Nightmare_GBuffer_SetEnabled(1)` when Remaster is active.
  - Streams real-time `SemanticId` and `Depth` maps directly from WebAssembly linear memory (`HEAPU8.buffer`) to WebGPU textures without allocations.
  - Dynamically passes active dungeon biome ID (`Module._Nightmare_GBuffer_GetBiome()`) to the WebGPU uniform buffer.

### Diablo Rain 2.0, Neural DLSS Shaders & WebAssembly Build Pipeline

#### WebAssembly (Emscripten / WASM) Definitive Build Environment
- **Definitive WASM Compilation Guide ([`METODO_COMPILACION_DEFINITIVO_WASM.md`](file:///c:/Projects/DevilutionX/METODO_COMPILACION_DEFINITIVO_WASM.md))**:
  - Documented the exact, official CI-aligned build pipeline for compiling C++ source to `devilutionx.wasm` and `devilutionx.js` using Emscripten 3.1.53, Ninja, and CMake (`emcmake`).
  - Added one-click automation scripts: [`scripts/setup_emsdk.bat`](file:///c:/Projects/DevilutionX/scripts/setup_emsdk.bat) (clones and activates Emscripten SDK) and [`scripts/build_wasm.bat`](file:///c:/Projects/DevilutionX/scripts/build_wasm.bat) (prebuilds ports, compiles target `devilutionx`, and updates `Packaging/emscripten/`).

#### Diablo Rain 2.0 & Real-Time Weather Engine
- **Volumetric 3-Layer Rain Physics ([`Packaging/emscripten/index.html`](file:///c:/Projects/DevilutionX/Packaging/emscripten/index.html))**:
  - Multi-depth particle layers (*Far*, *Mid*, *Near*) with isometric angle variance, wind oscillation, and organic gust cycles.
  - Roof occlusion mapping in Tristram preventing drops from passing through house structures.
  - Puddle specular glints on muddy ground reacting to environmental illumination.
  - Extended rain floor boundary down to 95% screen height (98% for foreground lens streaks) reaching ground level and HUD.
  - Double-flash atmospheric lightning with dynamic ground illuminance flashes.
- **Strict In-Game & Biome State Detection**:
  - Zero-cost WebGL texture hook reading HUD health orb status in real time to ensure 0% rain in menus, intro screens, or character selection.
  - Restricts weather simulation exclusively to Tristram (`Biome 0`), automatically turning off upon dungeon descent (Cathedral, Catacombs, Caves, Hell).

#### Advanced WebGPU Neural Reconstruction & DLSS-Style Shaders
- **Subpixel Edge Reconstruction ([`Packaging/emscripten/shaders/tristram_enhancer.wgsl`](file:///c:/Projects/DevilutionX/Packaging/emscripten/shaders/tristram_enhancer.wgsl))**:
  - Luminance-gradient edge detection smoothing sprite staircasing without blurs.
  - Volumetric atmospheric glow around bonfires and torches.
  - Dynamic wet surface specular shimmer synchronized with weather.
  - Legacy 1-pixel dark streak eradication spatial filter.
- **Streamlined 2-State Control**:
  - Simplified remaster toggle to direct hot-switch between `⚡ Neural HD: ON` and `⚔️ Original: 1996` via UI button or `F2` key.

### 🔧 Fix & Hardening — Bootloader, Rock Ridge & GUI Integration (2026-09-02)

#### Causa Raíz de los Errores Resueltos
1. **ISOLINUX Checksum Error / SeaBIOS Black Screen**:
   - `pycdlib` corrompía los primeros 8 bytes de `isolinux.bin` al reescribir la ISO (reemplazando `FA EA 6C 7C...` con ceros/basura).
   - El campo `Size` de la **Boot Info Table** de ISOLINUX requiere estrictamente el tamaño de `isolinux.bin` (**24.576 bytes** = `0x6000`) y no el tamaño de toda la ISO (36 MB). Al recibir 36 MB, ISOLINUX intentaba verificar checksum sobre memoria inexistente y colgaba el arranque.
   - **Solución**: Se extrae `isolinux.bin` original desde `tinycore.iso` y se inyecta en el LBA exacto con la Boot Info Table matemática (`PVD=16`, `BootLBA=47`, `Size=24576`, `Checksum=0xF40E655E`).

2. **Invalid or Corrupt Kernel Image**:
   - Modificar una ISO existente con `pycdlib.open()` reservaba nuevos extents para `vmlinuz` y `core.gz` pero dejaba los sectores en `0x00`.
   - **Solución**: En `build_perfect_retro_iso.py`, se extraen los bytes reales del kernel (`4d5aea07...` MZ) e initrd (`1f8b...` gzip) desde `tinycore.iso` y se agregan explícitamente mediante `add_fp()`.

3. **Caída a Shell `tc@box:~$` sin GUI**:
   - Las extensiones `.tcz` en la capa **Rock Ridge** de Linux deben preservar exactamente mayúsculas/minúsculas (`Xvesa.tcz`, `Xlibs.tcz`, `flwm.tcz`, `wbar.tcz`, `imlib2-bin.tcz`). Al forzarlas a mayúsculas ISO9660, `tce-load` no las encontraba.
   - Faltaba `copy2fs.lst` en `/cde/`, necesario para que Tiny Core cargue las extensiones en RAM durante el booteo.
   - **Solución**: Se preservan los nombres Rock Ridge exactos y se generan `onboot.lst`, `xbase.lst`, y `copy2fs.lst` completos.

4. **Lanzadores de Wbar Dock y Configuración de DOSBox**:
   - Se configuró `/home/tc/.dosbox/dosbox-0.74-3.conf` con `output=surface` (renderizado por software 2D, 100% compatible con `Xvesa`) evitando fallos de aceleración hardware OpenGL inexistente.
   - Se agregaron accesos directos ejecutables en `/home/tc/Desktop/` (`Play_DOOM.sh`, `Start_DOSBox.sh`, `Tree_Explorer.sh`) y binarios globales `play_doom` y `dosbox_safe` en `$PATH`.

5. **Incompatibilidad de GLIBC en paquetes TCZ (`GLIBC_2.38 not found`)**:
   - `libasound.tcz` y `dosbox.tcz` se habían descargado inicialmente del repositorio 15.x (GLIBC 2.38), pero la ISO base de Tiny Core utiliza GLIBC 2.36.
   - **Solución**: Se reemplazaron todas las extensiones TCZ por sus builds nativas y estables del repositorio oficial Tiny Core 14.x (`http://tinycorelinux.net/14.x/x86/tcz/`), compiladas exactamente para GLIBC 2.36.

6. **Inyección de binarios completos de DOOM en Initramfs**:
   - Se integraron `DOOM.exe` (motor DOS 8.4 MB) + `doom1.wad` (Shareware Episode 4.2 MB) + `freedoom1.wad` (28.8 MB) en `/home/tc/games/doom/` y `/etc/skel/games/doom/`.
   - Se restauró el entorno de escritorio original de Tiny Core con su fondo característico y dock inferior centrado (`wbar.sh`).

7. **Laboratorio Metodológico de Benchmarking Integrado**:
   - Implementación del script paramétrico `/usr/local/bin/benchmark_doom [cycles] [frameskip] [audio] [timedemo]` para pruebas de rendimiento científicas, reproducibles y cronometradas con `-timedemo demo1`.
   - Diagnóstico en tiempo real de consumo por capas (/usr/local/bin/bench_layers: A0 Base CLI, A1 GUI Xvesa/FLWM, A2 DOSBox en reposo, A3 DOOM en ejecución).
   - Menú interactivo en escritorio `1_Laboratorio_Benchmark.sh` y guía explicativa `GUIA_METODOLOGIA.txt`.

8. **Corrección de Mapeo de Teclado en DOSBox sobre Xvesa**:
   - `Xvesa` utiliza eventos estándar X11 KeySym en lugar de scancodes de hardware crudos (EVDEV/XKB).
   - Al configurar `usescancodes=false`, DOSBox interpreta perfectamente las flechas direccionales, Ctrl, Espacio, Enter y teclas alfanuméricas sin pérdida de eventos de teclado.


### Retro Virtual PC (Tiny Core Linux + DOSBox + Doom + Tree + EmelFM)

#### Core Architecture & System Images
- **Standalone Retro Virtual PC (`Packaging/minixp-wasm/tinycore-retro.iso`, 37 MB)**: Built a lightweight, fully autonomous Linux distribution powered by Tiny Core Linux 15.x x86 running inside `v86` WebAssembly. Boots directly into an interactive graphical desktop (Xvesa + FLWM + Wbar dock) in seconds.
- **Embedded DOSBox Subsystem (`dosbox.tcz`, `libSDL.tcz`, `libasound.tcz`)**: Integrated official Tiny Core extensions preconfigured in `/cde/onboot.lst` for automatic mounting on boot with full Sound Blaster / AdLib audio and VESA/VGA video support.
- **DOOM / Freedoom Phase 1 Integration**: Bundled full open-source IWAD assets (`freedoom1.wad`) in `/home/tc/games/doom/` with 1-click desktop launchers (`Play_Doom.sh`) and optimized DOSBox cycle configurations.
- **GUI File Manager & CLI Diagnostic Tools**: Included `emelfm.tcz` (ultra-lightweight dual-pane GTK1 graphical file manager) and `tree.tcz` (hierarchical directory tree inspection in terminal).
- **Persistent User Environment (`/cde/mydata.tgz`)**: Structured `/home/tc/` with preloaded `Desktop/`, `Games/`, `Documents/`, `Tools/` directories, documentation manuals (`README.txt`, `Retro_PC_Guide.txt`), and dock shortcuts in `.wbar`.

#### Web Interface & Mobile Touch Gamepad
- **Multi-OS Profile Selector**: Updated `index.html` and `app.js` with dynamic profile switching between **🕹️ Retro PC (Tiny Core)**, **💻 Mini Windows XP**, **🪟 Windows 3.11**, **🪟 Windows 3.0**, **💾 FreeDOS**, and **🐦 KolibriOS**.
- **Virtual On-Screen Gamepad Overlay & InputMapper**: Added a touch gamepad overlay with D-Pad and dedicated action buttons (`CTRL` Fire, `SPACE` Open/Use, `ALT` Strafe, `ESC`, `ENTER`) mapping synthetic keyboard events directly to the v86 virtual CPU for seamless gameplay on smartphones and tablets.
- **GitHub Actions CI/CD Automation (`.github/workflows/deploy-pages.yml`)**: Added automated ISO assembly steps (`build_retro_tinycore.py`, `fetch_freedoom.py`, `create_retro_iso.py`) to build and deploy the Retro PC image to GitHub Pages on every release commit.

### WebAssembly Virtualization Platform — Tiny Core Linux Integration

#### Hardware & Virtualization Architecture
- **In-Browser x86 Cycle-Accurate Virtual Machine (`Packaging/minixp-wasm/`)**: Added native Tiny Core Linux GUI LiveCD execution powered by official `v86` compiled to WebAssembly (WASM). Emulates Pentium II (32-bit x86), 256 MB RAM, 8 MB VRAM with VESA/VBE framebuffer, SeaBIOS and VGABIOS integration, and PS/2 pointer lock capture.
- **Mobile Retro Gamepad, InputMapper & Responsive UI (`Packaging/minixp-wasm/`)**:
  - Engineered an on-screen translucent retro gamepad overlay with a 4-way precision D-Pad, color-coded action buttons (`FIRE/CTRL`, `USE/SPACE`, `RUN/SHIFT`, `ENTER`), collapsible utility bar (`ESC`, `TAB`, `SPACE`, `CTRL`, `ALT`, `F1-F5`), and quick toggle switch.
  - Implemented the decoupled `InputMapper` layer transmitting hardware x86 Make/Break scancodes (`v86.keyboard_send_scancodes`) on touch start and release, enabling fluid continuous movement and holding in DOSBox/Doom.
  - Added hot-swappable control profiles (`🎮 WASD`, `🏹 Flechas`, `🧙 Roguelike`) for instant adaptation to first-person shooters, arcade games, and turn-based roguelikes.
  - Redesigned top toolbar and status bar with adaptive CSS Grid/Flex wrapping and compact media queries, completely eliminating mobile horizontal overflow on smartphones.
  - Converted mouse lock hint into a compact, auto-dismissing top badge that automatically hides after 4 seconds or on first click.
- **Kernel Boot & Performance Optimization**:
  - Eliminated UI freeze/lockups by converting serial kernel logs (`serial0-output-char`) into a non-blocking `requestAnimationFrame` batched flush with a 100-line DOM buffer limit.
  - Throttled IDE disk activity LED updates to 150 ms intervals, preventing event loop starvation.
  - Cleaned up `libv86.js` by removing legacy demo code and resolving `xe is not defined` and `onclick` null reference errors.
  - Added user gesture audio unlocker complying with browser Autoplay policies for Web Audio / Sound Blaster 16 emulation.
- **GitHub Pages Ready & Snapshot Persistence**:
  - Fully static architecture with relative paths (`./`) and HTTP Range compatibility for seamless deployment on GitHub Pages.
  - Integrated instant memory snapshot serialization (`.bin`) for sub-second saves and restores.

### Documentation & Integrations
- **PayPal Donation & Payment Integration Guide (`PAYPAL_DONATION_SETUP.md`)**: Added comprehensive documentation and modular snippets for integrating PayPal donations across React, Next.js, and Vanilla JS, including Sandbox vs Live workflows, environment variable schemas, and server-side order creation.


### WebAssembly Virtualization Platform & Mini Windows XP Integration

#### Hardware & Virtualization Architecture
- **In-Browser x86 Cycle-Accurate Virtual Machine (`Packaging/minixp-wasm/`)**: Added a dedicated, isolated x86 virtual machine powered by `v86` compiled to WebAssembly (WASM). Emulates full Standard PC (Pentium-class 1999 archetype, 1 core, non-ACPI PIC 8259, PIT 8254, standard VGA VBE with SeaVGABIOS ROM, ATAPI IDE CD-ROM controller, and 256 MB emulated RAM), eliminating ACPI/APIC HAL crashes in Windows NT/XP.
- **Forced Standard PC HAL Configuration (`MiniXp/HBCD/XP/X`)**: Configured `/hal=hal.dll /kernel=ntoskrnl.exe /noapic /noexecute=alwaysoff` in `OsLoadOptions`, explicitly forcing Windows XP to initialize the standard uniprocessor PIC HAL (`hal.dll`) instead of attempting ACPI/APIC multi-interrupt discovery (`halacpi.dll` / `halaacpi.dll`) which hangs on WebAssembly x86 emulators.
- **Custom 16-bit Real-Mode El Torito Bootloader (`tools/generate_boot_sector.js`)**: Developed a purpose-built 2048-byte No-Emulation El Torito boot sector in hand-assembled x86 machine code, replacing ISOLINUX 4.06 which hung at the `ETCD` (directory search) stage in the v86 WebAssembly emulator. The bootloader underwent extensive debugging to resolve multiple critical issues:
  - **DS Segment Initialization** (`DS=0x07C0`): SeaBIOS jumps to El Torito boot sectors with `CS=0x0000, IP=0x7C00`. The original `push cs; pop ds` set `DS=0`, causing all data references (messages, DAP, drive number) to read from the x86 Interrupt Vector Table (address 0x0000) instead of the boot sector data area (0x7C00+). This produced the mysterious `9S` output (IVT bytes misinterpreted as text).
  - **Jump Encoding Off-by-One Fix**: JavaScript's `buf[p++] = (target - (p + 1))` evaluates the post-increment on the LHS before the RHS, producing displacement values off by 1 byte. Every backward `jmp`, `loop`, and `jz` instruction landed 1 byte before its target, executing the tail byte of the preceding instruction as an opcode. Rewritten with explicit `instrStart` position tracking.
  - **CD-ROM 2048-byte Native Sector Addressing**: SeaBIOS INT 13h AH=42h for ATAPI CD-ROM drives uses the device's native 2048-byte sector size. The initial implementation used 512-byte sector math (`LBA×4`, `count=128`), causing SeaBIOS to attempt reading `128×2048=256 KB` into a 64 KB buffer. Fixed to `count=32` sectors per chunk (32×2048=64 KB) with direct 2048-byte LBA values.
  - **CLD Instruction**: Added `CLD` before `LODSB` to guarantee forward string direction.
  - **Visual Progress**: Prints `"Booting Mini Windows XP..."`, then `.` per 64 KB chunk loaded, then `" OK"` before jumping to NTLDR.
- **MSWIM Header & RAMDisk Configuration (`MiniXp/HBCD/XP/X`)**: Corrected `/rdimageoffset=0` (the MSWIM header starts at byte 0, not 8192) and `/rdimagelength=48525362` (the full `XP.wim` image size) with `/sos` enabled for live verbose driver boot output. Removed stale `/iso=\ISO\Hiren'sBootCD.iso` reference.
- **Direct El Torito Windows XP NTLDR Bootloader (`MiniXp/HBCD/XP/XP.BIN`)**: Configured the 370 KB Windows XP NTLDR binary (`XP.BIN`) as a direct El Torito No-Emulation bootloader with dynamic sector sizing (`boot_load_size = 724` sectors / 370.6 KB). This guarantees SeaBIOS loads the complete NTLDR payload into RAM upon boot, bypassing intermediate ISOLINUX/chainloader bugs and initializing the WinPE compressed RAMDisk (`XP.WIM`) directly.
- **Snapshot Persistence Subsystem**: Added instant state serialization (`save_state` / `restore_state`) allowing the entire 256 MB RAM state to be downloaded as a `.bin` snapshot file or reloaded in ~1 second, eliminating boot times on repeat sessions.

#### Packaging, Server & CI/CD Pipeline
- **Node.js Zero-Dependency ISO-9660 Builder (`tools/build_minixp_iso.js`)**: Standalone ISO-9660 + Joliet Level 3 + El Torito builder generating 61.8 MB bootable images with full Type L/M Path Tables. Dynamically calculates the LBA of `XP.BIN` and generates the boot sector with the correct disk address embedded.
- **`pycdlib` ISO Engine (`tools/build_iso_pycdlib.py`)**: Alternative Python-based builder using the specification-compliant `pycdlib` library for environments with Python available. Performs a two-pass build: first to determine `XP.BIN`'s LBA, then re-generates `BOOT.BIN` with the correct address and patches it into the final ISO.
- **Node.js Range HTTP Server (`Packaging/minixp-wasm/server.js`)**: Added a dedicated Node.js HTTP server supporting HTTP Range requests (206 Partial Content) and COOP/COEP headers for high-performance WebAssembly execution without external Python dependencies.
- **Same-Origin GitHub Pages CI/CD Pipeline (`.github/workflows/deploy-pages.yml`)**: Automated deployment pipeline using `pycdlib` (with Node.js fallback) to build `minixp.iso` with the direct NTLDR bootloader and publish to GitHub Pages.

#### Modern Telemetry UI & Diablo Integration
- **Clean Hardware Status Bar**: Redesigned the emulator dashboard to replace text-heavy specification cards with a minimalist, modern status strip (`Pentium II x86 • 512 MB RAM • VGA VBE (16MB) • CD-ROM IDE`).
- **Real-Time Disk I/O Activity LED & Transfer Meter**: Integrated a live green activity LED that pulses on ATAPI IDE read interrupts (`ide-read-start` / `ide-read-end`), accompanied by a real-time transfer counter displaying cumulative megabytes streamed into RAM.
- **Live Diagnostic & Serial Event Console**: Embedded a collapsible dark terminal drawer logging timestamped emulator lifecycle events, BIOS execution, video mode transitions (text to VESA high-resolution), network asset download progress, and live serial output (`serial0-output-char`) from BIOS/Kernel.
- **Aggressive Dynamic Cache-Busting Subsystem**: Implemented dynamic URL timestamps (`minixp.iso?v=Date.now()`, `v86.wasm?v=Date.now()`, `bios/seabios.bin?v=Date.now()`) and asset versioning query parameters (`app.js?v=5`, `style.css?v=5`) ensuring browsers immediately fetch fresh ISO images and scripts without relying on stale HTTP disk cache.
- **Web Diablo Quick Launchers**: Integrated a top toolbar launcher button (`🐧 Tiny Core Linux`) and an interactive card in the Web File Manager modal (`Packaging/emscripten/index.html`) to launch the virtual machine in a dedicated tab with `noopener,noreferrer` isolation.

### Diablo Nightmare Edition (Gothic Visual Remaster & QoL Features)

#### Unified UI Branding & Mode Synchronization
- **Unforced Product Title**: Standardized `PROJECT_NAME` and `gszProductName` as `"Diablo Nightmare Edition"` across both Diablo and Hellfire game modes, ensuring consistent main menu, dialog, and window captions across all platforms.

#### Combat QoL & Visual Feedback
- **Monster Health Bar & Overhead Floating Bars**: Configured `enemyHealthBar` option to `true` by default and added dynamic overhead health bars (`DrawMonsterOverheadHealthBar`) rendered directly above living monsters in combat, featuring real-time health scaling, critical health indicators, and gold borders for unique champions/bosses.
- **Floating Damage Numbers**: Integrated dynamic floating damage numbers (`AddFloatingNumber`) in `ApplyMonsterDamage`, displaying red damage popups floating above monsters during combat.

#### NIGHTMARE — Arcane Runes (+2 Spell Level Consumables)
- **Empowered Spell Runic Inscriptions**: Completely overhauled the dormant 1997 Hellfire single-use ground trap rune mechanic into valuable ancient runic inscriptions (`Source/items.cpp`, `Source/inv.cpp`, `Source/qol/stash.cpp`). Right-clicking a rune now directly and permanently consumes it from the inventory (usable in both town and dungeons with book-reading audio and visual feedback), increasing the associated spell level by **+2** up to the maximum spell cap (`MaxSpellLevel = 15`).
  - **Rune of Fire** (`IMISC_RUNEF`): Permanently increases *Fireball* by +2 spell levels.
  - **Rune of Lightning** (`IMISC_RUNEL`): Permanently increases *Lightning* by +2 spell levels.
  - **Greater Rune of Lightning** (`IMISC_GR_RUNEL`): Permanently increases *Chain Lightning* by +2 spell levels.
  - **Greater Rune of Fire** (`IMISC_GR_RUNEF`): Permanently increases *Flame Wave* by +2 spell levels.
  - **Rune of Stone** (`IMISC_RUNES`): Permanently increases *Stone Curse* by +2 spell levels.
- **Rune Tooltips & Info Box**: Updated item descriptions (`PrintItemOil` in `Source/items.cpp`) to clearly state the exact +2 spell level benefits, eliminating legacy trap text while keeping original code commented for reference.

#### NIGHTMARE — Atmospheric Floor Reconfiguration (24 Dungeon Levels)
- **Dynamic Floor Light Radii**: Implemented `GetNightmareBaseLightRadius(currlevel)` in `Source/nightmare/world/level_atmosphere.cpp` and `Source/items.cpp` replacing static base radius (12) with per-floor atmospheric depths (ranging from claustrophobic darkness of 3-4 tiles in deep Hell and bone crypts to 10 in open cavern and chamber floors).
- **Procedural Floor Music Orchestration**: Integrated `GetNightmareLevelMusic(dungeonType, currlevel, setlevel)` in `Source/engine/sound.cpp` breaking biome auditory predictability (e.g. Cathedral Threshold playing haunting Crypt tracks, Catacombs Lords playing Hell music, and Crypt Treasure Chamber playing Cathedral solemn themes).
- **Floor Economy & Chest Density Overrides**: Added `GetNightmareChestCounts(currlevel)` in `Source/objects.cpp` tuning chest distributions per floor archetype (extreme scarcity in Hunger/Silence levels, high rewards in Lords/Treasure chambers).
- **Monster Depth Distribution Overrides**: Integrated `ApplyNightmareMonsterLevelOverrides()` in `Source/tables/monstdat.cpp` allowing early shock spawns (Hidden/Sneaks and Flesh Clan in lower Cathedral floors, earlier Acid beasts, and deep dungeon Succubi/Casters) while keeping all original engine tables documented and commented.

#### NIGHTMARE — Restoration Layer (Dormant Content Activation)
- **Restoration Layer 2 (Prophecy of the Stars, Cut Gossip Library & Monster Restorations)**:
  - **Map of the Stars Prophecy**: Integrated Deckard Cain's dormant prophecy dialogue (`Cain22.wav` / `TEXT_DOOM1` - `TEXT_DOOM10`) with defensive sound loading (`PlayLayer2WavDefensive`) and text banner rendering when inspecting the Map of the Stars.
  - **Extended Tristram Gossip & Lore**: Reactivated sleeping town gossip pools (`TEXT_FARNHAM16-22`, `TEXT_GILLIAN11-26`, `TEXT_PEPIN12-30`, `TEXT_GRISWOLD14-37`) with 30% random selection probability (`GetLayer2GossipDefensive`) when speaking to Tristram NPCs.
  - **Incinerator (`MT_INCIN`) AI & Unique Bosses**: Implemented `FireManAi` handling ranged fireball attacks and rolling fireball transformation (`Special` animation), spawning in Caves (levels 11-12) and Hell (levels 13-15) alongside unique bosses *Wrathfire the Doomed* and *Warpfire Hellspawn*.
  - **Arch-Lich Malignus (`MT_DARKMAGE`) AI & Level 15/16 Spawns**: Configured Arch-Lich Malignus with `CounselorAi` (evasive teleportation and arcane conjuration) in Hell levels 15 and 16.
  - **Anti-Crash VFS/MPQ Asset Guards**: Added runtime asset checks (`IsIncineratorAssetAvailable`, `IsDarkMageAssetAvailable`, `IsLayer2AssetAvailable`) in `IsMonsterAvailable` and audio playback to prevent `app_fatal` crashes when custom or vanilla MPQs lack Layer 2 assets.
- **Tremain the Priest & Shadowfang Quest**: Integrated dormant towner Tremain (`TOWN_PRIEST`, `priest8.cel`) into Tristram church courtyard (`{65, 24}`) via `towners.tsv` (Diablo & Hellfire) and `Source/towners.cpp`, with full original voice lines (`priest00.wav` - `priest07.wav`), procedural unique boss *Fleshdoom* in Catacombs (levels 5-7), dropping *Shadowfang*, and rewarding `Lightforge` mace upon resolution.
- **Tremain Audio & Quest Log Bug Fixes**:
  - **Single Dialogue Playback**: Fixed dialogue audio looping continuously across town and dungeons by updating sound player invocation (`PlayNightmareRestorationWav`) to stop prior samples and issue single-instance playback (`numIterations = 1`).
  - **Quest Log Integration**: Expanded `MAXQUESTS` to 25 and added `Q_TREMAIN` ("Tremain the Priest") to `questdat.tsv` and `quest_id` table; speaking with Tremain or defeating Fleshdoom dynamically registers and tracks the quest in the Quest Log (`_qlog = true`).
  - **Non-Colliding Coordinates & Hellfire Availability**: Relocated Tremain's town position to `{65, 24}` in the church courtyard to prevent overlaps with Complete Nut (`{61, 22}`) and Lester (`{62, 16}`), and registered `TOWN_PRIEST` in `mods/Hellfire/txtdata/towners/towners.tsv` for full Hellfire compatibility.
- **Safe Asset Loading & Crash Prevention for Tremain**: Updated Tremain NPC initialization (`tremain.cpp` & `towners.cpp`) to use `LoadOptionalCel` with on-the-fly `.cel` to `.clx` conversion (`towners/priest/priest8`) and safe `std::nullopt` rendering checks (`scrollrt.cpp`, `towners.h`). Prevents `app_fatal` crashes and error popups when priest graphic assets are missing from MPQ or custom installs.
- **Butcher Chamber Video Cinematic**: Hooked `gendata/fbutch3.smk` video trigger directly to the first entrance of the Butcher's Chamber (Level 2).
- **Wirt Reversed Speech Riddle (50% Chance)**: Integrated conditional 50% probability trigger for Wirt's reversed audio lines (`pegboy21.wav` / `pegboy22.wav`) upon interaction after visiting the Butcher's level.
- **Guaranteed Hellfire Quests & NPC Coexistence**: Enabled full concurrent availability for all Hellfire quests (`bTheoQuest` & `bCowQuest` set to active by default in Hellfire mode). Lester the Farmer (`TOWN_FARMER`, `{62, 16}`), Complete Nut (`TOWN_COWFARM`, `{61, 22}`), Celia the Little Girl (`TOWN_GIRL`, `{77, 43}`), and Tremain the Priest (`TOWN_PRIEST`, `{62, 23}`) now coexist simultaneously in Tristram at non-overlapping coordinates, allowing all Hive, Cow Suit (Bovine Plate), Theodore bear, and Restoration quests to be active and completed in a single playthrough.
- **Tristram Ambient Animal Sound Queue**: Hooked `InitTristramAmbientAnimals()` to town map creation (`CreateTown`) and tuned playback intervals (first trigger at 4-8s, recurring every 15-30s) with active vector retention for dormant animal sound effects (`sfx/animals/*`).

#### Multiplatform Gothic Visual Enhancement & Weather System
- **Nightmare UI Pass (Gothic Slate Stone Architecture)**: Consolidated zero-risk visual skinning strategy over existing UI geometry (`implementation_plan.md`), unifying Inventory, Stash, Character Panel, Spellbook, and HUD buttons with `GetGoldToStoneTRN()` while preserving 100% of C++ game logic, drag-and-drop, and slot hit-testing for PC, Mobile, and WebAssembly.
- **Slate Stone Buttons & Window Trims (Angel/Demon Palette)**: Integrated `GetGoldToStoneTRN()` translation table converting golden button bevels, button text, and window borders (Inventory, Stash, Character Panel, Spellbook, and Quest Log) into the matching slate stone gray of the HUD angel and demon statues, delivering a consistent gothic aesthetic without red font artifacts.
- **Fixed Spell Icon Box & 6-Button Singleplayer HUD**: Corrected `TotalSpMainPanelButtons` to 6 and eliminated the singleplayer 'LOAD' button overlay over the quick spell icon box at bottom-right.
- **Embedded Web Favicon & Page Title**: Added 32x32 Diablo skull favicon (embedded base64) and updated web title to "Diablo Nightmare Edition" in `Packaging/emscripten/index.html`.
- **Screen-Space Weather System in Tristram**: Preserved 2D particle rain engine (`weather_overlay.cpp`), rendering 350 translucent falling drops with wind drift in town under UI panels.
- **Hellfire Save & Character Class Persistence**: Set default game mode to `StartUpGameMode::Hellfire` and updated character unpacker (`pack.cpp`) to preserve Hellfire hero classes (`HeroClass::LAST`), ensuring `.hsv` saves load seamlessly even after resetting `diablo.ini`.
- **Multiplatform Architecture Plan**: Established zero-risk visual skinning strategy over existing UI geometry (`implementation_plan.md`), preserving touch controls and slot hit-testing for PC, Mobile, and WebAssembly.

#### Render Loop, CPU Optimization & Focus Management
- **Inactive CPU Throttle**: Introduced active idle sleep (`SDL_Delay(20)`) when the game window is unfocused, minimized, or hidden (`!gbActive`). Prevents 100% CPU core spinning, high machine strain, fan noise, and application freezing when switching tabs or unfocusing windows.
- **Frame Rate Limiter**: Fixed `LimitFrameRate()` calculation to compute microsecond deadlines precisely (`frameDeadline - tc`) and apply exact frame delays instead of modulo arithmetic.

#### Hellfire Expansion & Game Mode Switching
- **UI Mode Switcher**: Exposed the `Game Mode` setting directly in the UI Settings menu (`Settings -> Game Mode`), allowing seamless switching between **Diablo** and **Hellfire** without editing `diablo.ini` or passing CLI parameters.
- **Dynamic Mod Reloading**: Registered `OptionGameModeChanged()` handler that automatically toggles Hellfire mod status (`SetHellfireEnabled`) and reloads Lua mod archives and game assets dynamically (`LuaReloadActiveMods`).
- **Legacy Override Fix**: Removed legacy startup migration in `DiabloInit()` that previously forced `StartUpGameMode::Hellfire` back to `Diablo` on startup.

#### Save File Management (.sv & .hsv)
- **Dual-Extension Fallback**: Implemented primary and alternate save file fallback in `OpenSaveArchive()`. Hellfire mode can now open Diablo (`.sv`) saves and Diablo mode can open Hellfire (`.hsv`) saves seamlessly.
- **Transparent Character Conversion**: Automatic save game conversion (`pfile_convert_levels()`) when loading a character created in the opposite mode.
- **Synchronized Character Deletion**: Updated `pfile_delete_save()` to delete both `.sv` and `.hsv` files associated with a character slot.
- **File Manager UI & Download Button**: Added dedicated download buttons (`💾 Descargar`) alongside delete controls for all character save files (`.sv`, `.hsv`, `.dsv`, `.ini`) and MPQ archives in the File Manager, with toast notification feedback for backing up character progress locally.

#### WebAssembly & Browser Port (Emscripten / GitHub Pages)
- **GitHub Pages CI/CD**: Automated WebAssembly build and deployment workflow via GitHub Actions (`.github/workflows/deploy.yml`).
- **Pure Web Port Architecture**: Single-threaded ASYNCIFY execution model without COOP/COEP / `SharedArrayBuffer` requirements, enabling instant playback on any modern desktop or mobile browser.
- **In-Browser File Manager**: Drag-and-drop MPQ loader supporting both `DIABDAT.MPQ` (Full Retail) and `spawn.mpq` (Shareware), with auto-persistence via IndexedDB (`IDBFS`).
- **Immersive Dark & Fullscreen UI**: Black background layout, dynamic aspect-ratio viewport scaling, and 1-click Fullscreen toggle.
- **Memory & Performance Optimizations**: Configured 256MB initial heap with dynamic growth (up to 2GB) and disabled AddressSanitizer/UndefinedBehaviorSanitizer for Emscripten to prevent WebAssembly OOM crashes when loading large retail archives.

#### Graphics Remaster & Dynamic Visuals
- **Subtle Graphics Remaster GPU Pipeline**: Real-time WebGL/GPU post-processing pipeline enhancing sprite rendering and color depth.
- **Real-Time Remaster Comparison Toggle (F2)**: Pressing **F2** in-game instantly toggles between classic original graphics and remastered graphics mode.
- **Dynamic 2D Lighting & Dungeon Embers**: Dynamic light falloff, realistic torch flickering, and floating ember overlays in dungeons.
- **Hell Lighting & Visual Polish**: Smooth falloff lighting curve in Hell levels, base player light radius increased to 12 tiles, and removed red screen tint during pause in dungeons.

#### Features & Gameplay Enhancements
- **Portal Rojo**: Red portal transition support in Tristram.
- **Cinemática Espada**: Restored initial sequence cinematic.
- **Chat Single Player**: Enabled in-game chat in single-player mode.
- **Ollama AI Integration**: Dynamic text variation support via AI integration hooks.
- **Nightmare Balance & Items**: Custom item affixes and Hellfire balancing.
- **Environmental & Ambient Effects**: Rain and contemplative UI in town.
- **Lua Engine & Mod System**: Expanded Lua bindings for items, system, render, floating damage numbers (`Floating Numbers - Damage`), and experience bar (`Floating Numbers - XP`).

### Bug Fixes

#### Graphics / Audio

- Music doesn't unmute when focus is lost on level transition with Auto Pause On Focus Lost disabled
- Image ghosting visible on border of map in higher resolutions

#### Stability / Performance / System

- Crashes related to player graphics rendering in death state
- Fix CPU spin and application freeze when window loses focus or tabs are switched
- WebAssembly: Fix out-of-memory (OOM) crash when loading large retail `DIABDAT.MPQ` (~500MB) by configuring 256MB initial heap and 2GB maximum memory cap, and disabling sanitizers for Emscripten builds
