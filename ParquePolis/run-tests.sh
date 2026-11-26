#!/usr/bin/env bash
# Compila o código e os testes e corre-os com a JUnit (sem Maven/Gradle).
# Uso:  ./run-tests.sh                                   corre todos os testes
#       ./run-tests.sh --select-class parque.TarifarioTest   corre só os indicados (opções da consola JUnit)
set -euo pipefail
cd "$(dirname "$0")"

JUNIT_VERSION=6.1.3
JUNIT_SHA256=e62b96ac475dbcde8599ea905d088f65d90778f86e259b856a49fa5c4ea256ec
JUNIT_JAR="lib/junit-platform-console-standalone-$JUNIT_VERSION.jar"
JUNIT_URL="https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/$JUNIT_VERSION/junit-platform-console-standalone-$JUNIT_VERSION.jar"

OUT_MAIN=out/cli/main
OUT_TEST=out/cli/test

# No Windows (Git Bash/MSYS/Cygwin) o java usa ';' como separador de classpath
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
  *) SEP=':' ;;
esac

sha256() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -d' ' -f1
  else shasum -a 256 "$1" | cut -d' ' -f1; fi
}

# 1. Descarregar a JUnit, se ainda não existir, e verificar o checksum
if [ ! -f "$JUNIT_JAR" ]; then
  echo "A descarregar JUnit $JUNIT_VERSION..."
  mkdir -p lib
  curl -fsSL -o "$JUNIT_JAR.part" "$JUNIT_URL"
  mv "$JUNIT_JAR.part" "$JUNIT_JAR"
fi
if [ "$(sha256 "$JUNIT_JAR")" != "$JUNIT_SHA256" ]; then
  rm -f "$JUNIT_JAR"
  echo "Checksum inválido para $JUNIT_JAR. O ficheiro foi apagado; volta a correr o script." >&2
  exit 1
fi

# 2. Compilar código e testes
rm -rf out/cli
javac -encoding UTF-8 -d "$OUT_MAIN" $(find src -name '*.java')
javac -encoding UTF-8 -d "$OUT_TEST" -cp "$OUT_MAIN$SEP$JUNIT_JAR" $(find test -name '*.java')

# 3. Correr os testes (sem argumentos corre todos; com argumentos, ex. --select-class X, corre só esses)
if [ $# -eq 0 ]; then set -- --scan-classpath "$OUT_TEST"; fi
exec java -Dstdout.encoding=UTF-8 -jar "$JUNIT_JAR" execute \
  --class-path "$OUT_MAIN$SEP$OUT_TEST" --details=tree --disable-banner "$@"
