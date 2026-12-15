#!/usr/bin/env bash
set -euo pipefail

# Reproducible build script to compile Libretro cores (starting with PCSX-ReARMed)
# from official GPL source using the Android NDK (`ndk-build`).
#
# Usage:
#   ANDROID_NDK_HOME=/path/to/android-ndk ./tools/build_cores.sh
#
# Output:
#   app/src/main/jniLibs/arm64-v8a/libpcsx_rearmed_libretro_android.so
#   app/src/main/jniLibs/armeabi-v7a/libpcsx_rearmed_libretro_android.so

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK_DIR="${ROOT_DIR}/.core-build"
JNI_OUT="${ROOT_DIR}/app/src/main/jniLibs"
NDK_BUILD="${ANDROID_NDK_HOME:-}/ndk-build"

if [ ! -x "${NDK_BUILD}" ]; then
  echo "ERROR: Set ANDROID_NDK_HOME to an installed Android NDK containing ndk-build." >&2
  exit 1
fi

mkdir -p "${WORK_DIR}"
if [ ! -d "${WORK_DIR}/pcsx_rearmed" ]; then
  git clone --depth=1 https://github.com/libretro/pcsx_rearmed.git "${WORK_DIR}/pcsx_rearmed"
fi

pushd "${WORK_DIR}/pcsx_rearmed/jni" >/dev/null
"${NDK_BUILD}" -j"$(nproc)" APP_ABI="arm64-v8a armeabi-v7a"
popd >/dev/null

for ABI in arm64-v8a armeabi-v7a; do
  mkdir -p "${JNI_OUT}/${ABI}"
  cp "${WORK_DIR}/pcsx_rearmed/libs/${ABI}/libretro.so" \
     "${JNI_OUT}/${ABI}/libpcsx_rearmed_libretro_android.so"
done

if [ ! -d "${WORK_DIR}/mupen64plus-libretro-nx" ]; then
  git clone --depth=1 https://github.com/libretro/mupen64plus-libretro-nx.git "${WORK_DIR}/mupen64plus-libretro-nx"
fi

pushd "${WORK_DIR}/mupen64plus-libretro-nx/jni" >/dev/null
"${NDK_BUILD}" -j"$(nproc)" APP_ABI="arm64-v8a armeabi-v7a" FORCE_GLES3=1
popd >/dev/null

for ABI in arm64-v8a armeabi-v7a; do
  cp "${WORK_DIR}/mupen64plus-libretro-nx/libs/${ABI}/libretro.so" \
     "${JNI_OUT}/${ABI}/libmupen64plus_next_gles3_libretro_android.so"
done

if [ ! -d "${WORK_DIR}/mgba" ]; then
  git clone --depth=1 https://github.com/mgba-emu/mgba.git "${WORK_DIR}/mgba"
fi

pushd "${WORK_DIR}/mgba/src/platform/libretro/jni" >/dev/null
"${NDK_BUILD}" -j"$(nproc)" APP_ABI="arm64-v8a armeabi-v7a"
popd >/dev/null

for ABI in arm64-v8a armeabi-v7a; do
  cp "${WORK_DIR}/mgba/src/platform/libretro/libs/${ABI}/libretro.so" \
     "${JNI_OUT}/${ABI}/libmgba_libretro_android.so"
done

if [ ! -d "${WORK_DIR}/ppsspp" ]; then
  git clone --depth=1 --recurse-submodules https://github.com/hrydgard/ppsspp.git "${WORK_DIR}/ppsspp"
fi

for ABI in arm64-v8a armeabi-v7a; do
  BUILD_DIR="${WORK_DIR}/ppsspp-build-${ABI}"
  cmake -S "${WORK_DIR}/ppsspp" -B "${BUILD_DIR}" \
    -DCMAKE_TOOLCHAIN_FILE="${ANDROID_NDK_HOME}/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="${ABI}" -DANDROID_PLATFORM=android-26 \
    -DLIBRETRO=ON -DUSING_GLES2=ON -DCMAKE_BUILD_TYPE=Release
  cmake --build "${BUILD_DIR}" --target ppsspp_libretro -j"$(nproc)"
  cp "${BUILD_DIR}/lib/ppsspp_libretro.so" \
     "${JNI_OUT}/${ABI}/libppsspp_libretro_android.so"
done

if [ ! -d "${WORK_DIR}/beetle-supafaust-libretro" ]; then
  git clone --depth=1 https://github.com/libretro/beetle-supafaust-libretro.git "${WORK_DIR}/beetle-supafaust-libretro"
fi

pushd "${WORK_DIR}/beetle-supafaust-libretro/jni" >/dev/null
"${NDK_BUILD}" -j"$(nproc)" APP_ABI="arm64-v8a armeabi-v7a"
popd >/dev/null

for ABI in arm64-v8a armeabi-v7a; do
  cp "${WORK_DIR}/beetle-supafaust-libretro/libs/${ABI}/libretro.so" \
     "${JNI_OUT}/${ABI}/libmednafen_supafaust_libretro_android.so"
done

echo "Built PCSX-ReARMed, Mupen64Plus-Next GLES3, mGBA, PPSSPP, and Beetle Supafaust cores into ${JNI_OUT}"
