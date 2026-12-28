# RetroHub PS1 3.1

Instalá `RetroHub-PS1.apk` junto a las versiones anteriores. El paquete
`org.retrohub.gens.ps1` tiene su propia biblioteca. No desinstales la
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
partidas del mismo nombre en RetroHub PS1.

## Prueba en el Moto G22

1. En modo avión importá cartuchos de NES, Genesis y SNES juntos o en ZIP
   individuales. Se toma la primera ROM compatible de cada ZIP.
2. Verificá NES y Genesis. En SNES (.sfc o .smc) probá dirección, Y/B/A,
   L/X/R, Select y Start. Guardá, salí y volvé a abrir el juego.
3. En PS1 seleccioná juntos Diablo.cue y Diablo.bin sin comprimir. El CUE
   debe indicar un único BIN del mismo nombre entre comillas. Se admiten
   varias pistas en ese BIN. También se puede importar un CHD (máximo 1 GiB).
   Solo el CUE o CHD aparece en la lista. Borrar el CUE también borra su BIN.
   Probá audio, botones y guardado en tarjeta de memoria tras salir del juego.
   Se usa el BIOS emulado del núcleo y mando digital. La compatibilidad varía.
   No se incluyen juegos ni BIOS comerciales.

## Compilación y fuentes

Seguí [.github/workflows/build-gens-apk.yml](../.github/workflows/build-gens-apk.yml)
en Linux con JDK 17 y Android SDK. Después de clonar Genesis Plus GX y FCEUmm,
ejecutá `bash prepare-preview.sh` y `./gradlew assembleRelease` desde android-gens.
El flujo comprueba los binarios ARMv7 y ARM64 de los cuatro motores antes de publicar.

- [Snes9x 2005](https://github.com/libretro/snes9x2005/tree/a79dfe9047e7fec58808aefe48ad2bf499c7af11) se compila con CMake.
- [PCSX-ReARMed](https://github.com/libretro/pcsx_rearmed/tree/e18c57469424764a191275868fa292da5899cb42) se compila con el NDK 28 y su Android.mk.
