#!/usr/bin/env sh
# Minimal Gradle bootstrapper (the binary wrapper JAR is not vendored).
set -eu
VERSION=9.6.0
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/cipherdeck-bootstrap"
DIST="$BASE/gradle-$VERSION"
if [ ! -x "$DIST/bin/gradle" ]; then
  mkdir -p "$BASE"
  ZIP="$BASE/gradle-$VERSION-bin.zip"
  if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
    echo 'Install curl and unzip, or install Gradle 9.6.0+ and run gradle directly.' >&2
    exit 127
  fi
  echo "Downloading Gradle $VERSION…" >&2
  curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ZIP"
  unzip -q -o "$ZIP" -d "$BASE"
fi
exec "$DIST/bin/gradle" "$@"
