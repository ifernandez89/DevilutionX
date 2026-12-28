#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p third_party
if [[ ! -d third_party/snes9x2005 ]]; then
  git clone https://github.com/libretro/snes9x2005.git third_party/snes9x2005
fi
(
  cd third_party/snes9x2005
  git checkout --detach a79dfe9047e7fec58808aefe48ad2bf499c7af11
  "$ANDROID_HOME/ndk/28.0.13004108/ndk-build" -j2 APP_ABI="arm64-v8a armeabi-v7a" APP_PLATFORM=android-21
)
for abi in arm64-v8a armeabi-v7a; do
  install -Dm644 "third_party/snes9x2005/libs/$abi/libretro.so" "app/src/main/jniLibs/$abi/libcore_snes.so"
done

dest=app/src/main/assets/n64
curl -fsSL --retry 3 https://registry.npmjs.org/@emulatorjs/emulatorjs/-/emulatorjs-4.2.3.tgz -o third_party/e.tgz
curl -fsSL --retry 3 https://registry.npmjs.org/@emulatorjs/core-parallel_n64/-/core-parallel_n64-4.2.3.tgz -o third_party/n.tgz
sha256sum -c <<'HASHES'
8033a18a3398cae5efd7a4c12a633b10672435977290959633d671365b589639  third_party/e.tgz
b83cb21ac25b84db646737119083836607f37b0b94833d40669d8d72cca81d5a  third_party/n.tgz
HASHES
tar -xzf third_party/e.tgz -C "$dest" --strip-components=1 package/data package/LICENSE
mkdir -p "$dest/data/cores"
tar -xzf third_party/n.tgz -C "$dest/data/cores" --strip-components=1
cd "$dest/data"
# npm distributes individual sources. Preserve the loader's script order.
for src in emulator nipplejs shaders storage gamepad GameManager socket.io.min compression; do
  cat "src/$src.js"
  printf '\n;\n'
done > emulator.min.js
cp emulator.css emulator.min.css
