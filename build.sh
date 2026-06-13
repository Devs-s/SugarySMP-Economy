#!/usr/bin/env bash
set -euo pipefail

echo ""
echo "  Building SugarySMP Forge and Fabric Mods"
echo ""

if ! command -v java >/dev/null 2>&1; then
    echo "ERROR: java not found. Install Java 21+ from https://adoptium.net/"
    exit 1
fi

echo "[1/3] Building Forge jar..."
./gradlew clean build --no-daemon --console=plain --no-configuration-cache --no-build-cache --rerun-tasks

echo "[2/3] Building Fabric jar..."
./gradlew -p fabric-build clean remapJar --no-daemon --console=plain

FORGE_JAR="build/libs/SugarySMP-1.0.0-forge-1.21.11.jar"
FABRIC_JAR="fabric-build/build/libs/SugarySMP-1.0.0-fabric-1.21.11.jar"
if [ -f "$FORGE_JAR" ] && [ -f "$FABRIC_JAR" ]; then
    echo "[3/3] Build successful!"
    echo ""
    echo "  Forge:  $FORGE_JAR"
    echo "  Fabric: $FABRIC_JAR"
    echo ""
else
    echo "ERROR: Build failed - one or more jars were not found."
    exit 1
fi
