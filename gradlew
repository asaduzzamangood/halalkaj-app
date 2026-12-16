#!/usr/bin/env sh
set -eu
DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
PROP_FILE="$DIR/gradle/wrapper/gradle-wrapper.properties"
DIST_URL="$(grep '^distributionUrl=' "$PROP_FILE" | cut -d'=' -f2- | sed 's/\\:/:/g')"
ZIP_NAME="$(basename "$DIST_URL")"
VER_DIR="${ZIP_NAME%.zip}"
GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST_DIR="$GRADLE_HOME_DIR/wrapper/dists/$VER_DIR/manual"
mkdir -p "$DIST_DIR"
if [ ! -f "$DIST_DIR/$ZIP_NAME" ]; then
  curl -fsSL "$DIST_URL" -o "$DIST_DIR/$ZIP_NAME"
fi
EXTRACTED_DIR="$(find "$DIST_DIR" -maxdepth 1 -type d -name 'gradle-*' | head -n 1 || true)"
if [ -z "$EXTRACTED_DIR" ]; then
  unzip -qo "$DIST_DIR/$ZIP_NAME" -d "$DIST_DIR"
  EXTRACTED_DIR="$(find "$DIST_DIR" -maxdepth 1 -type d -name 'gradle-*' | head -n 1)"
fi
exec "$EXTRACTED_DIR/bin/gradle" "$@"
