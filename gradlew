#!/usr/bin/env sh
# Lightweight Gradle bootstrap for environments where the standard wrapper JAR is not included.
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_PROPERTIES="$SCRIPT_DIR/gradle/wrapper/gradle-wrapper.properties"

if [ ! -f "$WRAPPER_PROPERTIES" ]; then
    echo "NexGens: missing gradle/wrapper/gradle-wrapper.properties." >&2
    exit 1
fi

DISTRIBUTION_URL=$(sed -n 's/^distributionUrl=//p' "$WRAPPER_PROPERTIES" | sed 's/\\:/:/g')
GRADLE_VERSION=$(printf '%s\n' "$DISTRIBUTION_URL" | sed -n 's#^.*/gradle-\([0-9][0-9.]*\)-bin\.zip$#\1#p')
if [ -z "$DISTRIBUTION_URL" ] || [ -z "$GRADLE_VERSION" ]; then
    echo "NexGens: could not read a valid Gradle distribution URL from gradle-wrapper.properties." >&2
    exit 1
fi

GRADLE_USER_HOME=${GRADLE_USER_HOME:-"$HOME/.gradle"}
DIST_DIR="$GRADLE_USER_HOME/nexgens-gradle/$GRADLE_VERSION"
GRADLE_BIN="$DIST_DIR/gradle-$GRADLE_VERSION/bin/gradle"

if [ ! -x "$GRADLE_BIN" ]; then
    mkdir -p "$DIST_DIR"
    ARCHIVE="$DIST_DIR/gradle-$GRADLE_VERSION-bin.zip"
    echo "NexGens: downloading Gradle $GRADLE_VERSION..."
    if command -v curl >/dev/null 2>&1; then
        curl -fL "$DISTRIBUTION_URL" -o "$ARCHIVE"
    elif command -v wget >/dev/null 2>&1; then
        wget -O "$ARCHIVE" "$DISTRIBUTION_URL"
    else
        echo "NexGens: curl or wget is required to download Gradle $GRADLE_VERSION." >&2
        exit 1
    fi
    if ! command -v unzip >/dev/null 2>&1; then
        echo "NexGens: unzip is required to extract Gradle $GRADLE_VERSION." >&2
        exit 1
    fi
    unzip -q -o "$ARCHIVE" -d "$DIST_DIR"
    rm -f "$ARCHIVE"
fi

exec "$GRADLE_BIN" "$@"
