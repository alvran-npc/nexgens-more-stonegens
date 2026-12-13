#!/usr/bin/env sh
# Lightweight Gradle bootstrap for environments where the wrapper JAR is not included.
set -eu
GRADLE_VERSION="8.10.2"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST_DIR="$GRADLE_USER_HOME/nexgens-gradle/$GRADLE_VERSION"
GRADLE_BIN="$DIST_DIR/gradle-$GRADLE_VERSION/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
  mkdir -p "$DIST_DIR"
  ARCHIVE="$DIST_DIR/gradle-$GRADLE_VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "$URL" -o "$ARCHIVE"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ARCHIVE" "$URL"
  else
    echo "NexGens: curl or wget is required to download Gradle $GRADLE_VERSION." >&2
    exit 1
  fi
  unzip -q -o "$ARCHIVE" -d "$DIST_DIR"
  rm -f "$ARCHIVE"
fi
exec "$GRADLE_BIN" "$@"
