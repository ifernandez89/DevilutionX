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
)

if [[ ! -d third_party/pcsx ]]; then
  git clone https://github.com/libretro/pcsx_rearmed.git third_party/pcsx
fi
(
  cd third_party/pcsx
  git checkout --detach e18c57469424764a191275868fa292da5899cb42
  git submodule update --init --recursive
  set -o pipefail
  # Upstream lists source paths prefixed by LOCAL_PATH. Use an absolute
  # makefile path so ndk-build doesn't prepend the relative jni/ twice.
  "$ANDROID_HOME/ndk/28.0.13004108/ndk-build" -j2 APP_BUILD_SCRIPT="$PWD/jni/Android.mk" \
    APP_ABI="arm64-v8a armeabi-v7a" APP_PLATFORM=android-21 2>&1 | tee ndk.log || {
    tail -20 ndk.log | while read -r line; do echo "::error::$line"; done
    exit 1
  }
)
for abi in arm64-v8a armeabi-v7a; do
  install -Dm644 "third_party/pcsx/libs/$abi/libretro.so" "app/src/main/jniLibs/$abi/libcore_ps1.so"
done
