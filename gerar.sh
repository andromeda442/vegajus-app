#!/bin/bash
# Uso: ./gerar.sh [producao|local|admin|adminLocal]. Roda os testes e gera o APK assinado (R8 ligado em todas as variantes).
set -euo pipefail
cd "$(dirname "$0")"
VARIANTE="${1:-producao}"
case "$VARIANTE" in
  producao) TAREFA=Producao ;;
  local) TAREFA=Local ;;
  admin) TAREFA=Admin ;;
  adminLocal) TAREFA=AdminLocal ;;
  *) echo "Use producao, local, admin ou adminLocal."; exit 1 ;;
esac
export JAVA_HOME="${VEGAJUS_JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/.bubblewrap/android_sdk}"
set -a
. "$HOME/.config/vegajus/android/keystore.env"
set +a

npx cap sync android </dev/null
(cd android && ./gradlew --no-daemon -q ":app:test${TAREFA}DebugUnitTest" ":app:assemble${TAREFA}Release")
ls -l "android/app/build/outputs/apk/$VARIANTE/release/"*.apk
