# RetroHub Preview 3.0

Instalá `RetroHub-Preview.apk` junto a RetroHub 16/8-Bit. El paquete
`org.retrohub.gens.preview` tiene su propia biblioteca. No desinstales la
versión anterior ni borres sus datos. Las compilaciones de CI usan firma de
depuración y podrían tener certificados distintos entre ejecuciones.

## Partidas

Cerrá el juego desde la app anterior. Si tenés acceso por USB o ADB, copiá
`Android/data/org.retrohub.gens/files/saves` y `states` fuera del teléfono
y verificá los archivos antes de tocar la instalación. Android puede limitar
el acceso a esas carpetas. También puede usarse almacenamiento interno privado
si el externo no estaba disponible.

Importá las mismas ROM con los mismos nombres. Seleccioná la pestaña de
origen y usá **Cargar ROMs** para importar los archivos .srm y .state
de esa consola. Hacelo por separado para cada consola. Priorizá .srm,
los estados dependen de la versión del motor. La importación puede sobrescribir
partidas del mismo nombre en Preview.

## Prueba en el Moto G22

1. En modo avión importá cartuchos de las cuatro consolas juntos o en ZIP
   individuales. Se toma la primera ROM compatible de cada ZIP.
2. Verificá NES y Genesis. En SNES (.sfc o .smc) probá dirección, Y/B/A,
   L/X/R, Select y Start. Guardá, salí y volvé a abrir el juego.
3. En N64 (.z64, .n64 o .v64, hasta 64 MiB) probá controles táctiles,
   audio y fluidez durante diez minutos. Volvé con Atrás. Se usa WebView
   con WebAssembly y WebGL. Los controles y el almacenamiento son propios de
   EmulatorJS. Verificá persistencia antes de confiarle una partida larga.
   No hay importación de estados nativos ni filtro CRT del host en N64.

## Compilación y fuentes

Seguí [.github/workflows/build-gens-apk.yml](../.github/workflows/build-gens-apk.yml)
en Linux con JDK 17 y Android SDK. Después de clonar Genesis Plus GX y FCEUmm,
ejecutá `bash prepare-preview.sh` y `./gradlew assembleRelease` desde android-gens.
El flujo comprueba los binarios ARMv7 y ARM64 y los recursos web antes de publicar.

- [Snes9x 2005](https://github.com/libretro/snes9x2005/tree/a79dfe9047e7fec58808aefe48ad2bf499c7af11) se compila con ndk-build.
- [EmulatorJS](https://github.com/EmulatorJS/EmulatorJS) y
  [ParaLLEl N64](https://github.com/EmulatorJS/parallel-n64) usan los paquetes
  npm 4.2.3 verificados por SHA-256. La APK no incluye juegos.
