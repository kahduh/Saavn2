#!/usr/bin/env sh
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION="8.9"
DIST_DIR="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION}-bin"
GRADLE_ZIP="$APP_HOME/gradle-${GRADLE_VERSION}-bin.zip"
mkdir -p "$DIST_DIR"
if [ ! -x "$DIST_DIR/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
  curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "$GRADLE_ZIP"
  unzip -qo "$GRADLE_ZIP" -d "$DIST_DIR"
  rm -f "$GRADLE_ZIP"
fi
exec "$DIST_DIR/gradle-${GRADLE_VERSION}/bin/gradle" -p "$APP_HOME" "$@"
