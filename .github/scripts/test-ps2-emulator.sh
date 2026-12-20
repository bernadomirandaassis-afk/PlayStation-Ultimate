#!/usr/bin/env bash
set -euo pipefail

APK="$GITHUB_WORKSPACE/Play-source/build_android/build/outputs/apk/debug/Play-debug.apk"
if [[ ! -f "$APK" ]]; then
  echo "ERRO: APK não encontrado em: $APK"
  find "$GITHUB_WORKSPACE/Play-source/build_android/build/outputs" -type f -name '*.apk' -print || true
  exit 1
fi

adb install -r "$APK"
adb shell am force-stop com.virtualapplications.play
adb shell am start -n com.virtualapplications.play/.UltimateLauncherActivity
sleep 5
adb shell am start -n com.virtualapplications.play/.MainActivity

VM_READY=0
for attempt in $(seq 1 60); do
  adb logcat -d -t 12000 > /tmp/playstation-ultimate-logcat.txt
  if grep -q 'PlayPS2SmokeTest.*VM_CREATED=true' /tmp/playstation-ultimate-logcat.txt; then
    VM_READY=1
    break
  fi
  if grep -E 'FATAL EXCEPTION|UnsatisfiedLinkError|Fatal signal|SIGSEGV|dlopen failed' /tmp/playstation-ultimate-logcat.txt; then
    echo "ERRO: falha fatal antes da confirmação da VM."
    cat /tmp/playstation-ultimate-logcat.txt
    exit 1
  fi
  sleep 2
done
if [[ "$VM_READY" -ne 1 ]]; then
  echo "ERRO: a VM PS2 não confirmou a inicialização em até 120 segundos."
  cat /tmp/playstation-ultimate-logcat.txt
  exit 1
fi

adb shell am start -n com.virtualapplications.play/.EmulatorActivity
GS_READY=0
for attempt in $(seq 1 30); do
  adb logcat -d -t 16000 > /tmp/playstation-ultimate-logcat.txt
  if grep -q 'PlayPS2SmokeTest.*GS_SURFACE_READY' /tmp/playstation-ultimate-logcat.txt; then
    GS_READY=1
    break
  fi
  if grep -E 'FATAL EXCEPTION|UnsatisfiedLinkError|Fatal signal|SIGSEGV|dlopen failed' /tmp/playstation-ultimate-logcat.txt; then
    echo "ERRO: falha fatal ao inicializar a superfície gráfica."
    cat /tmp/playstation-ultimate-logcat.txt
    exit 1
  fi
  sleep 2
done
if [[ "$GS_READY" -ne 1 ]]; then
  echo "ERRO: a superfície gráfica GS não confirmou inicialização em até 60 segundos."
  cat /tmp/playstation-ultimate-logcat.txt
  exit 1
fi

adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -q 'com.virtualapplications.play'
echo "OK: máquina virtual PS2 criada e confirmada em execução."
echo "OK: superfície gráfica GS conectada no Android virtual."
echo "OK: nenhuma falha fatal Java/JNI/nativa detectada."
