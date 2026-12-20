#!/usr/bin/env bash
set -euo pipefail

# O android-emulator-runner pode não encaminhar GITHUB_WORKSPACE ao shell
# do script. Use o diretório atual como fallback e localize o APK pelo nome,
# sem presumir que o caminho do ambiente esteja definido.
WORKSPACE="${GITHUB_WORKSPACE:-$(pwd)}"
APK_DIR="$WORKSPACE/Play-source/build_android/build/outputs/apk"
APK="$(find "$APK_DIR" -type f -name '*.apk' -print -quit 2>/dev/null || true)"
if [[ -z "$APK" || ! -f "$APK" ]]; then
  echo "ERRO: APK não encontrado em: $APK_DIR"
  echo "Diretório atual: $(pwd)"
  echo "GITHUB_WORKSPACE: ${GITHUB_WORKSPACE:-<não definido>}"
  find "$WORKSPACE/Play-source/build_android/build/outputs" -maxdepth 5 -type f -print 2>/dev/null || true
  exit 1
fi

echo "Instalando APK: $APK"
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
