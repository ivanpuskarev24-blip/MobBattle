#!/bin/sh
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_TMP="$WRAPPER_JAR.tmp"
WRAPPER_URL="https://raw.githubusercontent.com/gradle/gradle/v8.8.0/gradle/wrapper/gradle-wrapper.jar"
EXPECTED_SHA256="cb0da6751c2b753a16ac168bb354870ebb1e162e9083f116729cec9c781156b8"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "[MobBattle] Downloading official Gradle 8.8 Wrapper bootstrap..."
  rm -f "$WRAPPER_TMP"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "$WRAPPER_URL" -o "$WRAPPER_TMP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$WRAPPER_TMP" "$WRAPPER_URL"
  else
    echo "curl or wget is required to bootstrap Gradle Wrapper." >&2
    exit 1
  fi
  if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL=$(sha256sum "$WRAPPER_TMP" | awk '{print $1}')
  elif command -v shasum >/dev/null 2>&1; then
    ACTUAL=$(shasum -a 256 "$WRAPPER_TMP" | awk '{print $1}')
  else
    echo "sha256sum or shasum is required to verify Gradle Wrapper." >&2
    rm -f "$WRAPPER_TMP"
    exit 1
  fi
  if [ "$ACTUAL" != "$EXPECTED_SHA256" ]; then
    echo "Gradle Wrapper SHA-256 mismatch; refusing to execute." >&2
    rm -f "$WRAPPER_TMP"
    exit 1
  fi
  mv "$WRAPPER_TMP" "$WRAPPER_JAR"
fi

if command -v sha256sum >/dev/null 2>&1; then
  ACTUAL=$(sha256sum "$WRAPPER_JAR" | awk '{print $1}')
elif command -v shasum >/dev/null 2>&1; then
  ACTUAL=$(shasum -a 256 "$WRAPPER_JAR" | awk '{print $1}')
else
  echo "sha256sum or shasum is required to verify Gradle Wrapper." >&2
  exit 1
fi
if [ "$ACTUAL" != "$EXPECTED_SHA256" ]; then
  echo "Gradle Wrapper SHA-256 mismatch; refusing to execute." >&2
  rm -f "$WRAPPER_JAR"
  exit 1
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA_CMD="$JAVA_HOME/bin/java"
else
  JAVA_CMD=java
fi
exec "$JAVA_CMD" -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
