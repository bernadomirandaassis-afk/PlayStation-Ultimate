#!/usr/bin/env bash
set -euo pipefail

WORKSPACE="${GITHUB_WORKSPACE:-$(pwd)}"
APK_DIR="$WORKSPACE/Play-source/build_android/build/outputs/apk"
APK="$(find "$APK_DIR" -type f -name '*.apk' -print -quit 2>/dev/null || true)"

dump_diagnostics() {
  echo "===== ESTADO DO DISPOSITIVO ====="
  adb devices -l || true
  adb shell getprop sys.boot_completed || true
  adb shell dumpsys activity activities 2>&1 | tail -n 100 || true
  echo "===== LOGCAT (FILTRO DE ERROS E PLAYPS2) ====="
  adb logcat -d -t 20000 2>&1 | grep -E -i 'PlayPS2SmokeTest|FATAL EXCEPTION|AndroidRuntime|UnsatisfiedLinkError|Fatal signal|SIGSEGV|dlopen failed|libPlay|virtualapplications' | tail -n 400 || true
  echo "===== FIM DOS DIAGNÓSTICOS ====="
}

fail() {
  echo "ERRO: $1"
  dump_diagnostics
  exit 1
}

if [[ -z "$APK" || ! -f "$APK" ]]; then
  echo "GITHUB_WORKSPACE: ${GITHUB_WORKSPACE:-<não definido>}"
  echo "Diretório atual: $(pwd)"
  find "$WORKSPACE/Play-source/build_android/build/outputs" -maxdepth 5 -type f -print 2>/dev/null || true
  fail "APK não encontrado em $APK_DIR"
fi

echo "Aguardando dispositivo Android..."
timeout 60 adb wait-for-device || fail "ADB não encontrou o dispositivo Android em 60 segundos."

BOOTED=0
for attempt in $(seq 1 60); do
  if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then
    BOOTED=1
    break
  fi
  sleep 2
done
[[ "$BOOTED" -eq 1 ]] || fail "Android virtual não concluiu a inicialização em 120 segundos."

echo "Instalando APK: $APK"
timeout 90 adb install -r "$APK" || fail "Falha ao instalar o APK."
adb logcat -c
adb shell am force-stop com.virtualapplications.play
echo "Abrindo a interface PlayStation Ultimate..."
adb shell am start -W -n com.virtualapplications.play/.UltimateLauncherActivity || fail "Launcher Ultimate não abriu."
sleep 3

echo "Abrindo a atividade nativa que cria a máquina virtual PS2..."
adb shell am start -W -n com.virtualapplications.play/.MainActivity || fail "MainActivity não abriu."

VM_READY=0
for attempt in $(seq 1 60); do
  adb logcat -d -t 20000 > /tmp/playstation-ultimate-logcat.txt
  if grep -q 'PlayPS2SmokeTest.*VM_CREATED=true' /tmp/playstation-ultimate-logcat.txt; then
    VM_READY=1
    break
  fi
  if grep -E 'FATAL EXCEPTION|UnsatisfiedLinkError|Fatal signal|SIGSEGV|dlopen failed' /tmp/playstation-ultimate-logcat.txt; then
    fail "Falha fatal Java/JNI/nativa durante a criação da VM PS2."
  fi
  sleep 2
done
[[ "$VM_READY" -eq 1 ]] || fail "A VM PS2 não confirmou a inicialização em 120 segundos."

echo "VM PS2 criada. Abrindo a atividade gráfica..."
adb shell am start -W -n com.virtualapplications.play/.EmulatorActivity || fail "EmulatorActivity não abriu."

GS_READY=0
for attempt in $(seq 1 30); do
  adb logcat -d -t 20000 > /tmp/playstation-ultimate-logcat.txt
  if grep -q 'PlayPS2SmokeTest.*GS_SURFACE_READY' /tmp/playstation-ultimate-logcat.txt; then
    GS_READY=1
    break
  fi
  if grep -E 'FATAL EXCEPTION|UnsatisfiedLinkError|Fatal signal|SIGSEGV|dlopen failed' /tmp/playstation-ultimate-logcat.txt; then
    fail "Falha fatal ao conectar a superfície gráfica GS."
  fi
  sleep 2
done
[[ "$GS_READY" -eq 1 ]] || fail "A superfície gráfica GS não confirmou inicialização em 60 segundos."

adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -q 'com.virtualapplications.play' || fail "Nenhuma atividade do emulador permaneceu em primeiro plano."

echo "OK: Android virtual inicializado."
echo "OK: máquina virtual PS2 criada e confirmada."
echo "OK: superfície gráfica GS conectada."
echo "OK: nenhuma falha fatal Java/JNI/nativa detectada."
